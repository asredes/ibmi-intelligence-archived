package ibmi.intelligence.domain.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.common.InvariantViolationException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Regras de A1.2.2 con identidades sintéticas (B9.1), incluída a modificación G-3/PD-1 da Etapa B′. */
class IdentityGuardTest {
    private static final SystemId SYS = new SystemId("SYN-TEST-01");

    private static ExpectedIdentity expected() {
        return new ExpectedIdentity(SYS, List.of(
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "TSTSYS"),
                new ExpectedIdentifier(IdentifierType.ID_SER, IdentifierRole.MANDATORY, "TSER0001"),
                new ExpectedIdentifier(IdentifierType.ID_HOST, IdentifierRole.INFORMATIVE, "tsthost")), null);
    }

    private static ObservedIdentifier obs(IdentifierType t, String v, String channel) {
        return ObservedIdentifier.observed(t, v, channel, "q", null, List.of());
    }

    private static ObservedIdentifier unavailable(IdentifierType t) {
        return ObservedIdentifier.unavailable(t, "A", "q", null, List.of());
    }

    @Test
    void allRequiredMatchGivesMatch() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"), obs(IdentifierType.ID_SER, "TSER0001", "A"),
                obs(IdentifierType.ID_HOST, "tsthost", "A"))));
        assertEquals(IdentityCheckStatus.MATCH, r.status());
        assertTrue(r.findings().isEmpty());
        assertTrue(r.status().allowsExtraction());
    }

    @Test
    void rule1SameIdentifierDifferentChannelsDifferentValuesStops() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "JDBC"), obs(IdentifierType.ID_SYS, "OTHER", "SSH"),
                obs(IdentifierType.ID_SER, "TSER0001", "JDBC"))));
        assertEquals(IdentityCheckStatus.MISMATCH, r.status());
        assertTrue(r.findings().stream().anyMatch(f -> f.code() == IdentityFinding.Code.CROSS_CHANNEL_DISCREPANCY));
        assertFalse(r.status().allowsExtraction());
    }

    @Test
    void rule2DifferentIdentifierTypesAreNeverComparedForEquality() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"), obs(IdentifierType.ID_SER, "TSER0001", "A"),
                obs(IdentifierType.ID_HOST, "tsthost", "A"), obs(IdentifierType.ID_RDB, "RDBNAME", "A"))));
        assertEquals(IdentityCheckStatus.MATCH, r.status());
    }

    @Test
    void rule6MandatoryValueChangedStops() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"), obs(IdentifierType.ID_SER, "TSER9999", "A"))));
        assertEquals(IdentityCheckStatus.MISMATCH, r.status());
        assertTrue(r.findings().stream().anyMatch(f -> f.code() == IdentityFinding.Code.EXPECTED_VALUE_MISMATCH
                && f.type() == IdentifierType.ID_SER));
    }

    @Test
    void rule5UnavailableMandatoryWeakensWhenAnotherMandatoryIsConfirmed() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"), unavailable(IdentifierType.ID_SER))));
        assertEquals(IdentityCheckStatus.WEAKENED, r.status());
        assertTrue(r.findings().stream().anyMatch(f -> f.code() == IdentityFinding.Code.REQUIRED_IDENTIFIER_UNAVAILABLE));
        assertTrue(r.status().allowsExtraction());
    }

    @Test
    void missingMandatoryWithAnotherConfirmedIsWeakened() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"))));
        assertEquals(IdentityCheckStatus.WEAKENED, r.status());
    }

    @Test
    void e6NothingObservedIsUnconfirmedAndBlocks() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of()));
        assertEquals(IdentityCheckStatus.UNCONFIRMED, r.status());
        assertFalse(r.status().allowsExtraction());
        assertTrue(r.findings().stream().anyMatch(f -> f.code() == IdentityFinding.Code.NO_MANDATORY_CONFIRMED));
    }

    @Test
    void e6cAllMandatoryUnavailableIsUnconfirmed() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                unavailable(IdentifierType.ID_SYS), unavailable(IdentifierType.ID_SER))));
        assertEquals(IdentityCheckStatus.UNCONFIRMED, r.status());
        assertFalse(r.status().allowsExtraction());
    }

    @Test
    void onlyInformativeObservedIsUnconfirmed() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_HOST, "tsthost", "A"))));
        assertEquals(IdentityCheckStatus.UNCONFIRMED, r.status());
    }

    @Test
    void mismatchTakesPrecedenceOverUnconfirmed() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "OTHER", "A"))));
        assertEquals(IdentityCheckStatus.MISMATCH, r.status());
    }

    @Test
    void unavailableIdentifierCannotCarryAValue() {
        assertThrows(InvariantViolationException.class, () -> new ObservedIdentifier(IdentifierType.ID_SER,
                IdentifierAvailability.UNAVAILABLE, "X", "A", "q", null, List.of()));
        assertThrows(InvariantViolationException.class, () -> new ObservedIdentifier(IdentifierType.ID_SER,
                IdentifierAvailability.OBSERVED, null, "A", "q", null, List.of()));
    }

    @Test
    void informativeDifferenceIsRecordedButDoesNotStop() {
        IdentityCheckResult r = IdentityGuard.check(expected(), new ObservedSystemIdentity(List.of(
                obs(IdentifierType.ID_SYS, "TSTSYS", "A"), obs(IdentifierType.ID_SER, "TSER0001", "A"),
                obs(IdentifierType.ID_HOST, "otherhost", "A"))));
        assertEquals(IdentityCheckStatus.MATCH, r.status());
        assertTrue(r.findings().stream().anyMatch(f -> f.code() == IdentityFinding.Code.INFORMATIVE_VALUE_DIFFERS));
    }

    @Test
    void rule4SeparationRequiresDifferentIdSys() {
        ExpectedIdentity a = expected();
        ExpectedIdentity b = new ExpectedIdentity(new SystemId("SYN-TEST-02"), List.of(
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "TSTSYS"),
                new ExpectedIdentifier(IdentifierType.ID_SER, IdentifierRole.MANDATORY, "TSER0002")), null);
        assertEquals(IdentityGuard.SeparationResult.HUMAN_DECISION_REQUIRED, IdentityGuard.checkSeparation(a, b));
        ExpectedIdentity c = new ExpectedIdentity(new SystemId("SYN-TEST-02"), List.of(
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "OTHSYS")), null);
        assertEquals(IdentityGuard.SeparationResult.DISTINCT, IdentityGuard.checkSeparation(a, c));
    }

    @Test
    void pd2MissingIdSysInEitherProfileRequiresHumanDecision() {
        ExpectedIdentity withoutSys = new ExpectedIdentity(new SystemId("SYN-TEST-02"), List.of(
                new ExpectedIdentifier(IdentifierType.ID_SER, IdentifierRole.MANDATORY, "TSER0002")), null);
        assertEquals(IdentityGuard.SeparationResult.HUMAN_DECISION_REQUIRED,
                IdentityGuard.checkSeparation(expected(), withoutSys));
        assertEquals(IdentityGuard.SeparationResult.HUMAN_DECISION_REQUIRED,
                IdentityGuard.checkSeparation(withoutSys, expected()));
    }

    @Test
    void expectedIdentityNeedsAMandatoryAndNoDuplicates() {
        assertThrows(InvariantViolationException.class, () -> new ExpectedIdentity(SYS, List.of(
                new ExpectedIdentifier(IdentifierType.ID_HOST, IdentifierRole.INFORMATIVE, "h")), null));
        assertThrows(InvariantViolationException.class, () -> new ExpectedIdentity(SYS, List.of(
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "A"),
                new ExpectedIdentifier(IdentifierType.ID_SYS, IdentifierRole.MANDATORY, "B")), null));
    }

    @Test
    void systemIdIsLogicalAndValidated() {
        assertThrows(InvariantViolationException.class, () -> new SystemId("lower"));
        assertThrows(InvariantViolationException.class, () -> new SystemId(""));
        assertEquals("SYN-1", new SystemId("SYN-1").value());
    }

    @Test
    void pd9CapabilityCannotBeUnavailableByPolicyWithoutAFormalPolicy() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> new Capability(
                "CATALOG.X", CapabilityState.UNAVAILABLE_BY_POLICY, null, List.of(), List.of()));
        assertEquals("PD-9", e.invariant());
    }
}
