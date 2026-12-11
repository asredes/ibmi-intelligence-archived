# I-1, Etapa C1: gardas de arquitectura e snapshots incompletos

| Campo | Valor |
|---|---|
| Alcance | C1-A (gardas de dependencias e de bytecode) e C1-B (E15: `IntegrityChecker.scanDatabase()`) |
| Rama | `stage-b-closed`, sobre o punto de recuperación `b2595af` (sen commit de C1) |
| Estado | **Pechada.** Implementada e probada localmente; revisada pola usuaria e comprometida en `2828def` (rama `stage-b-closed`) |
| Non inclúe | C2–C7, ningunha conexión a IBM i, API nin frontend |

> As comprobacións de C1 demostran que **o código e as dependencias examinadas** non conteñen as vías prohibidas que
> detectan as regras. **Non son un illamento absoluto** da rede nin do sistema operativo.

## 1. C1-A: dependencias (Maven Enforcer, POM pai)

Dúas execucións novas de `maven-enforcer-plugin` 3.5.0 no POM pai, herdadas por todos os módulos:

| Execución | Regra | Ámbitos | Que rexeita |
|---|---|---|---|
| `ban-ibmi-connectivity` | `bannedDependencies`, transitiva | **Todos** (tamén test) | `net.sf.jt400`, `com.ibm.*`, `com.jcraft:jsch`, `com.github.mwiede:jsch`, `com.hierynomus:sshj`, `org.apache.sshd`, o groupId completo `io.github.mapepire-ibmi` (e explicitamente `mapepire-sdk` e `mapepire-jdbc`), `*:*mapepire*` |
| `allowlist-production-dependencies` | `bannedDependencies` con `includes`, transitiva | compile, runtime, provided, system | Calquera dependencia que non sexa `ibmi.intelligence:*` ou `org.xerial:sqlite-jdbc`. As dependencias de test non se limitan, pero a primeira regra si as cobre |

**Probas** (`EnforcerFixtureTest`). Cada caso constrúe un proxecto Maven illado:
- **Proxecto:** unha copia byte a byte do POM pai actual (compróbase), máis un POM de proba cuxas dependencias son **artefactos falsos** (POM mínimo e jar baleiro, versión `0.0.0-c1-fixture`).
- **Execución:** `mvn -o validate` coa mesma instalación de Maven, sen rede. O repositorio local é temporal e `~/.m2` só se le (`maven.repo.local.tail`).
- **Comprobación final:** non se escribiu en `~/.m2` ningún artefacto falso.
- **Rexistros:** os completos quedan en `ibmi-arch-tests/target/c1-enforcer-fixtures/`.

| Caso | Resultado esperado e observado |
|---|---|
| As nove coordenadas prohibidas, directas | Build rexeitado por `ban-ibmi-connectivity`; o rexistro lista as nove |
| `net.sf.jt400` só en ámbito test | Rexeitado |
| `com.hierynomus:sshj` transitiva desde unha dependencia inocente | Rexeitado |
| `org.xerial:sqlite-jdbc` (compile) e nomes parecidos en test (`com.ibmish:not-ibm`, `org.example.synthetic:plain-library`) | **Aceptado**: sen falsos positivos; constan as dúas execucións |
| Dependencia de produción non aprobada | Rexeitada por `allowlist-production-dependencies` |
| Mapepire: `mapepire-sdk`, `mapepire-jdbc` e outro artefacto do mesmo groupId sen "mapepire" no nome | Rexeitados os tres: o groupId bloquéase completo |
| Mapepire, falsos positivos: `io.github.mapepire-other:client`, `io.github.notmapepire:tool`, `org.example.synthetic:map-epire` | **Aceptados** |
| Caso negativo e caso permitido executados co **Maven Wrapper** do repositorio | Rexeitado e aceptado, respectivamente |

**Mapepire (C1-D4).** O groupId `io.github.mapepire-ibmi` e os artefactos `mapepire-sdk` e `mapepire-jdbc` son coordenadas **comunicadas como verificadas pola usuaria o 2026-11-27**. A fonte primaria desa verificación non está rexistrada no repositorio, e eu non as contrastei con Maven Central. Bloquéase o groupId completo; o patrón por nome mantense como protección adicional.

**Lanzamento de Maven nos proxectos de proba (C1-D5).** Nunca se busca `mvn` no PATH. Hai dúas formas de lanzalo:
- **Por defecto:** a instalación que executa o build (`maven.home`, pasada polo surefire como `c1.maven.home`). Executado con `./mvnw`, é a distribución do Maven Wrapper; este PC non ten Maven global.
- **Sen `maven.home`** (por exemplo, executado desde un IDE): o Maven Wrapper do repositorio (`mvnw`/`mvnw.cmd` e `.mvn/wrapper/maven-wrapper.properties`), copiado ao directorio temporal do proxecto de proba. O test non se omite.

O proceso fillo usa un **PATH reducido** sen ningún Maven: o JDK, `System32`, `Windows` e PowerShell (que necesita `mvnw.cmd`) en Windows; `/usr/bin` e `/bin` noutros sistemas. Elimínanse `MAVEN_HOME`, `M2_HOME`, `MAVEN_OPTS`, `MAVEN_ARGS`, `MAVEN_USER_HOME` e as variables `MVNW_*`. `childPathHasNoMaven` comproba que no PATH reducido non hai `mvn`, `mvn.cmd`, `mvn.bat` nin `mvnw`.

Na modalidade wrapper, para que non descargue nada nin escriba en `~/.m2`:
- O fillo recibe un `MAVEN_USER_HOME` temporal.
- Nese directorio vai unha copia da instalación que executa o build, no directorio exacto que calcula o script: SHA-256 da URL en `mvnw.cmd`, e o hash `h*31+byte mod 2^32` en `mvnw`.
- Compróbase que `~/.m2/wrapper/dists` non cambia, e que a liña `Maven home:` de `mvn -V` é a instalación esperada.

Se non hai `maven.home`, non hai nada que copiar: o wrapper usa o seu directorio habitual (`~/.m2/wrapper`), como en calquera execución de `./mvnw`.

**Incidente (resolto no test; queda unha acción da usuaria).** A primeira versión da modalidade wrapper non illaba `MAVEN_USER_HOME`.
- `mvnw.cmd` non recoñeceu a distribución creada pola variante `mvnw` (bash), porque usan hashes distintos.
- Por iso **descargou Maven 3.9.9 desde Maven Central** en `~/.m2/wrapper/dists/apache-maven-3.9.9/8e74001100ff70d6af083c5511fcc5ec49282d7017cde82c3698eee8fdf86698` (2026-11-27 16:14).
- É a distribución oficial que usaría calquera `mvnw.cmd` neste PC. Non houbo ningunha conexión a IBM i.
- Non a borrei, porque está fóra do repositorio; borrala ou conservala é decisión da usuaria.
- A versión actual do test xa non pode repetilo, e compróbao en cada execución.

**Achado ao preparar as probas.** Unha primeira proba manual cun POM pai referido por ruta absoluta pasou cando non debía. Maven resolvera o POM pai **antigo** instalado en `~/.m2`, sen as regras novas. Por iso os tests copian o POM actual e comproban que se executou a regra: un test verde non pode depender dunha versión antiga.

**Limitacións:**
- Compárase por coordenadas Maven. Unha libraría reempaquetada con outras coordenadas, ou incluída dentro doutro jar (*shading*), non se detecta por esta regra. A lista de permitidas reduce o risco nas dependencias de produción.
- `com.ibm.*` tamén rexeitaría librarías de IBM sen relación con IBM i (por exemplo, `com.ibm.icu`). É intencionado e conservador; unha excepción requiriría decisión.

## 2. C1-A: bytecode (`ibmi-arch-tests`)

Módulo novo `ibmi-arch-tests`, que só ten tests e depende dos módulos de produción en ámbito test.

- **`BytecodeScanner`** le o *constant pool* de cada `.class` (JVMS §4.4) e aplica as regras a todas as cadeas `CONSTANT_Utf8`: nomes de clase, descritores e literais. Cada regra compróbase co nome interno (`java/net/Socket`) e co nome con puntos (`java.net.Socket`, como nun `Class.forName` cun literal). Un ficheiro que non é un class file válido rexéitase, en vez de ignorarse.
- **`ProductionModulesScanTest`** examina `target/classes` de cada módulo de produción coa súa política. Falla se:
  - algún módulo do reactor non ten política;
  - un módulo declarado sen código ten `src/main/java`;
  - se examinan menos clases que ficheiros fonte (evita un resultado baleiro).

| Regra | Detecta |
|---|---|
| `NET_SOCKET` | `java/net/Socket`, `ServerSocket`, `DatagramSocket`, `MulticastSocket` (e subclases co mesmo prefixo) |
| `NET_HTTP_CLIENT` | `java/net/http/` |
| `NET_URL` | `java/net/URL…` e `java/net/HttpURLConnection` |
| `NIO_NETWORK_CHANNEL` | canles de socket e datagrama de `java/nio/channels` |
| `JAVAX_NET_SSL` | `javax/net/` |
| `IBM_PACKAGE` | `com/ibm/` |
| `SSH_LIBRARY` | `com/jcraft/`, `net/schmizz/`, `org/apache/sshd/` |
| `MAPEPIRE` | calquera cadea con "mapepire" |
| `JNDI_RMI` | `javax/naming/`, `java/rmi/` |
| `PROCESS_EXECUTION` | `ProcessBuilder`, `ProcessHandle`, `Process`, `Runtime` (non `RuntimeException`) |
| `JDBC_AS400` | `jdbc:as400` |
| `JDBC_NON_SQLITE` | literais que empezan por `jdbc:` e non son `jdbc:sqlite:` |
| `LOCAL_HTTP_SERVER` | `com/sun/net/httpserver/` |
| `NET_INET_ADDRESS` | `InetAddress`, `Inet4Address`, `Inet6Address`, `InetSocketAddress` |

**Políticas:**
- `CORE` (dominio, persistencia e os futuros application e replay): non permite ningunha regra.
- `LOCAL_HTTP_API`: excepción **prevista para a futura API local da Etapa D**. Só permite `LOCAL_HTTP_SERVER` e `NET_INET_ADDRESS`; seguen prohibidos os clientes de rede, SSL, IBM i, SSH, Mapepire, JNDI/RMI, os procesos e o JDBC distinto de SQLite.
  - Hoxe ningún módulo usa esta política.
  - Que a API enlace só a 127.0.0.1 **non se pode ver no bytecode**: comprobarase en execución na Etapa D.

**Tests** (`BytecodeScannerTest`, con clases de proba illadas en `ibmi.intelligence.arch.fixtures`, que só se compilan e nunca se executan):
- **Negativos:** cada regra detéctase na súa clase de proba (14 casos).
- **Positivos:** `RuntimeException`, `URI`, unha clase propia `SocketHelper`, un texto que menciona "Socket" e `jdbc:sqlite:` non dan infraccións.
- **Política da API local:** acepta só o servidor HTTP con loopback; rexeita servidor HTTP máis cliente HTTP, servidor máis `jdbc:as400`, sockets, SSL, nomes de JTOpen, SSH e Mapepire, procesos e URL.
- **Limitación documentada como test:** un nome de clase construído en tempo de execución **non se detecta**.
- **Robustez:** un class file inválido rexéitase.

**Que non detecta o verificador:**
- nomes construídos en execución, cifrados ou lidos de ficheiros;
- reflexión con nomes non constantes, `MethodHandles` construídos dinamicamente e clases xeradas en execución;
- código nativo (JNI) e axentes;
- o bytecode das dependencias de terceiros, que se controlan polas regras de Maven;
- a modificación dos `.class` ou dos jar despois do build;
- calquera conexión que faga a JVM ou o sistema operativo pola súa conta.

**Consecuencia para etapas futuras:** `java/net/URL` está prohibido en `CORE`, así que `Class.getResource(...)` (que devolve un `URL`) daría unha infracción. O código actual usa `getResourceAsStream`. Calquera excepción futura require decisión e test.

## 3. C1-B: `IntegrityChecker.scanDatabase()` (E15)

`DatabaseScanReport scanDatabase(SqliteDatabase)`:
- Le só a táboa `snapshot` (`SELECT`).
- Clasifica cada snapshot en finalizado (`FINALIZED`) ou non finalizado (calquera outro estado, hoxe `WRITING`).
- Por cada non finalizado emite o achado **`INCOMPLETE_SNAPSHOT`**, co identificador, o estado e o modelo de contido.
  - O achado só afirma que o snapshot **non se finalizou**; non afirma que se abandonase.
- Non borra, non repara, non finaliza nin modifica nada, e non carga o contido dos snapshots incompletos.
- Os snapshots finalizados só se enumeran; a súa verificación detallada segue sendo `verify(db, id)`.

**Tests** (`IncompleteSnapshotScanTest`):
- **Detección:** un snapshot en WRITING creado por SQL directo (o repositorio non os produce) aparece no informe; o finalizado non.
- **Sen falsos positivos:** tres snapshots finalizados (estándar, ampliado e non confirmado) non dan ningún achado; unha base baleira dá un informe baleiro.
- **Sen escrituras:**
  - `total_changes()` non cambia durante o exame;
  - o reconto de filas de todas as táboas é idéntico;
  - o SHA-256 do ficheiro da base de datos é idéntico;
  - dous exames seguidos dan o mesmo informe.
- **Conservación:** o snapshot en WRITING segue existindo coas súas filas.
- **Non se trata como válido:** non aparece en `list()`, `load()` rexéitao co motivo **B5.4** (C1-D2), `verify()` dá o achado `STATE`, e o snapshot finalizado segue cargando e verificando.

**Carga dun snapshot non finalizado (C1-D2).** `SqliteSnapshotRepository.load()` comproba o estado **antes** de reconstruír o contido:
- Un snapshot inexistente dá `NOT_FOUND`.
- Un snapshot non finalizado dá `B5.4` ("non está finalizado (estado …)"), en lugar do erro secundario `B5.4-INTEGRITY` da reconstrución.
- Para os finalizados, as comprobacións seguen sendo as mesmas (modelo, invariantes e hashes): non se debilitou ningunha, como mostran `IntegrityTamperTest` e `PersistenceRoundTripTest`.
- `loadStored()`, que usa o verificador, non cambia.

## 4. Decisións de C1

| # | Cuestión | Resolución |
|---|---|---|
| C1-D1 | Lista de permitidas das dependencias de produción | **Aprobada.** Jackson **non** queda autorizado: incorporalo en C3 requirirá unha decisión específica |
| C1-D2 | `load()` dun snapshot en WRITING daba `B5.4-INTEGRITY` en lugar de `B5.4` | **Resolta:** o estado compróbase antes de reconstruír (§3) |
| C1-D3 | `com.ibm.*` rexeita tamén librarías de IBM sen relación con IBM i | **Aprobada** sen cambios |
| C1-D4 | Coordenadas de Mapepire | **Resolta:** groupId completo bloqueado, máis os dous artefactos explícitos e o patrón por nome; con tests negativos e de falsos positivos (§1) |
| C1-D5 | Dependencia dunha instalación de Maven | **Resolta:** a instalación que executa o build ou o Maven Wrapper do repositorio, cun PATH sen Maven e un `MAVEN_USER_HOME` illado (§1). O test non se omite. Tarda uns 20–30 s |
