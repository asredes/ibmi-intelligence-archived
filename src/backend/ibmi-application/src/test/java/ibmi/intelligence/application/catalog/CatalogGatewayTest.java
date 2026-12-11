package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.PROVIDER_ID;
import static ibmi.intelligence.application.catalog.CatalogFixtures.fullPlan;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labProfile;
import static ibmi.intelligence.application.catalog.CatalogFixtures.manifest;
import static ibmi.intelligence.application.catalog.CatalogFixtures.profile;
import static ibmi.intelligence.application.catalog.CatalogFixtures.responded;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.CatalogFixtures.SpyProvider;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.ApprovedPlan;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.LocalFailureReport;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.ProfileMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * C2-D12: a única vía do fluxo normal ao provedor é o gateway. Tests negativos co provedor espía: cero chamadas para
 * todo o non autorizado e unha única chamada por operación autorizada.
 */
class CatalogGatewayTest {
    private static final Instant T0 = Instant.parse("2026-11-27T10:00:00Z");
    private final OperationAllowlist allowlist = new OperationAllowlist();

    /** Reloxo que avanza 5 ms en cada lectura. */
    private static Clock ticking() {
        return new Clock() {
            private long n;

            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return T0.plusMillis(5 * n++);
            }
        };
    }

    private static ApprovedPlan approved(CatalogGateway g, List<CatalogOperation> plan) {
        return assertInstanceOf(PreflightResult.Approved.class, g.preflight(plan, labProfile(), DataOrigin.SYNTHETIC))
                .plan();
    }

    @Test
    void eachAuthorizedOperationIsSentExactlyOnceAndLibraryDenialsAreNeverSent() {
        SpyProvider spy = new SpyProvider();
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ApprovedPlan plan = approved(g, fullPlan());
        for (int i = 0; i < 4; i++) {
            GatewayResult.Sent s = assertInstanceOf(GatewayResult.Sent.class, g.execute(plan, i));
            assertEquals(i, s.planIndex());
            assertEquals(fullPlan().get(i), s.operation());
            assertEquals(5, s.durationMillis());
            assertEquals(OperationAllowlist.VERSION, s.allowlistVersion());
            assertEquals(i + 1, spy.executeCalls());
        }
        GatewayResult.NotSentByLibraryPolicy n = assertInstanceOf(GatewayResult.NotSentByLibraryPolicy.class,
                g.execute(plan, 4));
        assertEquals(PolicyRule.ALLOWED_LIBRARIES, n.decision().rule());
        assertEquals(4, spy.executeCalls(), "a biblioteca non permitida non chega ao provedor");
        // Os elementos recibidos polo provedor emitiunos esta allowlist, para este plan, e xa están consumidos.
        for (int i = 0; i < 4; i++) {
            OperationAllowlist.AuthorizedOperation t = spy.received.get(i);
            assertTrue(t.issuedBy(allowlist) && t.belongsTo(plan) && t.consumed());
            assertEquals(fullPlan().get(i), t.operation());
        }
    }

    @Test
    void anOperationCannotBeExecutedTwice() {
        SpyProvider spy = new SpyProvider();
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ApprovedPlan plan = approved(g, fullPlan());
        g.execute(plan, 0);
        assertThrows(IllegalStateException.class, () -> g.execute(plan, 0));
        assertEquals(1, spy.executeCalls());
        // A biblioteca non permitida pódese consultar de novo, pero nunca chega ao provedor.
        g.execute(plan, 4);
        g.execute(plan, 4);
        assertEquals(1, spy.executeCalls());
    }

    @Test
    void rejectedPlansProduceNoProviderCallsAndNoExecutablePlan() {
        SpyProvider spy = new SpyProvider();
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ConnectionProfile strict = profile(ProfileMode.STRICT_READ_ONLY, PROVIDER_ID, "TLIBA", "TLIBB");
        assertInstanceOf(PreflightResult.PlanRejected.class, g.preflight(fullPlan(), strict, DataOrigin.SYNTHETIC));
        assertInstanceOf(PreflightResult.PlanRejected.class, g.preflight(fullPlan(), labProfile(), DataOrigin.REAL));
        assertInstanceOf(PreflightResult.PlanRejected.class, g.preflight(List.of(
                new ListObjects("", ObjectTypeSelection.allTypes())), labProfile(), DataOrigin.SYNTHETIC));
        ConnectionProfile otherProvider = profile(ProfileMode.LAB, "other-provider", "TLIBA");
        assertInstanceOf(PreflightResult.PlanRejected.class, g.preflight(fullPlan(), otherProvider,
                DataOrigin.SYNTHETIC));
        SpyProvider partial = new SpyProvider(manifest(PROVIDER_ID, "1", CatalogContract.VERSION,
                DataOrigin.SYNTHETIC, EnumSet.of(OperationKind.LIST_LIBRARIES)), op -> null);
        CatalogGateway gp = new CatalogGateway(allowlist, partial, ticking());
        assertInstanceOf(PreflightResult.PlanRejected.class, gp.preflight(fullPlan(), labProfile(),
                DataOrigin.SYNTHETIC));
        assertEquals(0, spy.executeCalls());
        assertEquals(0, partial.executeCalls());
    }

    @Test
    void aPlanFromAnotherAllowlistIsRejectedWithoutCallingTheProvider() {
        SpyProvider spy = new SpyProvider();
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        CatalogGateway foreign = new CatalogGateway(new OperationAllowlist(), new SpyProvider(), ticking());
        ApprovedPlan foreignPlan = approved(foreign, fullPlan());
        assertThrows(IllegalArgumentException.class, () -> g.execute(foreignPlan, 0));
        assertEquals(0, spy.executeCalls());
    }

    @Test
    void aPlanApprovedForAnotherProviderIsRejectedWithoutCallingEitherProvider() {
        SpyProvider a = new SpyProvider();
        SpyProvider b = new SpyProvider(manifest(PROVIDER_ID, "2", CatalogContract.VERSION, DataOrigin.SYNTHETIC,
                EnumSet.allOf(OperationKind.class)), op -> null);
        CatalogGateway ga = new CatalogGateway(allowlist, a, ticking());
        CatalogGateway gb = new CatalogGateway(allowlist, b, ticking());
        ApprovedPlan planForA = approved(ga, fullPlan());
        assertThrows(IllegalArgumentException.class, () -> gb.execute(planForA, 0));
        assertEquals(0, a.executeCalls());
        assertEquals(0, b.executeCalls());
        assertTrue(!planForA.issued(0), "o rexeitamento non emite ningún elemento");
    }

    @Test
    void outOfRangeIndexIsRejected() {
        SpyProvider spy = new SpyProvider();
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ApprovedPlan plan = approved(g, fullPlan());
        assertThrows(IllegalArgumentException.class, () -> g.execute(plan, 5));
        assertEquals(0, spy.executeCalls());
    }

    @Test
    void aProviderThatReturnsNothingViolatesTheContract() {
        SpyProvider spy = new SpyProvider(manifest(), op -> null);
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ApprovedPlan plan = approved(g, fullPlan());
        assertThrows(IllegalStateException.class, () -> g.execute(plan, 0));
        assertEquals(1, spy.executeCalls());
    }

    @Test
    void transportFailureIsPassedThroughUnchanged() {
        TransportFailed failure = new TransportFailed(RawArtifact.of("application/octet-stream", new byte[0]),
                CatalogFixtures.ORIGIN, "REPLAY", "SELECT ... (sintético)", DeliveryState.NOT_SENT,
                new LocalFailureReport(PROVIDER_ID, "1", "TRANSPORT_FAILURE", "SINTÉTICO: sen conexión", "TEST-T-V1"));
        SpyProvider spy = new SpyProvider(manifest(), op -> failure);
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        GatewayResult.Sent s = assertInstanceOf(GatewayResult.Sent.class, g.execute(approved(g, fullPlan()), 0));
        assertSame(failure, s.response());
        assertEquals(0, s.response().received().size());
    }

    @Test
    void theLibraryEnumerationDoesNotAuthorizeAnything() {
        // ListLibraries devolve TLIBZ, que non está no perfil.
        SpyProvider spy = new SpyProvider(manifest(), op -> op instanceof ListLibraries
                ? responded("{\"rows\":[[\"TLIBA\"],[\"TLIBZ\"]]}", List.of("OBJNAME"),
                List.of(List.of(Cell.value("TLIBA")), List.of(Cell.value("TLIBZ"))))
                : responded("{}", List.of(), List.of()));
        CatalogGateway g = new CatalogGateway(allowlist, spy, ticking());
        ConnectionProfile profile = labProfile();
        ApprovedPlan first = approved(g, List.of(new ListLibraries()));
        ProviderResponse enumeration = ((GatewayResult.Sent) g.execute(first, 0)).response();
        assertEquals(2, ((ibmi.intelligence.application.catalog.response.Responded) enumeration).rowCount());
        PreflightResult again = g.preflight(List.of(new ListObjects("TLIBZ", ObjectTypeSelection.allTypes())),
                profile, DataOrigin.SYNTHETIC);
        assertInstanceOf(AuthorizationDecision.LibraryNotAllowed.class, again.decisions().get(0));
        assertEquals(List.of("TLIBA", "TLIBB"), profile.allowedLibraries());
        ApprovedPlan second = assertInstanceOf(PreflightResult.Approved.class, again).plan();
        assertInstanceOf(GatewayResult.NotSentByLibraryPolicy.class, g.execute(second, 0));
        assertEquals(1, spy.executeCalls(), "só se enviou a enumeración");
    }
}
