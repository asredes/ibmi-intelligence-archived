package ibmi.intelligence.application.classification;

import static ibmi.intelligence.application.classification.C4Fixtures.ORIGIN;
import static ibmi.intelligence.application.classification.C4Fixtures.PV_REC;
import static ibmi.intelligence.application.classification.C4Fixtures.SYSTEM;
import static ibmi.intelligence.application.classification.C4Fixtures.abstained;
import static ibmi.intelligence.application.classification.C4Fixtures.classified;
import static ibmi.intelligence.application.classification.C4Fixtures.codes;
import static ibmi.intelligence.application.classification.C4Fixtures.columns;
import static ibmi.intelligence.application.classification.C4Fixtures.responded;
import static ibmi.intelligence.application.classification.C4Fixtures.row;
import static ibmi.intelligence.application.classification.C4Fixtures.sent;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.LocalFailureReport;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseError;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.ResponseWarning;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.application.classification.StepClassification.AbstentionReason;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** C4a: CLASSIFY-SYN-V1 (T1..R10), precedencia, abstencións, supostos e diagnósticos. Datos SINTÉTICOS. */
class ClassifySynV1Test {
    private static final ListLibraries LIBS = new ListLibraries();
    private static final StepContext CTX = StepContext.of(3, SYSTEM, LIBS);
    private static final List<List<Cell>> ONE_LIB = List.of(row("SYNLIBA"));
    private static final LocalFailureReport REPORT = new LocalFailureReport("replay-test", "1", "SYN-CONNECT",
            "SINTÉTICO: fallo de conexión", "REPLAY-REC-V1");

    private static Responded libs(String state, List<ResponseWarning> w, List<ResponseError> e) {
        return responded(columns("SYN_LIBNAME"), ONE_LIB, state, w, e);
    }

    private static ResponseWarning warning(String code) {
        return new ResponseWarning(CodeKind.SQLSTATE, code, "SINTÉTICO: aviso " + code);
    }

    private static ResponseError error(CodeKind kind, String code) {
        return new ResponseError(kind, code, "SINTÉTICO: erro " + code);
    }

    private static TransportFailed failure(DeliveryState state, RawArtifact received) {
        return new TransportFailed(received, ORIGIN, "REPLAY", "SINTÉTICO: texto intentado", state, REPORT);
    }

    private static RawArtifact empty() {
        return RawArtifact.of("application/octet-stream", new byte[0]);
    }

    private static List<String> ids(List<Assumption> assumptions) {
        return assumptions.stream().map(Assumption::id).toList();
    }

    // --- T1, T2 ------------------------------------------------------------------------------------------------------

    @ParameterizedTest
    @EnumSource(value = DeliveryState.class, names = {"NOT_SENT", "UNDETERMINED"})
    void t1NotSentOrUndeterminedAbstainsAndConservesTheLocalReport(DeliveryState state) {
        TransportFailed f = failure(state, empty());
        StepClassification.NotRepresentable n = abstained(CTX, f);
        assertEquals(state == DeliveryState.NOT_SENT ? AbstentionReason.TRANSPORT_NOT_SENT
                : AbstentionReason.TRANSPORT_UNDETERMINED, n.reason());
        assertSame(f, n.response(), "a resposta consérvase completa e sen cambios");
        assertEquals(List.of(REPORT.toDiagnostic(null)), n.receivedDiagnostics());
        assertEquals("CLASSIFY-SYN-V1:" + n.reason().name(), n.abstentionDiagnostic().code());
        assertEquals(CodeKind.TOOL, n.abstentionDiagnostic().codeKind());
        assertNull(n.abstentionDiagnostic().stepOrdinal(), "non hai paso");
        assertEquals(List.of(PV_REC), n.sourceAssumptions());
    }

    @ParameterizedTest
    @EnumSource(value = DeliveryState.class, names = {"SENT_NO_RESPONSE", "INTERRUPTED_DURING_RESPONSE"})
    void t2SentTransportFailureIsFailedWithTheLocalReportAsToolDiagnostic(DeliveryState state) {
        RawArtifact received = state == DeliveryState.SENT_NO_RESPONSE ? empty()
                : RawArtifact.of("application/octet-stream", "{\"rows\":[[\"SYN".getBytes(StandardCharsets.UTF_8));
        StepClassification.Classified c = classified(CTX, failure(state, received));
        assertEquals(StepOutcome.FAILED, c.execution().outcome());
        assertEquals("SINTÉTICO: texto intentado", c.execution().sentText());
        assertNull(c.execution().sqlState());
        assertNull(c.execution().rowCount());
        assertEquals(received, c.artifact());
        assertEquals(List.of(REPORT.toDiagnostic(3)), c.diagnostics());
        assertEquals(List.of("PV-C4-CLS-TRANSPORT", PV_REC.id()), c.stepAssumptionIds());
    }

    // --- Abstencións R1..R4 e precedencia -----------------------------------------------------------------------------

    @Test
    void r1AToolCodeFromTheChannelAbstainsAndConservesEveryReceivedDiagnostic() {
        Responded r = libs("01000", List.of(new ResponseWarning(CodeKind.TOOL, "T1", "SINTÉTICO: tool"), warning("01000")),
                List.of(error(CodeKind.TOOL, "T2")));
        StepClassification.NotRepresentable n = abstained(CTX, r);
        assertEquals(AbstentionReason.TOOL_CODE_IN_RESPONSE, n.reason());
        assertSame(r, n.response());
        assertEquals(List.of("T1", "01000", "T2"), codes(n.receivedDiagnostics()));
        assertEquals(List.of(DiagnosticSeverity.WARNING, DiagnosticSeverity.WARNING, DiagnosticSeverity.ERROR),
                n.receivedDiagnostics().stream().map(Diagnostic::severity).toList());
        assertTrue(n.receivedDiagnostics().stream().allMatch(d -> d.stepOrdinal() == null));
        // O diagnóstico da abstención é adicional, non substitúe os recibidos.
        assertTrue(!n.receivedDiagnostics().contains(n.abstentionDiagnostic()));
    }

    @Test
    void r2WarningStateWithoutWarningsAbstains() {
        assertEquals(AbstentionReason.WARNING_STATE_WITHOUT_WARNING, abstained(CTX, libs("01548", List.of(), List.of())).reason());
        // R2 precede a R3: tamén con erros.
        assertEquals(AbstentionReason.WARNING_STATE_WITHOUT_WARNING,
                abstained(CTX, libs("01000", List.of(), List.of(error(CodeKind.MESSAGE_ID, "SYN-AUTH-01")))).reason());
    }

    @Test
    void r3AndR4SuccessStateWithErrorsOrWarningsAbstain() {
        assertEquals(AbstentionReason.ERRORS_WITH_SUCCESS_STATE,
                abstained(CTX, libs("00000", List.of(), List.of(error(CodeKind.MESSAGE_ID, "SYN-AUTH-01")))).reason());
        assertEquals(AbstentionReason.WARNINGS_WITH_SUCCESS_STATE,
                abstained(CTX, libs("00000", List.of(warning("01548")), List.of())).reason());
        // R1 precede a R3.
        assertEquals(AbstentionReason.TOOL_CODE_IN_RESPONSE,
                abstained(CTX, libs("00000", List.of(), List.of(error(CodeKind.TOOL, "T")))).reason());
    }

    // --- R5..R8 ----------------------------------------------------------------------------------------------------

    @Test
    void r5AndR6SyntheticErrorCodesClassifyWithoutObservingTheRows() {
        StepClassification.Classified auth = classified(CTX, libs("SYNER",
                List.of(), List.of(error(CodeKind.MESSAGE_ID, "SYN-AUTH-01"), error(CodeKind.MESSAGE_ID, "SYN-AUTH-01"))));
        assertEquals(StepOutcome.UNAUTHORIZED, auth.execution().outcome());
        assertEquals(1L, auth.execution().rowCount(), "as filas recibidas cóntanse pero non se observan (D-C4-3)");
        assertEquals(List.of("PV-C4-CLS-AUTH", PV_REC.id()), auth.stepAssumptionIds());
        assertEquals(1, auth.diagnostics().size(), "dous erros idénticos dan un só diagnóstico");

        StepClassification.Classified unav = classified(CTX, libs("SYNER", List.of(),
                List.of(error(CodeKind.MESSAGE_ID, "SYN-UNAV-01"))));
        assertEquals(StepOutcome.UNAVAILABLE, unav.execution().outcome());
        assertEquals(List.of("PV-C4-CLS-UNAV", PV_REC.id()), unav.stepAssumptionIds());
    }

    @Test
    void r7UnknownOrMixedErrorsAreFailedWithoutRuleAssumptions() {
        for (List<ResponseError> errors : List.of(
                List.of(error(CodeKind.MESSAGE_ID, "SYN-AUTH-01"), error(CodeKind.MESSAGE_ID, "SYN-UNAV-01")),
                List.of(error(CodeKind.MESSAGE_ID, "SYN-OTHER")),
                // O código coincide pero non o tipo: igualdade literal de tipo e código.
                List.of(error(CodeKind.SQLSTATE, "SYN-AUTH-01")))) {
            StepClassification.Classified c = classified(CTX, libs("SYNER", List.of(), errors));
            assertEquals(StepOutcome.FAILED, c.execution().outcome(), errors.toString());
            assertEquals(List.of(PV_REC.id()), c.stepAssumptionIds());
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "42704", "SYNER", "00001", " 00000"})
    void r8StatesThatDoNotConfirmSuccessAreFailed(String state) {
        StepClassification.Classified c = classified(CTX, libs(state, List.of(), List.of()));
        assertEquals(StepOutcome.FAILED, c.execution().outcome());
        assertEquals(state, c.execution().sqlState(), "SQLSTATE literal");
    }

    // --- R9, R10 e o SQLCODE ------------------------------------------------------------------------------------------

    @Test
    void r9WarningsGiveCompletedWithWarningsAndOnlyTheTableWarningIsAuthorizationRelated() {
        StepClassification.Classified c = classified(CTX, libs("01548", List.of(warning("01548"), warning("01000")),
                List.of()));
        assertEquals(StepOutcome.COMPLETED_WITH_WARNINGS, c.execution().outcome());
        assertEquals(List.of(true, false), c.execution().warnings().stream().map(StepWarning::authorizationRelated).toList());
        assertTrue(c.execution().warnings().stream().allMatch(w -> "CLASSIFY-SYN-V1".equals(w.classificationRule())));
        assertEquals(List.of("PV-C4-ASP-SYN", "PV-C4-CLS-01548", "PV-C4-MAP-SYN", PV_REC.id()), c.stepAssumptionIds());
        assertEquals(1, c.observations().size());

        StepClassification.Classified other = classified(CTX, libs("01000", List.of(warning("01000")), List.of()));
        assertTrue(!other.stepAssumptionIds().contains("PV-C4-CLS-01548"), "suposto só se se aplica");
    }

    @Test
    void r10CompletedCitesOnlyTheAppliedRules() {
        StepClassification.Classified c = classified(CTX, libs("00000", List.of(), List.of()));
        assertEquals(StepOutcome.COMPLETED, c.execution().outcome());
        assertEquals(List.of("PV-C4-ASP-SYN", "PV-C4-CLS-SUCCESS", "PV-C4-MAP-SYN", PV_REC.id()), c.stepAssumptionIds());
        // Sen filas non se aplica ASP-SYN-V1.
        StepClassification.Classified none = classified(CTX, responded(columns("SYN_LIBNAME"), List.of(), "00000",
                List.of(), List.of()));
        assertEquals(List.of("PV-C4-CLS-SUCCESS", "PV-C4-MAP-SYN", PV_REC.id()), none.stepAssumptionIds());
    }

    @Test
    void sqlCodeIsKeptLiterallyAndNeverDecides() {
        for (Long code : new Long[] {null, 0L, -204L, 100L}) {
            Responded r = new Responded(C4Fixtures.bytes("{}"), ORIGIN, "REPLAY", "S", "SYN-RESULT-V1",
                    columns("SYN_LIBNAME"), ONE_LIB, "00000", code, List.of(), List.of());
            StepClassification.Classified c = classified(CTX, r);
            assertEquals(StepOutcome.COMPLETED, c.execution().outcome());
            assertEquals(code, c.execution().sqlCode());
        }
    }

    // --- Correspondencia fallida, diagnósticos e supostos ---------------------------------------------------------------

    @Test
    void aMappingFailureTurnsSuccessIntoFailedAndKeepsOnlyTheMapAssumptionAndOneDiagnostic() {
        Responded r = responded(columns("SYN_TEXT"), List.of(row("x")), "01548", List.of(warning("01548")), List.of());
        StepClassification.Classified c = classified(CTX, r);
        assertEquals(StepOutcome.FAILED, c.execution().outcome());
        assertEquals(1, c.execution().warnings().size(), "os avisos literais consérvanse");
        assertEquals(List.of("PV-C4-CLS-01548", "PV-C4-MAP-SYN", PV_REC.id()), c.stepAssumptionIds());
        assertEquals(List.of("01548", "MAP-SYN-V1:REQUIRED_COLUMN_ABSENT"), codes(c.diagnostics()));
        Diagnostic map = c.diagnostics().get(1);
        assertNull(map.evidenceId(), "sen evidencia: as evidencias de fila descartáronse");
        assertEquals(3, map.stepOrdinal());
        assertEquals("MAP-SYN-V1", map.rule());
    }

    @Test
    void identicalChannelWarningsGiveOneDiagnosticButAllStepWarnings() {
        StepClassification.Classified c = classified(CTX, libs("01000", List.of(warning("01000"), warning("01000")),
                List.of()));
        assertEquals(2, c.execution().warnings().size());
        assertEquals(1, c.diagnostics().stream().filter(d -> "01000".equals(d.code())).count());
    }

    @Test
    void aBlankChannelMessageIsKeptLiterallyInTheWarningAndMarkedInTheDiagnostic() {
        StepClassification.Classified c = classified(CTX, libs("01000",
                List.of(new ResponseWarning(CodeKind.SQLSTATE, "01000", "")), List.of()));
        assertEquals("", c.execution().warnings().get(0).messageLiteral());
        assertEquals(StepClassifier.BLANK_CHANNEL_MESSAGE, c.diagnostics().get(0).messageLiteral());
    }

    @Test
    void anOriginAssumptionThatCollidesWithARuleAssumptionAbstains() {
        ResponseOrigin colliding = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec", null,
                List.of(new Assumption("PV-C4-MAP-SYN", "SINTÉTICO: outro enunciado")));
        Responded r = new Responded(C4Fixtures.bytes("{}"), colliding, "REPLAY", "S", "SYN-RESULT-V1",
                columns("SYN_LIBNAME"), ONE_LIB, "00000", null, List.of(), List.of());
        StepClassification.NotRepresentable n = abstained(CTX, r);
        assertEquals(AbstentionReason.ASSUMPTION_CONFLICT, n.reason());
        assertEquals(colliding.sourceAssumptions(), n.sourceAssumptions());
    }

    // --- Contexto incoherente ---------------------------------------------------------------------------------------

    @Test
    void anIncoherentContextIsAProgrammingErrorNotAClassification() {
        Responded r = libs("00000", List.of(), List.of());
        assertThrows(IllegalArgumentException.class, () -> StepClassifier.classify(CTX, sent(new SystemIdentity(), r)));
        assertThrows(IllegalArgumentException.class, () -> StepContext.of(0, SYSTEM, LIBS));
        ListObjects objects = new ListObjects("SYNLIBA", ObjectTypeSelection.allTypes());
        assertThrows(IllegalArgumentException.class, () -> StepContext.of(1, SYSTEM, objects));
        assertThrows(IllegalArgumentException.class, () -> new StepContext(1, SYSTEM, objects, "*ASP_UNDETERMINED"));
        assertThrows(IllegalArgumentException.class, () -> new StepContext(1, SYSTEM, objects, "SYNIASP"));
        assertThrows(IllegalArgumentException.class, () -> new StepContext(1, SYSTEM, LIBS, "*SYSBAS"));
    }

    @Test
    void theSameInputAlwaysGivesTheSameOutput() {
        Responded r = libs("01548", List.of(warning("01548")), List.of());
        assertEquals(classified(CTX, r), classified(CTX, r));
        TransportFailed f = failure(DeliveryState.NOT_SENT, empty());
        assertEquals(abstained(CTX, f), abstained(CTX, f));
    }
}
