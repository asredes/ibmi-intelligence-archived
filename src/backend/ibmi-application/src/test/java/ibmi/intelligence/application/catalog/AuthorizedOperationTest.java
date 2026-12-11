package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.fullPlan;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labContext;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.ApprovedPlan;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.AuthorizedOperation;
import ibmi.intelligence.application.catalog.policy.PlanPreflight;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/**
 * C2-D12: o elemento autorizado é final, non serializable, sen construtores accesibles e de uso único. Estas
 * comprobacións fallan se se retira calquera desas proteccións. Non demostran unha fronteira de seguridade: a
 * reflexión pode eludilas (documentado en ibmi-arch-tests, EncapsulationLimitationTest).
 */
class AuthorizedOperationTest {
    private final OperationAllowlist allowlist = new OperationAllowlist();

    private ApprovedPlan approved() {
        return assertInstanceOf(PreflightResult.Approved.class, PlanPreflight.check(allowlist, fullPlan(), labContext()))
                .plan();
    }

    @Test
    void tokenAndPlanClassesAreClosed() {
        for (Class<?> c : new Class<?>[] {AuthorizedOperation.class, ApprovedPlan.class}) {
            assertTrue(Modifier.isFinal(c.getModifiers()), c + " debe ser final");
            assertFalse(Serializable.class.isAssignableFrom(c), c + " non debe ser serializable");
            assertFalse(Cloneable.class.isAssignableFrom(c), c + " non debe ser clonable");
            assertTrue(c.getDeclaredConstructors().length > 0);
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                assertTrue(Modifier.isPrivate(k.getModifiers()), k + " debe ser privado");
            }
            assertEquals(OperationAllowlist.class, c.getNestHost());
        }
        // Ningún método estático público devolve un elemento autorizado ou un plan aprobado.
        for (Class<?> c : new Class<?>[] {OperationAllowlist.class, AuthorizedOperation.class, ApprovedPlan.class,
            PlanPreflight.class}) {
            for (Method m : c.getDeclaredMethods()) {
                if (Modifier.isStatic(m.getModifiers()) && Modifier.isPublic(m.getModifiers())) {
                    assertFalse(m.getReturnType() == AuthorizedOperation.class || m.getReturnType() == ApprovedPlan.class,
                            m.toString());
                }
            }
        }
    }

    @Test
    void tokenCarriesItsContext() {
        ApprovedPlan plan = approved();
        AuthorizedOperation t = allowlist.issue(plan, 3);
        assertEquals(fullPlan().get(3), t.operation());
        assertEquals(3, t.planIndex());
        assertEquals(labContext().profile().profileId(), t.profileId());
        assertEquals(CatalogFixtures.PROVIDER_ID, t.providerId());
        assertEquals(OperationAllowlist.VERSION, t.allowlistVersion());
        assertTrue(t.issuedBy(allowlist));
        assertFalse(t.issuedBy(new OperationAllowlist()));
        assertTrue(t.belongsTo(plan));
        assertFalse(t.belongsTo(approved()));
        assertTrue(plan.issued(3));
    }

    @Test
    void eachPermittedOperationGetsOneTokenOnce() {
        ApprovedPlan plan = approved();
        allowlist.issue(plan, 0);
        assertThrows(IllegalStateException.class, () -> allowlist.issue(plan, 0));
    }

    @Test
    void tokensAreNotIssuedForLibraryDenialsForeignPlansOrMissingIndexes() {
        ApprovedPlan plan = approved();
        assertThrows(IllegalArgumentException.class, () -> allowlist.issue(plan, 4), "TLIBX non está permitida");
        assertThrows(IllegalArgumentException.class, () -> new OperationAllowlist().issue(plan, 0));
        assertThrows(IllegalArgumentException.class, () -> allowlist.issue(plan, 5));
        assertThrows(IllegalArgumentException.class, () -> allowlist.issue(plan, -1));
        assertFalse(plan.issued(0), "un intento rexeitado non emite nada");
    }

    @Test
    void tokenIsSingleUse() {
        AuthorizedOperation t = allowlist.issue(approved(), 0);
        assertFalse(t.consumed());
        t.consume();
        assertTrue(t.consumed());
        assertThrows(IllegalStateException.class, t::consume);
    }
}
