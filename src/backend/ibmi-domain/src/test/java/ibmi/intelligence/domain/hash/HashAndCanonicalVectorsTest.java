package ibmi.intelligence.domain.hash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.InvariantViolationException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Vectores de SHA-256, da etiqueta de regra e de CANON-V1.
 *
 * <p>Orixe dos valores esperados (calculados fóra do código Java):
 * <ul>
 *   <li>SHA-256 de "" e de "abc": vectores publicados en FIPS 180-2 (Apéndice B.1) e de uso xeral.</li>
 *   <li>Hashes con etiqueta: {@code printf 'CANON-V1\n{}' | sha256sum} e {@code printf 'MANIFEST-V1\n[]' | sha256sum}
 *       (coreutils, Git for Windows).</li>
 *   <li>Forma CANON-V1 e o seu hash: implementación independente en Node.js
 *       ({@code scripts/canon-v1-independent.js}): claves ordenadas, JSON.stringify para os valores, SHA-256 de crypto.</li>
 * </ul>
 * Estes vectores validan a nosa implementación de CANON-V1, que é unha regra nova (D-4), non unha regra da investigación.
 */
class HashAndCanonicalVectorsTest {

    @Test
    void sha256PublishedVectors() {
        assertEquals("sha256:e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                Sha256.of(new byte[0]).toString());
        assertEquals("sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                Sha256.of("abc".getBytes(StandardCharsets.US_ASCII)).toString());
    }

    @Test
    void labelledHashPutsLabelAndNewlineBeforePayload() {
        assertEquals("5cb5763aa9ac834310e892dced83252bcd46190d28ae31dedd8d6d48a89120fc",
                Sha256.ofLabelled("CANON-V1", "{}".getBytes(StandardCharsets.UTF_8)).hex());
        assertEquals("04f087e215a4ae47601ece518b5e8519a867a1dfc6d75584e3068298890fdd04",
                Sha256.ofLabelled("MANIFEST-V1", "[]".getBytes(StandardCharsets.UTF_8)).hex());
    }

    @Test
    void differentLabelsNeverShareHashOnSamePayload() {
        byte[] p = "{}".getBytes(StandardCharsets.UTF_8);
        assertNotEqualsHash(Sha256.ofLabelled("CANON-V1", p), Sha256.ofLabelled("MANIFEST-V1", p));
    }

    @Test
    void canonicalSortsKeysAndRemovesWhitespace() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("b", 1L);
        List<Object> list = new ArrayList<>(Arrays.asList(true, false, null));
        m.put("a", list);
        m.put("A", "x");
        String json = CanonicalJson.write(m);
        assertEquals("{\"A\":\"x\",\"a\":[true,false,null],\"b\":1}", json);
        assertEquals("a81d7118407f84181ff408d7531ced74d4490a29467af30f054c16e4d041e88e",
                Sha256.ofLabelled("CANON-V1", json.getBytes(StandardCharsets.UTF_8)).hex());
    }

    @Test
    void canonicalEscapingMatchesIndependentImplementation() {
        String s = "q\"b\\" + (char) 8 + (char) 12 + (char) 10 + (char) 13 + (char) 9 + (char) 1 + (char) 31
                + "ñ€😀/";
        byte[] out = CanonicalJson.writeUtf8(Map.of("s", s));
        assertEquals("7b2273223a22715c22625c5c5c625c665c6e5c725c745c75303030315c7530303166c3b1e282acf09f98802f227d",
                HexFormat.of().formatHex(out));
        assertEquals("da780962aef3f917d87b3977cc8753bec2301fd2b78713d8e3cfc882cc5ce19d",
                Sha256.ofLabelled("CANON-V1", out).hex());
    }

    @Test
    void canonicalNestedAndLargeIntegers() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("z", Map.of("y", Map.of("x", -5L)));
        m.put("n", 9007199254740991L);
        String json = CanonicalJson.write(m);
        assertEquals("{\"n\":9007199254740991,\"z\":{\"y\":{\"x\":-5}}}", json);
        assertEquals("e88ab1c3984ee6b2b31f4fcc46d78c7c5f0997b3bf47514b2d2d56ef5092f144",
                Sha256.ofLabelled("CANON-V1", json.getBytes(StandardCharsets.UTF_8)).hex());
    }

    @Test
    void canonicalRejectsDecimalsUnpairedSurrogatesAndNonAsciiKeys() {
        assertThrows(IllegalArgumentException.class, () -> CanonicalJson.write(Map.of("x", 1.5d)));
        assertThrows(IllegalArgumentException.class, () -> CanonicalJson.write("\uD83D"));
        assertThrows(IllegalArgumentException.class, () -> CanonicalJson.write("\uDE00x"));
        assertThrows(IllegalArgumentException.class, () -> CanonicalJson.write(Map.of("ñ", 1L)));
    }

    @Test
    void hashValueRejectsMalformedHex() {
        assertThrows(InvariantViolationException.class, () -> new HashValue(HashAlgorithm.SHA_256, "ABC"));
        assertThrows(InvariantViolationException.class,
                () -> new HashValue(HashAlgorithm.SHA_256, "E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855"));
        HashValue h = Sha256.of(new byte[0]);
        assertEquals(h, HashValue.parse(h.toString()));
    }

    private static void assertNotEqualsHash(HashValue a, HashValue b) {
        if (a.equals(b)) {
            throw new AssertionError("hashes iguais con etiquetas distintas");
        }
    }
}
