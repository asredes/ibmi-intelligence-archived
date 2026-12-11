package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * D1 (C5c): o modelo por defecto do builder é I1-B3; I1-B2 só se constrúe explicitamente e o seu contido histórico
 * non cambia. DATOS SINTÉTICOS.
 */
class ContentModelDefaultTest {
    @Test
    void theDefaultBuilderProducesI1B3() {
        Snapshot s = TestSnapshots.standardBuilder("snap-d", "run-d", CanonicalContentGoldenTest.T, ContentModel.I1_B3)
                .build();
        assertEquals(ContentModel.I1_B3, s.data().contentModel());
        // O construtor sen modelo dá o mesmo modelo e o mesmo contido que pedir I1-B3 explicitamente.
        SnapshotBuilder implicit = new SnapshotBuilder("snap-d");
        SnapshotBuilder explicit = new SnapshotBuilder("snap-d", ContentModel.I1_B3);
        for (SnapshotBuilder b : java.util.List.of(implicit, explicit)) {
            // Sen identidade observada o resultado é UNCONFIRMED: B2.2-2 esixe a execución ABORTED.
            b.run(TestSnapshots.run("run-d", CanonicalContentGoldenTest.T,
                            ibmi.intelligence.domain.extraction.RunState.ABORTED))
                    .profile(TestSnapshots.profile()).assumption(TestSnapshots.ASSUMPTION)
                    .evidence(TestSnapshots.declaration());
        }
        Snapshot a = implicit.build();
        Snapshot e = explicit.build();
        assertEquals(ContentModel.I1_B3, a.data().contentModel());
        assertEquals(e.contentHash(), a.contentHash());
    }

    @Test
    void theHistoricalFixturesAreStillI1B2AndKeepTheirGolden() throws Exception {
        assertEquals(ContentModel.I1_B2, TestSnapshots.standard("snap-1", "run-1", CanonicalContentGoldenTest.T)
                .data().contentModel());
        assertEquals(ContentModel.I1_B2, TestSnapshots.extended("snap-e", "run-e", CanonicalContentGoldenTest.T)
                .data().contentModel());
        assertEquals(ContentModel.I1_B2, TestSnapshots.abortedUnconfirmed("snap-u", "run-u", CanonicalContentGoldenTest.T)
                .data().contentModel());
        String golden = Files.readString(java.nio.file.Path.of(System.getProperty("user.dir"))
                .resolve("../../../tests/golden/stage-b/domain-fixture.content.json").normalize(), StandardCharsets.UTF_8);
        assertEquals(golden, SnapshotCanonicalForm.contentJson(
                TestSnapshots.standard("snap-1", "run-1", CanonicalContentGoldenTest.T).data()));
        // O construtor de SnapshotData sen modelo (o que usa a carga de I1-B2) segue creando I1-B2.
        SnapshotData d = TestSnapshots.standard("snap-1", "run-1", CanonicalContentGoldenTest.T).data();
        SnapshotData legacy = new SnapshotData(d.snapshotId(), d.run(), d.profile(), d.observedIdentity(),
                d.identityCheck(), d.systemProfile(), d.capabilities(), d.steps(), d.artifacts(), d.evidence(),
                d.coverage(), d.observations(), d.diagnostics(), d.assumptions());
        assertEquals(ContentModel.I1_B2, legacy.contentModel());
    }

    @Test
    void theI1B3FixturesAreExplicit() {
        assertEquals(ContentModel.I1_B3, C5bSnapshots.interrupted("snap-i", "run-i", CanonicalContentGoldenTest.T)
                .data().contentModel());
    }

    @Test
    void modelsAreFoundByTheirLiteralIdOnly() {
        assertEquals(Optional.of(ContentModel.I1_B2), ContentModel.fromId("I1-B2"));
        assertEquals(Optional.of(ContentModel.I1_B3), ContentModel.fromId("I1-B3"));
        assertTrue(ContentModel.fromId("I1-B1").isEmpty(), "I1-B1 non se coñece: non se reinterpreta");
        assertTrue(ContentModel.fromId("i1-b3").isEmpty());
        assertTrue(ContentModel.fromId(null).isEmpty());
    }
}
