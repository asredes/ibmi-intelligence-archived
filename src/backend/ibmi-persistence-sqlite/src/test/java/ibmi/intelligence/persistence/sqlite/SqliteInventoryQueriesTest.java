package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Consultas de inventario en SQL: coinciden co dominio e devolven sempre a cobertura do ámbito. */
class SqliteInventoryQueriesTest {
    @TempDir
    Path dir;

    @Test
    void sqlListingsMatchTheDomainAndCarryCoverage() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", Instant.parse("2026-11-27T10:00:00Z"));
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            SqliteInventoryQueries sql = new SqliteInventoryQueries(repo);
            InventoryQuery domain = new InventoryQuery(s.data());

            SqliteInventoryQueries.Listing libs = sql.libraries("snap-1");
            assertEquals(names(domain.libraries()), libs.rows().stream().map(SqliteInventoryQueries.ObjectRow::name).toList());
            assertEquals(List.of("SCOPE_COMPLETE"), libs.coverage().stream().map(SqliteInventoryQueries.CoverageRow::state).toList());

            SqliteInventoryQueries.Listing a = sql.objectsIn("snap-1", "TLIBA");
            assertEquals(names(domain.objectsIn("TLIBA")), a.rows().stream().map(SqliteInventoryQueries.ObjectRow::name).toList());
            assertEquals("SCOPE_COMPLETE", a.coverage().get(0).state());

            SqliteInventoryQueries.Listing b = sql.objectsIn("snap-1", "TLIBB");
            assertEquals(List.of("PGM002"), b.rows().stream().map(SqliteInventoryQueries.ObjectRow::name).toList());
            assertEquals("UNKNOWN", b.rows().get(0).incarnationKind());
            assertEquals("SCOPE_PARTIAL", b.coverage().get(0).state());
            assertTrue(b.coverage().get(0).reason().contains("AUTHORIZATION_WARNING"));

            SqliteInventoryQueries.Listing x = sql.objectsIn("snap-1", "TLIBX");
            assertTrue(x.rows().isEmpty());
            assertEquals("SCOPE_UNAVAILABLE_BY_POLICY", x.coverage().get(0).state());
            assertEquals("ALL", a.coverage().get(0).objectTypes());
            assertEquals(null, libs.coverage().get(0).objectTypes());
        }
    }

    @Test
    void sqlCoverageShowsTheTypesOfARestrictedListing() {
        Snapshot s = TestSnapshots.extended("snap-e", "run-e", Instant.parse("2026-11-27T10:00:00Z"));
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            SqliteInventoryQueries.Listing a = new SqliteInventoryQueries(repo).objectsIn("snap-e", "TLIBA");
            assertEquals("LIST:*PGM", a.coverage().get(0).objectTypes());
            assertEquals("SCOPE_COMPLETE", a.coverage().get(0).state());
        }
    }

    private static List<String> names(List<ObjectObservation> obs) {
        return obs.stream().map(o -> o.key().name()).toList();
    }
}
