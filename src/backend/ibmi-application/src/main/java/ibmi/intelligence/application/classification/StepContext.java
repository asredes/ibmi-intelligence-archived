package ibmi.intelligence.application.classification;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.system.SystemId;
import java.util.Objects;

/**
 * Contexto do paso que proporciona quen planifica (C5). Un contexto incoherente é un erro de programación de quen
 * chama, non unha clasificación: lanza {@link IllegalArgumentException} e non produce ningún diagnóstico.
 *
 * @param ordinal ordinal do paso (desde 1)
 * @param system sistema da execución
 * @param operation operación planificada; debe coincidir coa do resultado do gateway
 * @param libraryNamespace namespace da biblioteca listada: obrigatorio e igual a {@code *SYSBAS} en
 *        {@code LIST_OBJECTS} (só se listan bibliotecas en SYSBAS, F-4); nulo no resto
 */
public record StepContext(int ordinal, SystemId system, CatalogOperation operation, String libraryNamespace) {
    public StepContext {
        if (ordinal < 1) {
            throw new IllegalArgumentException("C4-CONTEXT: o ordinal do paso comeza en 1: " + ordinal);
        }
        Objects.requireNonNull(system, "system");
        Objects.requireNonNull(operation, "operation");
        if (operation.kind() == OperationKind.LIST_OBJECTS) {
            if (!ObjectKey.SYSBAS.equals(libraryNamespace)) {
                throw new IllegalArgumentException("C4-CONTEXT: unha listaxe de obxectos só se clasifica para unha "
                        + "biblioteca en " + ObjectKey.SYSBAS + "; namespace recibido: " + libraryNamespace);
            }
        } else if (libraryNamespace != null) {
            throw new IllegalArgumentException("C4-CONTEXT: só LIST_OBJECTS leva namespace de biblioteca");
        }
    }

    /** Contexto dunha operación sen biblioteca (identidade, perfil, enumeración). */
    public static StepContext of(int ordinal, SystemId system, CatalogOperation operation) {
        return new StepContext(ordinal, system, operation, null);
    }

    /** Contexto dunha listaxe de obxectos dunha biblioteca en {@code *SYSBAS}. */
    public static StepContext sysbasListing(int ordinal, SystemId system, CatalogOperation operation) {
        return new StepContext(ordinal, system, operation, ObjectKey.SYSBAS);
    }
}
