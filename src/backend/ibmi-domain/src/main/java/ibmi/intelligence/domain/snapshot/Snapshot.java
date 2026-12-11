package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.HashValue;

/**
 * Snapshot finalizado e inmutable (B5.4): contido validado + content_hash + manifesto con manifest_hash (D-4).
 * O construtor recalcula os dous hashes e rexeita calquera instancia cuxos hashes non correspondan ao contido.
 * Unha corrección é unha nova ExtractionRun, nunca unha modificación.
 */
public record Snapshot(SnapshotData data, HashValue contentHash, String manifestJson, HashValue manifestHash) {
    public Snapshot {
        Require.notNull(data, "data");
        Require.notNull(contentHash, "contentHash");
        Require.notNull(manifestJson, "manifestJson");
        Require.notNull(manifestHash, "manifestHash");
        HashValue computedContent = SnapshotCanonicalForm.contentHash(data);
        if (!computedContent.equals(contentHash)) {
            throw new InvariantViolationException("B5.4-INTEGRITY",
                    "content_hash non corresponde ao contido: gardado " + contentHash + ", calculado " + computedContent);
        }
        String computedManifest = SnapshotCanonicalForm.manifestJson(data, computedContent);
        if (!computedManifest.equals(manifestJson)) {
            throw new InvariantViolationException("B5.4-INTEGRITY", "o manifesto non corresponde ao snapshot");
        }
        HashValue computedManifestHash = SnapshotCanonicalForm.manifestHash(computedManifest);
        if (!computedManifestHash.equals(manifestHash)) {
            throw new InvariantViolationException("B5.4-INTEGRITY",
                    "manifest_hash non corresponde ao manifesto: gardado " + manifestHash + ", calculado " + computedManifestHash);
        }
    }

    /** Sela un contido validado calculando os seus hashes. */
    public static Snapshot seal(SnapshotData data) {
        HashValue content = SnapshotCanonicalForm.contentHash(data);
        String manifest = SnapshotCanonicalForm.manifestJson(data, content);
        return new Snapshot(data, content, manifest, SnapshotCanonicalForm.manifestHash(manifest));
    }

    public String snapshotId() {
        return data.snapshotId();
    }
}
