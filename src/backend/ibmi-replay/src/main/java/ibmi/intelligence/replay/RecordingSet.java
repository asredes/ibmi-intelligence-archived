package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.hash.Sha256;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Conxunto de gravacións validado, inmutable e en memoria. Só o crea {@link RecordingLoader}; despois da carga non se
 * volve acceder ao sistema de ficheiros.
 *
 * <p><b>Pegada {@value #FINGERPRINT_RULE}</b>: SHA-256 dos bytes UTF-8 da forma canónica CANON-V1
 * ({@link CanonicalJson}) do valor
 * <pre>{"format":"REPLAY-FP-V1","recordings":[{"envelopeSha256":"sha256:…","payloadSha256":"sha256:…"|null,
 * "recordingId":"…"}, …]}</pre>
 * coas gravacións ordenadas por {@code recordingId} ({@link String#compareTo}; os identificadores son ASCII e únicos,
 * así que a orde é total e coincide coa dos bytes). Os campos van nomeados e CANON-V1 define a orde das claves e os
 * escapes: non hai concatenacións ambiguas. {@code payloadSha256} é null cando a gravación non ten contido.
 */
public final class RecordingSet {
    public static final String FINGERPRINT_RULE = "REPLAY-FP-V1";

    /** Clave de busca: operación e parámetros exactos. */
    record Key(String operationId, SortedMap<String, String> parameters) {
        Key {
            parameters = Collections.unmodifiableSortedMap(new TreeMap<>(parameters));
        }
    }

    private final List<Recording> recordings;
    private final Map<Key, Recording> byKey;
    private final String fingerprint;

    RecordingSet(List<Recording> recordings) {
        List<Recording> sorted = new ArrayList<>(recordings);
        sorted.sort(Comparator.comparing(Recording::recordingId));
        this.recordings = List.copyOf(sorted);
        Map<Key, Recording> m = new LinkedHashMap<>();
        for (Recording r : this.recordings) {
            m.put(new Key(r.operation().id(), r.parameters()), r);
        }
        this.byKey = Collections.unmodifiableMap(m);
        this.fingerprint = fingerprint(this.recordings);
    }

    static String fingerprint(List<Recording> sortedRecordings) {
        List<Object> items = new ArrayList<>();
        for (Recording r : sortedRecordings) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("recordingId", r.recordingId());
            item.put("envelopeSha256", r.envelopeHash().toString());
            item.put("payloadSha256", r.payloadHash() == null ? null : r.payloadHash().toString());
            items.add(item);
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("format", FINGERPRINT_RULE);
        root.put("recordings", items);
        return Sha256.of(CanonicalJson.writeUtf8(root)).toString();
    }

    /** Gravacións ordenadas por identificador. */
    public List<Recording> recordings() {
        return recordings;
    }

    /** Pegada {@value #FINGERPRINT_RULE} do conxunto. */
    public String fingerprint() {
        return fingerprint;
    }

    /** Operacións con polo menos unha gravación. */
    public Set<OperationKind> operations() {
        EnumSet<OperationKind> ops = EnumSet.noneOf(OperationKind.class);
        recordings.forEach(r -> ops.add(r.operation()));
        return Collections.unmodifiableSet(ops);
    }

    /** Busca exacta e literal (sen normalizar maiúsculas nin espazos). */
    public Optional<Recording> find(OperationKind operation, SortedMap<String, String> parameters) {
        return Optional.ofNullable(byKey.get(new Key(operation.id(), parameters)));
    }
}
