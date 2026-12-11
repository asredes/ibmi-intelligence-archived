package ibmi.intelligence.replay;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lectura JSON estrita sobre a API de fluxo de jackson-core (C3-D1, sen Databind nin deserialización por reflexión).
 * Produce unha árbore de {@link Map} (orde de aparición), {@link List}, {@link String} e {@link #NULL}.
 *
 * <p>Rexeita: UTF-8 non válido, BOM, chaves duplicadas (detección estrita de jackson-core), números, booleanos,
 * contido despois do valor raíz e calquera sintaxe non estándar (as extensións de jackson-core están desactivadas
 * por defecto: comentarios, comiñas simples, NaN, controis sen escapar…). Os formatos deste módulo non usan números
 * nin booleanos: todo valor é unha cadea literal ou null.
 */
final class StrictJson {
    /** Valor JSON {@code null}, distinto dun campo ausente. */
    static final Object NULL = new Object() {
        @Override
        public String toString() {
            return "null";
        }
    };

    private static final JsonFactory FACTORY = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    private StrictJson() {
    }

    static Object parse(byte[] bytes, String source) {
        String text = utf8(bytes, source);
        try (JsonParser p = FACTORY.createParser(text)) {
            JsonToken first = p.nextToken();
            if (first == null) {
                throw new RecordingRejected("JSON_SYNTAX", source, "documento JSON baleiro");
            }
            Object value = value(p, first, source, "$");
            if (p.nextToken() != null) {
                throw new RecordingRejected("JSON_SYNTAX", source, "contido despois do valor raíz");
            }
            return value;
        } catch (JsonProcessingException e) {
            throw new RecordingRejected("JSON_SYNTAX", source, e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new RecordingRejected("JSON_SYNTAX", source, String.valueOf(e.getMessage()), e);
        }
    }

    private static String utf8(byte[] bytes, String source) {
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xEF && (bytes[1] & 0xff) == 0xBB && (bytes[2] & 0xff) == 0xBF) {
            throw new RecordingRejected("JSON_BOM", source, "o ficheiro empeza cun BOM UTF-8");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new RecordingRejected("JSON_UTF8", source, "UTF-8 non válido", e);
        }
    }

    private static Object value(JsonParser p, JsonToken t, String source, String path) throws IOException {
        switch (t) {
            case START_OBJECT -> {
                Map<String, Object> m = new LinkedHashMap<>();
                for (JsonToken k = p.nextToken(); k != JsonToken.END_OBJECT; k = p.nextToken()) {
                    String name = p.currentName();
                    m.put(name, value(p, p.nextToken(), source, path + "." + name));
                }
                return Collections.unmodifiableMap(m);
            }
            case START_ARRAY -> {
                List<Object> l = new ArrayList<>();
                int i = 0;
                for (JsonToken e = p.nextToken(); e != JsonToken.END_ARRAY; e = p.nextToken()) {
                    l.add(value(p, e, source, path + "[" + i++ + "]"));
                }
                return Collections.unmodifiableList(l);
            }
            case VALUE_STRING -> {
                return p.getText();
            }
            case VALUE_NULL -> {
                return NULL;
            }
            case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> throw new RecordingRejected("JSON_NUMBER", source,
                    "número JSON en " + path + ": os valores deben ser cadeas literais ou null");
            case VALUE_TRUE, VALUE_FALSE -> throw new RecordingRejected("JSON_BOOLEAN", source,
                    "booleano JSON en " + path + ": os valores deben ser cadeas literais ou null");
            default -> throw new RecordingRejected("JSON_SYNTAX", source, "elemento inesperado " + t + " en " + path);
        }
    }
}
