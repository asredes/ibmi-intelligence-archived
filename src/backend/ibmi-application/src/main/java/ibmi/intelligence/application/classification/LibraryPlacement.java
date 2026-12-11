package ibmi.intelligence.application.classification;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.object.ObjectKey;

/**
 * Colocación dunha biblioteca enumerada segundo {@link AspSynV1}. {@code listable} só significa que C5 pode
 * planificar unha listaxe de obxectos desa biblioteca; non é cobertura nin autoriza ningunha consulta.
 *
 * @param library nome literal da biblioteca
 * @param namespace namespace asignado ({@code *SYSBAS}, nome do IASP ou {@value AspSynV1#UNDETERMINED_NAMESPACE})
 * @param basis caso do contrato
 * @param evidenceId evidencia da fila da enumeración
 */
public record LibraryPlacement(String library, String namespace, Basis basis, String evidenceId) {
    public enum Basis {
        SYSBAS,
        IASP,
        UNDETERMINED
    }

    public LibraryPlacement {
        Require.nonBlank(library, "library");
        Require.nonBlank(namespace, "namespace");
        Require.notNull(basis, "basis");
        Require.nonBlank(evidenceId, "evidenceId");
        Require.that((basis == Basis.SYSBAS) == ObjectKey.SYSBAS.equals(namespace), "ASP-SYN-V1",
                "só o caso SYSBAS ten o namespace *SYSBAS");
        if (basis == Basis.UNDETERMINED) {
            Require.that(AspSynV1.UNDETERMINED_NAMESPACE.equals(namespace), "ASP-SYN-V1",
                    "un ASP indeterminado leva o namespace " + AspSynV1.UNDETERMINED_NAMESPACE);
        }
    }

    /** Só unha biblioteca en {@code *SYSBAS} se pode listar (F-4). */
    public boolean listable() {
        return basis == Basis.SYSBAS;
    }
}
