package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.hash.Sha256;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** B5.4 (inmutabilidade, integridade) e D-4 (content_hash e manifest_hash). */
class SnapshotImmutabilityAndHashTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @Test
    void builderIsClosedAfterBuild() {
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-1", "run-1", T);
        b.build();
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> b.assumption(TestSnapshots.ASSUMPTION));
        assertEquals("B5.4-IMMUTABLE", e.invariant());
        assertThrows(InvariantViolationException.class, b::build);
    }

    @Test
    void snapshotCollectionsAreUnmodifiable() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        assertThrows(UnsupportedOperationException.class, () -> s.data().steps().clear());
        assertThrows(UnsupportedOperationException.class, () -> s.data().evidence().clear());
        assertThrows(UnsupportedOperationException.class, () -> s.data().coverage().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> s.data().observations().get(0).attributes().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> s.data().steps().get(0).parameters().put("x", "y"));
    }

    @Test
    void rawArtifactBytesCannotBeChangedFromOutside() {
        byte[] original = "{\"synthetic\":true}".getBytes(StandardCharsets.UTF_8);
        RawArtifact a = RawArtifact.of("application/json", original);
        original[0] = 'X';
        byte[] copy = a.bytes();
        copy[1] = 'Y';
        assertEquals(Sha256.of(a.bytes()), a.hash());
        assertEquals('{', a.bytes()[0]);
    }

    @Test
    void rawArtifactWithWrongHashCannotBeCreated() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> new RawArtifact(Sha256.of(new byte[] {1}), "application/json", new byte[] {2}));
        assertEquals("B5.4-INTEGRITY", e.invariant());
    }

    @Test
    void snapshotWithWrongHashesCannotBeCreated() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        assertThrows(InvariantViolationException.class,
                () -> new Snapshot(s.data(), Sha256.of(new byte[0]), s.manifestJson(), s.manifestHash()));
        assertThrows(InvariantViolationException.class,
                () -> new Snapshot(s.data(), s.contentHash(), s.manifestJson() + " ", s.manifestHash()));
        assertThrows(InvariantViolationException.class,
                () -> new Snapshot(s.data(), s.contentHash(), s.manifestJson(), Sha256.of(new byte[0])));
        Snapshot same = new Snapshot(s.data(), s.contentHash(), s.manifestJson(), s.manifestHash());
        assertEquals(s, same);
    }

    @Test
    void manifestContainsContentHashAndExecutionIdentity() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        assertTrue(s.manifestJson().contains("\"contentHash\":\"" + s.contentHash() + "\""));
        assertTrue(s.manifestJson().contains("\"runId\":\"run-1\""));
        assertTrue(s.manifestJson().contains("\"snapshotId\":\"snap-1\""));
        assertEquals(SnapshotCanonicalForm.manifestHash(s.manifestJson()), s.manifestHash());
        assertEquals(Sha256.ofLabelled("MANIFEST-V1", s.manifestJson().getBytes(StandardCharsets.UTF_8)), s.manifestHash());
    }

    @Test
    void contentJsonReplacesVolatileFieldsWithMarker() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        String json = SnapshotCanonicalForm.contentJson(s.data());
        assertTrue(json.contains("\"runId\":\"<volatile>\""));
        assertTrue(!json.contains("run-1") && !json.contains("snap-1"));
        assertTrue(!json.contains("2026-11-27T10:00"));
        assertArrayEquals(json.getBytes(StandardCharsets.UTF_8),
                ibmi.intelligence.domain.canonical.CanonicalJson.writeUtf8(SnapshotCanonicalForm.content(s.data())));
    }

    @Test
    void changingAnyContentChangesTheContentHash() {
        Snapshot a = TestSnapshots.standard("snap-1", "run-1", T);
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-1", "run-1", T);
        b.assumption(new Assumption("PV-TEST-02", "SINTÉTICO: suposto adicional"));
        Snapshot c = b.build();
        assertNotEquals(a.contentHash(), c.contentHash());
    }
}
