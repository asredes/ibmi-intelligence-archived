package ibmi.intelligence.application.catalog.provider;

import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.response.ProviderResponse;

/**
 * Contrato de provedor da capacidade de catálogo (B3.5, C2-D2). Independente do transporte: non expón tipos de JDBC,
 * HTTP, SSH nin de IBM i.
 *
 * <p>O fluxo normal da aplicación non chama este método directamente: usa {@code CatalogGateway}, que comproba o plan,
 * emite e consome o elemento autorizado e mide o tempo. Unha garda de arquitectura comproba que só o paquete do
 * gateway invoca {@link #execute}. Iso é un control do noso código, non unha fronteira de seguridade.
 *
 * <p>Requisitos para as implementacións (C3 e posteriores):
 * <ul>
 *   <li>síncrono: devolve sempre unha {@link ProviderResponse}; un fallo de transporte é {@code TransportFailed},
 *       non unha excepción;</li>
 *   <li>os bytes da resposta son só os recibidos; o informe local do fallo vai en {@code LocalFailureReport};</li>
 *   <li>un provedor real futuro debe pasar os parámetros como valores ligados, nunca concatenados en SQL.</li>
 * </ul>
 *
 * <p>Excepcións (C5a): se o provedor non pode servir a operación, lanza unha {@link ProviderCannotServeOperation}.
 * Calquera outra excepción é un fallo inesperado do provedor. En ambos os casos o gateway envólvea en
 * {@link ProviderInvocationException}, coa excepción orixinal como causa.
 */
public interface CatalogQueryProvider {

    /** Manifesto do provedor. Debe devolver sempre o mesmo valor. */
    ProviderManifest manifest();

    /** Executa unha única operación autorizada pola allowlist. */
    ProviderResponse execute(OperationAllowlist.AuthorizedOperation operation);
}
