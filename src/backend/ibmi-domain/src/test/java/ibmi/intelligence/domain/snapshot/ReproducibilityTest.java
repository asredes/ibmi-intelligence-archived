package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import ibmi.intelligence.domain.TestSnapshots;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * D-4: dúas execucións equivalentes (mesmos datos, outros identificadores e outro reloxo) teñen o mesmo
 * content_hash e distinto manifest_hash. Igualdade de contido non é identidade de execución.
 */
class ReproducibilityTest {

    @Test
    void equivalentRunsShareContentHashButNotManifestHash() {
        Snapshot first = TestSnapshots.standard("snap-A", "run-A", Instant.parse("2026-11-27T10:00:00Z"));
        Snapshot second = TestSnapshots.standard("snap-B", "run-B", Instant.parse("2026-11-28T18:30:00Z"));

        assertEquals(first.contentHash(), second.contentHash());
        assertEquals(SnapshotCanonicalForm.contentJson(first.data()), SnapshotCanonicalForm.contentJson(second.data()));
        assertNotEquals(first.manifestHash(), second.manifestHash());
        assertNotEquals(first.data().run().runId(), second.data().run().runId());
        // Os identificadores derivados do contido coinciden entre execucións.
        assertEquals(first.data().evidence(), second.data().evidence());
        assertEquals(first.data().diagnostics(), second.data().diagnostics());
    }

    @Test
    void buildingTheSameRunTwiceIsDeterministic() {
        Instant t = Instant.parse("2026-11-27T10:00:00Z");
        Snapshot a = TestSnapshots.standard("snap-A", "run-A", t);
        Snapshot b = TestSnapshots.standard("snap-A", "run-A", t);
        assertEquals(a.contentHash(), b.contentHash());
        assertEquals(a.manifestJson(), b.manifestJson());
        assertEquals(a.manifestHash(), b.manifestHash());
        assertEquals(a, b);
    }
}
