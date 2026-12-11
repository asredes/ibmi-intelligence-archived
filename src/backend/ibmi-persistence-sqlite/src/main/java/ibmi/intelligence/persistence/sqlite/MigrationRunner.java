package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.hash.Sha256;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Migracións versionadas. A lista é explícita e ordenada. Cada migración aplicada rexístrase co SHA-256 do seu
 * texto en {@code schema_migration}; en cada apertura compróbase que o texto non cambiou e que a base de datos
 * non ten migracións descoñecidas para este código. Ningunha migración borra nin reconstrúe datos sen copialos.
 *
 * <p>As sentenzas dunha migración sepáranse cunha liña {@code -- @@}. Se a primeira liña é
 * {@code -- @foreign-keys-off}, a migración execútase coas claves foráneas desactivadas (procedemento de SQLite
 * para reconstruír táboas): antes do commit execútase {@code PRAGMA foreign_key_check} e, se hai calquera
 * violación, faise rollback. Ao rematar, con éxito ou sen el, restáurase o estado previo das claves foráneas.
 */
public final class MigrationRunner {
    /** Migracións coñecidas, en orde. Unha migración publicada non se edita: engádese unha nova. */
    public static final List<String> MIGRATIONS = List.of(
            "V001__core_schema.sql",
            "V002__immutability_triggers.sql",
            "V003__b_prime_hardening.sql",
            "V004__i1_b3_persistence.sql",
            "V005__i1_b3_prerequisite_scope.sql");

    static final String DEFAULT_BASE = "/db/migration/";
    private static final String SEPARATOR = "-- @@";
    private static final String FOREIGN_KEYS_OFF = "-- @foreign-keys-off";

    private MigrationRunner() {
    }

    public static void migrate(Connection c) {
        migrate(c, MIGRATIONS);
    }

    /**
     * Aplica unha lista de migracións (para tests: unha lista parcial ou cunha migración de proba). Un nome que
     * empece por {@code /} é unha ruta de recurso absoluta; noutro caso búscase en {@value #DEFAULT_BASE}.
     */
    static void migrate(Connection c, List<String> migrations) {
        try {
            try (Statement st = c.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS schema_migration (version INTEGER PRIMARY KEY, "
                        + "name TEXT NOT NULL, checksum TEXT NOT NULL, applied_at TEXT NOT NULL)");
            }
            Map<Integer, String[]> applied = applied(c);
            for (int i = 0; i < migrations.size(); i++) {
                int version = i + 1;
                String name = migrations.get(i);
                String text = read(name);
                String checksum = Sha256.of(text.getBytes(StandardCharsets.UTF_8)).toString();
                String[] row = applied.remove(version);
                if (row != null) {
                    if (!row[0].equals(simpleName(name)) || !row[1].equals(checksum)) {
                        throw new PersistenceException("MIGRATION",
                                "a migración aplicada " + version + " non coincide co código (" + name + ")");
                    }
                    continue;
                }
                apply(c, version, simpleName(name), text, checksum);
            }
            if (!applied.isEmpty()) {
                throw new PersistenceException("MIGRATION",
                        "a base de datos ten migracións descoñecidas para este código: " + applied.keySet());
            }
        } catch (SQLException e) {
            throw new PersistenceException("MIGRATION", "erro ao migrar: " + e.getMessage(), e);
        }
    }

    /** Devolve as diferenzas entre as migracións rexistradas e as do código (baleiro se todo coincide). */
    public static List<String> verify(Connection c) {
        List<String> problems = new ArrayList<>();
        try {
            Map<Integer, String[]> applied = applied(c);
            for (int i = 0; i < MIGRATIONS.size(); i++) {
                String[] row = applied.remove(i + 1);
                String checksum = Sha256.of(read(MIGRATIONS.get(i)).getBytes(StandardCharsets.UTF_8)).toString();
                if (row == null) {
                    problems.add("migración non aplicada: " + MIGRATIONS.get(i));
                } else if (!row[0].equals(MIGRATIONS.get(i)) || !row[1].equals(checksum)) {
                    problems.add("checksum distinto: " + MIGRATIONS.get(i));
                }
            }
            for (Integer v : applied.keySet()) {
                problems.add("migración descoñecida: " + v);
            }
        } catch (SQLException e) {
            problems.add("non se puido ler schema_migration: " + e.getMessage());
        }
        return problems;
    }

    static List<String> statements(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            if (line.strip().equals(SEPARATOR)) {
                add(out, current);
                current.setLength(0);
            } else {
                current.append(line).append('\n');
            }
        }
        add(out, current);
        return out;
    }

    private static void add(List<String> out, StringBuilder sb) {
        String s = sb.toString().strip();
        boolean onlyComments = s.lines().allMatch(l -> l.isBlank() || l.strip().startsWith("--"));
        if (!s.isEmpty() && !onlyComments) {
            out.add(s);
        }
    }

    private static void apply(Connection c, int version, String name, String text, String checksum) throws SQLException {
        boolean fkOff = text.lines().findFirst().map(l -> l.strip().equals(FOREIGN_KEYS_OFF)).orElse(false);
        boolean fkBefore = foreignKeysOn(c);
        boolean auto = c.getAutoCommit();
        if (fkOff) {
            pragma(c, "PRAGMA foreign_keys = OFF");
        }
        try {
            c.setAutoCommit(false);
            try {
                try (Statement st = c.createStatement()) {
                    for (String sql : statements(text)) {
                        st.execute(sql);
                    }
                }
                if (fkOff) {
                    try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
                        if (rs.next()) {
                            throw new SQLException("a migración " + name + " deixaría claves foráneas rotas (táboa "
                                    + rs.getString(1) + ")");
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO schema_migration (version, name, checksum, applied_at) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, version);
                    ps.setString(2, name);
                    ps.setString(3, checksum);
                    ps.setString(4, Instant.now().toString());
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
        } finally {
            if (fkOff && fkBefore) {
                pragma(c, "PRAGMA foreign_keys = ON");
            }
        }
    }

    static boolean foreignKeysOn(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
            return rs.next() && rs.getInt(1) == 1;
        }
    }

    private static void pragma(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }

    private static String simpleName(String name) {
        return name.substring(name.lastIndexOf('/') + 1);
    }

    private static Map<Integer, String[]> applied(Connection c) throws SQLException {
        Map<Integer, String[]> m = new LinkedHashMap<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT version, name, checksum FROM schema_migration ORDER BY version")) {
            while (rs.next()) {
                m.put(rs.getInt(1), new String[] {rs.getString(2), rs.getString(3)});
            }
        }
        return m;
    }

    private static String read(String name) {
        String path = name.startsWith("/") ? name : DEFAULT_BASE + name;
        try (InputStream in = MigrationRunner.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new PersistenceException("MIGRATION", "migración non atopada: " + path);
            }
            // Normalízanse os finais de liña para que o checksum non dependa do checkout (CRLF/LF).
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new PersistenceException("MIGRATION", "non se puido ler " + path, e);
        }
    }
}
