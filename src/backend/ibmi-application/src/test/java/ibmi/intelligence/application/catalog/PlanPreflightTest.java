package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.PROVIDER_ID;
import static ibmi.intelligence.application.catalog.CatalogFixtures.fullPlan;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labContext;
import static ibmi.intelligence.application.catalog.CatalogFixtures.manifest;
import static ibmi.intelligence.application.catalog.CatalogFixtures.profile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.policy.AuthorizationContext;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.PlanPreflight;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.system.ProfileMode;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** C2-D8: o plan valídase enteiro antes de calquera chamada ao provedor, sen efectos secundarios. */
class PlanPreflightTest {
    private final OperationAllowlist allowlist = new OperationAllowlist();

    @Test
    void validPlanIsApprovedWithAllDecisionsInOrderAndNoTokensIssued() {
        PreflightResult r = PlanPreflight.check(allowlist, fullPlan(), labContext());
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class, r);
        assertEquals(5, a.decisions().size());
        for (int i = 0; i < 4; i++) {
            assertInstanceOf(AuthorizationDecision.Permitted.class, a.decisions().get(i));
            assertEquals(fullPlan().get(i), a.decisions().get(i).operation());
        }
        assertInstanceOf(AuthorizationDecision.LibraryNotAllowed.class, a.decisions().get(4));
        for (int i = 0; i < a.plan().size(); i++) {
            assertFalse(a.plan().issued(i), "o preflight non emite elementos autorizados");
        }
        assertEquals(labContext(), a.plan().context());
        assertThrows(UnsupportedOperationException.class, () -> a.decisions().clear());
    }

    @Test
    void oneRejectionRejectsTheWholePlanAndAllDecisionsAreKept() {
        List<CatalogOperation> plan = new ArrayList<>(fullPlan());
        plan.add(new ListObjects("", ObjectTypeSelection.allTypes()));
        plan.add(new ListObjects("TLIBA", ObjectTypeSelection.of("*P\u0000")));
        PreflightResult.PlanRejected r = assertInstanceOf(PreflightResult.PlanRejected.class,
                PlanPreflight.check(allowlist, plan, labContext()));
        assertEquals(7, r.decisions().size(), "consérvanse as permitidas, as de biblioteca e os rexeitamentos");
        assertEquals(2, r.rejections().size());
        assertInstanceOf(AuthorizationDecision.Permitted.class, r.decisions().get(0));
        assertInstanceOf(AuthorizationDecision.LibraryNotAllowed.class, r.decisions().get(4));
        assertInstanceOf(AuthorizationDecision.Rejected.class, r.decisions().get(5));
        assertInstanceOf(AuthorizationDecision.Rejected.class, r.decisions().get(6));
    }

    @Test
    void strictPlanIsRejectedEntirely() {
        AuthorizationContext strict = new AuthorizationContext(profile(ProfileMode.STRICT_READ_ONLY, PROVIDER_ID,
                "TLIBA", "TLIBB"), manifest(), DataOrigin.SYNTHETIC);
        PreflightResult.PlanRejected r = assertInstanceOf(PreflightResult.PlanRejected.class,
                PlanPreflight.check(allowlist, fullPlan(), strict));
        // TLIBX tamén é rexeitamento de modo: a biblioteca só se avalía se todo o demais é válido.
        assertEquals(5, r.rejections().size());
    }

    @Test
    void libraryNotAllowedAloneDoesNotRejectThePlan() {
        PreflightResult r = PlanPreflight.check(allowlist, List.of(new ListLibraries(),
                new ListObjects("TLIBX", ObjectTypeSelection.allTypes())), labContext());
        assertInstanceOf(PreflightResult.Approved.class, r);
    }

    @Test
    void emptyOrNullPlansCannotBeChecked() {
        assertThrows(InvariantViolationException.class, () -> PlanPreflight.check(allowlist, List.of(), labContext()));
        List<CatalogOperation> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(InvariantViolationException.class, () -> PlanPreflight.check(allowlist, withNull, labContext()));
        assertThrows(InvariantViolationException.class, () -> PlanPreflight.check(allowlist, fullPlan(), null));
    }

    @Test
    void preflightThroughTheGatewayMakesNoProviderCalls() {
        CatalogFixtures.SpyProvider spy = new CatalogFixtures.SpyProvider();
        CatalogGateway gateway = new CatalogGateway(allowlist, spy, Clock.systemUTC());
        assertEquals(1, spy.manifestCalls, "o manifesto lese unha vez, ao construír o gateway");
        gateway.preflight(fullPlan(), CatalogFixtures.labProfile(), DataOrigin.SYNTHETIC);
        gateway.preflight(fullPlan(), profile(ProfileMode.STRICT_READ_ONLY, PROVIDER_ID, "TLIBA"),
                DataOrigin.SYNTHETIC);
        assertEquals(1, spy.manifestCalls);
        assertEquals(0, spy.executeCalls());
    }

    @Test
    void rejectedPlanRequiresARejection() {
        assertThrows(InvariantViolationException.class, () -> new PreflightResult.PlanRejected(List.of(
                new AuthorizationDecision.Permitted(new ListLibraries(),
                        ibmi.intelligence.application.catalog.policy.ModePolicy.classification(
                                ibmi.intelligence.application.catalog.operation.OperationKind.LIST_LIBRARIES),
                        OperationAllowlist.VERSION))));
    }
}
