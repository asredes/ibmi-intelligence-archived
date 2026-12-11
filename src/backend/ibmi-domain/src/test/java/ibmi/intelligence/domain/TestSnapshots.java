package ibmi.intelligence.domain;

import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.evidence.ProducedBy;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.CapabilityState;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.ExpectedIdentifier;
import ibmi.intelligence.domain.system.ExpectedIdentity;
import ibmi.intelligence.domain.system.IdentifierRole;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.ProfileMode;
import ibmi.intelligence.domain.system.PtfGroupObservation;
import ibmi.intelligence.domain.system.SystemId;
import ibmi.intelligence.domain.system.SystemProfile;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.TreeMap;

/**
 * Fixtures de tests do dominio. DATOS SINTÉTICOS: non describen ningún sistema IBM i real nin proban o seu
 * comportamento. Os nomes (TSTSYS, TLIBA...) son inventados. Non é o conxunto sintético de I-1 (Etapa C).
 *
 * <p>{@link #standard}: pasos
 * <ol>
 *   <li>SYSTEM_IDENTITY, completo.</li>
 *   <li>SYSTEM_PROFILE, completo.</li>
 *   <li>LIBRARY_INVENTORY (SYSTEM), completo: TLIBA e TLIBB.</li>
 *   <li>OBJECT_INVENTORY (TLIBA, todos os tipos), completo: PGM001 *PGM e FILE01 *FILE.</li>
 *   <li>OBJECT_INVENTORY (TLIBB, todos os tipos), con aviso de autorización: PGM002 *PGM sen data de creación.</li>
 *   <li>OBJECT_INVENTORY (TLIBX), non intentado por política (TLIBX non está permitida).</li>
 * </ol>
 * {@link #extended} e {@link #abortedUnconfirmed} cobren os casos que faltaban no golden (auditoría da Etapa B).
 */
public final class TestSnapshots {
    public static final SystemId SYSTEM = new SystemId("SYN-TEST-01");
    public static final String PROFILE_ID = "SYN-TEST-PROFILE";
    public static final String CHANNEL = "REPLAY";
    public static final ProducedBy RECORDER = new ProducedBy("test-fixture", null, "1");
    public static final ProducedBy NORMALIZER = new ProducedBy("test-normalizer", "TEST-NORM-V1", "1");
    public static final Assumption ASSUMPTION = new Assumption("PV-TEST-01",
            "SINTÉTICO: as columnas e valores destas gravacións son inventados para probar a lóxica");
    public static final List<String> PV = List.of(ASSUMPTION.id());
    public static final String CREATED_COLUMN = "OBJCREATED";

    private TestSnapshots() {
    }

    public static ExpectedIdentity expectedIdentity(String declarationEvidenceId) {
        return new ExpectedIdentity(SYSTEM, List.of(
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "TSTSYS"),
                new ExpectedIdentifier(IdentifierType.ID_SER, IdentifierRole.MANDATORY, "TSER0001"),
                new ExpectedIdentifier(IdentifierType.ID_RDB, IdentifierRole.INFORMATIVE, "TSTSYS")),
                declarationEvidenceId);
    }

    public static Evidence declaration() {
        return Evidence.humanDeclaration(SYSTEM, "SINTÉTICO: identidade esperada declarada para os tests",
                "SYN-TESTER", Instant.parse("2026-11-01T09:00:00Z"), new ProducedBy("test-declaration", null, "1"));
    }

    public static ConnectionProfile profile() {
        return profile("TLIBA", "TLIBB");
    }

    public static ConnectionProfile profile(String... allowed) {
        return new ConnectionProfile(PROFILE_ID, SYSTEM, expectedIdentity(declaration().id()), ProfileMode.LAB,
                List.of(allowed), "replay-test");
    }

    public static ExtractionRun run(String runId, Instant start, RunState state) {
        return new ExtractionRun(runId, SYSTEM, PROFILE_ID, ProfileMode.LAB, DataOrigin.SYNTHETIC, "0.1.0-test",
                List.of(new ProviderDescriptor("replay-test", "1", "REPLAY",
                        "Reprodución local de gravacións sintéticas: sen conexión")),
                start, start.plusSeconds(10), state);
    }

    public static RawArtifact artifact(String text) {
        return RawArtifact.of("application/json", text.getBytes(StandardCharsets.UTF_8));
    }

    public static StepExecution.Executed executed(RawArtifact a, StepOutcome outcome, Long rows,
                                                  List<StepWarning> warnings, Instant at) {
        String sqlState = warnings.isEmpty() ? (outcome == StepOutcome.COMPLETED ? "00000" : null) : warnings.get(0).code();
        return new StepExecution.Executed(CHANNEL, "SELECT ... (sintético)", outcome, "TEST-CLASSIFY-V1", sqlState,
                null, rows, warnings, at, 5, a.hash());
    }

    /** Paso; as listaxes de obxectos piden todos os tipos. */
    public static ExtractionStep step(int ordinal, ExtractionCapability cap, CoverageScope scope,
                                      StepExecution execution) {
        return step(ordinal, cap, scope,
                cap == ExtractionCapability.OBJECT_INVENTORY ? ObjectTypeSelection.allTypes() : null, execution);
    }

    public static ExtractionStep step(int ordinal, ExtractionCapability cap, CoverageScope scope,
                                      ObjectTypeSelection types, StepExecution execution) {
        TreeMap<String, String> params = new TreeMap<>();
        if (scope.library() != null) {
            params.put("library", scope.library());
        }
        if (types != null) {
            params.put("types", types.key());
        }
        return new ExtractionStep(ordinal, "TEST_OP_" + cap.name(), cap, scope, types, params, PV, execution);
    }

    public static ObservedIdentifier observedId(IdentifierType t, String value) {
        return ObservedIdentifier.observed(t, value, CHANNEL, "step:1", null, PV);
    }

    /** Snapshot completo do fixture. {@code runId} e {@code start} permiten simular dúas execucións equivalentes. */
    public static Snapshot standard(String snapshotId, String runId, Instant start) {
        return standardBuilder(snapshotId, runId, start).build();
    }

    /**
     * Fixture histórico I1-B2 (golden {@code domain-fixture}). Desde C5c o modelo por defecto do builder é I1-B3, así
     * que o modelo I1-B2 indícase explicitamente: o contido e o golden non cambian.
     */
    public static SnapshotBuilder standardBuilder(String snapshotId, String runId, Instant start) {
        return standardBuilder(snapshotId, runId, start, new SnapshotBuilder(snapshotId, ContentModel.I1_B2));
    }

    /** O mesmo contido do fixture estándar no modelo indicado (C5b). */
    public static SnapshotBuilder standardBuilder(String snapshotId, String runId, Instant start, ContentModel model) {
        return standardBuilder(snapshotId, runId, start, new SnapshotBuilder(snapshotId, model));
    }

    private static SnapshotBuilder standardBuilder(String snapshotId, String runId, Instant start, SnapshotBuilder b) {
        Evidence decl = declaration();
        b.run(run(runId, start, RunState.FINISHED)).profile(profile()).assumption(ASSUMPTION).evidence(decl);

        // 1. Identidade
        RawArtifact a1 = artifact("{\"synthetic\":true,\"rows\":[[\"TSTSYS\",\"TSER0001\",\"TSTSYS\"]]}");
        Evidence e1 = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0,
                List.of("SYSNAME", "SERIAL", "RDB"), RECORDER);
        b.artifact(a1).evidence(e1).step(step(1, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(),
                executed(a1, StepOutcome.COMPLETED, 1L, List.of(), start.plusMillis(1))));
        b.observedIdentity(new ObservedSystemIdentity(List.of(
                ObservedIdentifier.observed(IdentifierType.ID_SYS, "TSTSYS", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.observed(IdentifierType.ID_SER, "TSER0001", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.observed(IdentifierType.ID_RDB, "TSTSYS", CHANNEL, "step:1", e1.id(), PV))));

        // 2. Perfil do sistema
        RawArtifact a2 = artifact("{\"synthetic\":true,\"release\":\"V7R5M0\",\"ptf\":[[\"SF99950\",\"9\"]]}");
        Evidence e2 = Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a2.hash(), 2, RECORDER);
        b.artifact(a2).evidence(e2).step(step(2, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                executed(a2, StepOutcome.COMPLETED, 1L, List.of(), start.plusMillis(2))));
        b.systemProfile(new SystemProfile("V7R5M0", List.of(new PtfGroupObservation("SF99950", "9", null)), "284",
                List.of(e2.id())));
        b.capability(new Capability("CATALOG.OBJECT_STATISTICS", CapabilityState.AVAILABLE, null, List.of(e2.id()), PV));
        b.capability(new Capability("CATALOG.OBJECT_STATISTICS.COLUMN.OBJCREATED", CapabilityState.UNKNOWN,
                "sen evidencia no fixture", List.of(), PV));

        // 3. Bibliotecas
        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[[\"TLIBA\"],[\"TLIBB\"]]}");
        b.artifact(a3).step(step(3, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(),
                executed(a3, StepOutcome.COMPLETED, 2L, List.of(), start.plusMillis(3))));
        observe(b, a3, 3, 0, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBA"),
                ObservedValue.present("2026-01-01-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        observe(b, a3, 3, 1, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBB"),
                ObservedValue.present("2026-01-02-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);

        // 4. Obxectos de TLIBA (completo, todos os tipos)
        RawArtifact a4 = artifact("{\"synthetic\":true,\"rows\":[[\"PGM001\",\"*PGM\"],[\"FILE01\",\"*FILE\"]]}");
        b.artifact(a4).step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                executed(a4, StepOutcome.COMPLETED, 2L, List.of(), start.plusMillis(4))));
        observe(b, a4, 4, 0, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "PGM001", "*PGM"),
                ObservedValue.present("2026-02-01-09.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        observe(b, a4, 4, 1, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "FILE01", "*FILE"),
                ObservedValue.present("2026-02-02-09.00.00.000000"), Preservation.PRIMARY_PRESERVED);

        // 5. Obxectos de TLIBB (aviso de autorización; sen data de creación)
        RawArtifact a5 = artifact("{\"synthetic\":true,\"sqlstate\":\"01548\",\"rows\":[[\"PGM002\",\"*PGM\",null]]}");
        StepWarning w = new StepWarning(CodeKind.SQLSTATE, "01548", "SINTÉTICO: aviso de autorización", true,
                "TEST-WARN-CLASSIFY-V1");
        b.artifact(a5).step(step(5, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                executed(a5, StepOutcome.COMPLETED_WITH_WARNINGS, 1L, List.of(w), start.plusMillis(5))));
        observe(b, a5, 5, 0, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBB", "PGM002", "*PGM"),
                ObservedValue.sqlNull(), Preservation.PRIMARY_PRESERVED);
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.WARNING, CodeKind.SQLSTATE, "01548",
                "SINTÉTICO: aviso de autorización", 5, null, "TEST-WARN-CLASSIFY-V1"));

        // 6. TLIBX: non permitida polo perfil
        b.step(step(6, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                        "TLIBX non está en allowed_libraries")));

        b.aggregateObjectInventory(3);
        return b;
    }

    /**
     * Fixture ampliado (golden). Cobre: identificador UNAVAILABLE, paso fallido, perfil do sistema non observado,
     * listaxe só de *PGM, valor COLUMN_ABSENT, evidencia TRANSCRIBED, paso UNAUTHORIZED, non intentados por
     * PRIOR_FAILURE e CAPABILITY_UNAVAILABLE, e agregado parcial.
     */
    public static Snapshot extended(String snapshotId, String runId, Instant start) {
        // Fixture histórico I1-B2 (golden): o modelo indícase explicitamente desde C5c.
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B2);
        b.run(run(runId, start, RunState.FINISHED)).profile(profile("TLIBA", "TLIBB", "TLIBC", "TLIBD"))
                .assumption(ASSUMPTION).evidence(declaration());

        RawArtifact a1 = artifact("{\"synthetic\":true,\"rows\":[[\"TSTSYS\",\"TSER0001\",null]]}");
        Evidence e1 = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0,
                List.of("SYSNAME", "SERIAL", "VSERIAL"), RECORDER);
        b.artifact(a1).evidence(e1).step(step(1, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(),
                executed(a1, StepOutcome.COMPLETED, 1L, List.of(), start)));
        b.observedIdentity(new ObservedSystemIdentity(List.of(
                ObservedIdentifier.observed(IdentifierType.ID_SYS, "TSTSYS", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.observed(IdentifierType.ID_SER, "TSER0001", CHANNEL, "step:1", e1.id(), PV),
                ObservedIdentifier.unavailable(IdentifierType.ID_VSER, CHANNEL, "step:1", e1.id(), PV))));

        RawArtifact a2 = artifact("{\"synthetic\":true,\"error\":\"SINTÉTICO: conexión pechada\"}");
        Evidence e2 = Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a2.hash(), 2, RECORDER);
        b.artifact(a2).evidence(e2).step(step(2, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                new StepExecution.Executed(CHANNEL, "SELECT ... (sintético)", StepOutcome.FAILED, "TEST-CLASSIFY-V1",
                        null, null, null, List.of(), start, 3, a2.hash())));
        b.capability(new Capability("CATALOG.OBJECT_STATISTICS", CapabilityState.UNKNOWN,
                "o perfil de capacidades non se puido obter", List.of(e2.id()), PV));
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.ERROR, null, null, "SINTÉTICO: conexión pechada", 2, e2.id(),
                "TEST-CLASSIFY-V1"));

        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[[\"TLIBA\"],[\"TLIBC\"],[\"TLIBD\"]]}");
        b.artifact(a3).step(step(3, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(),
                executed(a3, StepOutcome.COMPLETED, 3L, List.of(), start)));
        observe(b, a3, 3, 0, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBA"),
                ObservedValue.present("2026-01-01-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        observe(b, a3, 3, 1, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBC"),
                ObservedValue.present("2026-01-03-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        observe(b, a3, 3, 2, ObjectKey.library(SYSTEM, ObjectKey.SYSBAS, "TLIBD"),
                ObservedValue.present("2026-01-04-10.00.00.000000"), Preservation.PRIMARY_PRESERVED);

        // 4. TLIBA só *PGM; a columna de data non existe; a fila consérvase como transcrición.
        RawArtifact a4 = artifact("{\"synthetic\":true,\"types\":\"*PGM\",\"rows\":[[\"PGM001\",\"*PGM\"]]}");
        b.artifact(a4).step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                ObjectTypeSelection.of("*PGM"), executed(a4, StepOutcome.COMPLETED, 1L, List.of(), start)));
        observe(b, a4, 4, 0, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "PGM001", "*PGM"),
                ObservedValue.columnAbsent(), Preservation.TRANSCRIBED);

        RawArtifact a5 = artifact("{\"synthetic\":true,\"error\":\"SINTÉTICO: sen autoridade\"}");
        b.artifact(a5).evidence(Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a5.hash(), 5, RECORDER))
                .step(step(5, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBC"),
                        new StepExecution.Executed(CHANNEL, "SELECT ... (sintético)", StepOutcome.UNAUTHORIZED,
                                "TEST-CLASSIFY-V1", null, null, null, List.of(), start, 2, a5.hash())));
        b.step(step(6, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBD"),
                new StepExecution.NotAttempted(NotAttemptedReason.PRIOR_FAILURE, null, "o paso 5 fallou")));
        b.step(step(7, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                new StepExecution.NotAttempted(NotAttemptedReason.CAPABILITY_UNAVAILABLE, null,
                        "perfil de capacidades non dispoñible")));
        b.aggregateObjectInventory(3);
        return b.build();
    }

    /** Identidade non confirmada (G-3): o paso de identidade falla e todo o demais queda sen intentar. */
    public static Snapshot abortedUnconfirmed(String snapshotId, String runId, Instant start) {
        // Fixture histórico I1-B2 (golden): o modelo indícase explicitamente desde C5c.
        SnapshotBuilder b = new SnapshotBuilder(snapshotId, ContentModel.I1_B2);
        RawArtifact a1 = artifact("{\"synthetic\":true,\"error\":\"SINTÉTICO: sen resposta\"}");
        b.run(run(runId, start, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration())
                .artifact(a1)
                .evidence(Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, RECORDER))
                .step(step(1, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(),
                        new StepExecution.Executed(CHANNEL, "SELECT ... (sintético)", StepOutcome.FAILED,
                                "TEST-CLASSIFY-V1", null, null, null, List.of(), start, 1, a1.hash())))
                .step(step(2, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(),
                        new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "identidade UNCONFIRMED")))
                .step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                        new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "identidade UNCONFIRMED")))
                .observedIdentity(new ObservedSystemIdentity(List.of()));
        return b.build();
    }

    public static void observe(SnapshotBuilder b, RawArtifact a, int step, int row, ObjectKey key,
                                ObservedValue created, Preservation preservation) {
        Evidence rowEv = Evidence.catalogRow(SYSTEM, preservation, a.hash(), step, row,
                List.of("OBJNAME", "OBJTYPE", CREATED_COLUMN), RECORDER);
        Evidence norm = Evidence.derived(SYSTEM, preservation, a.hash(), List.of(rowEv.id()), NORMALIZER);
        TreeMap<String, ObservedValue> attrs = new TreeMap<>();
        attrs.put("OBJNAME", ObservedValue.present(key.name()));
        attrs.put("OBJTYPE", ObservedValue.present(key.type()));
        attrs.put(CREATED_COLUMN, created);
        ObjectIncarnation inc = created.kind() == ObservedValue.Kind.PRESENT
                ? new ObjectIncarnation.Known(key, created.raw()) : new ObjectIncarnation.Unknown(key, step, row);
        b.evidence(rowEv).evidence(norm)
                .observation(new ObjectObservation(step, row, key, inc, attrs, CREATED_COLUMN, norm.id()));
    }
}
