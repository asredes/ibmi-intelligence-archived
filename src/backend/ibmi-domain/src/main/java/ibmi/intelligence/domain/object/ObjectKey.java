package ibmi.intelligence.domain.object;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.SystemId;

/**
 * Identidade lóxica dun obxecto (B5.2): (SystemId, namespace/ASP, biblioteca, nome, tipo).
 * Os valores gárdanse tal como se observaron (sen cambiar maiúsculas). O nome non é identidade global:
 * o mesmo nome en dúas bibliotecas son dous obxectos.
 *
 * <p>Unha biblioteca represéntase como un obxecto de tipo {@value #LIBRARY_TYPE} na biblioteca
 * {@value #LIBRARY_CONTAINER} (B4.1 usa OBJECT_STATISTICS('QSYS', '*LIB')). Non hai unha entidade Library separada.
 */
public record ObjectKey(SystemId systemId, String namespace, String library, String name, String type)
        implements Comparable<ObjectKey> {
    /**
     * Namespace do ASP do sistema e dos ASP básicos (PD-8, aprobada provisionalmente). I-1 non inventaría IASP:
     * B4.1 pide rexistrar como UNSUPPORTED unha biblioteca en IASP. O namespace sempre se indica explicitamente:
     * non hai ningún valor por defecto, para que unha biblioteca en IASP non se atribúa en silencio a {@value}.
     * A detección do ASP depende das columnas do catálogo (Etapa C).
     */
    public static final String SYSBAS = "*SYSBAS";
    public static final String LIBRARY_TYPE = "*LIB";
    public static final String LIBRARY_CONTAINER = "QSYS";

    public ObjectKey {
        Require.notNull(systemId, "systemId");
        Require.nonBlank(namespace, "namespace");
        Require.nonBlank(library, "library");
        Require.nonBlank(name, "name");
        Require.nonBlank(type, "type");
    }

    /** Clave dunha biblioteca. O namespace é obrigatorio (PD-8: sen atribución silenciosa a *SYSBAS). */
    public static ObjectKey library(SystemId systemId, String namespace, String libraryName) {
        return new ObjectKey(systemId, namespace, LIBRARY_CONTAINER, libraryName, LIBRARY_TYPE);
    }

    public boolean inSysbas() {
        return SYSBAS.equals(namespace);
    }

    public boolean isLibrary() {
        return LIBRARY_TYPE.equals(type) && LIBRARY_CONTAINER.equals(library);
    }

    @Override
    public int compareTo(ObjectKey o) {
        int c = systemId.value().compareTo(o.systemId.value());
        if (c == 0) c = namespace.compareTo(o.namespace);
        if (c == 0) c = library.compareTo(o.library);
        if (c == 0) c = name.compareTo(o.name);
        if (c == 0) c = type.compareTo(o.type);
        return c;
    }
}
