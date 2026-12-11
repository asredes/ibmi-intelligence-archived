package ibmi.intelligence.domain.query;

import java.util.regex.Pattern;

/**
 * Regra de nomes PROVISIONAL e CONSERVADORA para as consultas de ausencia (D-9, PD-10 modificada).
 *
 * <p><b>Non é documentación IBM.</b> É unha regra nosa, inferida e pendente de cotexo con documentación primaria.
 * Está pensada para aceptar menos nomes dos válidos, nunca máis: un nome que non a cumpra non produce unha
 * ausencia afirmativa (a consulta devolve UNKNOWN), pero si pode atoparse se coincide literalmente cunha observación.
 *
 * <ul>
 *   <li>Nome de obxecto ou biblioteca: primeira letra A–Z, $, # ou @; despois A–Z, 0–9, $, #, @ ou _; 1 a 10 caracteres;
 *       só maiúsculas. Exclúense, por prudencia, os nomes entre comiñas, o punto e as minúsculas.</li>
 *   <li>Tipo de obxecto: asterisco seguido de 2 a 9 letras maiúsculas.</li>
 * </ul>
 */
public final class IbmiNameRule {
    public static final String RULE_ID = "NAME-RULE-PROVISIONAL-1";
    private static final Pattern NAME = Pattern.compile("[A-Z$#@][A-Z0-9$#@_]{0,9}");
    private static final Pattern TYPE = Pattern.compile("\\*[A-Z]{2,9}");

    private IbmiNameRule() {
    }

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static boolean validType(String type) {
        return type != null && TYPE.matcher(type).matches();
    }
}
