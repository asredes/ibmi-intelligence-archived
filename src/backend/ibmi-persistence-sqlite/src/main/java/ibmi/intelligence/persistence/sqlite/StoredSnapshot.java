package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.snapshot.SnapshotData;

/**
 * Contido reconstruído desde SQLite (xa validado polas invariantes do dominio) e os hashes tal como están gardados.
 * Os hashes aínda non se compararon: {@link ibmi.intelligence.domain.snapshot.Snapshot} faino ao construírse.
 */
public record StoredSnapshot(SnapshotData data, HashValue storedContentHash, String storedManifestJson,
                             HashValue storedManifestHash, String state) {
}
