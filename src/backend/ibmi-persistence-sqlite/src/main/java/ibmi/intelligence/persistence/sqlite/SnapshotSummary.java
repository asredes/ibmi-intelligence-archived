package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.common.DataOrigin;

/** Resumo dun snapshot gardado, para listaxes. {@code contentModel} indica con que modelo de contido se gardou. */
public record SnapshotSummary(String snapshotId, String runId, String systemId, String profileId, DataOrigin dataOrigin,
                              String contentModel, String runState, String identityStatus, String startedAt,
                              String contentHash, String manifestHash) {
}
