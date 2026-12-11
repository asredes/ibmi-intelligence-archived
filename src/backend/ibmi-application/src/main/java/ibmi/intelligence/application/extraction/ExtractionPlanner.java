package ibmi.intelligence.application.extraction;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.Require;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Planificador de C5d (I-1_C5D.md §4.1, §5.1): función pura que transforma un pedido na secuencia ordenada de
 * operacións de catálogo. Non chama ao provedor, ao gateway, á persistencia nin a IBM i; non usa reloxo, aleatoriedade
 * nin estado compartido; non crea execucións, pasos nin snapshots.
 *
 * <p>Orde canónica:
 * <ol>
 *   <li>{@link SystemIdentity}, sempre (B2.2-2);</li>
 *   <li>{@link SystemProfileProbe}, se o pedido o pide;</li>
 *   <li>{@link ListLibraries}, se hai polo menos unha listaxe de obxectos;</li>
 *   <li>{@link ListObjects}, ordenadas por biblioteca e despois por {@code types.key()}, en orde de {@link String}.</li>
 * </ol>
 *
 * <p>PS-2: se dous elementos do plan teñen a mesma clave canónica ({@link #canonicalKey}), o pedido rexéitase con
 * {@link DuplicatePlanElement}. Non se fusionan nin se eliminan elementos.
 */
public final class ExtractionPlanner {
    private static final Comparator<ExtractionRequest.ObjectListing> LISTING_ORDER =
            Comparator.comparing(ExtractionRequest.ObjectListing::library)
                    .thenComparing(l -> l.types().key());

    private ExtractionPlanner() {
    }

    /**
     * Plan canónico do pedido.
     *
     * @return lista inmutable de operacións, na orde de execución
     * @throws DuplicatePlanElement se dous elementos teñen a mesma clave canónica
     */
    public static List<CatalogOperation> plan(ExtractionRequest request) {
        Require.notNull(request, "request");
        List<CatalogOperation> plan = new ArrayList<>();
        plan.add(new SystemIdentity());
        if (request.systemProfile()) {
            plan.add(new SystemProfileProbe());
        }
        if (!request.listings().isEmpty()) {
            plan.add(new ListLibraries());
            request.listings().stream()
                    .sorted(LISTING_ORDER)
                    .map(l -> new ListObjects(l.library(), l.types()))
                    .forEach(plan::add);
        }
        Map<String, Integer> firstPosition = new HashMap<>();
        for (int i = 0; i < plan.size(); i++) {
            String key = canonicalKey(plan.get(i));
            Integer previous = firstPosition.putIfAbsent(key, i + 1);
            if (previous != null) {
                throw new DuplicatePlanElement(key, previous, i + 1);
            }
        }
        return List.copyOf(plan);
    }

    /**
     * Clave canónica dun elemento do plan (PS-2): {@code CanonicalJson.write({"operation": id, "parameters": …})},
     * cos parámetros literais de C2 ({@code library}; {@code types} = {@code ObjectTypeSelection.key()}). É unha clave
     * descritiva, non un identificador único: un snapshot pode repetila (reintentos).
     */
    public static String canonicalKey(CatalogOperation operation) {
        Require.notNull(operation, "operation");
        Map<String, Object> element = new TreeMap<>();
        element.put("operation", operation.kind().id());
        element.put("parameters", operation.parameters());
        return CanonicalJson.write(element);
    }
}
