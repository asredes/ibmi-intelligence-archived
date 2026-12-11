package ibmi.intelligence.application.classification;

import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.system.IdentifierType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Regra versionada {@value #ID} (C4, F-2): correspondencia entre columnas SINTÉTICAS ({@code SYN_*}) e elementos do
 * dominio, por operación. Os nomes son un dicionario propio, non validado contra IBM i (P0). Os valores consérvanse
 * literais: non hai normalización (D-C4-5).
 *
 * <p>As listas de columnas están na orde declarada: esa orde fixa a orde das comprobacións e a das columnas na
 * evidencia de cada fila.
 */
public final class MapSynV1 {
    public static final String ID = "MAP-SYN-V1";
    public static final String VERSION = "1";
    /** Proceso que figura en {@code ProducedBy} das evidencias de fila. */
    public static final String PROCESS = "ibmi-application/classification";

    public static final Assumption PV_MAP = new Assumption("PV-C4-MAP-SYN",
            "SINTÉTICO (MAP-SYN-V1): os nomes de columna SYN_* e os contratos por operación son un dicionario "
                    + "sintético propio; non están validados contra IBM i (P0)");

    /** Columna de data de creación (INV-OI-4) en bibliotecas e obxectos. */
    public static final String CREATED = "SYN_CREATED";

    // --- SYSTEM_IDENTITY: exactamente 1 fila; polo menos unha columna de identificador -----------------------------
    /** Columnas de identidade na orde declarada e o identificador ao que corresponde cada unha. */
    public static final Map<String, IdentifierType> IDENTITY_COLUMNS = identityColumns();

    // --- SYSTEM_PROFILE: 1 ou máis filas, unha por grupo de PTF -------------------------------------------------------
    public static final String RELEASE = "SYN_RELEASE";
    public static final String PTF_GROUP = "SYN_PTF_GROUP";
    public static final String PTF_LEVEL = "SYN_PTF_LEVEL";
    public static final String PTF_STATUS = "SYN_PTF_STATUS";
    public static final String JOB_CCSID = "SYN_JOB_CCSID";
    public static final List<String> PROFILE_REQUIRED = List.of(RELEASE, PTF_GROUP, PTF_LEVEL);
    public static final List<String> PROFILE_OPTIONAL = List.of(PTF_STATUS, JOB_CCSID);

    // --- LIST_LIBRARIES: 0 ou máis filas ------------------------------------------------------------------------------
    public static final String LIBNAME = "SYN_LIBNAME";
    public static final List<String> LIBRARY_REQUIRED = List.of(LIBNAME);
    public static final List<String> LIBRARY_OPTIONAL = List.of(CREATED, AspSynV1.KIND_COLUMN,
            AspSynV1.IASP_NAME_COLUMN, "SYN_TEXT");

    // --- LIST_OBJECTS: 0 ou máis filas --------------------------------------------------------------------------------
    public static final String OBJNAME = "SYN_OBJNAME";
    public static final String OBJTYPE = "SYN_OBJTYPE";
    public static final String OBJLIB = "SYN_OBJLIB";
    public static final List<String> OBJECT_REQUIRED = List.of(OBJNAME, OBJTYPE);
    public static final List<String> OBJECT_OPTIONAL = List.of(CREATED, OBJLIB, "SYN_TEXT", "SYN_OWNER",
            "SYN_ATTRIBUTE");

    private MapSynV1() {
    }

    private static Map<String, IdentifierType> identityColumns() {
        Map<String, IdentifierType> m = new LinkedHashMap<>();
        m.put("SYN_SYSNAME", IdentifierType.ID_SYS);
        m.put("SYN_SERIAL", IdentifierType.ID_SER);
        m.put("SYN_RDB", IdentifierType.ID_RDB);
        m.put("SYN_VSERIAL", IdentifierType.ID_VSER);
        m.put("SYN_PARTITION", IdentifierType.ID_PART);
        return java.util.Collections.unmodifiableMap(m);
    }
}
