package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.provider.CatalogQueryProvider;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.system.ConnectionProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Axudas dos tests de C3. Datos SINTÉTICOS: o conxunto {@code replay-c3} do repositorio e copias temporais del.
 */
final class ReplayFixtures {
    /** Identificador do provedor do perfil sintético do dominio (TestSnapshots). */
    static final String PROVIDER_ID = "replay-test";
    static final String VERSION = "1";
    static final String SET = "replay-c3";

    private ReplayFixtures() {
    }

    /** {@code tests/fixtures/synthetic} do repositorio (o directorio de traballo dos tests é o do módulo). */
    static Path syntheticBase() {
        Path p = Path.of(System.getProperty("user.dir")).resolve("../../../tests/fixtures/synthetic").normalize();
        assertTrue(Files.isDirectory(p.resolve(SET)), "falta o conxunto " + p.resolve(SET));
        return p;
    }

    static RecordingSet repositorySet() {
        return RecordingLoader.load(syntheticBase(), SET);
    }

    static ReplayCatalogQueryProvider provider(RecordingSet set) {
        return new ReplayCatalogQueryProvider(set, PROVIDER_ID, VERSION);
    }

    /**
     * Perfil sintético LAB do dominio coas bibliotecas indicadas e o provedor {@value #PROVIDER_ID}. O dominio esixe
     * polo menos unha biblioteca permitida: sen argumentos úsase SYNLIBA.
     */
    static ConnectionProfile profile(String... allowed) {
        return TestSnapshots.profile(allowed.length == 0 ? new String[] {"SYNLIBA"} : allowed);
    }

    /** Copia o conxunto do repositorio a {@code base/name} e devolve o directorio copiado. */
    static Path copySet(Path base, String name) throws IOException {
        Path target = base.resolve(name);
        Files.createDirectories(target);
        try (Stream<Path> s = Files.list(syntheticBase().resolve(SET))) {
            for (Path p : s.toList()) {
                Files.copy(p, target.resolve(p.getFileName().toString()));
            }
        }
        return target;
    }

    /** Crea un conxunto temporal cunha soa gravación de identidade (sobre e contido indicados). */
    static Path singleSet(Path base, String name, String envelopeJson, String payloadName, byte[] payload)
            throws IOException {
        Path dir = base.resolve(name);
        Files.createDirectories(dir);
        if (payloadName != null) {
            Files.write(dir.resolve(payloadName), payload);
        }
        Files.writeString(dir.resolve("sysid.rec.json"), envelopeJson);
        return dir;
    }

    /** Sobre válido da gravación de identidade {@code sysid}, co hash real do contido indicado. */
    static String sysidEnvelope(String payloadName, byte[] payload) {
        return "{\"format\":\"REPLAY-REC-V1\",\"recordingId\":\"sysid\",\"origin\":\"SYNTHETIC\","
                + "\"assumptions\":[{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"}],"
                + "\"operation\":\"CATALOG.SYSTEM_IDENTITY/1\",\"parameters\":{},\"channel\":\"REPLAY\","
                + "\"sentText\":\"SINTÉTICO\",\"outcome\":\"RESPONDED\",\"payload\":{\"file\":\"" + payloadName
                + "\",\"mediaType\":\"application/json\",\"sha256\":\"" + Sha256.of(payload) + "\"}}";
    }

    static byte[] result(String columnsAndRows) {
        return ("{\"format\":\"SYN-RESULT-V1\"," + columnsAndRows
                + ",\"sqlState\":\"00000\",\"sqlCode\":\"0\",\"warnings\":[],\"errors\":[]}")
                .getBytes(StandardCharsets.UTF_8);
    }

    static final byte[] SIMPLE_RESULT = result("\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[\"x\"]]");

    /** Decorador de test que conta as chamadas a execute do provedor real. */
    static final class CountingProvider implements CatalogQueryProvider {
        final CatalogQueryProvider delegate;
        final List<String> executed = new ArrayList<>();

        CountingProvider(CatalogQueryProvider delegate) {
            this.delegate = delegate;
        }

        @Override
        public ProviderManifest manifest() {
            return delegate.manifest();
        }

        @Override
        public ProviderResponse execute(OperationAllowlist.AuthorizedOperation operation) {
            executed.add(operation.operation().kind().id() + " " + operation.operation().parameters());
            return delegate.execute(operation);
        }
    }
}
