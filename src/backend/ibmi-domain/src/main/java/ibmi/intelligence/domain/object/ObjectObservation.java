package ibmi.intelligence.domain.object;

import ibmi.intelligence.domain.common.Require;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Atributos observados dunha encarnación nunha ExtractionRun (B5.2). É un dato normalizado: apunta
 * á evidencia (DERIVED ou CATALOG_ROW) que leva ata a fila orixinal do RawArtifact. Todas as columnas
 * consérvanse en bruto en {@code attributes}. Dúas observacións distintas nunca se fusionan.
 *
 * <p>INV-OI-4 (reforzada na Etapa B′): {@code creationAttribute} nomea a columna da que sae a data de creación.
 * <ul>
 *   <li>Encarnación coñecida ⇒ a columna existe, é PRESENT e o seu valor é exactamente a data da encarnación.</li>
 *   <li>Encarnación descoñecida ⇒ non hai columna declarada, ou a columna é NULL ou COLUMN_ABSENT.
 *       Unha data presente non se pode ignorar.</li>
 * </ul>
 *
 * @param stepOrdinal paso que produciu a fila
 * @param rowIndex fila no resultado (desde 0)
 * @param attributes columnas observadas, por nome
 * @param creationAttribute columna da data de creación; nula se a canle non a ofrece
 * @param evidenceId evidencia da observación
 */
public record ObjectObservation(int stepOrdinal, int rowIndex, ObjectKey key, ObjectIncarnation incarnation,
                                SortedMap<String, ObservedValue> attributes, String creationAttribute,
                                String evidenceId) {
    public ObjectObservation {
        Require.that(stepOrdinal >= 1, Require.MODEL, "stepOrdinal comeza en 1");
        Require.that(rowIndex >= 0, Require.MODEL, "rowIndex comeza en 0");
        Require.notNull(key, "key");
        Require.notNull(incarnation, "incarnation");
        Require.that(incarnation.key().equals(key), "INV-OI-1", "a encarnación pertence a outro ObjectKey");
        if (incarnation instanceof ObjectIncarnation.Unknown u) {
            Require.that(u.stepOrdinal() == stepOrdinal && u.rowIndex() == rowIndex, "INV-OI-4",
                    "unha encarnación UNKNOWN só pertence á súa propia observación");
        }
        Require.notNull(attributes, "attributes");
        attributes.forEach((k, v) -> {
            Require.nonBlank(k, "attributes.key");
            Require.notNull(v, "attributes[" + k + "]");
        });
        attributes = Collections.unmodifiableSortedMap(new TreeMap<>(attributes));
        ObservedValue created = creationAttribute == null ? null : attributes.get(creationAttribute);
        if (creationAttribute != null) {
            Require.that(created != null, "INV-OI-4",
                    "a columna de data de creación " + creationAttribute + " non está entre os atributos");
        }
        if (incarnation instanceof ObjectIncarnation.Known k) {
            Require.that(created != null && created.kind() == ObservedValue.Kind.PRESENT
                            && created.raw().equals(k.observedCreationRaw()), "INV-OI-4",
                    "unha encarnación coñecida debe corresponder ao valor presente da súa columna de data");
        } else {
            Require.that(created == null || created.kind() != ObservedValue.Kind.PRESENT, "INV-OI-4",
                    "hai unha data de creación presente: a encarnación non pode ser UNKNOWN");
        }
        Require.nonBlank(evidenceId, "evidenceId");
    }
}
