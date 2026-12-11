package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.List;
import java.util.TreeSet;

/**
 * Subconxunto de B2.1 necesario para I-1. Non contén credenciais nin transportes reais.
 *
 * @param profileId identificador do perfil; non hai perfil por defecto (B2.2, regra 1)
 * @param systemId sistema lóxico ao que pertence
 * @param expectedIdentity identidade esperada (A1.2.2)
 * @param mode modo LAB ou STRICT_READ_ONLY (B2.2, regra 4)
 * @param allowedLibraries bibliotecas permitidas, ordenadas (B2.2, regra 5)
 * @param providerId provedor declarado para a capacidade de catálogo (B3.5)
 */
public record ConnectionProfile(String profileId, SystemId systemId, ExpectedIdentity expectedIdentity,
                                ProfileMode mode, List<String> allowedLibraries, String providerId) {
    public ConnectionProfile {
        Require.nonBlank(profileId, "profileId");
        Require.notNull(systemId, "systemId");
        Require.notNull(expectedIdentity, "expectedIdentity");
        Require.notNull(mode, "mode");
        Require.nonBlank(providerId, "providerId");
        Require.noNullElements(allowedLibraries, "allowedLibraries");
        TreeSet<String> sorted = new TreeSet<>();
        for (String lib : allowedLibraries) {
            Require.nonBlank(lib, "allowedLibraries[]");
            Require.that(sorted.add(lib), Require.MODEL, "biblioteca permitida duplicada: " + lib);
        }
        Require.that(!sorted.isEmpty(), "B2.2-5", "o perfil debe declarar polo menos unha biblioteca permitida");
        Require.that(expectedIdentity.systemId().equals(systemId), "B5.1",
                "expected_identity pertence a outro SystemId");
        allowedLibraries = List.copyOf(sorted);
    }

    public boolean allowsLibrary(String library) {
        return allowedLibraries.contains(library);
    }
}
