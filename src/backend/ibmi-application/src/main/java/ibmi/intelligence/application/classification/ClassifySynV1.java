package ibmi.intelligence.application.classification;

import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.snapshot.Assumption;

/**
 * Regra versionada {@value #ID} (C4, F-3): clasifica unha resposta do gateway nun {@code StepOutcome} ou nunha
 * abstención. Táboa SINTÉTICA: ningún código ten semántica de IBM i verificada; cada entrada que se aplica cita o seu
 * suposto {@code PV-C4-CLS-*}.
 *
 * <p>Precedencia (aplícase a primeira que coincide):
 * <ol>
 *   <li>T1: {@code TransportFailed} con NOT_SENT ou UNDETERMINED → abstención (non se pode afirmar o texto enviado).</li>
 *   <li>T2: {@code TransportFailed} con SENT_NO_RESPONSE ou INTERRUPTED_DURING_RESPONSE → FAILED.</li>
 *   <li>R1: aviso ou erro de tipo TOOL nun {@code Responded} → abstención (unha canle non emite diagnósticos da
 *       ferramenta).</li>
 *   <li>R2: SQLSTATE da clase {@value #WARNING_CLASS_PREFIX} sen avisos → abstención (E9).</li>
 *   <li>R3: erros con SQLSTATE {@value #SUCCESS_STATE} → abstención.</li>
 *   <li>R4: avisos con SQLSTATE {@value #SUCCESS_STATE} → abstención.</li>
 *   <li>R5: erros, todos {@value #AUTH_ERROR_CODE} → UNAUTHORIZED.</li>
 *   <li>R6: erros, todos {@value #UNAVAILABLE_ERROR_CODE} → UNAVAILABLE.</li>
 *   <li>R7: calquera outro caso con erros → FAILED.</li>
 *   <li>R8: sen erros e SQLSTATE nulo ou que non é nin {@value #SUCCESS_STATE} nin da clase
 *       {@value #WARNING_CLASS_PREFIX} → FAILED.</li>
 *   <li>R9: sen erros, SQLSTATE da clase {@value #WARNING_CLASS_PREFIX} e avisos → COMPLETED_WITH_WARNINGS.</li>
 *   <li>R10: sen erros nin avisos e SQLSTATE {@value #SUCCESS_STATE} → COMPLETED.</li>
 * </ol>
 * R9 e R10 pasan a FAILED se falla a correspondencia de columnas ({@link MapSynV1}). O SQLCODE consérvase literal e
 * nunca decide.
 */
public final class ClassifySynV1 {
    public static final String ID = "CLASSIFY-SYN-V1";
    /** SQLSTATE literal tratado como éxito sen avisos. */
    public static final String SUCCESS_STATE = "00000";
    /** Prefixo da clase de aviso (regra E9 do dominio). */
    public static final String WARNING_CLASS_PREFIX = "01";
    /** Aviso relacionado coa autorización (só caso de proba, B4.10). Tipo {@link CodeKind#SQLSTATE}. */
    public static final String AUTH_WARNING_CODE = "01548";
    /** Erro sintético de falta de autorización. Tipo {@link CodeKind#MESSAGE_ID}. */
    public static final String AUTH_ERROR_CODE = "SYN-AUTH-01";
    /** Erro sintético de non dispoñibilidade. Tipo {@link CodeKind#MESSAGE_ID}. */
    public static final String UNAVAILABLE_ERROR_CODE = "SYN-UNAV-01";

    public static final Assumption PV_SUCCESS = new Assumption("PV-C4-CLS-SUCCESS",
            "SINTÉTICO (CLASSIFY-SYN-V1): o SQLSTATE literal 00000 trátase como éxito sen avisos; convención SQL non "
                    + "verificada en IBM i para estas operacións");
    public static final Assumption PV_AUTH_WARNING = new Assumption("PV-C4-CLS-01548",
            "SINTÉTICO (CLASSIFY-SYN-V1): o aviso SQLSTATE 01548 márcase como relacionado coa autorización só como "
                    + "caso de proba (B4.10); non é unha regra universal nin un dato validado");
    public static final Assumption PV_AUTH_ERROR = new Assumption("PV-C4-CLS-AUTH",
            "SINTÉTICO (CLASSIFY-SYN-V1): o código sintético SYN-AUTH-01 clasifícase como falta de autorización; non "
                    + "é un código de IBM i");
    public static final Assumption PV_UNAVAILABLE_ERROR = new Assumption("PV-C4-CLS-UNAV",
            "SINTÉTICO (CLASSIFY-SYN-V1): o código sintético SYN-UNAV-01 clasifícase como non dispoñible; non é un "
                    + "código de IBM i");
    public static final Assumption PV_TRANSPORT = new Assumption("PV-C4-CLS-TRANSPORT",
            "SINTÉTICO (CLASSIFY-SYN-V1): un fallo de transporte con envío confirmado (SENT_NO_RESPONSE, "
                    + "INTERRUPTED_DURING_RESPONSE) clasifícase como FAILED");

    private ClassifySynV1() {
    }

    static boolean isAuthorizationWarning(CodeKind kind, String code) {
        return kind == CodeKind.SQLSTATE && AUTH_WARNING_CODE.equals(code);
    }

    static boolean isWarningState(String sqlState) {
        return sqlState != null && sqlState.startsWith(WARNING_CLASS_PREFIX);
    }
}
