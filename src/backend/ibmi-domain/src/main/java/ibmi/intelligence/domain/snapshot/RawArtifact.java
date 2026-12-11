package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import java.util.Arrays;

/**
 * Saída nativa sen normalizar (B5.4), identificada polo SHA-256 dos seus bytes íntegros
 * (equivalente, para resultados de catálogo, a H-HEXDUMP de Inv. 6.8.1 §26.5: integridade da evidencia,
 * non identidade do fonte). O construtor recalcula o hash: un artefacto con bytes alterados non se pode crear.
 */
public record RawArtifact(HashValue hash, String mediaType, byte[] bytes) {
    public RawArtifact {
        Require.notNull(hash, "hash");
        Require.nonBlank(mediaType, "mediaType");
        Require.notNull(bytes, "bytes");
        bytes = bytes.clone();
        HashValue computed = Sha256.of(bytes);
        if (!computed.equals(hash)) {
            throw new InvariantViolationException("B5.4-INTEGRITY",
                    "o hash do artefacto non corresponde aos seus bytes: esperado " + hash + ", calculado " + computed);
        }
    }

    public static RawArtifact of(String mediaType, byte[] bytes) {
        return new RawArtifact(Sha256.of(bytes), mediaType, bytes);
    }

    @Override
    public byte[] bytes() {
        return bytes.clone();
    }

    public int size() {
        return bytes.length;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RawArtifact r && r.hash.equals(hash) && r.mediaType.equals(mediaType)
                && Arrays.equals(r.bytes, bytes);
    }

    @Override
    public int hashCode() {
        return hash.hashCode();
    }

    @Override
    public String toString() {
        return "RawArtifact[" + hash + ", " + mediaType + ", " + bytes.length + " bytes]";
    }
}
