package ibmi.intelligence.arch.fixtures;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.net.ssl.SSLContext;

/**
 * FIXTURES DE TEST do verificador de bytecode (C1-A). Estas clases <b>nunca se executan</b>: só se compilan para que
 * {@code BytecodeScannerTest} examine o seu bytecode. Non forman parte do código de produción nin do grafo de
 * dependencias de ningún módulo de produción. Non conteñen enderezos nin credenciais reais.
 */
public final class ForbiddenFixtures {
    private ForbiddenFixtures() {
    }

    /** Debe detectarse: NET_SOCKET. */
    public static final class UsesSocket {
        Socket open() throws IOException {
            return new Socket("example.invalid", 1);
        }
    }

    /** Debe detectarse: NET_HTTP_CLIENT. */
    public static final class UsesHttpClient {
        HttpClient client() {
            return HttpClient.newHttpClient();
        }
    }

    /** Debe detectarse: NET_URL. */
    public static final class UsesUrl {
        Object open() throws IOException {
            return URI.create("http://example.invalid/").toURL().openConnection();
        }
    }

    /** Debe detectarse: JAVAX_NET_SSL. */
    public static final class UsesSsl {
        SSLContext ctx() throws Exception {
            return SSLContext.getDefault();
        }
    }

    /** Debe detectarse: PROCESS_EXECUTION (ProcessBuilder). */
    public static final class UsesProcessBuilder {
        Process run() throws IOException {
            return new ProcessBuilder("example").start();
        }
    }

    /** Debe detectarse: PROCESS_EXECUTION (Runtime.exec). */
    public static final class UsesRuntimeExec {
        Process run() throws IOException {
            return Runtime.getRuntime().exec(new String[] {"example"});
        }
    }

    /** Debe detectarse: NET_SOCKET polo nome con puntos nun literal (reflexión cun nome constante). */
    public static final class ReflectiveSocketByConstantName {
        Object load() throws ClassNotFoundException {
            return Class.forName("java.net.Socket");
        }
    }

    /** Debe detectarse: JDBC_AS400 e JDBC_NON_SQLITE. */
    public static final class UsesJdbcAs400 {
        Connection open() throws SQLException {
            return DriverManager.getConnection("jdbc:as400://example.invalid");
        }
    }

    /** Debe detectarse: IBM_PACKAGE (nome de clase de JTOpen como literal, sen a dependencia). */
    public static final class NamesJtOpenClass {
        Object load() throws ClassNotFoundException {
            return Class.forName("com.ibm.as400.access.AS400");
        }
    }

    /** Debe detectarse: SSH_LIBRARY e MAPEPIRE (nomes como literais, sen as dependencias). */
    public static final class NamesSshAndMapepire {
        String[] names() {
            return new String[] {"com.jcraft.jsch.JSch", "net.schmizz.sshj.SSHClient", "org.apache.sshd.client.SshClient",
                "io.github.mapepire.SqlJob"};
        }
    }

    /**
     * Futura API local: só servidor HTTP do JDK e enderezo de loopback. Debe detectarse coa política CORE
     * e <b>non</b> debe detectarse coa política LOCAL_HTTP_API.
     */
    public static final class LocalHttpServerOnly {
        com.sun.net.httpserver.HttpServer create() throws IOException {
            return com.sun.net.httpserver.HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        }
    }

    /** A política LOCAL_HTTP_API non debe abrir vías de cliente: servidor HTTP máis cliente HTTP → detectado. */
    public static final class LocalHttpServerPlusClient {
        Object both() throws IOException {
            com.sun.net.httpserver.HttpServer s = com.sun.net.httpserver.HttpServer.create(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            return new Object[] {s, HttpClient.newHttpClient()};
        }
    }

    /** A política LOCAL_HTTP_API non permite referencias a IBM i: servidor HTTP máis JDBC IBM i → detectado. */
    public static final class LocalHttpServerPlusJdbcAs400 {
        Object both() throws IOException, SQLException {
            com.sun.net.httpserver.HttpServer s = com.sun.net.httpserver.HttpServer.create(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            return new Object[] {s, DriverManager.getConnection("jdbc:as400://example.invalid")};
        }
    }
}
