package ibmi.intelligence.application.classification;

import static ibmi.intelligence.application.classification.C4Fixtures.SYSTEM;
import static ibmi.intelligence.application.classification.C4Fixtures.classified;
import static ibmi.intelligence.application.classification.C4Fixtures.columns;
import static ibmi.intelligence.application.classification.C4Fixtures.ok;
import static ibmi.intelligence.application.classification.C4Fixtures.row;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.system.IdentifierAvailability;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.PtfGroupObservation;
import java.util.List;
import org.junit.jupiter.api.Test;

/** C4b e C4d: MAP-SYN-V1 por operación, cardinalidades, orde das comprobacións e todo ou nada. Datos SINTÉTICOS. */
class MapSynV1Test {
    private static final StepContext IDENTITY = StepContext.of(1, SYSTEM, new SystemIdentity());
    private static final StepContext PROFILE = StepContext.of(2, SYSTEM, new SystemProfileProbe());
    private static final StepContext LIBS = StepContext.of(3, SYSTEM, new ListLibraries());
    private static final ListObjects ALL = new ListObjects("SYNLIBA", ObjectTypeSelection.allTypes());
    private static final ListObjects PGM = new ListObjects("SYNLIBA", ObjectTypeSelection.of("*PGM"));
    private static final StepContext OBJECTS = StepContext.sysbasListing(4, SYSTEM, ALL);
    private static final StepContext OBJECTS_PGM = StepContext.sysbasListing(5, SYSTEM, PGM);

    /** Motivo do fallo de correspondencia; nulo se non houbo fallo. */
    private static String failure(StepContext ctx, List<ResultColumn> cols, List<List<Cell>> rows) {
        StepClassification.Classified c = classified(ctx, ok(cols, rows));
        List<Diagnostic> map = c.diagnostics().stream().filter(d -> d.code().startsWith("MAP-SYN-V1:")).toList();
        if (map.isEmpty()) {
            assertTrue(C4Fixtures.success(c.execution().outcome()));
            return null;
        }
        assertEquals(StepOutcome.FAILED, c.execution().outcome());
        assertEquals(1, map.size(), "un só fallo de correspondencia por paso");
        assertNull(map.get(0).evidenceId());
        return map.get(0).code().substring("MAP-SYN-V1:".length());
    }

    // --- SYSTEM_IDENTITY ----------------------------------------------------------------------------------------------

    @Test
    void identityMapsEachDeclaredColumnLiterallyAndAbsentOrNullAsUnavailable() {
        StepClassification.Classified c = classified(IDENTITY, ok(columns("SYN_SERIAL", "SYN_SYSNAME", "SYN_RDB",
                "OTHER"), List.of(row("SYN0001", "", null, "x"))));
        assertEquals(List.of("SYN_SYSNAME", "SYN_SERIAL", "SYN_RDB"), c.evidence().get(0).locator().columns(),
                "columnas presentes na orde declarada");
        assertEquals(List.of(IdentifierType.ID_SYS, IdentifierType.ID_SER, IdentifierType.ID_RDB, IdentifierType.ID_VSER,
                IdentifierType.ID_PART), c.identifiers().stream().map(ObservedIdentifier::type).toList());
        ObservedIdentifier sys = c.identifiers().get(0);
        assertEquals(IdentifierAvailability.OBSERVED, sys.availability());
        assertEquals("", sys.value(), "un valor baleiro é un literal observado, sen normalizar");
        assertEquals("SYN0001", c.identifiers().get(1).value());
        assertEquals(IdentifierAvailability.UNAVAILABLE, c.identifiers().get(2).availability(), "NULL");
        assertEquals(IdentifierAvailability.UNAVAILABLE, c.identifiers().get(3).availability(), "columna ausente");
        assertTrue(c.identifiers().stream().allMatch(i -> i.evidenceId().equals(c.evidence().get(0).id())
                && "step:1".equals(i.source()) && "REPLAY".equals(i.channel())));
    }

    @Test
    void identityRequiresExactlyOneRowAndAtLeastOneIdentifierColumn() {
        assertEquals("CARDINALITY", failure(IDENTITY, columns("SYN_SYSNAME"), List.of()));
        assertEquals("CARDINALITY", failure(IDENTITY, columns("SYN_SYSNAME"), List.of(row("A"), row("B"))));
        assertEquals("REQUIRED_COLUMN_ABSENT", failure(IDENTITY, columns("OTHER"), List.of(row("A"))));
        assertEquals("DUPLICATE_COLUMN", failure(IDENTITY, columns("SYN_SYSNAME", "SYN_SYSNAME"), List.of(row("A", "B"))));
        // Columnas non declaradas repetidas: ignóranse.
        assertNull(failure(IDENTITY, columns("SYN_SYSNAME", "OTHER", "OTHER"), List.of(row("A", "x", "y"))));
    }

    // --- SYSTEM_PROFILE -----------------------------------------------------------------------------------------------

    private static final List<ResultColumn> PROFILE_COLS = columns("SYN_RELEASE", "SYN_PTF_GROUP", "SYN_PTF_LEVEL",
            "SYN_JOB_CCSID");

    @Test
    void profileHasOneRowPerPtfGroupAndCitesEveryRowEvidence() {
        StepClassification.Classified c = classified(PROFILE, ok(PROFILE_COLS, List.of(row("V7R4M0", "SYNGRP2", "7",
                "284"), row("V7R4M0", "SYNGRP1", "", "284"))));
        assertEquals("V7R4M0", c.systemProfile().releaseRaw());
        assertEquals("284", c.systemProfile().jobCcsidRaw());
        assertEquals(List.of(new PtfGroupObservation("SYNGRP1", "", null), new PtfGroupObservation("SYNGRP2", "7", null)),
                c.systemProfile().ptfGroups(), "estado ausente → nulo; nivel baleiro literal");
        assertEquals(2, c.systemProfile().evidenceIds().size());
    }

    @Test
    void profileContractFailures() {
        assertEquals("CARDINALITY", failure(PROFILE, PROFILE_COLS, List.of()));
        assertEquals("REQUIRED_COLUMN_ABSENT", failure(PROFILE, columns("SYN_RELEASE", "SYN_PTF_GROUP"),
                List.of(row("V", "G"))));
        assertEquals("REQUIRED_VALUE_MISSING", failure(PROFILE, PROFILE_COLS, List.of(row("V", "G", null, "1"))));
        assertEquals("REQUIRED_VALUE_MISSING", failure(PROFILE, PROFILE_COLS, List.of(row("V", "  ", "1", "1"))));
        assertEquals("DUPLICATE_VALUE", failure(PROFILE, PROFILE_COLS, List.of(row("V", "G", "1", "1"),
                row("V", "G", "2", "1"))));
        assertEquals("INCONSISTENT_VALUE", failure(PROFILE, PROFILE_COLS, List.of(row("V", "G1", "1", "1"),
                row("W", "G2", "1", "1"))));
        assertEquals("INCONSISTENT_VALUE", failure(PROFILE, PROFILE_COLS, List.of(row("V", "G1", "1", "1"),
                row("V", "G2", "1", null))));
    }

    // --- LIST_LIBRARIES -----------------------------------------------------------------------------------------------

    @Test
    void librariesKeepLiteralAttributesAndIncarnationFollowsTheCreationColumn() {
        StepClassification.Classified c = classified(LIBS, ok(columns("SYN_LIBNAME", "SYN_CREATED", "SYN_TEXT"),
                List.of(row("SYNLIBA", "2026-01-01-10.00.00", " texto "), row(" synlib b ", null, ""))));
        ObjectObservation a = c.observations().get(0);
        assertEquals("SYNLIBA", a.key().name());
        assertInstanceOf(ObjectIncarnation.Known.class, a.incarnation());
        assertEquals(ObservedValue.present(" texto "), a.attributes().get("SYN_TEXT"));
        assertEquals(ObservedValue.columnAbsent(), a.attributes().get("SYN_ASP_KIND"));
        ObjectObservation b = c.observations().get(1);
        assertEquals(" synlib b ", b.key().name(), "nome literal, sen normalizar");
        assertInstanceOf(ObjectIncarnation.Unknown.class, b.incarnation());
        assertEquals(ObservedValue.sqlNull(), b.attributes().get("SYN_CREATED"));
        assertEquals(ObservedValue.present(""), b.attributes().get("SYN_TEXT"));
    }

    @Test
    void anEmptyEnumerationIsCompletedOnlyWithTheRequiredHeader() {
        StepClassification.Classified c = classified(LIBS, ok(columns("SYN_LIBNAME"), List.of()));
        assertEquals(StepOutcome.COMPLETED, c.execution().outcome());
        assertTrue(c.observations().isEmpty() && c.evidence().isEmpty());
        assertEquals("REQUIRED_COLUMN_ABSENT", failure(LIBS, columns("SYN_TEXT"), List.of()));
    }

    @Test
    void libraryContractFailures() {
        assertEquals("REQUIRED_VALUE_MISSING", failure(LIBS, columns("SYN_LIBNAME"), List.of(row((String) null))));
        assertEquals("REQUIRED_VALUE_MISSING", failure(LIBS, columns("SYN_LIBNAME"), List.of(row(" "))));
        assertEquals("DUPLICATE_VALUE", failure(LIBS, columns("SYN_LIBNAME"), List.of(row("A"), row("A"))));
        assertEquals("UNREPRESENTABLE_VALUE", failure(LIBS, columns("SYN_LIBNAME", "SYN_CREATED"),
                List.of(row("A", ""))));
        assertEquals("DUPLICATE_COLUMN", failure(LIBS, columns("SYN_LIBNAME", "SYN_ASP_KIND", "SYN_ASP_KIND"),
                List.of(row("A", "SYSBAS", "SYSBAS"))));
    }

    // --- LIST_OBJECTS -------------------------------------------------------------------------------------------------

    private static final List<ResultColumn> OBJ_COLS = columns("SYN_OBJNAME", "SYN_OBJTYPE", "SYN_OBJLIB");

    @Test
    void objectsAreObservedInTheScopeLibraryAndSysbas() {
        StepClassification.Classified c = classified(OBJECTS, ok(OBJ_COLS, List.of(row("PGM1", "*PGM", "SYNLIBA"),
                row("PGM1", "*FILE", "SYNLIBA"))));
        assertEquals(2, c.observations().size(), "mesmo nome con distinto tipo");
        assertTrue(c.observations().stream().allMatch(o -> o.key().inSysbas() && "SYNLIBA".equals(o.key().library())));
        StepClassification.Classified empty = classified(OBJECTS, ok(OBJ_COLS, List.of()));
        assertEquals(StepOutcome.COMPLETED, empty.execution().outcome());
        assertTrue(empty.observations().isEmpty());
    }

    @Test
    void objectContractFailures() {
        assertEquals("TYPE_NOT_REQUESTED", failure(OBJECTS_PGM, OBJ_COLS, List.of(row("F1", "*FILE", "SYNLIBA"))));
        assertEquals("OUT_OF_SCOPE", failure(OBJECTS, OBJ_COLS, List.of(row("P", "*PGM", "SYNLIBB"))));
        assertEquals("OUT_OF_SCOPE", failure(OBJECTS, OBJ_COLS, List.of(row("P", "*PGM", null))));
        assertEquals("OUT_OF_SCOPE", failure(OBJECTS, OBJ_COLS, List.of(row("P", "*PGM", "synliba"))));
        assertEquals("DUPLICATE_VALUE", failure(OBJECTS, OBJ_COLS, List.of(row("P", "*PGM", "SYNLIBA"),
                row("P", "*PGM", "SYNLIBA"))));
        // Orde dentro da fila: o valor obrigatorio comprobase antes que o tipo e o ámbito.
        assertEquals("REQUIRED_VALUE_MISSING", failure(OBJECTS_PGM, OBJ_COLS, List.of(row(null, "*FILE", "X"))));
        // Orde da cabeceira: na orde declarada, SYN_OBJNAME repetida antes que SYN_OBJTYPE ausente.
        assertEquals("DUPLICATE_COLUMN", failure(OBJECTS, columns("SYN_OBJNAME", "SYN_OBJNAME"), List.of()));
    }

    @Test
    void aFailureInALaterRowDiscardsEverythingAlreadyMapped() {
        StepClassification.Classified c = classified(OBJECTS_PGM, ok(OBJ_COLS, List.of(row("P1", "*PGM", "SYNLIBA"),
                row("P2", "*PGM", "SYNLIBA"), row("F3", "*FILE", "SYNLIBA"))));
        assertEquals(StepOutcome.FAILED, c.execution().outcome());
        assertTrue(c.observations().isEmpty() && c.evidence().isEmpty(), "ningunha observación parcial");
        assertEquals(3L, c.execution().rowCount());
    }
}
