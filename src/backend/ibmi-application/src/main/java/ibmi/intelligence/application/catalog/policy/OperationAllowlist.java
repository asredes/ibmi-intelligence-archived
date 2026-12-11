package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.PolicyRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Allowlist de operacións de catálogo (capa L1 de B6.1; C2-D6). Decide se unha operación pode chegar ao provedor.
 *
 * <p><b>Orde de avaliación</b> (a primeira que falla decide):
 * <ol>
 *   <li>configuración: provedor = {@code profile.providerId}, versión do contrato e orixe dos datos →
 *       {@link PreExecutionRejection.ProviderIncompatibleWithProfile};</li>
 *   <li>estrutura dos parámetros ({@value ParameterStructure#RULE_ID}) → {@link PreExecutionRejection.InvalidParameter};</li>
 *   <li>táboa de modos ({@link ModePolicy}) → {@link PreExecutionRejection.OperationNotPermittedInMode};</li>
 *   <li>operación declarada no manifesto → {@link PreExecutionRejection.OperationNotDeclaredByProvider};</li>
 *   <li>biblioteca de {@link ListObjects} en {@code allowed_libraries}, por igualdade literal exacta →
 *       {@link AuthorizationDecision.LibraryNotAllowed}.</li>
 * </ol>
 * A biblioteca vai ao final para que un paso POLICY só se produza cando todo o demais é válido.
 *
 * <p><b>Ciclo de vida.</b> {@link #evaluate} é puro. O preflight avalía o plan completo sen emitir elementos e, se non
 * hai rexeitamentos, devolve un {@link ApprovedPlan}. Os elementos {@link AuthorizedOperation} emítense despois, un por
 * operación e unha soa vez, con {@link #issue}, sen volver avaliar as regras: o perfil, o manifesto e a táboa son
 * inmutables.
 *
 * <p><b>Límite.</b> A encapsulación de Java (construtores privados, clases finais) protexe contra erros do noso
 * código, non contra código hostil: sen JPMS, a reflexión pode eludila. Non é unha fronteira de seguridade.
 */
public final class OperationAllowlist {
    public static final String VERSION = "ALLOWLIST-I1-V1";

    public String version() {
        return VERSION;
    }

    /** Decide sobre unha operación. Sen efectos secundarios nin elementos emitidos. */
    public AuthorizationDecision evaluate(CatalogOperation op, AuthorizationContext ctx) {
        Require.notNull(op, "operation");
        Require.notNull(ctx, "context");
        Optional<PreExecutionRejection> config = configuration(ctx);
        if (config.isPresent()) {
            return new AuthorizationDecision.Rejected(op, config.get(), VERSION);
        }
        Optional<PreExecutionRejection.InvalidParameter> structure = ParameterStructure.check(op);
        if (structure.isPresent()) {
            return new AuthorizationDecision.Rejected(op, structure.get(), VERSION);
        }
        ConnectionProfile profile = ctx.profile();
        OperationClassification classification = ModePolicy.classification(op.kind());
        if (!ModePolicy.permits(profile.mode(), classification)) {
            return new AuthorizationDecision.Rejected(op, new PreExecutionRejection.OperationNotPermittedInMode(op.kind(),
                    profile.mode(), "o modo " + profile.mode() + " non permite " + op.kind().id() + " ("
                    + classification.effect() + ", " + classification.label() + ")"), VERSION);
        }
        ProviderManifest manifest = ctx.manifest();
        if (!manifest.declares(op.kind())) {
            return new AuthorizationDecision.Rejected(op, new PreExecutionRejection.OperationNotDeclaredByProvider(
                    op.kind(), manifest.providerId(), "o provedor " + manifest.providerId() + " non declara "
                    + op.kind().id()), VERSION);
        }
        if (op instanceof ListObjects lo && !profile.allowsLibrary(lo.library())) {
            return new AuthorizationDecision.LibraryNotAllowed(lo, PolicyRule.ALLOWED_LIBRARIES,
                    lo.library() + " non está en allowed_libraries do perfil " + profile.profileId(), VERSION);
        }
        return new AuthorizationDecision.Permitted(op, classification, VERSION);
    }

    private static Optional<PreExecutionRejection> configuration(AuthorizationContext ctx) {
        ProviderManifest m = ctx.manifest();
        if (!m.providerId().equals(ctx.profile().providerId())) {
            return Optional.of(new PreExecutionRejection.ProviderIncompatibleWithProfile(
                    PreExecutionRejection.ProviderIncompatibleWithProfile.Mismatch.PROVIDER_ID,
                    "o provedor " + m.providerId() + " non é o do perfil (" + ctx.profile().providerId() + ")"));
        }
        if (!CatalogContract.VERSION.equals(m.contractVersion())) {
            return Optional.of(new PreExecutionRejection.ProviderIncompatibleWithProfile(
                    PreExecutionRejection.ProviderIncompatibleWithProfile.Mismatch.CONTRACT_VERSION,
                    "o provedor implementa " + m.contractVersion() + " e espérase " + CatalogContract.VERSION));
        }
        if (m.declaredOrigin() != ctx.runOrigin()) {
            return Optional.of(new PreExecutionRejection.ProviderIncompatibleWithProfile(
                    PreExecutionRejection.ProviderIncompatibleWithProfile.Mismatch.DATA_ORIGIN,
                    "o provedor produce datos " + m.declaredOrigin() + " e a execución é " + ctx.runOrigin()));
        }
        return Optional.empty();
    }

    /** Preflight do plan completo (ver {@link PlanPreflight}). */
    PreflightResult preflight(List<CatalogOperation> plan, AuthorizationContext ctx) {
        Require.noNullElements(plan, "plan");
        Require.that(!plan.isEmpty(), "C2-D8", "un plan baleiro non se pode validar");
        Require.notNull(ctx, "context");
        List<AuthorizationDecision> decisions = new ArrayList<>(plan.size());
        for (CatalogOperation op : plan) {
            decisions.add(evaluate(op, ctx));
        }
        if (decisions.stream().anyMatch(d -> d instanceof AuthorizationDecision.Rejected)) {
            return new PreflightResult.PlanRejected(decisions);
        }
        return new PreflightResult.Approved(new ApprovedPlan(this, ctx, decisions));
    }

    /**
     * Emite o elemento autorizado da operación {@code index} dun plan aprobado por esta allowlist. Cada operación
     * permitida só recibe un elemento, unha vez.
     *
     * @throws IllegalArgumentException se o plan é doutra allowlist, o índice non existe ou a operación non está
     *                                  permitida (por exemplo, unha biblioteca non permitida)
     * @throws IllegalStateException se xa se emitiu o elemento desa operación
     */
    public AuthorizedOperation issue(ApprovedPlan plan, int index) {
        Require.notNull(plan, "plan");
        if (plan.issuer != this) {
            throw new IllegalArgumentException("C2-TOKEN: o plan foi aprobado por outra allowlist");
        }
        if (index < 0 || index >= plan.decisions.size()) {
            throw new IllegalArgumentException("C2-TOKEN: o plan non ten a operación " + index);
        }
        if (!(plan.decisions.get(index) instanceof AuthorizationDecision.Permitted p)) {
            throw new IllegalArgumentException("C2-TOKEN: a operación " + index + " non está permitida ("
                    + plan.decisions.get(index).getClass().getSimpleName() + ")");
        }
        plan.markIssued(index);
        return new AuthorizedOperation(this, plan, index, p.operation(), plan.context.profile().profileId(),
                plan.context.manifest().providerId(), VERSION);
    }

    /**
     * Plan sen rexeitamentos, aprobado por unha allowlist concreta. Só o pode construír {@link OperationAllowlist}.
     * Conserva as decisións (permitidas e de biblioteca non permitida) e que elementos se emitiron.
     */
    public static final class ApprovedPlan {
        private final OperationAllowlist issuer;
        private final AuthorizationContext context;
        private final List<AuthorizationDecision> decisions;
        private final boolean[] issued;

        private ApprovedPlan(OperationAllowlist issuer, AuthorizationContext context,
                             List<AuthorizationDecision> decisions) {
            this.issuer = issuer;
            this.context = context;
            this.decisions = List.copyOf(decisions);
            this.issued = new boolean[decisions.size()];
        }

        public AuthorizationContext context() {
            return context;
        }

        public List<AuthorizationDecision> decisions() {
            return decisions;
        }

        public int size() {
            return decisions.size();
        }

        public boolean approvedBy(OperationAllowlist allowlist) {
            return issuer == allowlist;
        }

        public synchronized boolean issued(int index) {
            return issued[index];
        }

        private synchronized void markIssued(int index) {
            if (issued[index]) {
                throw new IllegalStateException("C2-TOKEN: o elemento autorizado da operación " + index
                        + " xa se emitiu");
            }
            issued[index] = true;
        }
    }

    /**
     * Elemento autorizado para unha única operación (C2-D2, C2-D12). É final, non é serializable, non ten construtores
     * accesibles fóra de {@link OperationAllowlist} e é de uso único ({@link #consume}).
     *
     * <p>Leva a instancia emisora, o plan, o perfil, o provedor e a versión da allowlist, para que o gateway comprobe
     * que corresponde ao seu contexto. Non é unha fronteira de seguridade (ver a clase envolvente).
     */
    public static final class AuthorizedOperation {
        private final OperationAllowlist issuer;
        private final ApprovedPlan plan;
        private final int planIndex;
        private final CatalogOperation operation;
        private final String profileId;
        private final String providerId;
        private final String allowlistVersion;
        private final AtomicBoolean consumed = new AtomicBoolean(false);

        private AuthorizedOperation(OperationAllowlist issuer, ApprovedPlan plan, int planIndex,
                                    CatalogOperation operation, String profileId, String providerId,
                                    String allowlistVersion) {
            this.issuer = issuer;
            this.plan = plan;
            this.planIndex = planIndex;
            this.operation = operation;
            this.profileId = profileId;
            this.providerId = providerId;
            this.allowlistVersion = allowlistVersion;
        }

        public CatalogOperation operation() {
            return operation;
        }

        public int planIndex() {
            return planIndex;
        }

        public String profileId() {
            return profileId;
        }

        public String providerId() {
            return providerId;
        }

        public String allowlistVersion() {
            return allowlistVersion;
        }

        public boolean issuedBy(OperationAllowlist allowlist) {
            return issuer == allowlist;
        }

        public boolean belongsTo(ApprovedPlan p) {
            return plan == p;
        }

        public boolean consumed() {
            return consumed.get();
        }

        /**
         * Marca o elemento como usado. Só se pode facer unha vez.
         *
         * @throws IllegalStateException se xa estaba consumido
         */
        public void consume() {
            if (!consumed.compareAndSet(false, true)) {
                throw new IllegalStateException("C2-TOKEN: o elemento autorizado xa se usou (" + operation.kind().id()
                        + ", operación " + planIndex + ")");
            }
        }

        @Override
        public String toString() {
            return "AuthorizedOperation[" + operation.kind().id() + ", operación " + planIndex + ", perfil " + profileId
                    + ", provedor " + providerId + ", " + allowlistVersion + (consumed() ? ", consumido" : "") + "]";
        }
    }
}
