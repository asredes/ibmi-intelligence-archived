package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.common.DataOrigin;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Base de datos SQLite local dunha soa orixe (D-5). Só usa a URL {@code jdbc:sqlite:} sobre un ficheiro local:
 * esta clase non abre ningunha conexión de rede.
 *
 * <ul>
 *   <li>{@link #create} crea un ficheiro novo, aplica as migracións e fixa a orixe; falla se o ficheiro xa existe.</li>
 *   <li>{@link #open} abre un ficheiro existente e falla se a súa orixe non é a esperada.</li>
 * </ul>
 */
public final class SqliteDatabase implements AutoCloseable {
    private final Path file;
    private final DataOrigin origin;
    private final Connection connection;

    private SqliteDatabase(Path file, DataOrigin origin, Connection connection) {
        this.file = file;
        this.origin = origin;
        this.connection = connection;
    }

    public static SqliteDatabase create(Path file, DataOrigin origin) {
        Path abs = file.toAbsolutePath().normalize();
        if (Files.exists(abs)) {
            throw new PersistenceException("D-5", "a base de datos xa existe; non se reutiliza: " + abs);
        }
        Connection c = connect(abs);
        try {
            MigrationRunner.migrate(c);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO database_info (key, value) VALUES ('data_origin', ?)")) {
                ps.setString(1, origin.name());
                ps.executeUpdate();
            }
            return new SqliteDatabase(abs, origin, c);
        } catch (SQLException | RuntimeException e) {
            closeQuietly(c);
            throw e instanceof PersistenceException pe ? pe : new PersistenceException("D-5", "non se puido crear a base de datos", e);
        }
    }

    public static SqliteDatabase open(Path file, DataOrigin expectedOrigin) {
        Path abs = file.toAbsolutePath().normalize();
        if (!Files.isRegularFile(abs)) {
            throw new PersistenceException("D-5", "a base de datos non existe: " + abs);
        }
        Connection c = connect(abs);
        try {
            MigrationRunner.migrate(c);
            DataOrigin actual = readOrigin(c);
            if (actual != expectedOrigin) {
                throw new PersistenceException("D-5", "a base de datos é de orixe " + actual + ", non " + expectedOrigin
                        + ": non se mesturan datos sintéticos e reais");
            }
            return new SqliteDatabase(abs, actual, c);
        } catch (SQLException | RuntimeException e) {
            closeQuietly(c);
            throw e instanceof PersistenceException pe ? pe : new PersistenceException("D-5", "non se puido abrir a base de datos", e);
        }
    }

    public Connection connection() {
        return connection;
    }

    public DataOrigin origin() {
        return origin;
    }

    public Path file() {
        return file;
    }

    @Override
    public void close() {
        closeQuietly(connection);
    }

    private static DataOrigin readOrigin(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT value FROM database_info WHERE key = 'data_origin'")) {
            if (!rs.next()) {
                throw new PersistenceException("D-5", "a base de datos non declara a súa orixe");
            }
            return DataOrigin.valueOf(rs.getString(1));
        }
    }

    private static Connection connect(Path abs) {
        try {
            Connection c = DriverManager.getConnection("jdbc:sqlite:" + abs);
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            return c;
        } catch (SQLException e) {
            throw new PersistenceException("SQLITE", "non se puido abrir " + abs, e);
        }
    }

    private static void closeQuietly(Connection c) {
        try {
            c.close();
        } catch (SQLException ignored) {
            // nada que facer
        }
    }
}
