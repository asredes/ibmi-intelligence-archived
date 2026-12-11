package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.ORIGIN;
import static ibmi.intelligence.application.catalog.CatalogFixtures.bytes;
import static ibmi.intelligence.application.catalog.CatalogFixtures.responded;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.LocalFailureReport;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseError;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.ResponseWarning;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** C2-D3, C2-D4, C2-D9 e C2-D14: a resposta conserva os literais e non confunde casos distintos. */
class ProviderResponseTest {
    private static final RawArtifact EMPTY = RawArtifact.of("application/octet-stream", new byte[0]);
    private static final LocalFailureReport REPORT = new LocalFailureReport("replay-test", "1", "TRANSPORT_FAILURE",
            "SINTÉTICO: conexión pechada antes de responder", "TEST-TRANSPORT-V1");

    @Test
    void onlyTwoKindsOfResponseExist() {
        Set<String> permitted = Arrays.stream(ProviderResponse.class.getPermittedSubclasses())
                .map(Class::getSimpleName).collect(Collectors.toSet());
        assertEquals(Set.of("Responded", "TransportFailed"), permitted);
    }

    @Test
    void emptyResultIsDistinctFromAbsentColumnAndNull() {
        Responded empty = responded("{\"rows\":[]}", List.of("OBJNAME", "OBJCREATED"), List.of());
        assertEquals(0, empty.rowCount());
        assertEquals(2, empty.columns().size());

        Responded withNull = responded("{\"rows\":[[\"P\",null]]}", List.of("OBJNAME", "OBJCREATED"),
                List.of(List.of(Cell.value("P"), Cell.sqlNull())));
        assertEquals(Cell.sqlNull(), withNull.rows().get(0).get(1));
        assertNotEquals(Cell.value(""), Cell.sqlNull());

        // Columna non devolta: simplemente non está entre as columnas; non hai cela "ausente".
        Responded withoutColumn = responded("{\"rows\":[[\"P\"]]}", List.of("OBJNAME"),
                List.of(List.of(Cell.value("P"))));
        assertTrue(withoutColumn.columns().stream().noneMatch(c -> c.nameLiteral().equals("OBJCREATED")));
        assertEquals(Set.of("Value", "SqlNull"), Arrays.stream(Cell.class.getPermittedSubclasses())
                .map(Class::getSimpleName).collect(Collectors.toSet()));
    }

    @Test
    void repeatedColumnNamesArePreservedByPosition() {
        Responded r = responded("{\"rows\":[[\"1\",\"2\"]]}", List.of("A", "A"),
                List.of(List.of(Cell.value("1"), Cell.value("2"))));
        assertEquals(List.of("A", "A"), r.columns().stream().map(ResultColumn::nameLiteral).toList());
        assertEquals(List.of(0, 1), r.columns().stream().map(ResultColumn::position).toList());
        assertEquals(Cell.value("2"), r.rows().get(0).get(1));
    }

    @Test
    void rowsMustHaveOneCellPerColumnAndPositionsAreConsecutive() {
        assertThrows(InvariantViolationException.class, () -> responded("{}", List.of("A", "B"),
                List.of(List.of(Cell.value("1")))));
        assertThrows(InvariantViolationException.class, () -> new Responded(bytes("{}"), ORIGIN, "REPLAY", "S", "D",
                List.of(new ResultColumn(1, "A", null)), List.of(), null, null, List.of(), List.of()));
        assertThrows(InvariantViolationException.class, () -> new ResultColumn(-1, "A", null));
    }

    @Test
    void respondedIsImmutable() {
        List<List<Cell>> rows = new ArrayList<>();
        List<Cell> row = new ArrayList<>(List.of(Cell.value("1")));
        rows.add(row);
        Responded r = responded("{}", List.of("A"), rows);
        row.set(0, Cell.value("changed"));
        rows.clear();
        assertEquals(Cell.value("1"), r.rows().get(0).get(0));
        assertThrows(UnsupportedOperationException.class, () -> r.rows().clear());
        assertThrows(UnsupportedOperationException.class, () -> r.rows().get(0).clear());
        assertThrows(UnsupportedOperationException.class, () -> r.columns().clear());
    }

    @Test
    void literalsAreKeptWithoutClassification() {
        // SQLSTATE de clase 01 sen avisos: consérvase tal cal (E9 aplícao o dominio cando C4 constrúa o paso).
        Responded r = new Responded(bytes("{}"), ORIGIN, "REPLAY", "SELECT ...", "D", List.of(), List.of(), "01548",
                null, List.of(), List.of());
        assertEquals("01548", r.sqlState());
        Responded withError = new Responded(bytes("{}"), ORIGIN, "REPLAY", "SELECT ...", "D", List.of(), List.of(),
                "42704", -204L, List.of(new ResponseWarning(CodeKind.SQLSTATE, "01548", "SINTÉTICO: aviso")),
                List.of(new ResponseError(CodeKind.SQLSTATE, "42704", "SINTÉTICO: obxecto non atopado")));
        assertEquals(-204L, withError.sqlCode());
        assertEquals("01548", withError.warnings().get(0).code());
        assertEquals("42704", withError.errors().get(0).code());
        assertThrows(InvariantViolationException.class, () -> new ResponseWarning(CodeKind.SQLSTATE, " ", "m"));
        assertThrows(InvariantViolationException.class, () -> new ResponseError(null, "1", "m"));
    }

    @ParameterizedTest
    @EnumSource(value = DeliveryState.class, names = {"NOT_SENT", "SENT_NO_RESPONSE"})
    void nothingCanBeReceivedIfNothingWasSentOrAnswered(DeliveryState state) {
        TransportFailed ok = new TransportFailed(EMPTY, ORIGIN, "REPLAY", "SELECT ...", state, REPORT);
        assertEquals(0, ok.received().size());
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> new TransportFailed(
                bytes("{\"x\":1}"), ORIGIN, "REPLAY", "SELECT ...", state, REPORT));
        assertEquals("C2-D14", e.invariant());
    }

    @Test
    void interruptedResponseKeepsExactlyThePartialBytesReceived() {
        byte[] partial = "{\"rows\":[[\"PGM0".getBytes(StandardCharsets.UTF_8);
        RawArtifact received = RawArtifact.of("application/json", partial);
        TransportFailed f = new TransportFailed(received, ORIGIN, "REPLAY", "SELECT ...",
                DeliveryState.INTERRUPTED_DURING_RESPONSE, REPORT);
        assertArrayEquals(partial, f.received().bytes());
        // O informe local non está nos bytes recibidos.
        String text = new String(f.received().bytes(), StandardCharsets.UTF_8);
        assertFalse(text.contains(REPORT.messageLiteral()));
        assertFalse(text.contains(REPORT.code()));
        new TransportFailed(EMPTY, ORIGIN, "REPLAY", "SELECT ...", DeliveryState.UNDETERMINED, REPORT);
    }

    @Test
    void localFailureReportBecomesAToolDiagnosticWithoutEvidence() {
        Diagnostic d = REPORT.toDiagnostic(7);
        assertEquals(DiagnosticSeverity.ERROR, d.severity());
        assertEquals(CodeKind.TOOL, d.codeKind());
        assertEquals("TRANSPORT_FAILURE", d.code());
        assertNull(d.evidenceId(), "o informe local non se apoia en ningunha evidencia do sistema");
        assertEquals(7, d.stepOrdinal());
        assertEquals("TEST-TRANSPORT-V1", d.rule());
        assertTrue(d.messageLiteral().contains("replay-test"));
        assertEquals(d.id(), REPORT.toDiagnostic(7).id(), "identificador determinista");
        assertNull(REPORT.toDiagnostic(null).stepOrdinal());
        assertThrows(InvariantViolationException.class,
                () -> new LocalFailureReport("p", "1", "C", " ", "R"));
    }

    @Test
    void requiredFieldsAreChecked() {
        assertThrows(InvariantViolationException.class, () -> new TransportFailed(null, ORIGIN, "REPLAY", "S",
                DeliveryState.UNDETERMINED, REPORT));
        assertThrows(InvariantViolationException.class, () -> new TransportFailed(EMPTY, ORIGIN, "REPLAY", "S",
                null, REPORT));
        assertThrows(InvariantViolationException.class, () -> new TransportFailed(EMPTY, ORIGIN, "REPLAY", "S",
                DeliveryState.UNDETERMINED, null));
        assertThrows(InvariantViolationException.class, () -> new Responded(bytes("{}"), ORIGIN, "REPLAY", " ", "D",
                List.of(), List.of(), null, null, List.of(), List.of()));
        assertThrows(InvariantViolationException.class, () -> new Responded(bytes("{}"), null, "REPLAY", "S", "D",
                List.of(), List.of(), null, null, List.of(), List.of()));
    }

    // --- C3-D3: supostos declarados pola fonte ----------------------------------------------------------------------

    private static final Assumption PV_B = new Assumption("PV-SYN-B", "SINTÉTICO: suposto B");
    private static final Assumption PV_A = new Assumption("PV-SYN-A", "SINTÉTICO: suposto A");

    @Test
    void aReplayedRecordingMustDeclareAtLeastOneAssumption() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-1", null, List.of()));
        assertEquals("C3-D3", e.invariant());
        assertThrows(InvariantViolationException.class,
                () -> new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-1", null, null));
        List<Assumption> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(InvariantViolationException.class,
                () -> new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-1", null, withNull));
    }

    @Test
    void sourceAssumptionsAreSortedImmutableAndWithoutRepeatedIds() {
        List<Assumption> input = new ArrayList<>(List.of(PV_B, PV_A));
        ResponseOrigin o = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-1", null, input);
        assertEquals(List.of(PV_A, PV_B), o.sourceAssumptions());
        assertEquals(List.of("PV-SYN-A", "PV-SYN-B"), o.sourceAssumptionIds());
        input.clear();
        assertEquals(2, o.sourceAssumptions().size(), "copia defensiva");
        assertThrows(UnsupportedOperationException.class, () -> o.sourceAssumptions().add(PV_A));
        // O mesmo identificador dúas veces (mesmo ou distinto enunciado) non é admisible nunha fonte.
        assertThrows(InvariantViolationException.class, () -> new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING,
                "rec-1", null, List.of(PV_A, new Assumption("PV-SYN-A", "outro enunciado"))));
        assertThrows(InvariantViolationException.class, () -> new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING,
                "rec-1", null, List.of(PV_A, PV_A)));
    }

    @Test
    void theAssumptionsTravelWithBothKindsOfResponse() {
        ResponseOrigin o = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-1", null, List.of(PV_A));
        Responded r = new Responded(bytes("{}"), o, "REPLAY", "S", "D", List.of(), List.of(), null, null, List.of(),
                List.of());
        TransportFailed f = new TransportFailed(EMPTY, o, "REPLAY", "S", DeliveryState.NOT_SENT, REPORT);
        assertEquals(List.of(PV_A), r.origin().sourceAssumptions());
        assertEquals(List.of(PV_A), f.origin().sourceAssumptions());
    }
}
