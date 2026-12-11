package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.SortedMap;

/**
 * Operación de catálogo tipada (C2-D1). O conxunto é pechado: o compilador obriga a tratar toda operación nova.
 * O ámbito, os tipos e os parámetros derívanse dos campos da operación; quen chama non os pode escoller por separado.
 *
 * <p>A construción só comproba que os campos non son nulos. A estrutura dos parámetros (por exemplo, unha biblioteca
 * baleira) compróbaa a allowlist antes da execución (PARAM-STRUCT-V1), para que o preflight poida informar de todos os
 * rexeitamentos do plan de unha vez. Por iso {@link #scope()} só se debe chamar sobre operacións xa validadas: unha
 * biblioteca baleira non forma un ámbito válido do dominio.
 */
public sealed interface CatalogOperation permits SystemIdentity, SystemProfileProbe, ListLibraries, ListObjects {

    OperationKind kind();

    /** Ámbito do dominio (SYSTEM ou LIBRARY). */
    CoverageScope scope();

    /** Tipos pedidos: só en {@link ListObjects}; nulo no resto (G-4). */
    ObjectTypeSelection objectTypes();

    /** Parámetros canónicos, inmutables e ordenados, tal como irán en {@code ExtractionStep.parameters}. */
    SortedMap<String, String> parameters();
}
