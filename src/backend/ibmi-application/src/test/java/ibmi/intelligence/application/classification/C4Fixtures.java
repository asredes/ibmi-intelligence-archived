package ibmi.intelligence.application.classification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.GatewayResult;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseError;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.ResponseWarning;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.EvidenceKind;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.SystemId;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Datos SINTÉTICOS e comprobacións dos tests de C4. As comprobacións entre entidades (D-C4-7) substitúen a
 * construción de snapshots, que é de C5: reproducen as regras do validador do dominio que afectan a un só paso.
 */
final class C4Fixtures {
    static final SystemId SYSTEM = TestSnapshots.SYSTEM;
    static final Instant T = Instant.parse("2026-11-30T12:00:00Z");
    static final Assumption PV_REC = new Assumption("PV-SYN-C4-TEST", "SINTÉTICO: gravación de test de C4");
    static final ResponseOrigin ORIGIN = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-c4", null,
            List.of(PV_REC));

    private C4Fixtures() {
    }

    static List<ResultColumn> columns(String... names) {
        List<ResultColumn> out = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            out.add(new ResultColumn(i, names[i], null));
        }
        return out;
    }

    /** Fila: {@code null} é NULL; calquera outra cadea é un valor literal. */
    static List<Cell> row(String... values) {
        return Arrays.stream(values).map(v -> v == null ? Cell.sqlNull() : Cell.value(v)).toList();
    }

    static RawArtifact bytes(String text) {
        return RawArtifact.of("application/json", text.getBytes(StandardCharsets.UTF_8));
    }

    static Responded responded(List<ResultColumn> columns, List<List<Cell>> rows, String sqlState,
                               List<ResponseWarning> warnings, List<ResponseError> errors) {
        return new Responded(bytes("{\"synthetic\":\"c4\",\"rows\":" + rows.size() + ",\"state\":\"" + sqlState + "\"}"),
                ORIGIN, "REPLAY", "SINTÉTICO: consulta C4", "SYN-RESULT-V1", columns, rows, sqlState, null, warnings,
                errors);
    }

    static Responded ok(List<ResultColumn> columns, List<List<Cell>> rows) {
        return responded(columns, rows, ClassifySynV1.SUCCESS_STATE, List.of(), List.of());
    }

    static GatewayResult.Sent sent(CatalogOperation op, ProviderResponse response) {
        return new GatewayResult.Sent(0, op, response, T, 5, "ALLOWLIST-I1-V1");
    }

    static StepClassification classify(StepContext ctx, ProviderResponse response) {
        return StepClassifier.classify(ctx, sent(ctx.operation(), response));
    }

    static StepClassification.Classified classified(StepContext ctx, ProviderResponse response) {
        StepClassification.Classified c = assertInstanceOf(StepClassification.Classified.class, classify(ctx, response));
        assertConsistent(ctx, c);
        return c;
    }

    static StepClassification.NotRepresentable abstained(StepContext ctx, ProviderResponse response) {
        return assertInstanceOf(StepClassification.NotRepresentable.class, classify(ctx, response));
    }

    static boolean success(StepOutcome o) {
        return o == StepOutcome.COMPLETED || o == StepOutcome.COMPLETED_WITH_WARNINGS;
    }

    /**
     * Comprobacións explícitas dun paso clasificado: as regras do validador do dominio que dependen só deste paso
     * (D-3, INV-EV-1/5/6, B4.1, G-4, PD-12, diagnósticos únicos) e a política todo ou nada de C4.
     */
    static void assertConsistent(StepContext ctx, StepClassification.Classified c) {
        var ex = c.execution();
        assertEquals(c.artifact().hash(), ex.artifactHash(), "D-3: o paso cita o seu artefacto");
        assertEquals(ctx.ordinal(), c.step().ordinal());
        assertEquals(ctx.operation().kind().id(), c.step().operation());
        // PD-12: un paso executado sintético cita supostos PV- declarados.
        assertTrue(!c.step().assumptionIds().isEmpty());
        assertEquals(c.step().assumptionIds(), c.assumptions().stream().map(Assumption::id).toList());

        Map<String, Evidence> evidence = c.evidence().stream()
                .collect(Collectors.toMap(Evidence::id, Function.identity()));
        assertEquals(c.evidence().size(), evidence.size(), "evidencias sen identificadores repetidos");
        for (Evidence e : c.evidence()) {
            assertEquals(EvidenceKind.CATALOG_ROW, e.kind());
            assertEquals(SYSTEM, e.systemId(), "INV-EV-5");
            assertEquals(c.artifact().hash(), e.artifactHash(), "INV-EV-1: mesmo artefacto que o paso");
            assertEquals(ctx.ordinal(), e.locator().stepOrdinal());
            assertTrue(e.locator().rowIndex() < ex.rowCount(), "fila dentro das devoltas");
            assertEquals(MapSynV1.ID, e.producedBy().rule());
        }
        for (ObjectObservation o : c.observations()) {
            Evidence e = evidence.get(o.evidenceId());
            assertTrue(e != null, "INV-EV-1: a observación cita unha evidencia deste paso");
            assertEquals(o.stepOrdinal(), e.locator().stepOrdinal(), "INV-EV-6: trazable ata a fila");
            assertEquals(o.rowIndex(), e.locator().rowIndex(), "INV-EV-6: trazable ata a fila");
            assertEquals(SYSTEM, o.key().systemId());
            if (c.step().capability() == ExtractionCapability.LIBRARY_INVENTORY) {
                assertTrue(o.key().isLibrary(), "B4.1");
            } else {
                assertEquals(ExtractionCapability.OBJECT_INVENTORY, c.step().capability());
                assertEquals(c.step().scope().library(), o.key().library(), "ámbito da listaxe");
                assertTrue(c.step().objectTypes().covers(o.key().type()), "G-4");
            }
        }
        for (ObservedIdentifier i : c.identifiers()) {
            assertTrue(evidence.containsKey(i.evidenceId()), "o identificador cita a evidencia da fila");
            assertEquals(c.step().assumptionIds(), i.assumptionIds());
        }
        if (c.systemProfile() != null) {
            assertTrue(evidence.keySet().containsAll(c.systemProfile().evidenceIds()));
        }
        for (LibraryPlacement p : c.libraries()) {
            assertTrue(evidence.containsKey(p.evidenceId()));
        }
        Set<String> diagnosticIds = new HashSet<>();
        for (Diagnostic d : c.diagnostics()) {
            assertTrue(diagnosticIds.add(d.id()), "diagnóstico repetido");
            assertTrue(d.stepOrdinal() == null || d.stepOrdinal() == ctx.ordinal());
            assertTrue(d.evidenceId() == null || evidence.containsKey(d.evidenceId()));
        }

        // Todo ou nada.
        if (success(ex.outcome())) {
            assertEquals(ex.rowCount().intValue(), c.evidence().size(), "unha evidencia por fila");
            switch (ctx.operation().kind()) {
                case LIST_LIBRARIES -> {
                    assertEquals(c.evidence().size(), c.observations().size());
                    assertEquals(c.evidence().size(), c.libraries().size());
                }
                case LIST_OBJECTS -> assertEquals(c.evidence().size(), c.observations().size());
                case SYSTEM_IDENTITY -> assertEquals(MapSynV1.IDENTITY_COLUMNS.size(), c.identifiers().size());
                case SYSTEM_PROFILE -> assertEquals(c.evidence().size(), c.systemProfile().ptfGroups().size());
            }
        } else {
            assertTrue(c.evidence().isEmpty() && c.observations().isEmpty() && c.identifiers().isEmpty()
                    && c.libraries().isEmpty(), "un paso sen éxito non produce nada da correspondencia");
            assertNull(c.systemProfile());
        }
    }

    static List<String> codes(List<Diagnostic> diagnostics) {
        return diagnostics.stream().map(Diagnostic::code).toList();
    }
}
