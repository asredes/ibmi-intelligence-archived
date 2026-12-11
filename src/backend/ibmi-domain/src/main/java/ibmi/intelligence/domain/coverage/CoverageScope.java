package ibmi.intelligence.domain.coverage;

import ibmi.intelligence.domain.common.Require;

/** Ámbito dun CoverageRecord (B5.7). SYSTEM non leva biblioteca; LIBRARY lévaa. */
public record CoverageScope(ScopeKind kind, String library) implements Comparable<CoverageScope> {
    public CoverageScope {
        Require.notNull(kind, "kind");
        if (kind == ScopeKind.SYSTEM) {
            Require.that(library == null, Require.MODEL, "o ámbito SYSTEM non leva biblioteca");
        } else {
            Require.nonBlank(library, "library");
        }
    }

    public static CoverageScope system() {
        return new CoverageScope(ScopeKind.SYSTEM, null);
    }

    public static CoverageScope library(String library) {
        return new CoverageScope(ScopeKind.LIBRARY, library);
    }

    /** Clave textual estable: {@code SYSTEM} ou {@code LIBRARY:<nome>}. */
    public String key() {
        return kind == ScopeKind.SYSTEM ? "SYSTEM" : "LIBRARY:" + library;
    }

    @Override
    public int compareTo(CoverageScope o) {
        return key().compareTo(o.key());
    }
}
