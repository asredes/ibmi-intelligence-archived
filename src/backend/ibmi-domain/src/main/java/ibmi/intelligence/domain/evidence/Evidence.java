package ibmi.intelligence.domain.evidence;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.system.SystemId;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Evidencia (B5.5, B5.10.4). Almacena a procedencia; non valora nada (non é unha FactProduction).
 *
 * <p>O identificador derívase do contido ({@code ev:} + hex SHA-256 da forma CANON-V1 dos demais campos,
 * coa etiqueta {@code EVIDENCE-ID-V1}). Dúas evidencias co mesmo contido teñen o mesmo identificador,
 * e o identificador non depende da execución, o que fai reproducible a forma canónica do snapshot.
 *
 * <p>Invariantes comprobadas aquí (as que requiren o snapshot comprébaas {@code SnapshotValidator}):
 * <ul>
 *   <li>INV-EV-1: referencia un RawArtifact polo seu hash, ou é unha declaración humana rexistrada (DECLARED).</li>
 *   <li>INV-EV-2: non hai operacións que muden {@code preservation}; o record é inmutable.</li>
 *   <li>INV-EV-5: leva o SystemId.</li>
 *   <li>INV-EV-6: DERIVED referencia as súas orixes e a regra versionada.</li>
 * </ul>
 */
public record Evidence(String id, SystemId systemId, EvidenceKind kind, Preservation preservation,
                       HashValue artifactHash, EvidenceLocator locator, ProducedBy producedBy,
                       List<String> derivedFrom, String declarationText, String declaredBy, Instant declaredAt) {
    public static final String ID_RULE = "EVIDENCE-ID-V1";

    public Evidence {
        Require.notNull(systemId, "systemId");
        Require.notNull(kind, "kind");
        Require.notNull(preservation, "preservation");
        Require.notNull(locator, "locator");
        Require.notNull(producedBy, "producedBy");
        derivedFrom = Require.noNullElements(derivedFrom, "derivedFrom").stream().sorted().distinct().toList();

        // INV-EV-1
        if (preservation == Preservation.DECLARED) {
            Require.that(kind == EvidenceKind.HUMAN_DECLARATION, "INV-EV-1",
                    "só unha HUMAN_DECLARATION pode ser DECLARED (sen artefacto)");
            Require.that(artifactHash == null, "INV-EV-1", "unha evidencia DECLARED non referencia artefacto");
        } else {
            Require.that(artifactHash != null, "INV-EV-1",
                    "unha evidencia " + preservation + " debe referenciar un RawArtifact polo seu hash");
        }
        if (kind == EvidenceKind.HUMAN_DECLARATION) {
            Require.that(declarationText != null && !declarationText.isBlank(), "INV-EV-1",
                    "unha declaración humana debe rexistrar o texto declarado");
            Require.that(preservation != Preservation.PRIMARY_PRESERVED, "INV-EV-2",
                    "unha declaración humana non é un artefacto orixinal do sistema");
            // PD-7: o declarante e a data forman parte da procedencia e do contido (dúas declaracións distintas non se funden).
            Require.that(declaredBy != null && !declaredBy.isBlank(), "PD-7", "unha declaración humana debe indicar o declarante");
            Require.that(declaredAt != null, "PD-7", "unha declaración humana debe indicar a data da declaración");
        } else {
            Require.that(declarationText == null, Require.MODEL, "só unha HUMAN_DECLARATION leva texto declarado");
            Require.that(declaredBy == null && declaredAt == null, "PD-7",
                    "só unha HUMAN_DECLARATION leva declarante e data");
        }
        switch (kind) {
            case CATALOG_ROW -> Require.that(locator.stepOrdinal() != null && locator.rowIndex() != null,
                    "B5.5", "CATALOG_ROW require paso e fila");
            case COMMAND_OUTPUT -> Require.that(locator.stepOrdinal() != null && locator.rowIndex() == null,
                    "B5.5", "COMMAND_OUTPUT require paso e non leva fila");
            case HUMAN_DECLARATION, DERIVED -> Require.that(locator.stepOrdinal() == null, "B5.5",
                    kind + " non se localiza nun paso: a súa procedencia vai en derivedFrom ou na declaración");
            default -> throw new IllegalStateException();
        }
        // INV-EV-6
        if (kind == EvidenceKind.DERIVED) {
            Require.that(!derivedFrom.isEmpty(), "INV-EV-6", "unha evidencia DERIVED debe referenciar a evidencia orixinal");
            Require.that(producedBy.rule() != null, "INV-EV-6", "unha evidencia DERIVED debe indicar a regra versionada");
        } else {
            Require.that(derivedFrom.isEmpty(), "INV-EV-6", "só unha evidencia DERIVED leva derivedFrom");
        }

        String computed = computeId(systemId, kind, preservation, artifactHash, locator, producedBy, derivedFrom,
                declarationText, declaredBy, declaredAt);
        if (id == null) {
            id = computed;
        } else if (!id.equals(computed)) {
            throw new InvariantViolationException("INV-EV-1",
                    "o identificador da evidencia non corresponde ao seu contido: " + id);
        }
    }

    public static Evidence catalogRow(SystemId systemId, Preservation preservation, HashValue artifactHash,
                                      int stepOrdinal, int rowIndex, List<String> columns, ProducedBy producedBy) {
        return new Evidence(null, systemId, EvidenceKind.CATALOG_ROW, preservation, artifactHash,
                EvidenceLocator.row(stepOrdinal, rowIndex, columns), producedBy, List.of(), null, null, null);
    }

    public static Evidence commandOutput(SystemId systemId, Preservation preservation, HashValue artifactHash,
                                         int stepOrdinal, ProducedBy producedBy) {
        return new Evidence(null, systemId, EvidenceKind.COMMAND_OUTPUT, preservation, artifactHash,
                EvidenceLocator.step(stepOrdinal), producedBy, List.of(), null, null, null);
    }

    /**
     * Declaración humana sen artefacto (DECLARED).
     *
     * @param declaredBy quen declara (identificador da persoa ou do rol; non se gardan datos persoais innecesarios)
     * @param declaredAt cando se fixo a declaración
     */
    public static Evidence humanDeclaration(SystemId systemId, String declarationText, String declaredBy,
                                            Instant declaredAt, ProducedBy producedBy) {
        return new Evidence(null, systemId, EvidenceKind.HUMAN_DECLARATION, Preservation.DECLARED, null,
                EvidenceLocator.NONE, producedBy, List.of(), declarationText, declaredBy, declaredAt);
    }

    /**
     * Evidencia derivada. {@code artifactHash} debe ser o RawArtifact orixinal dunha das orixes, e
     * {@code preservation} non pode superar a da orixe máis débil (comprobado no snapshot).
     */
    public static Evidence derived(SystemId systemId, Preservation preservation, HashValue originalArtifactHash,
                                   List<String> derivedFrom, ProducedBy producedBy) {
        return new Evidence(null, systemId, EvidenceKind.DERIVED, preservation, originalArtifactHash,
                EvidenceLocator.NONE, producedBy, derivedFrom, null, null, null);
    }

    /** Forma CANON-V1 da evidencia, incluído o identificador. */
    public Map<String, Object> canonical() {
        Map<String, Object> m = content(systemId, kind, preservation, artifactHash, locator, producedBy, derivedFrom,
                declarationText, declaredBy, declaredAt);
        m.put("id", id);
        return m;
    }

    private static String computeId(SystemId systemId, EvidenceKind kind, Preservation preservation,
                                    HashValue artifactHash, EvidenceLocator locator, ProducedBy producedBy,
                                    List<String> derivedFrom, String declarationText, String declaredBy,
                                    Instant declaredAt) {
        byte[] payload = CanonicalJson.writeUtf8(content(systemId, kind, preservation, artifactHash, locator,
                producedBy, derivedFrom, declarationText, declaredBy, declaredAt));
        return "ev:" + Sha256.ofLabelled(ID_RULE, payload).hex();
    }

    private static Map<String, Object> content(SystemId systemId, EvidenceKind kind, Preservation preservation,
                                               HashValue artifactHash, EvidenceLocator locator, ProducedBy producedBy,
                                               List<String> derivedFrom, String declarationText, String declaredBy,
                                               Instant declaredAt) {
        Map<String, Object> loc = new LinkedHashMap<>();
        loc.put("step", locator.stepOrdinal() == null ? null : locator.stepOrdinal().longValue());
        loc.put("row", locator.rowIndex() == null ? null : locator.rowIndex().longValue());
        loc.put("columns", locator.columns());
        Map<String, Object> by = new LinkedHashMap<>();
        by.put("process", producedBy.process());
        by.put("rule", producedBy.rule());
        by.put("version", producedBy.version());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("systemId", systemId.value());
        m.put("kind", kind.name());
        m.put("preservation", preservation.name());
        m.put("artifactHash", artifactHash == null ? null : artifactHash.toString());
        m.put("locator", loc);
        m.put("producedBy", by);
        m.put("derivedFrom", derivedFrom);
        m.put("declarationText", declarationText);
        m.put("declaredBy", declaredBy);
        m.put("declaredAt", declaredAt == null ? null : declaredAt.toString());
        return m;
    }
}
