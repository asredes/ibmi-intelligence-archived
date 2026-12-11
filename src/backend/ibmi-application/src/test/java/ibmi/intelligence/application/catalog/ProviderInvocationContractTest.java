package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.fullPlan;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labProfile;
import static ibmi.intelligence.application.catalog.CatalogFixtures.manifest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.CatalogFixtures.SpyProvider;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.ApprovedPlan;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.catalog.provider.ProviderCannotServeOperation;
import ibmi.intelligence.application.catalog.provider.ProviderInvocationException;
import ibmi.intelligence.domain.common.DataOrigin;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * C5a: o gateway envolve só a excepción da chamada ao provedor, conserva a causa orixinal e non envolve os seus
 * propios erros, a resposta nula nin os {@link Error}. Datos SINTÉTICOS.
 */
class ProviderInvocationContractTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
    private final OperationAllowlist allowlist = new OperationAllowlist();

    /** Causa de proba: o provedor non pode servir a operación. */
    static final class CannotServe extends ProviderCannotServeOperation {
        private static final long serialVersionUID = 1L;

        CannotServe() {
            super("SINTÉTICO: o provedor non pode servir esta operación");
        }
    }

    /** Error de proba: non debe capturarse. */
    static final class TestError extends Error {
        private static final long serialVersionUID = 1L;
    }

    private ApprovedPlan approved(CatalogGateway g) {
        return assertInstanceOf(PreflightResult.Approved.class,
                g.preflight(fullPlan(), labProfile(), DataOrigin.SYNTHETIC)).plan();
    }

    @Test
    void aProviderExceptionIsWrappedAndTheOriginalCauseIsKeptExactly() {
        IllegalStateException original = new IllegalStateException("SINTÉTICO: fallo interno do provedor");
        SpyProvider spy = new SpyProvider(manifest(), op -> {
            throw original;
        });
        CatalogGateway g = new CatalogGateway(allowlist, spy, CLOCK);
        ApprovedPlan plan = approved(g);

        ProviderInvocationException e = assertThrows(ProviderInvocationException.class, () -> g.execute(plan, 0));
        assertSame(original, e.getCause(), "a causa é a mesma instancia, sen cambios");
        assertEquals(ProviderInvocationException.MESSAGE, e.getMessage());
        assertFalse(e.getCause() instanceof ProviderCannotServeOperation, "fallo inesperado, non 'non pode servir'");
        assertEquals(1, spy.executeCalls());

        // O elemento consumiuse antes da chamada: non se pode reutilizar nin chega de novo ao provedor.
        assertTrue(spy.received.get(0).consumed());
        IllegalStateException again = assertThrows(IllegalStateException.class, () -> g.execute(plan, 0));
        // A allowlist emite un só elemento por operación: o segundo intento rexéitase antes de chegar ao provedor.
        assertEquals(IllegalStateException.class, again.getClass(), "erro propio de C2, sen envolver");
        assertTrue(again.getMessage().startsWith("C2-TOKEN:"), again.getMessage());
        assertEquals(1, spy.executeCalls());
    }

    @Test
    void theWrapperMessageIsFixedAndDoesNotDependOnTheCause() {
        assertEquals(new ProviderInvocationException(new RuntimeException("a")).getMessage(),
                new ProviderInvocationException(new IllegalArgumentException("b")).getMessage());
        assertThrows(NullPointerException.class, () -> new ProviderInvocationException(null));
    }

    @Test
    void aCannotServeCauseIsRecognisableByType() {
        CannotServe original = new CannotServe();
        SpyProvider spy = new SpyProvider(manifest(), op -> {
            throw original;
        });
        CatalogGateway g = new CatalogGateway(allowlist, spy, CLOCK);
        ProviderInvocationException e = assertThrows(ProviderInvocationException.class,
                () -> g.execute(approved(g), 0));
        assertSame(original, e.getCause());
        assertTrue(e.getCause() instanceof ProviderCannotServeOperation);
    }

    @Test
    void theGatewaysOwnErrorsAreNotWrapped() {
        // Un IllegalArgumentException do provedor envólvese; os do gateway non.
        SpyProvider throwing = new SpyProvider(manifest(), op -> {
            throw new IllegalArgumentException("SINTÉTICO: do provedor");
        });
        CatalogGateway g = new CatalogGateway(allowlist, throwing, CLOCK);
        ApprovedPlan plan = approved(g);
        assertInstanceOf(IllegalArgumentException.class,
                assertThrows(ProviderInvocationException.class, () -> g.execute(plan, 1)).getCause());

        IllegalArgumentException index = assertThrows(IllegalArgumentException.class, () -> g.execute(plan, 99));
        assertTrue(index.getMessage().startsWith("C2-GATEWAY:"));
        CatalogGateway foreign = new CatalogGateway(new OperationAllowlist(), new SpyProvider(), CLOCK);
        ApprovedPlan foreignPlan = assertInstanceOf(PreflightResult.Approved.class,
                foreign.preflight(fullPlan(), labProfile(), DataOrigin.SYNTHETIC)).plan();
        assertThrows(IllegalArgumentException.class, () -> g.execute(foreignPlan, 0));
        assertEquals(1, throwing.executeCalls(), "os erros do gateway non chaman o provedor");
    }

    @Test
    void aNullResponseRemainsAGatewayContractError() {
        SpyProvider spy = new SpyProvider(manifest(), op -> null);
        CatalogGateway g = new CatalogGateway(allowlist, spy, CLOCK);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> g.execute(approved(g), 0));
        assertEquals(IllegalStateException.class, e.getClass(), "erro de contrato do gateway, sen envolver");
        assertTrue(e.getMessage().startsWith("C2-GATEWAY:"));
        assertEquals(1, spy.executeCalls());
    }

    @Test
    void errorsAreNotCaught() {
        TestError error = new TestError();
        SpyProvider spy = new SpyProvider(manifest(), op -> {
            throw error;
        });
        CatalogGateway g = new CatalogGateway(allowlist, spy, CLOCK);
        assertSame(error, assertThrows(TestError.class, () -> g.execute(approved(g), 0)));
    }
}
