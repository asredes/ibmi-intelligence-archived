package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.CatalogGateway;
import ibmi.intelligence.application.catalog.GatewayResult;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.classification.LibraryPlacement;
import ibmi.intelligence.application.classification.StepClassification;
import ibmi.intelligence.application.classification.StepClassifier;
import ibmi.intelligence.application.classification.StepContext;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.system.IdentifierAvailability;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * C4e: integración SINTÉTICA, só en test, de reprodución (replay-c4) → gateway de C2 → clasificación de C4.
 * ibmi-application non depende de ibmi-replay: esta proba vive no módulo de reprodución.
 */
class C4ReplayIntegrationTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private static final String PV = "PV-SYN-C4-01";

    private static ListObjects objects(String lib, ObjectTypeSelection types) {
        return new ListObjects(lib, types);
    }

    private static final List<CatalogOperation> PLAN = List.of(new SystemIdentity(), new SystemProfileProbe(),
            new ListLibraries(), objects("SYNLIBA", ObjectTypeSelection.allTypes()),
            objects("SYNLIBA", ObjectTypeSelection.of("*PGM")), objects("SYNLIBB", ObjectTypeSelection.allTypes()),
            objects("SYNLIBC", ObjectTypeSelection.allTypes()), objects("SYNLIBD", ObjectTypeSelection.allTypes()),
            objects("SYNLIBE", ObjectTypeSelection.allTypes()));

    /** Executa o plan completo a través do gateway e clasifica cada resposta. */
    private static List<StepClassification> run() {
        ReplayCatalogQueryProvider provider = ReplayFixtures.provider(
                RecordingLoader.load(ReplayFixtures.syntheticBase(), "replay-c4"));
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), provider, CLOCK);
        PreflightResult.Approved approved = assertInstanceOf(PreflightResult.Approved.class, gateway.preflight(PLAN,
                ReplayFixtures.profile("SYNLIBA", "SYNLIBB", "SYNLIBC", "SYNLIBD", "SYNLIBE"), DataOrigin.SYNTHETIC));
        List<StepClassification> out = new ArrayList<>();
        for (int i = 0; i < PLAN.size(); i++) {
            GatewayResult.Sent sent = assertInstanceOf(GatewayResult.Sent.class, gateway.execute(approved.plan(), i));
            CatalogOperation op = PLAN.get(i);
            StepContext ctx = op.kind() == OperationKind.LIST_OBJECTS
                    ? StepContext.sysbasListing(i + 1, TestSnapshots.SYSTEM, op)
                    : StepContext.of(i + 1, TestSnapshots.SYSTEM, op);
            out.add(StepClassifier.classify(ctx, sent));
        }
        return out;
    }

    private static StepClassification.Classified classified(StepClassification c) {
        StepClassification.Classified x = assertInstanceOf(StepClassification.Classified.class, c);
        assertTrue(x.stepAssumptionIds().contains(PV), "o paso cita o suposto da gravación (C3-D3)");
        return x;
    }

    @Test
    void theWholeSyntheticPlanIsClassifiedAsDocumented() {
        List<StepClassification> r = run();

        StepClassification.Classified identity = classified(r.get(0));
        assertEquals(StepOutcome.COMPLETED, identity.execution().outcome());
        assertEquals(List.of("SYNSYS01", "SYN0001", "SYNSYS01"), identity.identifiers().stream()
                .filter(i -> i.availability() == IdentifierAvailability.OBSERVED).map(i -> i.value()).toList());
        assertEquals(2, identity.identifiers().stream()
                .filter(i -> i.availability() == IdentifierAvailability.UNAVAILABLE).count());

        StepClassification.Classified profile = classified(r.get(1));
        assertEquals(2, profile.systemProfile().ptfGroups().size());
        assertEquals("SYNREL1", profile.systemProfile().releaseRaw());

        StepClassification.Classified libraries = classified(r.get(2));
        assertEquals(List.of(LibraryPlacement.Basis.SYSBAS, LibraryPlacement.Basis.SYSBAS, LibraryPlacement.Basis.IASP,
                LibraryPlacement.Basis.UNDETERMINED), libraries.libraries().stream().map(LibraryPlacement::basis).toList());
        assertEquals(List.of(ObjectKey.SYSBAS, ObjectKey.SYSBAS, "SYNIASP1", "*ASP_UNDETERMINED"),
                libraries.observations().stream().map(o -> o.key().namespace()).toList());
        assertTrue(libraries.stepAssumptionIds().contains("PV-C4-ASP-SYN"));

        StepClassification.Classified synliba = classified(r.get(3));
        assertEquals(StepOutcome.COMPLETED, synliba.execution().outcome());
        assertEquals(2, synliba.observations().size());

        StepClassification.Classified unauthorized = classified(r.get(4));
        assertEquals(StepOutcome.UNAUTHORIZED, unauthorized.execution().outcome());
        assertTrue(unauthorized.observations().isEmpty());

        StepClassification.Classified warnings = classified(r.get(5));
        assertEquals(StepOutcome.COMPLETED_WITH_WARNINGS, warnings.execution().outcome());
        assertTrue(warnings.execution().warnings().get(0).authorizationRelated());

        StepClassification.Classified transport = classified(r.get(6));
        assertEquals(StepOutcome.FAILED, transport.execution().outcome());
        assertEquals(1, transport.diagnostics().size());

        StepClassification.NotRepresentable notSent = assertInstanceOf(StepClassification.NotRepresentable.class, r.get(7));
        assertEquals(StepClassification.AbstentionReason.TRANSPORT_NOT_SENT, notSent.reason());
        assertEquals("c4-objects-synlibd-all", ((ibmi.intelligence.application.catalog.response.TransportFailed)
                notSent.response()).origin().sourceId(), "a resposta orixinal consérvase");

        StepClassification.Classified outOfScope = classified(r.get(8));
        assertEquals(StepOutcome.FAILED, outOfScope.execution().outcome());
        assertTrue(outOfScope.evidence().isEmpty() && outOfScope.observations().isEmpty());
        assertTrue(outOfScope.diagnostics().stream().anyMatch(d -> "MAP-SYN-V1:OUT_OF_SCOPE".equals(d.code())));
    }

    @Test
    void twoRunsGiveIdenticalClassifications() {
        assertEquals(run(), run());
    }
}
