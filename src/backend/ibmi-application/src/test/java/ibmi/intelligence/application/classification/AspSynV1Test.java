package ibmi.intelligence.application.classification;

import static ibmi.intelligence.application.classification.C4Fixtures.SYSTEM;
import static ibmi.intelligence.application.classification.C4Fixtures.classified;
import static ibmi.intelligence.application.classification.C4Fixtures.columns;
import static ibmi.intelligence.application.classification.C4Fixtures.ok;
import static ibmi.intelligence.application.classification.C4Fixtures.row;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.object.ObjectKey;
import java.util.List;
import org.junit.jupiter.api.Test;

/** C4c: ASP-SYN-V1 (contrato literal, dous namespaces reservados). Datos SINTÉTICOS. */
class AspSynV1Test {
    private static final StepContext LIBS = StepContext.of(3, SYSTEM, new ListLibraries());
    private static final List<ResultColumn> BOTH = columns("SYN_LIBNAME", "SYN_ASP_KIND", "SYN_IASP_NAME");

    private static StepClassification.Classified enumerate(List<ResultColumn> cols, List<Cell> row) {
        return classified(LIBS, ok(cols, List.of(row)));
    }

    private static LibraryPlacement place(List<ResultColumn> cols, List<Cell> row) {
        StepClassification.Classified c = enumerate(cols, row);
        LibraryPlacement p = c.libraries().get(0);
        assertEquals(p.namespace(), c.observations().get(0).key().namespace(), "a observación usa o mesmo namespace");
        List<Diagnostic> asp = c.diagnostics().stream().filter(d -> d.code().startsWith("ASP-SYN-V1:")).toList();
        if (p.listable()) {
            assertTrue(asp.isEmpty());
        } else {
            assertEquals(1, asp.size());
            assertEquals(p.evidenceId(), asp.get(0).evidenceId(), "diagnóstico ligado á evidencia da fila");
            assertEquals(p.basis() == LibraryPlacement.Basis.IASP ? AspSynV1.DIAG_UNSUPPORTED_IASP
                    : AspSynV1.DIAG_UNDETERMINED, asp.get(0).code());
        }
        return p;
    }

    @Test
    void sysbasNeedsTheLiteralKindAndNoIaspName() {
        for (LibraryPlacement p : List.of(place(columns("SYN_LIBNAME", "SYN_ASP_KIND"), row("A", "SYSBAS")),
                place(BOTH, row("A", "SYSBAS", null)))) {
            assertEquals(LibraryPlacement.Basis.SYSBAS, p.basis());
            assertEquals(ObjectKey.SYSBAS, p.namespace());
            assertTrue(p.listable());
        }
    }

    @Test
    void aNamedIaspKeepsItsLiteralNameAndIsNeverListable() {
        LibraryPlacement p = place(BOTH, row("A", "IASP", "SYNIASP1"));
        assertEquals(LibraryPlacement.Basis.IASP, p.basis());
        assertEquals("SYNIASP1", p.namespace());
        assertFalse(p.listable());
        assertEquals(" iasp x ", place(BOTH, row("A", "IASP", " iasp x ")).namespace(), "nome literal, sen validar");
    }

    @Test
    void everyOtherCaseIsUndeterminedAndNeverSysbas() {
        List<List<Cell>> cases = List.of(
                row("A", "SYSBAS", ""), row("A", "SYSBAS", "SYNIASP1"),
                row("A", "IASP", null), row("A", "IASP", ""), row("A", "IASP", "  "),
                row("A", "IASP", ObjectKey.SYSBAS), row("A", "IASP", AspSynV1.UNDETERMINED_NAMESPACE),
                row("A", "sysbas", null), row("A", " SYSBAS", null), row("A", null, null), row("A", "OTHER", null));
        for (List<Cell> r : cases) {
            LibraryPlacement p = place(BOTH, r);
            assertEquals(LibraryPlacement.Basis.UNDETERMINED, p.basis(), r.toString());
            assertEquals(AspSynV1.UNDETERMINED_NAMESPACE, p.namespace());
            assertFalse(p.listable());
        }
        // Sen columna de tipo de ASP.
        assertEquals(LibraryPlacement.Basis.UNDETERMINED, place(columns("SYN_LIBNAME"), row("A")).basis());
        // IASP sen columna de nome.
        assertEquals(LibraryPlacement.Basis.UNDETERMINED,
                place(columns("SYN_LIBNAME", "SYN_ASP_KIND"), row("A", "IASP")).basis());
    }

    @Test
    void placementInvariantsKeepSysbasExclusive() {
        assertThrows(InvariantViolationException.class,
                () -> new LibraryPlacement("A", "SYNIASP1", LibraryPlacement.Basis.SYSBAS, "ev:x"));
        assertThrows(InvariantViolationException.class,
                () -> new LibraryPlacement("A", ObjectKey.SYSBAS, LibraryPlacement.Basis.IASP, "ev:x"));
        assertThrows(InvariantViolationException.class,
                () -> new LibraryPlacement("A", "SYNIASP1", LibraryPlacement.Basis.UNDETERMINED, "ev:x"));
    }
}
