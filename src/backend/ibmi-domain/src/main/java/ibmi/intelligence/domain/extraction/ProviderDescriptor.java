package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.Require;

/**
 * Provedor usado nunha execución (B3.5). Cada provedor declara a súa pegada medida (K-1).
 *
 * @param providerId identificador
 * @param version versión
 * @param kind tipo (na pista L só {@code REPLAY})
 * @param footprintStatement declaración literal da pegada; para un provedor de reprodución, que non hai conexión
 */
public record ProviderDescriptor(String providerId, String version, String kind, String footprintStatement) {
    public ProviderDescriptor {
        Require.nonBlank(providerId, "providerId");
        Require.nonBlank(version, "version");
        Require.nonBlank(kind, "kind");
        Require.nonBlank(footprintStatement, "footprintStatement");
    }
}
