package ibmi.intelligence.domain.object;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.Sha256;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Encarnación dun obxecto (B5.2, B5.10.1).
 *
 * <ul>
 *   <li>INV-OI-1: (ObjectKey, data de creación observada). A data é un discriminador, non unha garantía.</li>
 *   <li>INV-OI-2: datas distintas → encarnacións distintas. Non se atribúe causa.</li>
 *   <li>INV-OI-3: mesma data → mesma encarnación <em>candidata</em>; non se afirma o mesmo contido.</li>
 *   <li>INV-OI-4: sen data → {@link Unknown}, que nunca se agrupa con outra observación.</li>
 *   <li>INV-OI-6: non se ofrece ningunha orde temporal entre encarnacións en I-1.</li>
 * </ul>
 * A data compárase como o valor literal entregado pola canle. Dúas representacións textuais distintas do
 * mesmo instante darían encarnacións distintas: é unha limitación conservadora, documentada.
 */
public sealed interface ObjectIncarnation permits ObjectIncarnation.Known, ObjectIncarnation.Unknown {
    String ID_RULE = "INCARNATION-ID-V1";

    ObjectKey key();

    /** Identificador estable. Para {@link Unknown} é único para a observación. */
    String incarnationId();

    /** INV-OI-2/3/4: só dúas encarnacións coñecidas, co mesmo ObjectKey e a mesma data, son a mesma candidata. */
    default boolean sameCandidateAs(ObjectIncarnation other) {
        return this instanceof Known a && other instanceof Known b
                && a.key().equals(b.key()) && a.observedCreationRaw().equals(b.observedCreationRaw());
    }

    record Known(ObjectKey key, String observedCreationRaw) implements ObjectIncarnation {
        public Known {
            Require.notNull(key, "key");
            Require.nonBlank(observedCreationRaw, "observedCreationRaw");
        }

        @Override
        public String incarnationId() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("systemId", key.systemId().value());
            m.put("namespace", key.namespace());
            m.put("library", key.library());
            m.put("name", key.name());
            m.put("type", key.type());
            m.put("created", observedCreationRaw);
            return "inc:" + Sha256.ofLabelled(ID_RULE, CanonicalJson.writeUtf8(m)).hex();
        }
    }

    /**
     * Encarnación descoñecida (INV-OI-4): a data de creación non se observou (por exemplo, por autorización parcial).
     *
     * @param stepOrdinal paso da observación
     * @param rowIndex fila da observación
     */
    record Unknown(ObjectKey key, int stepOrdinal, int rowIndex) implements ObjectIncarnation {
        public Unknown {
            Require.notNull(key, "key");
            Require.that(stepOrdinal >= 1 && rowIndex >= 0, Require.MODEL, "referencia de observación inválida");
        }

        @Override
        public String incarnationId() {
            return "inc-unknown:" + stepOrdinal + ":" + rowIndex;
        }
    }
}
