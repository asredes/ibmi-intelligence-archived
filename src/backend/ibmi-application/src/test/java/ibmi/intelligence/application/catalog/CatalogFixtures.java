package ibmi.intelligence.application.catalog;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.policy.AuthorizationContext;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.provider.CatalogQueryProvider;
import ibmi.intelligence.application.catalog.provider.ProviderKind;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.ProfileMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Datos SINTÉTICOS para os tests de C2. O perfil é o do fixture do dominio ({@code replay-test}, LAB, TLIBA e TLIBB).
 * Ningún dato describe un sistema IBM i real.
 */
public final class CatalogFixtures {
    public static final String PROVIDER_ID = "replay-test";
    public static final ResponseOrigin ORIGIN = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING,
            "syn-recording-1", null, List.of(TestSnapshots.ASSUMPTION));

    private CatalogFixtures() {
    }

    public static ConnectionProfile labProfile() {
        return TestSnapshots.profile();
    }

    public static ConnectionProfile profile(ProfileMode mode, String providerId, String... allowed) {
        ConnectionProfile p = TestSnapshots.profile(allowed);
        return new ConnectionProfile(p.profileId(), p.systemId(), p.expectedIdentity(), mode, p.allowedLibraries(),
                providerId);
    }

    public static ProviderManifest manifest() {
        return manifest(PROVIDER_ID, "1", CatalogContract.VERSION, DataOrigin.SYNTHETIC,
                EnumSet.allOf(OperationKind.class));
    }

    public static ProviderManifest manifest(String providerId, String version, String contract, DataOrigin origin,
                                            Set<OperationKind> ops) {
        return new ProviderManifest(new ProviderDescriptor(providerId, version, "REPLAY",
                "SINTÉTICO: reprodución local, sen conexión"), contract, ProviderKind.REPLAY, origin, ops,
                List.of("SINTÉTICO: só gravacións de proba"), null);
    }

    public static AuthorizationContext labContext() {
        return new AuthorizationContext(labProfile(), manifest(), DataOrigin.SYNTHETIC);
    }

    public static RawArtifact bytes(String text) {
        return RawArtifact.of("application/json", text.getBytes(StandardCharsets.UTF_8));
    }

    public static Responded responded(String text, List<String> columns, List<List<Cell>> rows) {
        List<ResultColumn> cols = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            cols.add(new ResultColumn(i, columns.get(i), null));
        }
        return new Responded(bytes(text), ORIGIN, "REPLAY", "SELECT ... (sintético)", "TEST-DECODE-V1", cols, rows,
                "00000", null, List.of(), List.of());
    }

    /** Plan cos catro tipos de operación e unha biblioteca non permitida (TLIBX). */
    public static List<CatalogOperation> fullPlan() {
        return List.of(new ibmi.intelligence.application.catalog.operation.SystemIdentity(),
                new ibmi.intelligence.application.catalog.operation.SystemProfileProbe(), new ListLibraries(),
                new ListObjects("TLIBA", ibmi.intelligence.domain.coverage.ObjectTypeSelection.allTypes()),
                new ListObjects("TLIBX", ibmi.intelligence.domain.coverage.ObjectTypeSelection.allTypes()));
    }

    /** Provedor espía: conta as chamadas e garda os elementos autorizados recibidos. */
    public static final class SpyProvider implements CatalogQueryProvider {
        private final ProviderManifest manifest;
        private final Function<CatalogOperation, ProviderResponse> answer;
        public int manifestCalls;
        public final List<OperationAllowlist.AuthorizedOperation> received = new ArrayList<>();

        public SpyProvider(ProviderManifest manifest, Function<CatalogOperation, ProviderResponse> answer) {
            this.manifest = manifest;
            this.answer = answer;
        }

        public SpyProvider() {
            this(CatalogFixtures.manifest(), op -> responded("{\"synthetic\":true,\"op\":\"" + op.kind().id() + "\"}",
                    List.of("C"), List.of(List.of(Cell.value("x")))));
        }

        @Override
        public ProviderManifest manifest() {
            manifestCalls++;
            return manifest;
        }

        @Override
        public ProviderResponse execute(OperationAllowlist.AuthorizedOperation operation) {
            received.add(operation);
            return answer.apply(operation.operation());
        }

        public int executeCalls() {
            return received.size();
        }
    }
}
