package ibmi.intelligence.domain.extraction;

/** Estado final dunha ExtractionRun. En ambos os casos o snapshot conserva todos os pasos. */
public enum RunState {
    /** Executouse o plan completo (con pasos correctos, fallidos ou non intentados). */
    FINISHED,
    /** A execución detívose antes de rematar o plan (por exemplo, garda de identidade). */
    ABORTED
}
