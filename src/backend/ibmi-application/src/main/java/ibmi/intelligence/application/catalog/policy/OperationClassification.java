package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.domain.common.Require;

/**
 * Clasificación dunha operación segundo B6.3: clase de efecto e etiqueta da clasificación. É unha clasificación
 * nosa, coa súa orixe documental.
 *
 * @param effect clase de efecto (E0..E3)
 * @param label etiqueta: confirmada por documentación, observada no laboratorio ou inferida
 * @param source referencia literal á fonte da clasificación
 */
public record OperationClassification(Effect effect, Label label, String source) {

    /** Clases de efecto de B6.3. */
    public enum Effect {
        /** Sen obxectos nin ficheiros creados por nós (hai efectos internos do sistema que non controlamos). */
        E0,
        /** Obxectos temporais só en QTEMP. */
        E1,
        /** Artefactos fóra de bibliotecas (spool, IFS, paquetes SQL, historial). */
        E2,
        /** Crea ou modifica obxectos en bibliotecas persistentes. */
        E3
    }

    /** Etiquetas da clasificación (B6.3). */
    public enum Label {
        DOC_CONFIRMED,
        LAB_OBSERVED,
        INFERRED
    }

    public OperationClassification {
        Require.notNull(effect, "effect");
        Require.notNull(label, "label");
        Require.nonBlank(source, "source");
    }
}
