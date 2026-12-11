package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;

/**
 * Grupo PTF observado (B5.1, SystemProfile). Os valores gárdanse literais, sen interpretar.
 *
 * @param groupId identificador do grupo (por exemplo SF99950)
 * @param levelRaw nivel tal como se observou
 * @param statusRaw estado tal como se observou; opcional
 */
public record PtfGroupObservation(String groupId, String levelRaw, String statusRaw) {
    public PtfGroupObservation {
        Require.nonBlank(groupId, "groupId");
        Require.notNull(levelRaw, "levelRaw");
    }
}
