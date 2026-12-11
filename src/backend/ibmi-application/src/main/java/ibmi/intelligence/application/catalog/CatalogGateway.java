package ibmi.intelligence.application.catalog;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.policy.AuthorizationContext;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.PlanPreflight;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.catalog.provider.CatalogQueryProvider;
import ibmi.intelligence.application.catalog.provider.ProviderInvocationException;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.ConnectionProfile;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Única vía do fluxo normal ata o provedor de catálogo (C2-D12). Unha garda de arquitectura comproba que só este
 * paquete invoca {@code CatalogQueryProvider.execute}.
 *
 * <p>Ciclo de vida:
 * <ol>
 *   <li>{@link #preflight}: valida o plan completo co manifesto capturado ao construír o gateway. Non chama o
 *       provedor nin emite elementos;</li>
 *   <li>{@link #execute}: para cada operación do plan aprobado, se a biblioteca non está permitida devolve
 *       {@link GatewayResult.NotSentByLibraryPolicy} sen chamar o provedor; se está permitida, emite o elemento
 *       autorizado, compróbao (instancia emisora, plan, perfil, provedor, estado de consumo), consómeo e chama o
 *       provedor unha única vez.</li>
 * </ol>
 * Unha operación só se pode executar unha vez: un segundo intento rexéitase sen chamar o provedor.
 */
public final class CatalogGateway {
    private final OperationAllowlist allowlist;
    private final CatalogQueryProvider provider;
    private final ProviderManifest manifest;
    private final Clock clock;

    public CatalogGateway(OperationAllowlist allowlist, CatalogQueryProvider provider, Clock clock) {
        this.allowlist = Require.notNull(allowlist, "allowlist");
        this.provider = Require.notNull(provider, "provider");
        this.clock = Require.notNull(clock, "clock");
        this.manifest = Require.notNull(provider.manifest(), "provider.manifest()");
    }

    /** Manifesto do provedor, capturado ao construír o gateway. */
    public ProviderManifest manifest() {
        return manifest;
    }

    /** Preflight do plan completo para este provedor. Sen efectos secundarios. */
    public PreflightResult preflight(List<CatalogOperation> plan, ConnectionProfile profile, DataOrigin runOrigin) {
        return PlanPreflight.check(allowlist, plan, new AuthorizationContext(profile, manifest, runOrigin));
    }

    /**
     * Executa a operación {@code index} dun plan aprobado.
     *
     * @throws IllegalArgumentException se o plan non é desta allowlist ou deste provedor
     * @throws IllegalStateException se a operación xa se executou, ou se o provedor non devolve resposta
     * @throws ProviderInvocationException se o provedor lanza unha excepción na chamada {@code execute}; a causa é a
     *         excepción orixinal. O elemento autorizado xa está consumido e non se pode reutilizar
     */
    public GatewayResult execute(OperationAllowlist.ApprovedPlan plan, int index) {
        Require.notNull(plan, "plan");
        if (!plan.approvedBy(allowlist)) {
            throw new IllegalArgumentException("C2-GATEWAY: o plan foi aprobado por outra allowlist");
        }
        if (!plan.context().manifest().equals(manifest)) {
            throw new IllegalArgumentException("C2-GATEWAY: o plan aprobouse para o provedor "
                    + plan.context().manifest().providerId() + " e este gateway usa " + manifest.providerId());
        }
        if (index < 0 || index >= plan.size()) {
            throw new IllegalArgumentException("C2-GATEWAY: o plan non ten a operación " + index);
        }
        AuthorizationDecision decision = plan.decisions().get(index);
        if (decision instanceof AuthorizationDecision.LibraryNotAllowed denied) {
            return new GatewayResult.NotSentByLibraryPolicy(index, denied);
        }
        OperationAllowlist.AuthorizedOperation token = allowlist.issue(plan, index);
        verify(token, plan);
        token.consume();
        Instant start = clock.instant();
        ProviderResponse response;
        try {
            response = provider.execute(token);
        } catch (RuntimeException e) {
            // C5a: só se envolve a excepción da chamada ao provedor; a causa consérvase sen cambios.
            throw new ProviderInvocationException(e);
        }
        Instant end = clock.instant();
        if (response == null) {
            throw new IllegalStateException("C2-GATEWAY: o provedor " + manifest.providerId()
                    + " non devolveu ningunha resposta (contrato: sempre Responded ou TransportFailed)");
        }
        long millis = Math.max(0, Duration.between(start, end).toMillis());
        return new GatewayResult.Sent(index, token.operation(), response, start, millis, token.allowlistVersion());
    }

    private void verify(OperationAllowlist.AuthorizedOperation token, OperationAllowlist.ApprovedPlan plan) {
        if (!token.issuedBy(allowlist) || !token.belongsTo(plan)) {
            throw new IllegalStateException("C2-GATEWAY: elemento autorizado doutra allowlist ou doutro plan");
        }
        if (!token.profileId().equals(plan.context().profile().profileId())) {
            throw new IllegalStateException("C2-GATEWAY: elemento autorizado doutro perfil");
        }
        if (!token.providerId().equals(manifest.providerId())) {
            throw new IllegalStateException("C2-GATEWAY: elemento autorizado doutro provedor");
        }
        if (token.consumed()) {
            throw new IllegalStateException("C2-GATEWAY: elemento autorizado xa usado");
        }
    }
}
