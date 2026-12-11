package ibmi.intelligence.application.catalog.provider;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Manifesto dun provedor (C2-D5). Envolve o {@link ProviderDescriptor} do dominio, que non se modifica, e engade os
 * datos que necesita a aplicación. É inmutable.
 *
 * <p><b>Capacidade declarada non é capacidade comprobada.</b> {@code declaredOperations} só di o que o provedor afirma
 * soportar, e úsase só para rexeitar un plan antes da execución. A capacidade do sistema segue sendo a
 * {@code Capability} do dominio, que require evidencia; ningún código crea unha {@code Capability} a partir deste
 * manifesto.
 *
 * @param descriptor descriptor do dominio; o seu {@code kind} debe ser {@code kind.name()}
 * @param contractVersion versión do contrato que implementa o provedor
 * @param kind tipo de provedor
 * @param declaredOrigin orixe dos datos que produce (D-5)
 * @param declaredOperations operacións que declara soportar; polo menos unha
 * @param declaredLimitations limitacións declaradas, literais
 * @param fingerprint pegada do provedor (por exemplo, o hash do corpus de gravacións); opcional
 */
public record ProviderManifest(ProviderDescriptor descriptor, String contractVersion, ProviderKind kind,
                               DataOrigin declaredOrigin, Set<OperationKind> declaredOperations,
                               List<String> declaredLimitations, String fingerprint) {
    public ProviderManifest {
        Require.notNull(descriptor, "descriptor");
        Require.nonBlank(contractVersion, "contractVersion");
        Require.notNull(kind, "kind");
        Require.that(kind.name().equals(descriptor.kind()), "C2-D5",
                "o tipo do manifesto (" + kind + ") non coincide co do descriptor (" + descriptor.kind() + ")");
        Require.notNull(declaredOrigin, "declaredOrigin");
        Require.noNullElements(declaredOperations, "declaredOperations");
        Require.that(!declaredOperations.isEmpty(), "C2-D5", "o provedor debe declarar polo menos unha operación");
        declaredOperations = Collections.unmodifiableSet(EnumSet.copyOf(declaredOperations));
        for (String l : Require.noNullElements(declaredLimitations, "declaredLimitations")) {
            Require.nonBlank(l, "declaredLimitations[]");
        }
        declaredLimitations = List.copyOf(declaredLimitations);
        if (fingerprint != null) {
            Require.nonBlank(fingerprint, "fingerprint");
        }
    }

    public String providerId() {
        return descriptor.providerId();
    }

    /** O provedor declara esta operación? Non di nada sobre o sistema. */
    public boolean declares(OperationKind kind) {
        return declaredOperations.contains(kind);
    }
}
