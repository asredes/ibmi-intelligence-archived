package ibmi.intelligence.domain.extraction;

/**
 * Capacidades de extracción de I-1 (B4.12). Os incrementos posteriores engadirán as súas
 * (metadatos de membros, programas, módulos...). Non se declaran antes de tempo.
 */
public enum ExtractionCapability {
    /** Identidade do sistema (A1.2). */
    SYSTEM_IDENTITY,
    /** Perfil de capacidades: release, grupos PTF, vistas e columnas (P0). */
    SYSTEM_PROFILE,
    /** Bibliotecas (B4.1). */
    LIBRARY_INVENTORY,
    /** Obxectos dunha biblioteca (B4.2). */
    OBJECT_INVENTORY
}
