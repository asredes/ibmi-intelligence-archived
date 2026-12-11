package ibmi.intelligence.domain;

import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.CHANNEL;
import static ibmi.intelligence.domain.TestSnapshots.PV;
import static ibmi.intelligence.domain.TestSnapshots.RECORDER;
import static ibmi.intelligence.domain.TestSnapshots.SYSTEM;
import static ibmi.intelligence.domain.TestSnapshots.artifact;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.executed;
import static ibmi.intelligence.domain.TestSnapshots.observe;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;
import static ibmi.intelligence.domain.TestSnapshots.step;

import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.PolicyRule;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.TreeMap;

/**
 * Fixtures do modelo I1-B3 (C5b). DATOS SINTÉTICOS: non describen ningún sistema IBM i real nin proban o seu
 * comportamento. Son os fixtures dos golden de {@code tests/golden/stage-c5b/}.
 *
 * <ul>
 *   <li>{@link #delivery}: entregas declaradas SENT, NOT_SENT (artefacto baleiro) e UNDETERMINED (bytes recibidos,
 *       sen descodificar); execución completa, sen interrupción.</li>
 *   <li>{@link #interrupted}: resposta non representable no inventario de TLIBB, cos bytes conservados; un suposto
 *       da orixe xa declarado, un novo e un en conflito (diagnóstico); paso posterior por POLICY e outro RUN_ABORTED;
 *       agregado con TLIBB SCOPE_FAILED (INTERRUPTED).</li>
 *   <li>{@link #notPreserved}: DB-4. O único suposto da orixe está en conflito: os bytes non se conservan e o seu
 *       hash queda nun diagnóstico.</li>
 * </ul>
 */
public final class C5bSnapshots {
    /** Suposto declarado no snapshot cun enunciado; a orixe dos fixtures declárao con outro. */
    public static final Assumption DECLARED_02 = new Assumption("PV-TEST-02",
            "SINTÉTICO: enunciado declarado polo snapshot");
    public static final Assumption SOURCE_02 = new Assumption("PV-TEST-02",
            "SINTÉTICO: enunciado distinto declarado pola orixe");
    public static final Assumption SOURCE_NEW = new Assumption("PV-TEST-R2",
            "SINTÉTICO: a gravación declara SQLSTATE 01 sen avisos");
    public static final String R2_RESPONSE =
            "{\"synthetic\":true,\"sqlState\":\"01000\",\"warnings\":[],\"rows\":[[\"PGM009\",\"*PGM\"]]}";

    private C5bSnapshots() {
    }

    public static ObservedSystemIdentity identity(Evidence e1) {
        return new ObservedSystemIdentity(List.of(
                ObservedIdentifier.observed(IdentifierType.ID_SYS, "TSTSYS", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.observed(IdentifierType.ID_SER, "TSER0001", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.observed(IdentifierType.ID_RDB, "TSTSYS", CHANNEL, "step:1", e1.id(), PV)));
    }

    /** Paso 1 (identidade confirmada) e paso 2 (bibliotecas TLIBA e TLIBB), ambos SENT e completos. */
    public static void identityAndLibraries(SnapshotBuilder b, Instant start) {
        RawArtifact a1 = artifact("{\"synthetic\":true,\"rows\":[[\"TSTSYS\",\"TSER0001\",\"TSTSYS\"]]}");
        Evidence e1 = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0,
                List.of("SYSNAME", "SERIAL", "RDB"), RECORDER);
        b.artifact(a1).evidence(e1).step(step(1, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(),
                executed(a1, StepOutcome.COMPLETED, 1L, List.of(), start.plusMillis(1))));
        b.observedIdentity(identity(e1));
        RawArtifact a2 = artifact("{\"synthetic\":true,\"rows\":[[\"TLIBA\"],[\"TLIBB\"]]}");
        b.artifact(a2).step(step(2, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(),
                executed(a2, StepOutcome.COMPLETED, 2L, List.of(), start.plusMillis(2))));
        observe(b, a2, 2, 0, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBA"),
                ObservedValue.present("2026-01-01-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        observe(b, a2, 2, 1, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBB"),
                ObservedValue.present("2026-01-02-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);
    }

    public static TreeMap<String, String> libraryParams(String library) {
        TreeMap<String, String> p = new TreeMap<>();
        p.put("library", library);
        p.put("types", ObjectTypeSelection.allTypes().key());
        return p;
    }

    /** Entregas NOT_SENT e UNDETERMINED nos inventarios de TLIBA e TLIBB. */
    public static Snapshot delivery(String snapshotId, String runId, Instant start) {
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B3);
        b.run(run(runId, start, RunState.FINISHED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration());
        identityAndLibraries(b, start);

        RawArtifact empty = RawArtifact.of("application/octet-stream", new byte[0]);
        b.artifact(empty).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                new StepExecution.Executed(CHANNEL, DeliveryReport.NOT_SENT, null, "SELECT ... TLIBA (sintético)",
                        StepOutcome.FAILED, "TEST-CLASSIFY-V1", null, null, null, List.of(), start.plusMillis(3), 0,
                        empty.hash())));
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, "SYN-CONNECT-REFUSED",
                "SINTÉTICO: conexión rexeitada antes de enviar", 3, null, "TEST-CLASSIFY-V1"));

        RawArtifact partial = RawArtifact.of("application/octet-stream",
                "{\"rows\":[[\"PGM0".getBytes(StandardCharsets.UTF_8));
        b.artifact(partial).step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                new StepExecution.Executed(CHANNEL, DeliveryReport.UNDETERMINED, null, "SELECT ... TLIBB (sintético)",
                        StepOutcome.FAILED, "TEST-CLASSIFY-V1", null, null, null, List.of(), start.plusMillis(4), 7,
                        partial.hash())));
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, "SYN-UNKNOWN-STATE",
                "SINTÉTICO: non se sabe se a petición chegou", 4, null, "TEST-CLASSIFY-V1"));
        b.aggregateObjectInventory(2);
        return b.build();
    }

    /** Interrupción non representable cos bytes conservados (supostos: un xa declarado, un novo e un en conflito). */
    public static SnapshotBuilder interruptedBuilder(String snapshotId, String runId, Instant start) {
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B3);
        b.run(run(runId, start, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).assumption(DECLARED_02)
                .evidence(declaration());
        identityAndLibraries(b, start);
        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[[\"PGM001\",\"*PGM\"]]}");
        b.artifact(a3).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                executed(a3, StepOutcome.COMPLETED, 1L, List.of(), start.plusMillis(3))));
        observe(b, a3, 3, 0, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "PGM001", "*PGM"),
                ObservedValue.present("2026-02-01-09.00.00.000000"), Preservation.PRIMARY_PRESERVED);

        b.interruption(new RunInterruption(3, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                        CoverageScope.library("TLIBB"), ObjectTypeSelection.allTypes(), libraryParams("TLIBB"),
                        List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE, "WARNING_STATE_WITHOUT_WARNING",
                        "TEST-CLASSIFY-V1", DeliveryReport.SENT, "SELECT ... TLIBB (sintético)", null,
                        "SINTÉTICO: SQLSTATE de aviso sen avisos (E9)", null),
                List.of(SOURCE_NEW, SOURCE_02, ASSUMPTION),
                RawArtifact.of("application/json", R2_RESPONSE.getBytes(StandardCharsets.UTF_8)));
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL,
                "TEST-CLASSIFY-V1:WARNING_STATE_WITHOUT_WARNING",
                "TEST-CLASSIFY-V1: abstención (WARNING_STATE_WITHOUT_WARNING)", null, null, "TEST-CLASSIFY-V1"));

        b.step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                        "TLIBX non está en allowed_libraries")));
        b.step(step(5, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "execución interrompida")));
        b.aggregateObjectInventory(2);
        return b;
    }

    public static Snapshot interrupted(String snapshotId, String runId, Instant start) {
        return interruptedBuilder(snapshotId, runId, start).build();
    }

    // --- Fixtures adicionais para a persistencia de I1-B3 (C5c) -----------------------------------------------------

    /** Interrupción despois dos pasos 1 e 2 (identidade e bibliotecas), cos supostos da orixe e os bytes indicados. */
    public static Snapshot interruptedAfterLibraries(String snapshotId, String runId, Instant start,
                                                     RunInterruption pending, List<Assumption> origin,
                                                     RawArtifact received) {
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B3);
        b.run(run(runId, start, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).assumption(DECLARED_02)
                .evidence(declaration());
        identityAndLibraries(b, start);
        b.interruption(pending, origin, received).aggregateObjectInventory(2);
        return b.build();
    }

    /** Listaxe de obxectos de TLIBB interrompida, coa entrega e a causa indicadas (texto segundo a entrega). */
    public static RunInterruption objectListInterruption(InterruptionCause cause, DeliveryReport delivery) {
        boolean response = cause == InterruptionCause.UNREPRESENTABLE_RESPONSE;
        String text = "SELECT ... TLIBB (sintético)";
        return new RunInterruption(2, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBB"), ObjectTypeSelection.allTypes(), libraryParams("TLIBB"), List.of(), cause,
                response ? "ASSUMPTION_CONFLICT" : null, response ? "TEST-CLASSIFY-V1" : null, delivery,
                response && delivery == DeliveryReport.SENT ? text : null,
                response && delivery != DeliveryReport.SENT ? text : null, "SINTÉTICO: " + cause + " " + delivery, null);
    }

    /** UNREPRESENTABLE_RESPONSE NOT_SENT co artefacto baleiro da resposta (C2-D14). */
    public static Snapshot notSentEmptyArtifact(String snapshotId, String runId, Instant start) {
        return interruptedAfterLibraries(snapshotId, runId, start,
                objectListInterruption(InterruptionCause.UNREPRESENTABLE_RESPONSE, DeliveryReport.NOT_SENT),
                List.of(SOURCE_NEW), RawArtifact.of("application/octet-stream", new byte[0]));
    }

    /** UNREPRESENTABLE_RESPONSE UNDETERMINED cos bytes parciais recibidos, sen descodificar. */
    public static Snapshot undeterminedPartialBytes(String snapshotId, String runId, Instant start) {
        return interruptedAfterLibraries(snapshotId, runId, start,
                objectListInterruption(InterruptionCause.UNREPRESENTABLE_RESPONSE, DeliveryReport.UNDETERMINED),
                List.of(SOURCE_NEW),
                RawArtifact.of("application/octet-stream", "{\"rows\":[[\"PGM0".getBytes(StandardCharsets.UTF_8)));
    }

    /** Interrupción sen resposta (PROVIDER_FAILURE ou PROVIDER_CANNOT_SERVE): sen orixe, sen supostos nin bytes. */
    public static Snapshot withoutResponse(String snapshotId, String runId, Instant start, InterruptionCause cause) {
        return interruptedAfterLibraries(snapshotId, runId, start,
                objectListInterruption(cause, DeliveryReport.UNDETERMINED), List.of(), null);
    }

    /** DB-4: o único suposto da orixe está en conflito; os bytes non se conservan. */
    public static Snapshot notPreserved(String snapshotId, String runId, Instant start) {
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B3);
        b.run(run(runId, start, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).assumption(DECLARED_02)
                .evidence(declaration());
        RawArtifact a1 = artifact("{\"synthetic\":true,\"rows\":[[\"TSTSYS\",\"TSER0001\",\"TSTSYS\"]]}");
        Evidence e1 = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0,
                List.of("SYSNAME", "SERIAL", "RDB"), RECORDER);
        b.artifact(a1).evidence(e1).step(step(1, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(),
                executed(a1, StepOutcome.COMPLETED, 1L, List.of(), start.plusMillis(1))));
        b.observedIdentity(identity(e1));
        b.interruption(new RunInterruption(1, "TEST_OP_LIBRARY_INVENTORY", ExtractionCapability.LIBRARY_INVENTORY,
                        CoverageScope.system(), null, new TreeMap<>(), List.of(),
                        InterruptionCause.UNREPRESENTABLE_RESPONSE, "ASSUMPTION_CONFLICT", "TEST-CLASSIFY-V1",
                        DeliveryReport.SENT, "SELECT ... bibliotecas (sintético)", null,
                        "SINTÉTICO: o suposto da orixe ten outro enunciado", null),
                List.of(SOURCE_02),
                RawArtifact.of("application/json",
                        "{\"synthetic\":true,\"rows\":[[\"TLIBA\"]]}".getBytes(StandardCharsets.UTF_8)));
        return b.build();
    }
}
