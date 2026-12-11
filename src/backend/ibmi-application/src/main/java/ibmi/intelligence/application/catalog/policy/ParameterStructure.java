package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import java.util.Locale;
import java.util.Optional;

/**
 * Estrutura e integridade dos parámetros (regra {@value #RULE_ID}). É a primeira das tres capas separadas de C2-D7:
 * <ol>
 *   <li><b>estrutura</b> (esta clase): valores representables sen perda;</li>
 *   <li><b>autorización da biblioteca</b>: igualdade literal exacta con {@code allowed_libraries}
 *       ({@link OperationAllowlist});</li>
 *   <li><b>regras de nomes</b> para consultas de ausencia: {@code IbmiNameRule} no dominio, que aquí non se usa.</li>
 * </ol>
 *
 * <p>Rexéitase só o que non se pode representar fielmente: nulo, baleiro ou só espazos, caracteres de control
 * (U+0000–U+001F e U+007F) e substitutos UTF-16 desemparellados (CANON-V1 tampouco os admite). <b>Non</b> se impón
 * lonxitude, maiúsculas, comiñas nin forma IBM: un nome válido pouco habitual non se rexeita aquí.
 */
public final class ParameterStructure {
    public static final String RULE_ID = "PARAM-STRUCT-V1";

    private ParameterStructure() {
    }

    /** Problema estrutural do valor, ou baleiro se é válido. */
    public static Optional<String> problem(String value) {
        if (value == null) {
            return Optional.of("valor nulo");
        }
        if (value.isEmpty()) {
            return Optional.of("valor baleiro");
        }
        if (value.isBlank()) {
            return Optional.of("valor só con espazos");
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c <= 0x1F || c == 0x7F) {
                return Optional.of(String.format(Locale.ROOT, "carácter de control U+%04X na posición %d", (int) c, i));
            }
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < value.length() && Character.isLowSurrogate(value.charAt(i + 1))) {
                    i++;
                    continue;
                }
                return Optional.of("substituto UTF-16 alto sen parella na posición " + i);
            }
            if (Character.isLowSurrogate(c)) {
                return Optional.of("substituto UTF-16 baixo sen parella na posición " + i);
            }
        }
        return Optional.empty();
    }

    /** Primeiro parámetro estruturalmente inválido da operación, se o hai. */
    public static Optional<PreExecutionRejection.InvalidParameter> check(CatalogOperation op) {
        if (op instanceof ListObjects lo) {
            Optional<String> p = problem(lo.library());
            if (p.isPresent()) {
                return Optional.of(new PreExecutionRejection.InvalidParameter(ListObjects.PARAM_LIBRARY,
                        RULE_ID + ": " + p.get()));
            }
            for (String t : lo.types().types()) {
                Optional<String> q = problem(t);
                if (q.isPresent()) {
                    return Optional.of(new PreExecutionRejection.InvalidParameter(ListObjects.PARAM_TYPES,
                            RULE_ID + ": tipo " + t + ": " + q.get()));
                }
            }
        }
        return Optional.empty();
    }
}
