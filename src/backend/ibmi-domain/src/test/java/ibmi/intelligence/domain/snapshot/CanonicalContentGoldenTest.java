package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ibmi.intelligence.domain.TestSnapshots;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Golden da forma CANON-V1 (modelo I1-B2) e do manifesto MANIFEST-V1 dos fixtures de dominio (datos sintéticos).
 *
 * <p>Os ficheiros de {@code tests/golden/stage-b/} e os hashes esperados comprobáronse fóra do código Java con
 * {@code node scripts/canon-v1-independent.js verify-content <contido>} e {@code ... file <manifesto> MANIFEST-V1}.
 * {@link NodeIndependentCanonTest} repite esa comprobación en cada execución da suite.
 * Se o modelo cambia intencionadamente, hai que rexenerar os golden e repetir a comprobación independente.
 *
 * <p>Cobertura dos casos: o fixture estándar (completo, aviso de autorización, NULL, política, agregado), o ampliado
 * (UNAVAILABLE, paso fallido, sen perfil do sistema, listaxe só de *PGM, COLUMN_ABSENT, TRANSCRIBED, UNAUTHORIZED,
 * PRIOR_FAILURE, CAPABILITY_UNAVAILABLE, agregado parcial) e o de identidade non confirmada (RUN_ABORTED).
 */
class CanonicalContentGoldenTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    static Stream<Arguments> fixtures() {
        return Stream.of(
                Arguments.of("domain-fixture", (BiFunction<String, String, Snapshot>) (s, r) -> TestSnapshots.standard(s, r, T),
                        "snap-1", "run-1",
                        "sha256:c912debc94550207d296dbd26e43d28a6c5e2a547b8be25887a31393fd5209ca",
                        "sha256:ffe71956fbddfc0db7376fe6253b9f87500c950de016d84ba169ca1774568828"),
                Arguments.of("domain-fixture-extended", (BiFunction<String, String, Snapshot>) (s, r) -> TestSnapshots.extended(s, r, T),
                        "snap-e", "run-e",
                        "sha256:1eec94b2d962b9165cf4b5b5f7d38caf7ef6b019097bf214a5b9375540327d0c",
                        "sha256:97454b9f29e71e0e2f3e9baf08eb28a3759804ea1508ede3ba4c701a3fad6f05"),
                Arguments.of("domain-fixture-unconfirmed", (BiFunction<String, String, Snapshot>) (s, r) -> TestSnapshots.abortedUnconfirmed(s, r, T),
                        "snap-u", "run-u",
                        "sha256:ea8cd1fe4dfcdfbac633d285bfacd770617ebcaea71666a398e17ea738938136",
                        "sha256:b067f7589743abab9b0f921c68ec7f0326264ca0aad31b9ea0d75dd6398ddf01"));
    }

    static Path golden(String name) {
        return Path.of(System.getProperty("user.dir")).resolve("../../../tests/golden/stage-b/" + name).normalize();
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
}
