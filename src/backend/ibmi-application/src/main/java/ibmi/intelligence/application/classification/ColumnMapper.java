package ibmi.intelligence.application.classification;

import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResultColumn;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.evidence.ProducedBy;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.PtfGroupObservation;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * {@link MapSynV1} e {@link AspSynV1}: correspondencia de columnas todo ou nada. As comprobacións fanse nunha orde
 * fixa e a primeira que falla detense (un único fallo por paso):
 * <ol>
 *   <li>cabeceira, na orde declarada: columna obrigatoria ausente → columna declarada repetida;</li>
 *   <li>condicións da cabeceira propias da operación e cardinalidade;</li>
 *   <li>filas, por índice; dentro de cada fila: valor obrigatorio NULL ou baleiro → valor non representable no
 *       dominio → fóra de ámbito → tipo non pedido → valor repetido → valor distinto entre filas.</li>
 * </ol>
 * Só se non hai ningún fallo se constrúen os elementos do dominio. Unha restrición do dominio que non se detectase
 * antes tamén se trata como fallo (e non se conserva nada).
 */
final class ColumnMapper {
    static final ProducedBy PRODUCED_BY = new ProducedBy(MapSynV1.PROCESS, MapSynV1.ID, MapSynV1.VERSION);

    /** Elementos producidos por unha correspondencia correcta. */
    record Mapped(List<Evidence> evidence, List<ObjectObservation> observations, List<ObservedIdentifier> identifiers,
                  SystemProfile profile, List<LibraryPlacement> libraries, List<Diagnostic> diagnostics) {
        static Mapped empty() {
            return new Mapped(List.of(), List.of(), List.of(), null, List.of(), List.of());
        }
    }

    /** Primeiro fallo de correspondencia. Mensaxe fixa: nome de columna e índice de fila, nunca valores de cela. */
    static final class Failure extends Exception {
        private static final long serialVersionUID = 1L;
        final String reason;

        Failure(String reason, String message) {
            super(message, null, false, false);
            this.reason = reason;
        }

        Diagnostic diagnostic(int ordinal) {
            return Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, MapSynV1.ID + ":" + reason,
                    MapSynV1.ID + ": " + getMessage(), ordinal, null, MapSynV1.ID);
        }
    }

    private final StepContext ctx;
    private final Responded response;
    private final HashValue artifactHash;
    private final List<String> assumptionIds;
    private final Map<String, List<Integer>> header = new HashMap<>();

    private ColumnMapper(StepContext ctx, Responded response, HashValue artifactHash, List<String> assumptionIds) {
        this.ctx = ctx;
        this.response = response;
        this.artifactHash = artifactHash;
        this.assumptionIds = assumptionIds;
        for (ResultColumn c : response.columns()) {
            header.computeIfAbsent(c.nameLiteral(), k -> new ArrayList<>()).add(c.position());
        }
    }

    static Mapped map(StepContext ctx, Responded response, HashValue artifactHash, List<String> assumptionIds)
            throws Failure {
        ColumnMapper m = new ColumnMapper(ctx, response, artifactHash, assumptionIds);
        try {
            return switch (ctx.operation().kind()) {
                case SYSTEM_IDENTITY -> m.identity();
                case SYSTEM_PROFILE -> m.profile();
                case LIST_LIBRARIES -> m.libraries();
                case LIST_OBJECTS -> m.objects();
            };
        } catch (InvariantViolationException e) {
            // Rede de seguridade: unha restrición do dominio non detectada antes. Non se conserva nada.
            throw new Failure("UNREPRESENTABLE_VALUE", "o dominio rexeita un elemento: " + e.invariant());
        }
    }

    // --- Cabeceira e valores ----------------------------------------------------------------------------------------

    private boolean present(String column) {
        return header.containsKey(column);
    }

    private void checkHeader(List<String> required, List<String> optional) throws Failure {
        List<String> declared = new ArrayList<>(required);
        declared.addAll(optional);
        for (String c : declared) {
            List<Integer> at = header.getOrDefault(c, List.of());
            if (required.contains(c) && at.isEmpty()) {
                throw new Failure("REQUIRED_COLUMN_ABSENT", "columna obrigatoria ausente: " + c);
            }
            if (at.size() > 1) {
                throw new Failure("DUPLICATE_COLUMN", "columna declarada repetida: " + c);
            }
        }
    }

    private ObservedValue value(int row, String column) {
        List<Integer> at = header.get(column);
        if (at == null) {
            return ObservedValue.columnAbsent();
        }
        Cell cell = response.rows().get(row).get(at.get(0));
        return cell instanceof Cell.Value v ? ObservedValue.present(v.raw()) : ObservedValue.sqlNull();
    }

    /** Valores obrigatorios: sempre non NULL; ademais non baleiros onde o dominio o esixe ({@code nonBlank}). */
    private void requireValues(int row, List<String> required, List<String> nonBlank) throws Failure {
        for (String c : required) {
            ObservedValue v = value(row, c);
            if (v.kind() != ObservedValue.Kind.PRESENT || (nonBlank.contains(c) && v.raw().isBlank())) {
                throw new Failure("REQUIRED_VALUE_MISSING", "fila " + row + ": valor obrigatorio NULL ou baleiro en "
                        + c);
            }
        }
    }

    /** INV-OI-4: unha data presente esixe unha encarnación coñecida, que non admite un valor baleiro. */
    private void requireRepresentableCreation(int row) throws Failure {
        ObservedValue created = value(row, MapSynV1.CREATED);
        if (created.kind() == ObservedValue.Kind.PRESENT && created.raw().isBlank()) {
            throw new Failure("UNREPRESENTABLE_VALUE", "fila " + row + ": " + MapSynV1.CREATED
                    + " presente pero baleiro (INV-OI-4 non o admite)");
        }
    }

    private void cardinality(boolean ok, String expected) throws Failure {
        if (!ok) {
            throw new Failure("CARDINALITY", "filas: " + response.rowCount() + "; esperado: " + expected);
        }
    }

    private List<String> presentColumns(List<String> declared) {
        return declared.stream().filter(this::present).toList();
    }

    private Evidence rowEvidence(int row, List<String> columns) {
        return Evidence.catalogRow(ctx.system(), Preservation.PRIMARY_PRESERVED, artifactHash, ctx.ordinal(), row,
                columns, PRODUCED_BY);
    }

    private SortedAttributes attributes(int row, List<String> optional) {
        TreeMap<String, ObservedValue> m = new TreeMap<>();
        for (String c : optional) {
            m.put(c, value(row, c));
        }
        return new SortedAttributes(m);
    }

    private record SortedAttributes(TreeMap<String, ObservedValue> values) {
    }

    private ObjectIncarnation incarnation(ObjectKey key, int row) {
        ObservedValue created = value(row, MapSynV1.CREATED);
        return created.kind() == ObservedValue.Kind.PRESENT
                ? new ObjectIncarnation.Known(key, created.raw())
                : new ObjectIncarnation.Unknown(key, ctx.ordinal(), row);
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    // --- SYSTEM_IDENTITY ----------------------------------------------------------------------------------------------

    private Mapped identity() throws Failure {
        List<String> declared = new ArrayList<>(MapSynV1.IDENTITY_COLUMNS.keySet());
        checkHeader(List.of(), declared);
        if (presentColumns(declared).isEmpty()) {
            throw new Failure("REQUIRED_COLUMN_ABSENT", "ningunha columna de identificador: " + declared);
        }
        cardinality(response.rowCount() == 1, "exactamente 1");

        Evidence e = rowEvidence(0, presentColumns(declared));
        List<ObservedIdentifier> ids = new ArrayList<>();
        String source = "step:" + ctx.ordinal();
        for (Map.Entry<String, IdentifierType> c : MapSynV1.IDENTITY_COLUMNS.entrySet()) {
            ObservedValue v = value(0, c.getKey());
            ids.add(v.kind() == ObservedValue.Kind.PRESENT
                    ? ObservedIdentifier.observed(c.getValue(), v.raw(), response.channel(), source, e.id(),
                            assumptionIds)
                    : ObservedIdentifier.unavailable(c.getValue(), response.channel(), source, e.id(), assumptionIds));
        }
        return new Mapped(List.of(e), List.of(), ids, null, List.of(), List.of());
    }

    // --- SYSTEM_PROFILE -----------------------------------------------------------------------------------------------

    private Mapped profile() throws Failure {
        checkHeader(MapSynV1.PROFILE_REQUIRED, MapSynV1.PROFILE_OPTIONAL);
        cardinality(response.rowCount() >= 1, "1 ou máis (unha por grupo de PTF)");
        Set<String> groups = new HashSet<>();
        for (int row = 0; row < response.rowCount(); row++) {
            requireValues(row, MapSynV1.PROFILE_REQUIRED, List.of(MapSynV1.PTF_GROUP));
            if (!groups.add(value(row, MapSynV1.PTF_GROUP).raw())) {
                throw new Failure("DUPLICATE_VALUE", "fila " + row + ": valor repetido en " + MapSynV1.PTF_GROUP);
            }
            for (String c : List.of(MapSynV1.RELEASE, MapSynV1.JOB_CCSID)) {
                if (!value(row, c).equals(value(0, c))) {
                    throw new Failure("INCONSISTENT_VALUE", "fila " + row + ": " + c + " distinto da fila 0");
                }
            }
        }

        List<String> columns = presentColumns(concat(MapSynV1.PROFILE_REQUIRED, MapSynV1.PROFILE_OPTIONAL));
        List<Evidence> evidence = new ArrayList<>();
        List<PtfGroupObservation> ptf = new ArrayList<>();
        for (int row = 0; row < response.rowCount(); row++) {
            evidence.add(rowEvidence(row, columns));
            ptf.add(new PtfGroupObservation(value(row, MapSynV1.PTF_GROUP).raw(), value(row, MapSynV1.PTF_LEVEL).raw(),
                    rawOrNull(value(row, MapSynV1.PTF_STATUS))));
        }
        SystemProfile p = new SystemProfile(value(0, MapSynV1.RELEASE).raw(), ptf, rawOrNull(value(0, MapSynV1.JOB_CCSID)),
                evidence.stream().map(Evidence::id).toList());
        return new Mapped(evidence, List.of(), List.of(), p, List.of(), List.of());
    }

    private static String rawOrNull(ObservedValue v) {
        return v.kind() == ObservedValue.Kind.PRESENT ? v.raw() : null;
    }

    // --- LIST_LIBRARIES (con ASP-SYN-V1) ------------------------------------------------------------------------------

    private Mapped libraries() throws Failure {
        checkHeader(MapSynV1.LIBRARY_REQUIRED, MapSynV1.LIBRARY_OPTIONAL);
        Set<String> names = new HashSet<>();
        for (int row = 0; row < response.rowCount(); row++) {
            requireValues(row, MapSynV1.LIBRARY_REQUIRED, MapSynV1.LIBRARY_REQUIRED);
            requireRepresentableCreation(row);
            if (!names.add(value(row, MapSynV1.LIBNAME).raw())) {
                throw new Failure("DUPLICATE_VALUE", "fila " + row + ": valor repetido en " + MapSynV1.LIBNAME);
            }
        }

        List<String> columns = presentColumns(concat(MapSynV1.LIBRARY_REQUIRED, MapSynV1.LIBRARY_OPTIONAL));
        List<Evidence> evidence = new ArrayList<>();
        List<ObjectObservation> observations = new ArrayList<>();
        List<LibraryPlacement> placements = new ArrayList<>();
        List<Diagnostic> diagnostics = new ArrayList<>();
        for (int row = 0; row < response.rowCount(); row++) {
            Evidence e = rowEvidence(row, columns);
            String name = value(row, MapSynV1.LIBNAME).raw();
            ObservedValue iaspName = value(row, AspSynV1.IASP_NAME_COLUMN);
            LibraryPlacement.Basis basis = AspSynV1.basis(value(row, AspSynV1.KIND_COLUMN), iaspName);
            String namespace = AspSynV1.namespace(basis, iaspName);
            ObjectKey key = ObjectKey.library(ctx.system(), namespace, name);
            evidence.add(e);
            observations.add(new ObjectObservation(ctx.ordinal(), row, key, incarnation(key, row),
                    attributes(row, MapSynV1.LIBRARY_OPTIONAL).values(), MapSynV1.CREATED, e.id()));
            placements.add(new LibraryPlacement(name, namespace, basis, e.id()));
            if (basis == LibraryPlacement.Basis.IASP) {
                diagnostics.add(Diagnostic.of(DiagnosticSeverity.WARNING, CodeKind.TOOL, AspSynV1.DIAG_UNSUPPORTED_IASP,
                        AspSynV1.ID + ": biblioteca non listable (IASP identificado)", ctx.ordinal(), e.id(),
                        AspSynV1.ID));
            } else if (basis == LibraryPlacement.Basis.UNDETERMINED) {
                diagnostics.add(Diagnostic.of(DiagnosticSeverity.WARNING, CodeKind.TOOL, AspSynV1.DIAG_UNDETERMINED,
                        AspSynV1.ID + ": biblioteca non listable (ASP indeterminado)", ctx.ordinal(), e.id(),
                        AspSynV1.ID));
            }
        }
        return new Mapped(evidence, observations, List.of(), null, placements, diagnostics);
    }

    // --- LIST_OBJECTS -------------------------------------------------------------------------------------------------

    private Mapped objects() throws Failure {
        ListObjects op = (ListObjects) ctx.operation();
        checkHeader(MapSynV1.OBJECT_REQUIRED, MapSynV1.OBJECT_OPTIONAL);
        Set<List<String>> seen = new HashSet<>();
        for (int row = 0; row < response.rowCount(); row++) {
            requireValues(row, MapSynV1.OBJECT_REQUIRED, MapSynV1.OBJECT_REQUIRED);
            requireRepresentableCreation(row);
            ObservedValue lib = value(row, MapSynV1.OBJLIB);
            if (lib.kind() != ObservedValue.Kind.COLUMN_ABSENT
                    && !(lib.kind() == ObservedValue.Kind.PRESENT && lib.raw().equals(op.library()))) {
                throw new Failure("OUT_OF_SCOPE", "fila " + row + ": " + MapSynV1.OBJLIB
                        + " distinto da biblioteca do ámbito");
            }
            String type = value(row, MapSynV1.OBJTYPE).raw();
            if (!op.types().covers(type)) {
                throw new Failure("TYPE_NOT_REQUESTED", "fila " + row + ": tipo non pedido");
            }
            if (!seen.add(List.of(value(row, MapSynV1.OBJNAME).raw(), type))) {
                throw new Failure("DUPLICATE_VALUE", "fila " + row + ": valor repetido en " + MapSynV1.OBJNAME + "+"
                        + MapSynV1.OBJTYPE);
            }
        }

        List<String> columns = presentColumns(concat(MapSynV1.OBJECT_REQUIRED, MapSynV1.OBJECT_OPTIONAL));
        List<Evidence> evidence = new ArrayList<>();
        List<ObjectObservation> observations = new ArrayList<>();
        for (int row = 0; row < response.rowCount(); row++) {
            Evidence e = rowEvidence(row, columns);
            ObjectKey key = new ObjectKey(ctx.system(), Objects.requireNonNull(ctx.libraryNamespace()), op.library(),
                    value(row, MapSynV1.OBJNAME).raw(), value(row, MapSynV1.OBJTYPE).raw());
            evidence.add(e);
            observations.add(new ObjectObservation(ctx.ordinal(), row, key, incarnation(key, row),
                    attributes(row, MapSynV1.OBJECT_OPTIONAL).values(), MapSynV1.CREATED, e.id()));
        }
        return new Mapped(evidence, observations, List.of(), null, List.of(), List.of());
    }
}
