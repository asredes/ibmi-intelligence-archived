package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.extraction.ExtractionCapability;

/**
 * Operacións de catálogo de I-1 (C2-D1, C2-D10). O identificador é estable e versionado: un cambio de semántica é
 * unha operación nova con outra versión, nunca un cambio desta. O identificador é o valor de
 * {@code ExtractionStep.operation} e, por tanto, forma parte do content_hash do snapshot.
 *
 * <p>Non hai operacións de fontes, de dependencias nin de SQL arbitrario.
 */
public enum OperationKind {
    SYSTEM_IDENTITY("CATALOG.SYSTEM_IDENTITY/1", ExtractionCapability.SYSTEM_IDENTITY),
    SYSTEM_PROFILE("CATALOG.SYSTEM_PROFILE/1", ExtractionCapability.SYSTEM_PROFILE),
    LIST_LIBRARIES("CATALOG.LIST_LIBRARIES/1", ExtractionCapability.LIBRARY_INVENTORY),
    LIST_OBJECTS("CATALOG.LIST_OBJECTS/1", ExtractionCapability.OBJECT_INVENTORY);

    private final String id;
    private final ExtractionCapability capability;

    OperationKind(String id, ExtractionCapability capability) {
        this.id = id;
        this.capability = capability;
    }

    /** Identificador estable e versionado, por exemplo {@code CATALOG.LIST_OBJECTS/1}. */
    public String id() {
        return id;
    }

    /** Capacidade do dominio á que pertence. */
    public ExtractionCapability capability() {
        return capability;
    }
}
