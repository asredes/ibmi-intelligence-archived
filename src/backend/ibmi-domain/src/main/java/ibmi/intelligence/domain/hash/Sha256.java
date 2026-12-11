package ibmi.intelligence.domain.hash;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * SHA-256 (algoritmo proposto en Inv. 6.8.1 §26.5.1).
 *
 * <p>{@link #ofLabelled(String, byte[])} toma de §26.5.1 a práctica de poñer ao comezo da entrada
 * a etiqueta ASCII da regra e o byte X'0A', para que dúas regras distintas non produzan o mesmo
 * hash sobre a mesma entrada. Aquí úsase para CANON-V1 e MANIFEST-V1, que son regras novas
 * (Proposta, D-4), non regras validadas pola investigación. H-SOURCE-BYTES non se implementa en I-1 (D-6).
 */
public final class Sha256 {
    private Sha256() {
    }

    public static HashValue of(byte[] bytes) {
        return new HashValue(HashAlgorithm.SHA_256, HexFormat.of().formatHex(digest().digest(bytes)));
    }

    public static HashValue ofLabelled(String asciiLabel, byte[] payload) {
        for (int i = 0; i < asciiLabel.length(); i++) {
            char c = asciiLabel.charAt(i);
            if (c < 0x21 || c > 0x7e) {
                throw new IllegalArgumentException("A etiqueta debe ser ASCII imprimible sen espazos: " + asciiLabel);
            }
        }
        MessageDigest md = digest();
        md.update(asciiLabel.getBytes(StandardCharsets.US_ASCII));
        md.update((byte) 0x0A);
        md.update(payload);
        return new HashValue(HashAlgorithm.SHA_256, HexFormat.of().formatHex(md.digest()));
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance(HashAlgorithm.SHA_256.jcaName());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non dispoñible no JDK", e);
        }
    }
}
