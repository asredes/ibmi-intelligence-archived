package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import java.util.List;

/**
 * Validación do plan completo antes de calquera chamada ao provedor (C2-D8).
 *
 * <p>Sen efectos secundarios: non emite elementos autorizados, non chama o provedor (nin sequera o seu manifesto: o
 * manifesto chega no contexto) e non modifica nada. Se algunha operación ten un rexeitamento previo á execución, o plan
 * enteiro rexéitase e o resultado conserva todas as decisións. Se non, devolve un plan aprobado do que o gateway
 * emitirá un elemento por operación só cando a vaia executar, sen volver avaliar as regras.
 */
public final class PlanPreflight {
    private PlanPreflight() {
    }

    public static PreflightResult check(OperationAllowlist allowlist, List<CatalogOperation> plan,
                                        AuthorizationContext context) {
        return allowlist.preflight(plan, context);
    }
}
