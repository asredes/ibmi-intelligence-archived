package ibmi.intelligence.domain.evidence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.system.SystemId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** INV-EV-1, INV-EV-2, INV-EV-6 e PD-7 a nivel de entidade. As que requiren o snapshot están en SnapshotInvariantsTest. */
class EvidenceInvariantsTest {
    private static final SystemId SYS = new SystemId("SYN-TEST-01");
    private static final HashValue H = Sha256.of(new byte[] {1, 2, 3});
    private static final ProducedBy BY = new ProducedBy("p", null, "1");
    private static final Instant WHEN = Instant.parse("2026-11-01T09:00:00Z");

    private static Evidence raw(EvidenceKind kind, Preservation p, HashValue h, EvidenceLocator loc, String text) {
        return new Evidence(null, SYS, kind, p, h, loc, BY, List.of(), text, null, null);
    }

    @Test
    void invEv1NonDeclaredEvidenceMustReferenceAnArtifact() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> raw(
                EvidenceKind.CATALOG_ROW, Preservation.PRIMARY_PRESERVED, null, EvidenceLocator.row(1, 0, List.of()), null));
        assertEquals("INV-EV-1", e.invariant());
    }

    @Test
    void invEv1DeclaredOnlyForHumanDeclarationAndWithoutArtifact() {
        assertThrows(InvariantViolationException.class, () -> raw(EvidenceKind.CATALOG_ROW,
                Preservation.DECLARED, null, EvidenceLocator.row(1, 0, List.of()), null));
        assertThrows(InvariantViolationException.class, () -> new Evidence(null, SYS, EvidenceKind.HUMAN_DECLARATION,
                Preservation.DECLARED, H, EvidenceLocator.NONE, BY, List.of(), "x", "P", WHEN));
        Evidence ok = Evidence.humanDeclaration(SYS, "declaración", "P", WHEN, BY);
        assertEquals(Preservation.DECLARED, ok.preservation());
    }

    @Test
    void humanDeclarationIsNeverPrimaryPreserved() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> new Evidence(null, SYS,
                EvidenceKind.HUMAN_DECLARATION, Preservation.PRIMARY_PRESERVED, H, EvidenceLocator.NONE, BY,
                List.of(), "x", "P", WHEN));
        assertEquals("INV-EV-2", e.invariant());
    }

    @Test
    void pd7DeclarationRequiresDeclarantAndDate() {
        assertEquals("PD-7", assertThrows(InvariantViolationException.class,
                () -> Evidence.humanDeclaration(SYS, "x", null, WHEN, BY)).invariant());
        assertEquals("PD-7", assertThrows(InvariantViolationException.class,
                () -> Evidence.humanDeclaration(SYS, "x", " ", WHEN, BY)).invariant());
        assertEquals("PD-7", assertThrows(InvariantViolationException.class,
                () -> Evidence.humanDeclaration(SYS, "x", "P", null, BY)).invariant());
        assertEquals("PD-7", assertThrows(InvariantViolationException.class, () -> new Evidence(null, SYS,
                EvidenceKind.CATALOG_ROW, Preservation.PRIMARY_PRESERVED, H, EvidenceLocator.row(1, 0, List.of()), BY,
                List.of(), null, "P", WHEN)).invariant());
    }

    @Test
    void e11DeclarationsByDifferentPeopleOrDatesAreNotMerged() {
        Evidence a = Evidence.humanDeclaration(SYS, "a identidade é X", "PERSOA-A", WHEN, BY);
        Evidence b = Evidence.humanDeclaration(SYS, "a identidade é X", "PERSOA-B", WHEN, BY);
        Evidence c = Evidence.humanDeclaration(SYS, "a identidade é X", "PERSOA-A", WHEN.plusSeconds(60), BY);
        Evidence same = Evidence.humanDeclaration(SYS, "a identidade é X", "PERSOA-A", WHEN, BY);
        assertNotEquals(a.id(), b.id());
        assertNotEquals(a.id(), c.id());
        assertEquals(a.id(), same.id());
        assertEquals("PERSOA-A", a.declaredBy());
        assertEquals(WHEN, a.declaredAt());
    }

    @Test
    void invEv6DerivedRequiresSourcesAndVersionedRule() {
        assertThrows(InvariantViolationException.class,
                () -> Evidence.derived(SYS, Preservation.PRIMARY_PRESERVED, H, List.of(), new ProducedBy("n", "R-1", "1")));
        assertThrows(InvariantViolationException.class,
                () -> Evidence.derived(SYS, Preservation.PRIMARY_PRESERVED, H, List.of("ev:x"), BY));
        Evidence d = Evidence.derived(SYS, Preservation.PRIMARY_PRESERVED, H, List.of("ev:x"), new ProducedBy("n", "R-1", "1"));
        assertEquals(List.of("ev:x"), d.derivedFrom());
    }

    @Test
    void identifierIsDerivedFromContentAndCannotBeForged() {
        Evidence a = Evidence.catalogRow(SYS, Preservation.PRIMARY_PRESERVED, H, 1, 0, List.of("C"), BY);
        Evidence b = Evidence.catalogRow(SYS, Preservation.PRIMARY_PRESERVED, H, 1, 0, List.of("C"), BY);
        Evidence c = Evidence.catalogRow(SYS, Preservation.PRIMARY_PRESERVED, H, 1, 1, List.of("C"), BY);
        assertEquals(a.id(), b.id());
        assertNotEquals(a.id(), c.id());
        assertThrows(InvariantViolationException.class, () -> new Evidence("ev:forged", SYS, EvidenceKind.CATALOG_ROW,
                Preservation.PRIMARY_PRESERVED, H, EvidenceLocator.row(1, 0, List.of("C")), BY, List.of(), null, null, null));
    }

    @Test
    void invEv2PreservationIsPartOfIdentitySoItCannotBeElevatedInPlace() {
        Evidence transcribed = Evidence.catalogRow(SYS, Preservation.TRANSCRIBED, H, 1, 0, List.of(), BY);
        Evidence primary = Evidence.catalogRow(SYS, Preservation.PRIMARY_PRESERVED, H, 1, 0, List.of(), BY);
        assertNotEquals(transcribed.id(), primary.id());
        assertEquals(Preservation.TRANSCRIBED, transcribed.preservation());
    }

    @Test
    void locatorMustMatchKind() {
        assertThrows(InvariantViolationException.class, () -> raw(EvidenceKind.CATALOG_ROW,
                Preservation.PRIMARY_PRESERVED, H, EvidenceLocator.step(1), null));
        assertThrows(InvariantViolationException.class, () -> raw(EvidenceKind.COMMAND_OUTPUT,
                Preservation.PRIMARY_PRESERVED, H, EvidenceLocator.row(1, 0, List.of()), null));
    }
}
