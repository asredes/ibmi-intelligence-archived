package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.CatalogGateway;
import ibmi.intelligence.application.catalog.GatewayResult;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.ProfileMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Separación entre carga, preflight e execución (§B.4). Ler as gravacións ao iniciar non é executar ningunha consulta;
 * a garantía esencial é que unha operación rexeitada no preflight, ou excluída pola política de bibliotecas, non
 * chega nunca a {@code execute} do provedor.
 */
class LoadPreflightExecutionTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
    private static final ListObjects SYNLIBX = new ListObjects("SYNLIBX", ObjectTypeSelection.allTypes());

    @TempDir
    Path tmp;

    private static ReplayFixtures.CountingProvider counting() {
        return new ReplayFixtures.CountingProvider(ReplayFixtures.provider(ReplayFixtures.repositorySet()));
    }

    @Test
    void aPlanRejectedInPreflightNeverReachesTheProvider() {
        ReplayFixtures.CountingProvider p = counting();
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), p, CLOCK);
        ConnectionProfile lab = ReplayFixtures.profile("SYNLIBA");
        ConnectionProfile strict = new ConnectionProfile(lab.profileId(), lab.systemId(), lab.expectedIdentity(),
                ProfileMode.STRICT_READ_ONLY, lab.allowedLibraries(), lab.providerId());
        // STRICT_READ_ONLY non permite ningunha das catro operacións (C2): o plan rexéitase enteiro.
        assertInstanceOf(PreflightResult.PlanRejected.class,
                gateway.preflight(List.of(new SystemIdentity(), SYNLIBX), strict, DataOrigin.SYNTHETIC));
        // Orixe de execución distinta da declarada polo provedor: incompatibilidade de configuración.
        assertInstanceOf(PreflightResult.PlanRejected.class,
                gateway.preflight(List.of(new SystemIdentity()), lab, DataOrigin.REAL));
        assertEquals(List.of(), p.executed);
    }

    @Test
    void aLibraryExcludedByPolicyIsNeverSentEvenIfItsRecordingWasLoaded() {
        ReplayFixtures.CountingProvider p = counting();
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), p, CLOCK);
        List<CatalogOperation> plan = List.of(new SystemIdentity(), SYNLIBX);
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                gateway.preflight(plan, ReplayFixtures.profile("SYNLIBA"), DataOrigin.SYNTHETIC));
        assertInstanceOf(GatewayResult.Sent.class, gateway.execute(a.plan(), 0));
        assertInstanceOf(GatewayResult.NotSentByLibraryPolicy.class, gateway.execute(a.plan(), 1));
        assertEquals(List.of("CATALOG.SYSTEM_IDENTITY/1 {}"), p.executed);
    }

    @Test
    void theSameRecordingIsServedWhenAnotherPlanAllowsTheLibrary() {
        // Demostra que o que impide servir SYNLIBX no test anterior é a autorización, non a falta de gravación.
        ReplayFixtures.CountingProvider p = counting();
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), p, CLOCK);
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                gateway.preflight(List.of(SYNLIBX), ReplayFixtures.profile("SYNLIBX"), DataOrigin.SYNTHETIC));
        GatewayResult.Sent s = assertInstanceOf(GatewayResult.Sent.class, gateway.execute(a.plan(), 0));
        assertEquals("objects-synlibx-all", ((Responded) s.response()).origin().sourceId());
        assertEquals(1, p.executed.size());
    }

    @Test
    void eachAuthorizedOperationReachesTheProviderExactlyOnce() {
        ReplayFixtures.CountingProvider p = counting();
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), p, CLOCK);
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                gateway.preflight(List.of(new SystemIdentity()), TestSnapshots.profile(), DataOrigin.SYNTHETIC));
        gateway.execute(a.plan(), 0);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> gateway.execute(a.plan(), 0));
        assertEquals(1, p.executed.size());
    }

    @Test
    void executionServesFromMemoryWithoutTouchingTheFileSystem() throws IOException {
        Path base = Files.createDirectories(tmp.resolve("synthetic"));
        Path dir = ReplayFixtures.copySet(base, "copy");
        ReplayCatalogQueryProvider provider = ReplayFixtures.provider(RecordingLoader.load(base, "copy"));
        byte[] expected = Files.readAllBytes(dir.resolve("sysid.json"));
        ReplayCatalogQueryProviderTest.deleteTree(dir);
        assertFalse(Files.exists(dir));
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), provider, CLOCK);
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                gateway.preflight(List.of(new SystemIdentity()), TestSnapshots.profile(), DataOrigin.SYNTHETIC));
        Responded r = assertInstanceOf(Responded.class,
                assertInstanceOf(GatewayResult.Sent.class, gateway.execute(a.plan(), 0)).response());
        assertArrayEquals(expected, r.received().bytes());
        assertTrue(r.rowCount() > 0);
    }
}
