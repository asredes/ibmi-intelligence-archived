package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.ProfileMode;
import ibmi.intelligence.domain.system.SystemId;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Sesión de extracción (B5.4): perfil, modo, orixe dos datos, versión da ferramenta, provedores, inicio, fin e estado.
 * A identidade observada e os pasos van no {@code Snapshot} desta execución.
 */
public record ExtractionRun(String runId, SystemId systemId, String profileId, ProfileMode mode, DataOrigin dataOrigin,
                            String toolVersion, List<ProviderDescriptor> providers, Instant startedAt, Instant endedAt,
                            RunState state) {
    public ExtractionRun {
        Require.nonBlank(runId, "runId");
        Require.notNull(systemId, "systemId");
        Require.nonBlank(profileId, "profileId");
        Require.notNull(mode, "mode");
        Require.notNull(dataOrigin, "dataOrigin");
        Require.nonBlank(toolVersion, "toolVersion");
        providers = Require.noNullElements(providers, "providers").stream()
                .sorted(Comparator.comparing(ProviderDescriptor::providerId)).toList();
        Require.that(!providers.isEmpty(), "B3.5", "a execución debe declarar o provedor usado");
        Require.notNull(startedAt, "startedAt");
        Require.notNull(endedAt, "endedAt");
        Require.that(!endedAt.isBefore(startedAt), Require.MODEL, "endedAt non pode ser anterior a startedAt");
        Require.notNull(state, "state");
    }
}
