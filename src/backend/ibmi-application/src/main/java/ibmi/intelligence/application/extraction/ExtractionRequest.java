package ibmi.intelligence.application.extraction;

import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.system.ConnectionProfile;
import java.util.List;

/**
 * Pedido de extracción de C5d (I-1_C5D.md §4.1). Quen chama fornece todos os identificadores: o pedido non xera
 * ningún (nin {@code snapshotId} nin {@code runId}).
 *
 * <p>O pedido só describe que se quere obter. A orde do plan decídea {@link ExtractionPlanner} (§5.1), así que a orde
 * das listaxes no pedido non ten significado. A estrutura dos parámetros (por exemplo, unha biblioteca baleira) e a
 * pertenza das bibliotecas ao perfil non se comproban aquí: compróbaas o preflight da allowlist de C2
 * (PARAM-STRUCT-V1, ALLOWED_LIBRARIES), que informa de todos os rexeitamentos do plan de unha vez.
 *
 * @param snapshotId identificador do snapshot que se vai construír
 * @param runId identificador da execución
 * @param toolVersion versión da ferramenta que executa
 * @param profile perfil de conexión
 * @param origin orixe dos datos da execución
 * @param systemProfile se se pide o perfil do sistema ({@code SystemProfileProbe})
 * @param listings listaxes de obxectos pedidas (biblioteca e tipos)
 */
public record ExtractionRequest(String snapshotId, String runId, String toolVersion, ConnectionProfile profile,
                                DataOrigin origin, boolean systemProfile, List<ObjectListing> listings) {
    public ExtractionRequest {
        Require.nonBlank(snapshotId, "snapshotId");
        Require.nonBlank(runId, "runId");
        Require.nonBlank(toolVersion, "toolVersion");
        Require.notNull(profile, "profile");
        Require.notNull(origin, "origin");
        listings = List.copyOf(Require.noNullElements(listings, "listings"));
    }

    /**
     * Unha listaxe de obxectos pedida.
     *
     * @param library nome literal da biblioteca, sen normalizar
     * @param types tipos pedidos (G-4)
     */
    public record ObjectListing(String library, ObjectTypeSelection types) {
        public ObjectListing {
            Require.notNull(library, "library");
            Require.notNull(types, "types");
        }
    }
}
