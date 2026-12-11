package ibmi.intelligence.arch.fixtures;

import java.net.URI;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * FIXTURES DE TEST do verificador (C1-A) que <b>non</b> deben producir infraccións: comproban que as regras non dan
 * falsos positivos con nomes parecidos. Nunca se executan.
 */
public final class AllowedFixtures {
    private AllowedFixtures() {
    }

    /** RuntimeException non é Runtime; URI non é URL; unha clase propia chamada SocketHelper non é java.net.Socket. */
    public static final class LookalikeNames {
        public static final class SocketHelper {
        }

        Object values() {
            return new Object[] {new RuntimeException("x"), URI.create("urn:example"), new SocketHelper(),
                "texto que menciona Socket e Runtime sen nomes de paquete"};
        }
    }

    /** JDBC SQLite sobre un ficheiro local, como na persistencia. */
    public static final class LocalSqlite {
        Connection open(Path file) throws SQLException {
            return DriverManager.getConnection("jdbc:sqlite:" + file);
        }
    }

    /**
     * LIMITACIÓN DOCUMENTADA: un nome construído en tempo de execución non se detecta. O test comproba que este caso
     * <b>non</b> se detecta, para que a limitación quede rexistrada en lugar de crer que o verificador o cobre.
     */
    public static final class RuntimeBuiltName {
        Object load(String suffix) throws ClassNotFoundException {
            String name = new StringBuilder("java.net.").append("Sock").append(suffix).toString();
            return Class.forName(name);
        }
    }
}
