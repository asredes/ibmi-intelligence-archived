package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.ApprovedPlan;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist.AuthorizedOperation;
import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Test;

/**
 * <b>Limitación documentada como test</b> (como RuntimeBuiltName en C1): a encapsulación de Java non é unha fronteira
 * de seguridade. Sen JPMS, código de test ou de terceiros con reflexión pode construír un AuthorizedOperation sen pasar
 * pola allowlist, e o elemento resultante é indistinguible dun lexítimo. O que impide isto no código de produción é a
 * garda de reflexión de {@link ApplicationAccessGuardTest} (que só ve o código compilado do reactor), non a linguaxe.
 *
 * <p>Este test non executa ningunha operación nin chama ningún provedor.
 */
class EncapsulationLimitationTest {

    @Test
    void reflectionCanForgeATokenOutsideTheAllowlist() throws Exception {
        Constructor<AuthorizedOperation> c = AuthorizedOperation.class.getDeclaredConstructor(OperationAllowlist.class,
                ApprovedPlan.class, int.class, CatalogOperation.class, String.class, String.class, String.class);
        assertFalse(c.canAccess(null), "sen reflexión, o construtor non é accesible");
        OperationAllowlist allowlist = new OperationAllowlist();
        c.setAccessible(true);
        AuthorizedOperation forged = c.newInstance(allowlist, null, 0, new ListLibraries(), "perfil", "provedor",
                OperationAllowlist.VERSION);
        // O elemento falsificado declara a instancia emisora coma se fose lexítimo.
        assertTrue(forged.issuedBy(allowlist));
        assertFalse(forged.consumed());
    }
}
