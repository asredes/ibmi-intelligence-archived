package ibmi.intelligence.application.classification;

import ibmi.intelligence.application.catalog.GatewayResult;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseError;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.ResponseWarning;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.application.classification.StepClassification.AbstentionReason;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * C4: clasificación e correspondencia determinista dunha resposta do gateway ({@link ClassifySynV1},
 * {@link MapSynV1}, {@link AspSynV1}). Función pura: a mesma entrada dá sempre a mesma saída, cos mesmos
 * identificadores (os do dominio, derivados do contido). Non planifica, non propaga fallos entre pasos, non produce
 * cobertura, capacidades nin snapshots.
 *
 * <p><b>Supostos do paso:</b> os da orixe da resposta máis os das regras efectivamente aplicadas neste paso. Se un
 * suposto da orixe ten o identificador dun suposto dunha regra pero outro enunciado, abstense
 * ({@link AbstentionReason#ASSUMPTION_CONFLICT}).
 *
 * <p><b>Diagnósticos:</b> un por cada aviso ou erro da canle (WARNING ou ERROR, co tipo e o código literais), o informe
 * local dun fallo de transporte, o fallo de correspondencia e os de ASP. Os que terían o mesmo identificador
 * emítense unha soa vez, na orde da primeira aparición; a lista completa de avisos consérvase no paso.
 */
public final class StepClassifier {
    /**
     * O dominio esixe que a mensaxe dun diagnóstico non estea baleira. Se a canle devolve un aviso ou erro coa
     * mensaxe baleira, o diagnóstico leva este texto fixo de C4 (non substitúe a mensaxe: a literal, baleira,
     * consérvase no aviso do paso e nos bytes do artefacto).
     */
    public static final String BLANK_CHANNEL_MESSAGE = "[" + ClassifySynV1.ID + "] mensaxe da canle baleira";

    private StepClassifier() {
    }

    public static StepClassification classify(StepContext ctx, GatewayResult.Sent sent) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(sent, "sent");
        if (!ctx.operation().equals(sent.operation())) {
            throw new IllegalArgumentException("C4-CONTEXT: a operación do contexto non é a do resultado do gateway");
        }
        return switch (sent.response()) {
            case TransportFailed f -> transport(ctx, sent, f);
            case Responded r -> responded(ctx, sent, r);
        };
    }

    // --- T1, T2 ------------------------------------------------------------------------------------------------------

    private static StepClassification transport(StepContext ctx, GatewayResult.Sent sent, TransportFailed f) {
        if (f.delivery() == DeliveryState.NOT_SENT || f.delivery() == DeliveryState.UNDETERMINED) {
            AbstentionReason reason = f.delivery() == DeliveryState.NOT_SENT ? AbstentionReason.TRANSPORT_NOT_SENT
                    : AbstentionReason.TRANSPORT_UNDETERMINED;
            return abstain(reason, f, List.of(f.localReport().toDiagnostic(null)));
        }
        Map<String, Assumption> assumptions = new TreeMap<>();
        if (!addAll(assumptions, f.origin().sourceAssumptions()) || !add(assumptions, ClassifySynV1.PV_TRANSPORT)) {
            return abstain(AbstentionReason.ASSUMPTION_CONFLICT, f, List.of(f.localReport().toDiagnostic(null)));
        }
        StepExecution.Executed ex = new StepExecution.Executed(f.channel(), f.attemptedText(), StepOutcome.FAILED,
                ClassifySynV1.ID, null, null, null, List.of(), sent.startedAt(), sent.durationMillis(),
                f.received().hash());
        return classified(ctx, ex, f.received(), assumptions, ColumnMapper.Mapped.empty(),
                List.of(f.localReport().toDiagnostic(ctx.ordinal())));
    }

    // --- R1..R10 -----------------------------------------------------------------------------------------------------

    private static StepClassification responded(StepContext ctx, GatewayResult.Sent sent, Responded r) {
        String state = r.sqlState();
        boolean hasErrors = !r.errors().isEmpty();
        boolean hasWarnings = !r.warnings().isEmpty();

        // Abstencións (R1..R4).
        boolean toolCode = r.warnings().stream().anyMatch(w -> w.codeKind() == CodeKind.TOOL)
                || r.errors().stream().anyMatch(e -> e.codeKind() == CodeKind.TOOL);
        if (toolCode) {
            return abstain(AbstentionReason.TOOL_CODE_IN_RESPONSE, r, channelDiagnostics(r, null));
        }
        if (ClassifySynV1.isWarningState(state) && !hasWarnings) {
            return abstain(AbstentionReason.WARNING_STATE_WITHOUT_WARNING, r, channelDiagnostics(r, null));
        }
        if (hasErrors && ClassifySynV1.SUCCESS_STATE.equals(state)) {
            return abstain(AbstentionReason.ERRORS_WITH_SUCCESS_STATE, r, channelDiagnostics(r, null));
        }
        if (hasWarnings && ClassifySynV1.SUCCESS_STATE.equals(state)) {
            return abstain(AbstentionReason.WARNINGS_WITH_SUCCESS_STATE, r, channelDiagnostics(r, null));
        }

        // Supostos comúns: orixe e, se o hai, o aviso de autorización.
        List<StepWarning> warnings = new ArrayList<>();
        boolean authWarning = false;
        for (ResponseWarning w : r.warnings()) {
            boolean auth = ClassifySynV1.isAuthorizationWarning(w.codeKind(), w.code());
            authWarning |= auth;
            warnings.add(new StepWarning(w.codeKind(), w.code(), w.messageLiteral(), auth, ClassifySynV1.ID));
        }
        Map<String, Assumption> base = new TreeMap<>();
        if (!addAll(base, r.origin().sourceAssumptions()) || (authWarning && !add(base, ClassifySynV1.PV_AUTH_WARNING))) {
            return abstain(AbstentionReason.ASSUMPTION_CONFLICT, r, channelDiagnostics(r, null));
        }

        // Resultado (R5..R10).
        StepOutcome outcome;
        Assumption rulePv = null;
        if (hasErrors) {
            if (allErrors(r, ClassifySynV1.AUTH_ERROR_CODE)) {
                outcome = StepOutcome.UNAUTHORIZED;
                rulePv = ClassifySynV1.PV_AUTH_ERROR;
            } else if (allErrors(r, ClassifySynV1.UNAVAILABLE_ERROR_CODE)) {
                outcome = StepOutcome.UNAVAILABLE;
                rulePv = ClassifySynV1.PV_UNAVAILABLE_ERROR;
            } else {
                outcome = StepOutcome.FAILED;
            }
        } else if (!ClassifySynV1.SUCCESS_STATE.equals(state) && !ClassifySynV1.isWarningState(state)) {
            outcome = StepOutcome.FAILED;
        } else if (ClassifySynV1.isWarningState(state)) {
            outcome = StepOutcome.COMPLETED_WITH_WARNINGS;
        } else {
            outcome = StepOutcome.COMPLETED;
        }
        RawArtifact artifact = r.received();

        if (outcome != StepOutcome.COMPLETED && outcome != StepOutcome.COMPLETED_WITH_WARNINGS) {
            Map<String, Assumption> ids = new TreeMap<>(base);
            if (rulePv != null && !add(ids, rulePv)) {
                return abstain(AbstentionReason.ASSUMPTION_CONFLICT, r, channelDiagnostics(r, null));
            }
            return classified(ctx, executed(r, sent, outcome, warnings), artifact, ids, ColumnMapper.Mapped.empty(),
                    channelDiagnostics(r, ctx.ordinal()));
        }

        // Éxito provisional: correspondencia todo ou nada.
        Map<String, Assumption> success = new TreeMap<>(base);
        boolean ok = add(success, MapSynV1.PV_MAP);
        if (outcome == StepOutcome.COMPLETED) {
            ok &= add(success, ClassifySynV1.PV_SUCCESS);
        }
        if (ctx.operation().kind() == OperationKind.LIST_LIBRARIES && r.rowCount() > 0) {
            ok &= add(success, AspSynV1.PV_ASP);
        }
        if (!ok) {
            return abstain(AbstentionReason.ASSUMPTION_CONFLICT, r, channelDiagnostics(r, null));
        }
        try {
            ColumnMapper.Mapped mapped = ColumnMapper.map(ctx, r, artifact.hash(), List.copyOf(success.keySet()));
            List<Diagnostic> diagnostics = new ArrayList<>(channelDiagnostics(r, ctx.ordinal()));
            diagnostics.addAll(mapped.diagnostics());
            return classified(ctx, executed(r, sent, outcome, warnings), artifact, success, mapped, diagnostics);
        } catch (ColumnMapper.Failure failure) {
            // Descártase todo o producido pola correspondencia. O resultado pasa a FAILED.
            Map<String, Assumption> failed = new TreeMap<>(base);
            add(failed, MapSynV1.PV_MAP); // sen conflito: xa comprobado en success
            List<Diagnostic> diagnostics = new ArrayList<>(channelDiagnostics(r, ctx.ordinal()));
            diagnostics.add(failure.diagnostic(ctx.ordinal()));
            return classified(ctx, executed(r, sent, StepOutcome.FAILED, warnings), artifact, failed,
                    ColumnMapper.Mapped.empty(), diagnostics);
        }
    }

    private static boolean allErrors(Responded r, String messageId) {
        for (ResponseError e : r.errors()) {
            if (e.codeKind() != CodeKind.MESSAGE_ID || !messageId.equals(e.code())) {
                return false;
            }
        }
        return true;
    }

    private static StepExecution.Executed executed(Responded r, GatewayResult.Sent sent, StepOutcome outcome,
                                                   List<StepWarning> warnings) {
        return new StepExecution.Executed(r.channel(), r.sentText(), outcome, ClassifySynV1.ID, r.sqlState(),
                r.sqlCode(), (long) r.rowCount(), warnings, sent.startedAt(), sent.durationMillis(),
                r.received().hash());
    }

    // --- Montaxe ------------------------------------------------------------------------------------------------------

    private static StepClassification classified(StepContext ctx, StepExecution.Executed execution,
                                                  RawArtifact artifact, Map<String, Assumption> assumptions,
                                                  ColumnMapper.Mapped mapped, List<Diagnostic> diagnostics) {
        CatalogOperation op = ctx.operation();
        List<String> ids = List.copyOf(assumptions.keySet());
        ExtractionStep step = new ExtractionStep(ctx.ordinal(), op.kind().id(), op.kind().capability(), op.scope(),
                op.objectTypes(), op.parameters(), ids, execution);
        return new StepClassification.Classified(step, artifact, mapped.evidence(), mapped.observations(),
                mapped.identifiers(), mapped.profile(), mapped.libraries(), distinct(diagnostics),
                List.copyOf(assumptions.values()));
    }

    private static StepClassification abstain(AbstentionReason reason, ProviderResponse response,
                                              List<Diagnostic> received) {
        Diagnostic why = Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, ClassifySynV1.ID + ":" + reason.name(),
                ClassifySynV1.ID + ": abstención (" + reason.name() + "); a resposta non se representa como paso",
                null, null, ClassifySynV1.ID);
        ResponseOrigin origin = switch (response) {
            case Responded r -> r.origin();
            case TransportFailed f -> f.origin();
        };
        return new StepClassification.NotRepresentable(reason, response, why, distinct(received),
                origin.sourceAssumptions());
    }

    /** Diagnósticos dos avisos e erros recibidos, literais; {@code ordinal} nulo cando non hai paso. */
    static List<Diagnostic> channelDiagnostics(Responded r, Integer ordinal) {
        List<Diagnostic> out = new ArrayList<>();
        for (ResponseWarning w : r.warnings()) {
            out.add(Diagnostic.of(DiagnosticSeverity.WARNING, w.codeKind(), w.code(), message(w.messageLiteral()),
                    ordinal, null, ClassifySynV1.ID));
        }
        for (ResponseError e : r.errors()) {
            out.add(Diagnostic.of(DiagnosticSeverity.ERROR, e.codeKind(), e.code(), message(e.messageLiteral()),
                    ordinal, null, ClassifySynV1.ID));
        }
        return out;
    }

    private static String message(String literal) {
        return literal.isBlank() ? BLANK_CHANNEL_MESSAGE : literal;
    }

    private static List<Diagnostic> distinct(List<Diagnostic> diagnostics) {
        Map<String, Diagnostic> byId = new LinkedHashMap<>();
        diagnostics.forEach(d -> byId.putIfAbsent(d.id(), d));
        return List.copyOf(byId.values());
    }

    private static boolean addAll(Map<String, Assumption> into, List<Assumption> values) {
        for (Assumption a : values) {
            if (!add(into, a)) {
                return false;
            }
        }
        return true;
    }

    /** Engade o suposto; falso se xa hai outro co mesmo identificador e distinto enunciado. */
    private static boolean add(Map<String, Assumption> into, Assumption a) {
        Assumption previous = into.putIfAbsent(a.id(), a);
        return previous == null || previous.equals(a);
    }
}
