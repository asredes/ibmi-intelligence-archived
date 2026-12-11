package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Golden da forma CANON-V1 e do manifesto MANIFEST-V1 do modelo I1-B3 (C5b, datos sintéticos).
 *
 * <p>Os ficheiros de {@code tests/golden/stage-c5b/} e os hashes esperados comprobáronse fóra do código Java con
 * {@code node scripts/canon-v1-independent.js verify-content <contido>} e {@code ... file <manifesto> MANIFEST-V1};
 * {@link C5bNodeIndependentCanonTest} repite esa comprobación en cada execución. Os golden I1-B2
 * ({@code tests/golden/stage-b/}) non cambian: compróbaos {@link CanonicalContentGoldenTest}.
 */
class C5bCanonicalGoldenTest {
    static Stream<Arguments> fixtures() {
        return Stream.of(
                Arguments.of("c5b-delivery", (BiFunction<String, String, Snapshot>) (s, r) ->
                                C5bSnapshots.delivery(s, r, CanonicalContentGoldenTest.T), "snap-c5b-d", "run-c5b-d",
                        "sha256:59d34631c26a38ec3cf61532c0d8052b1c92e7556cff76abfd27a5c09a2ed361",
                        "sha256:7dbc42c073c742cd4b374e663b8b7521343701d6953b587d87580ffb46069a8e"),
                Arguments.of("c5b-interrupted", (BiFunction<String, String, Snapshot>) (s, r) ->
                                C5bSnapshots.interrupted(s, r, CanonicalContentGoldenTest.T), "snap-c5b-i", "run-c5b-i",
                        "sha256:f5bb98ffdffda387f8d8e487b948cf761dd7497d506f11bc3fe69c64adf6e4e3",
                        "sha256:65bceade77d3df9cabd7dfc4c60c49b51c37541c729babebd6bfe458cd5aef81"),
                Arguments.of("c5b-not-preserved", (BiFunction<String, String, Snapshot>) (s, r) ->
                                C5bSnapshots.notPreserved(s, r, CanonicalContentGoldenTest.T), "snap-c5b-n", "run-c5b-n",
                        "sha256:2d61d57e2efe422bdc9868be492da233fbce7538776aa5c52db3d6a34132b568",
                        "sha256:8618ea719c2c92a19315c11fde84876eee0fd8c59238c8699434853603ce10e4"));
    }

    static Path golden(String name) {
        return Path.of(System.getProperty("user.dir")).resolve("../../../tests/golden/stage-c5b/" + name).normalize();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void contentAndManifestMatchGoldenAndIndependentHashes(String name, BiFunction<String, String, Snapshot> f,
                                                           String snapshotId, String runId, String contentHash,
                                                           String manifestHash) throws IOException {
        Snapshot s = f.apply(snapshotId, runId);
        assertEquals(Files.readString(golden(name + ".content.json"), StandardCharsets.UTF_8),
                SnapshotCanonicalForm.contentJson(s.data()));
        assertEquals(Files.readString(golden(name + ".manifest.json"), StandardCharsets.UTF_8), s.manifestJson());
        assertEquals(contentHash, s.contentHash().toString());
        assertEquals(manifestHash, s.manifestHash().toString());
    }

    @Test
    void theSameContentInI1B2AndI1B3HasDifferentHashesAndOnlyB3HasTheNewFields() {
        Snapshot b2 = TestSnapshots.standardBuilder("snap-1", "run-1", CanonicalContentGoldenTest.T).build();
        Snapshot b3 = TestSnapshots.standardBuilder("snap-1", "run-1", CanonicalContentGoldenTest.T, ContentModel.I1_B3)
                .build();
        // Os hashes de modelos distintos non se comparan: nunca coinciden porque o modelo forma parte do contido.
        assertNotEquals(b2.contentHash(), b3.contentHash());
        String j2 = SnapshotCanonicalForm.contentJson(b2.data());
        String j3 = SnapshotCanonicalForm.contentJson(b3.data());
        assertTrue(j2.contains("\"contentModel\":\"I1-B2\"") && !j2.contains("deliveryReport")
                && !j2.contains("\"interruption\""));
        assertTrue(j3.contains("\"contentModel\":\"I1-B3\"") && j3.contains("\"deliveryReport\":\"SENT\"")
                && j3.contains("\"interruption\":null"));
        assertTrue(b3.manifestJson().contains("\"contentModel\":\"I1-B3\""));
    }
}
