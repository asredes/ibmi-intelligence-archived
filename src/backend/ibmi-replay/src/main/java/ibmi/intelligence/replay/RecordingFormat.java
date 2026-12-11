package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.ResponseError;
import ibmi.intelligence.application.catalog.response.ResponseWarning;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Formato das gravacións sintéticas (C3).
 *
 * <p><b>{@value #FORMAT}</b>: cada gravación é un <b>sobre</b> ({@code <recordingId>.rec.json}) cos metadatos e,
 * segundo o caso, un <b>ficheiro de contido</b> no mesmo directorio. O contido son exactamente os bytes do
 * {@code RawArtifact}: os metadatos (supostos, orixe, texto enviado) nunca entran no artefacto (C2: o artefacto só
 * contén os bytes recibidos).
 *
 * <p><b>{@value #RESULT_FORMAT}</b>: formato <b>sintético propio</b> do contido dunha resposta (C3-D5). Non representa
 * ningún formato de transporte de IBM i (iso segue aberto ata PoC-T). Todas as celas son cadeas literais ou null.
 *
 * <p>Toda a lectura é estrita ({@link StrictJson}): campos descoñecidos, campos obrigatorios ausentes, números,
 * booleanos e chaves duplicadas rexeitan a gravación.
 */
public final class RecordingFormat {
    public static final String FORMAT = "REPLAY-REC-V1";
    public static final String RESULT_FORMAT = "SYN-RESULT-V1";
    public static final String ENVELOPE_SUFFIX = ".rec.json";
    /** Tamaño máximo dun sobre: 1 MiB. */
    public static final long MAX_ENVELOPE_BYTES = 1L << 20;
    /** Tamaño máximo dun ficheiro de contido: 16 MiB. */
    public static final long MAX_PAYLOAD_BYTES = 16L << 20;
    /** Tipo do artefacto baleiro dun fallo sen contido. */
    public static final String EMPTY_MEDIA_TYPE = "application/octet-stream";
    /** Tipo obrigatorio do contido dunha resposta. */
    public static final String RESULT_MEDIA_TYPE = "application/json";

    /** Identificador de gravación: ASCII, 1–64 caracteres. Tamén é o nome do sobre sen o sufixo. */
    static final Pattern RECORDING_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    /** Nome simple de ficheiro: sen separadores, sen ':' (fluxos alternativos de NTFS) e sen empezar por punto. */
    static final Pattern FILE_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,127}");
    private static final Pattern SQL_CODE = Pattern.compile("-?[0-9]{1,18}");

    /** Resultado gravado. */
    public enum Outcome {
        RESPONDED,
        TRANSPORT_FAILED
    }

    /** Referencia ao ficheiro de contido declarada no sobre. */
    record PayloadRef(String file, String mediaType, HashValue sha256) {
    }

    /** Sobre analizado e validado (sen o contido). */
    record Envelope(String recordingId, List<Assumption> assumptions, OperationKind operation,
                    SortedMap<String, String> parameters, String channel, String sentText, Outcome outcome,
                    PayloadRef payload, DeliveryState delivery, String failureCode, String failureMessage) {
    }

    /** Contido {@value #RESULT_FORMAT} descodificado. */
    public record DecodedResult(List<ResultColumn> columns, List<List<Cell>> rows, String sqlState, Long sqlCode,
                                List<ResponseWarning> warnings, List<ResponseError> errors) {
    }

    private static final Set<String> ENVELOPE_FIELDS = Set.of("format", "recordingId", "origin", "assumptions",
            "operation", "parameters", "channel", "sentText", "outcome", "payload", "transport");
    private static final Set<String> ENVELOPE_REQUIRED = Set.of("format", "recordingId", "origin", "assumptions",
            "operation", "parameters", "channel", "sentText", "outcome");
    private static final Set<String> RESULT_FIELDS = Set.of("format", "columns", "rows", "sqlState", "sqlCode",
            "warnings", "errors");

    private RecordingFormat() {
    }

    // --- Sobre ---------------------------------------------------------------------------------------------------

    static Envelope parseEnvelope(byte[] bytes, String source) {
        Obj o = Obj.root(StrictJson.parse(bytes, source), source);
        o.fields(ENVELOPE_FIELDS, ENVELOPE_REQUIRED);
        if (!FORMAT.equals(o.string("format"))) {
            throw o.reject("FORMAT_VERSION", "formato descoñecido: " + o.string("format"));
        }
        String id = o.string("recordingId");
        if (!RECORDING_ID.matcher(id).matches()) {
            throw o.reject("RECORDING_ID", "identificador non válido: " + id);
        }
        String origin = o.string("origin");
        if (!DataOrigin.SYNTHETIC.name().equals(origin)) {
            throw o.reject("ORIGIN_NOT_SYNTHETIC", "a orixe debe ser SYNTHETIC: " + origin);
        }
        List<Assumption> assumptions = assumptions(o);
        OperationKind op = operation(o);
        SortedMap<String, String> params = parameters(o, op);
        String channel = o.nonBlank("channel");
        String sentText = o.nonBlank("sentText");
        Outcome outcome = switch (o.string("outcome")) {
            case "RESPONDED" -> Outcome.RESPONDED;
            case "TRANSPORT_FAILED" -> Outcome.TRANSPORT_FAILED;
            default -> throw o.reject("OUTCOME", "resultado descoñecido: " + o.string("outcome"));
        };
        PayloadRef payload = o.has("payload") ? payloadRef(o.object("payload")) : null;
        DeliveryState delivery = null;
        String code = null;
        String message = null;
        if (outcome == Outcome.RESPONDED) {
            if (o.has("transport")) {
                throw o.reject("TRANSPORT_FIELDS", "unha resposta non leva datos de fallo de transporte");
            }
            if (payload == null) {
                throw o.reject("PAYLOAD_REQUIRED", "unha resposta require ficheiro de contido");
            }
            if (!RESULT_MEDIA_TYPE.equals(payload.mediaType())) {
                throw o.reject("PAYLOAD_MEDIA_TYPE", "o contido dunha resposta debe ser " + RESULT_MEDIA_TYPE);
            }
        } else {
            if (!o.has("transport")) {
                throw o.reject("TRANSPORT_FIELDS", "un fallo de transporte require o campo transport");
            }
            Obj t = o.object("transport");
            t.fields(Set.of("delivery", "localReport"), Set.of("delivery", "localReport"));
            try {
                delivery = DeliveryState.valueOf(t.string("delivery"));
            } catch (IllegalArgumentException e) {
                throw t.reject("DELIVERY", "estado de entrega descoñecido: " + t.string("delivery"));
            }
            Obj r = t.object("localReport");
            r.fields(Set.of("code", "message"), Set.of("code", "message"));
            code = r.nonBlank("code");
            message = r.nonBlank("message");
            // §B.7: sen contido cando non se recibiu nada; con contido declarado cando a resposta se interrompeu
            // (C5a: pode ter cero bytes); opcional se o estado é indeterminado (se se declara, polo menos 1 byte,
            // comprobado ao lelo).
            if ((delivery == DeliveryState.NOT_SENT || delivery == DeliveryState.SENT_NO_RESPONSE) && payload != null) {
                throw o.reject("PAYLOAD_FORBIDDEN", "con " + delivery + " non se recibiu nada: o sobre non pode levar contido");
            }
            if (delivery == DeliveryState.INTERRUPTED_DURING_RESPONSE && payload == null) {
                throw o.reject("PAYLOAD_REQUIRED", "con " + delivery + " o sobre debe levar os bytes parciais recibidos");
            }
        }
        return new Envelope(id, assumptions, op, params, channel, sentText, outcome, payload, delivery, code, message);
    }

    private static List<Assumption> assumptions(Obj o) {
        List<Obj> items = o.objects("assumptions");
        if (items.isEmpty()) {
            throw o.reject("ASSUMPTIONS_MISSING", "unha gravación sintética debe declarar polo menos un suposto PV- (PD-12)");
        }
        List<Assumption> out = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Obj a : items) {
            a.fields(Set.of("id", "statement"), Set.of("id", "statement"));
            Assumption assumption;
            try {
                assumption = new Assumption(a.string("id"), a.string("statement"));
            } catch (InvariantViolationException e) {
                throw a.reject("ASSUMPTION_INVALID", e.getMessage());
            }
            if (!ids.add(assumption.id())) {
                throw a.reject("ASSUMPTION_REPEATED", "suposto repetido: " + assumption.id());
            }
            out.add(assumption);
        }
        return List.copyOf(out);
    }

    private static OperationKind operation(Obj o) {
        String id = o.string("operation");
        for (OperationKind k : OperationKind.values()) {
            if (k.id().equals(id)) {
                return k;
            }
        }
        throw o.reject("OPERATION", "operación descoñecida: " + id);
    }

    /**
     * Os parámetros deben ter exactamente as claves que xera a operación de C2 (ListObjects: library e types; o
     * resto: ningunha). Os valores son literais: a busca é por igualdade exacta, sen normalizar.
     */
    private static SortedMap<String, String> parameters(Obj o, OperationKind op) {
        Obj p = o.object("parameters");
        Set<String> expected = op == OperationKind.LIST_OBJECTS
                ? Set.of(ListObjects.PARAM_LIBRARY, ListObjects.PARAM_TYPES)
                : Set.of();
        if (!p.map.keySet().equals(expected)) {
            throw p.reject("PARAMETERS", "a operación " + op.id() + " leva exactamente os parámetros "
                    + new TreeSet<>(expected) + " e a gravación declara " + new TreeSet<Object>(p.map.keySet()));
        }
        TreeMap<String, String> out = new TreeMap<>();
        for (String k : expected) {
            out.put(k, p.string(k));
        }
        return Collections.unmodifiableSortedMap(out);
    }

    private static PayloadRef payloadRef(Obj p) {
        p.fields(Set.of("file", "mediaType", "sha256"), Set.of("file", "mediaType", "sha256"));
        String file = p.string("file");
        if (!FILE_NAME.matcher(file).matches() || file.endsWith(ENVELOPE_SUFFIX)) {
            throw p.reject("PAYLOAD_FILE_NAME", "o contido debe ser un nome simple do mesmo directorio: " + file);
        }
        String mediaType = p.nonBlank("mediaType");
        HashValue hash;
        try {
            hash = HashValue.parse(p.string("sha256"));
        } catch (InvariantViolationException | IllegalArgumentException e) {
            throw p.reject("PAYLOAD_HASH_SYNTAX", "hash non válido: " + p.string("sha256"));
        }
        return new PayloadRef(file, mediaType, hash);
    }

    // --- Contido SYN-RESULT-V1 -------------------------------------------------------------------------------------

    /**
     * Descodifica o contido dunha resposta. Só se usa con {@link Outcome#RESPONDED}: os bytes dun fallo de transporte
     * (por exemplo, unha resposta parcial) nunca se descodifican.
     */
    public static DecodedResult decodeResult(byte[] bytes, String source) {
        Obj o = Obj.root(StrictJson.parse(bytes, source), source);
        o.fields(RESULT_FIELDS, RESULT_FIELDS);
        if (!RESULT_FORMAT.equals(o.string("format"))) {
            throw o.reject("RESULT_FORMAT", "formato de contido descoñecido: " + o.string("format"));
        }
        List<ResultColumn> columns = new ArrayList<>();
        for (Obj c : o.objects("columns")) {
            c.fields(Set.of("name", "type"), Set.of("name", "type"));
            columns.add(new ResultColumn(columns.size(), c.string("name"), c.stringOrNull("type")));
        }
        List<List<Cell>> rows = new ArrayList<>();
        List<?> rawRows = o.list("rows");
        for (int r = 0; r < rawRows.size(); r++) {
            if (!(rawRows.get(r) instanceof List<?> raw)) {
                throw o.reject("RESULT_ROW", "a fila " + r + " non é unha lista");
            }
            if (raw.size() != columns.size()) {
                throw o.reject("RESULT_ROW", "a fila " + r + " ten " + raw.size() + " celas e hai " + columns.size()
                        + " columnas");
            }
            List<Cell> row = new ArrayList<>(raw.size());
            for (Object v : raw) {
                if (v == StrictJson.NULL) {
                    row.add(Cell.sqlNull());
                } else if (v instanceof String s) {
                    row.add(Cell.value(s));
                } else {
                    throw o.reject("RESULT_CELL", "na fila " + r + " hai unha cela que non é cadea nin null");
                }
            }
            rows.add(row);
        }
        String sqlState = o.stringOrNull("sqlState");
        String rawCode = o.stringOrNull("sqlCode");
        Long sqlCode = null;
        if (rawCode != null) {
            if (!SQL_CODE.matcher(rawCode).matches()) {
                throw o.reject("RESULT_SQLCODE", "sqlCode debe ser un enteiro decimal escrito como cadea: " + rawCode);
            }
            sqlCode = Long.parseLong(rawCode);
        }
        List<ResponseWarning> warnings = new ArrayList<>();
        for (Obj w : o.objects("warnings")) {
            Literal l = literal(w);
            warnings.add(new ResponseWarning(l.kind(), l.code(), l.message()));
        }
        List<ResponseError> errors = new ArrayList<>();
        for (Obj e : o.objects("errors")) {
            Literal l = literal(e);
            errors.add(new ResponseError(l.kind(), l.code(), l.message()));
        }
        return new DecodedResult(List.copyOf(columns), List.copyOf(rows), sqlState, sqlCode, List.copyOf(warnings),
                List.copyOf(errors));
    }

    private record Literal(CodeKind kind, String code, String message) {
    }

    /** Aviso ou erro literal da canle. TOOL non se admite: un diagnóstico da ferramenta non é saída do sistema. */
    private static Literal literal(Obj o) {
        o.fields(Set.of("codeKind", "code", "message"), Set.of("codeKind", "code", "message"));
        CodeKind kind;
        try {
            kind = CodeKind.valueOf(o.string("codeKind"));
        } catch (IllegalArgumentException e) {
            throw o.reject("RESULT_CODE_KIND", "tipo de código descoñecido: " + o.string("codeKind"));
        }
        if (kind == CodeKind.TOOL) {
            throw o.reject("RESULT_CODE_KIND", "TOOL non pode aparecer na resposta dunha canle");
        }
        return new Literal(kind, o.nonBlank("code"), o.string("message"));
    }

    // --- Acceso tipado á árbore ------------------------------------------------------------------------------------

    /** Obxecto JSON coa ruta para as mensaxes. */
    private static final class Obj {
        final Map<?, ?> map;
        final String source;
        final String path;

        private Obj(Map<?, ?> map, String source, String path) {
            this.map = map;
            this.source = source;
            this.path = path;
        }

        static Obj root(Object value, String source) {
            if (!(value instanceof Map<?, ?> m)) {
                throw new RecordingRejected("JSON_SHAPE", source, "o valor raíz debe ser un obxecto");
            }
            return new Obj(m, source, "$");
        }

        RecordingRejected reject(String rule, String message) {
            return new RecordingRejected(rule, source, path + ": " + message);
        }

        void fields(Set<String> allowed, Set<String> required) {
            for (Object k : map.keySet()) {
                if (!allowed.contains(k)) {
                    throw reject("UNKNOWN_FIELD", "campo descoñecido: " + k);
                }
            }
            for (String r : required) {
                if (!map.containsKey(r)) {
                    throw reject("MISSING_FIELD", "falta o campo obrigatorio: " + r);
                }
            }
        }

        boolean has(String name) {
            return map.containsKey(name);
        }

        String string(String name) {
            Object v = map.get(name);
            if (!(v instanceof String s)) {
                throw reject("FIELD_TYPE", "o campo " + name + " debe ser unha cadea");
            }
            return s;
        }

        String nonBlank(String name) {
            String s = string(name);
            if (s.isBlank()) {
                throw reject("FIELD_BLANK", "o campo " + name + " non pode estar baleiro");
            }
            return s;
        }

        String stringOrNull(String name) {
            Object v = map.get(name);
            if (v == StrictJson.NULL) {
                return null;
            }
            return string(name);
        }

        Obj object(String name) {
            Object v = map.get(name);
            if (!(v instanceof Map<?, ?> m)) {
                throw reject("FIELD_TYPE", "o campo " + name + " debe ser un obxecto");
            }
            return new Obj(m, source, path + "." + name);
        }

        List<?> list(String name) {
            Object v = map.get(name);
            if (!(v instanceof List<?> l)) {
                throw reject("FIELD_TYPE", "o campo " + name + " debe ser unha lista");
            }
            return l;
        }

        List<Obj> objects(String name) {
            List<?> l = list(name);
            List<Obj> out = new ArrayList<>(l.size());
            for (int i = 0; i < l.size(); i++) {
                if (!(l.get(i) instanceof Map<?, ?> m)) {
                    throw reject("FIELD_TYPE", "o elemento " + i + " de " + name + " debe ser un obxecto");
                }
                out.add(new Obj(m, source, path + "." + name + "[" + i + "]"));
            }
            return out;
        }
    }
}
