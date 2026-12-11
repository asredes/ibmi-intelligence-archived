package ibmi.intelligence.application.classification;

import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.snapshot.Assumption;

/**
 * Regra versionada {@value #ID} (C4, PD-8, F-4): namespace e posibilidade de listar cada biblioteca enumerada, por
 * igualdade literal exacta sobre dúas columnas SINTÉTICAS. Non se usa ningunha numeración nin semántica real de ASP
 * de IBM i, nin se valida ningún nome de ASP.
 *
 * <table>
 *   <caption>Contrato</caption>
 *   <tr><th>Caso</th><th>Condición</th><th>Namespace</th><th>Listable</th></tr>
 *   <tr><td>SYSBAS</td><td>{@value #KIND_COLUMN} = {@value #KIND_SYSBAS} e {@value #IASP_NAME_COLUMN} ausente ou
 *       NULL</td><td>{@code *SYSBAS}</td><td>si</td></tr>
 *   <tr><td>IASP</td><td>{@value #KIND_COLUMN} = {@value #KIND_IASP} e {@value #IASP_NAME_COLUMN} presente, non
 *       baleiro e distinto dos dous namespaces reservados</td><td>o nome, literal</td><td>non</td></tr>
 *   <tr><td>Indeterminado</td><td>calquera outro caso</td><td>{@value #UNDETERMINED_NAMESPACE}</td><td>non</td></tr>
 * </table>
 *
 * <p>Identificar SYSBAS non produce cobertura; un IASP non se pode consultar; un ASP indeterminado nunca se converte
 * en SYSBAS. A coherencia da cobertura e do agregado das bibliotecas non listables é un requisito de C5.
 */
public final class AspSynV1 {
    public static final String ID = "ASP-SYN-V1";
    public static final String KIND_COLUMN = "SYN_ASP_KIND";
    public static final String IASP_NAME_COLUMN = "SYN_IASP_NAME";
    public static final String KIND_SYSBAS = "SYSBAS";
    public static final String KIND_IASP = "IASP";
    /** Namespace interno para un ASP que non se pode determinar (F-4). Non é un valor de IBM. */
    public static final String UNDETERMINED_NAMESPACE = "*ASP_UNDETERMINED";
    public static final String DIAG_UNSUPPORTED_IASP = ID + ":UNSUPPORTED_IASP";
    public static final String DIAG_UNDETERMINED = ID + ":ASP_UNDETERMINED";

    public static final Assumption PV_ASP = new Assumption("PV-C4-ASP-SYN",
            "SINTÉTICO (ASP-SYN-V1): as columnas SYN_ASP_KIND e SYN_IASP_NAME son un contrato sintético; non se usa "
                    + "ningunha numeración nin semántica real de ASP de IBM i");

    private AspSynV1() {
    }

    /** Namespace e base da colocación dunha biblioteca, a partir dos dous valores observados da súa fila. */
    static LibraryPlacement.Basis basis(ObservedValue kind, ObservedValue iaspName) {
        boolean kindPresent = kind.kind() == ObservedValue.Kind.PRESENT;
        boolean nameNullOrAbsent = iaspName.kind() != ObservedValue.Kind.PRESENT;
        if (kindPresent && KIND_SYSBAS.equals(kind.raw()) && nameNullOrAbsent) {
            return LibraryPlacement.Basis.SYSBAS;
        }
        if (kindPresent && KIND_IASP.equals(kind.raw()) && !nameNullOrAbsent && !iaspName.raw().isBlank()
                && !ObjectKey.SYSBAS.equals(iaspName.raw()) && !UNDETERMINED_NAMESPACE.equals(iaspName.raw())) {
            return LibraryPlacement.Basis.IASP;
        }
        return LibraryPlacement.Basis.UNDETERMINED;
    }

    static String namespace(LibraryPlacement.Basis basis, ObservedValue iaspName) {
        return switch (basis) {
            case SYSBAS -> ObjectKey.SYSBAS;
            case IASP -> iaspName.raw();
            case UNDETERMINED -> UNDETERMINED_NAMESPACE;
        };
    }
}
