package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.ProfileMode;

/**
 * Rexeitamento previo á execución (C2-D8). Non é un paso do snapshot nin usa {@code NotAttemptedReason}: o plan
 * enteiro rexéitase antes de executar nada (sen ExtractionRun nin snapshot). A biblioteca non permitida non é un
 * rexeitamento: é {@link AuthorizationDecision.LibraryNotAllowed}.
 */
public sealed interface PreExecutionRejection {

    /** Categoría do rexeitamento. */
    enum Category {
        /** Parámetro inválido: erro de validación. */
        VALIDATION,
        /** Operación non permitida polo modo: erro de autorización. */
        AUTHORIZATION,
        /** Operación non declarada polo provedor: incompatibilidade. */
        INCOMPATIBILITY,
        /** Provedor incompatible co perfil: erro de configuración. */
        CONFIGURATION
    }

    Category category();

    /** Explicación literal e determinista. */
    String detail();

    /** Parámetro estruturalmente inválido ({@value ParameterStructure#RULE_ID}). */
    record InvalidParameter(String parameter, String detail) implements PreExecutionRejection {
        public InvalidParameter {
            Require.nonBlank(parameter, "parameter");
            Require.nonBlank(detail, "detail");
        }

        @Override
        public Category category() {
            return Category.VALIDATION;
        }
    }

    /** O modo do perfil non permite a operación (B6.3). */
    record OperationNotPermittedInMode(OperationKind kind, ProfileMode mode, String detail)
            implements PreExecutionRejection {
        public OperationNotPermittedInMode {
            Require.notNull(kind, "kind");
            Require.notNull(mode, "mode");
            Require.nonBlank(detail, "detail");
        }

        @Override
        public Category category() {
            return Category.AUTHORIZATION;
        }
    }

    /** O provedor non declara a operación no seu manifesto. */
    record OperationNotDeclaredByProvider(OperationKind kind, String providerId, String detail)
            implements PreExecutionRejection {
        public OperationNotDeclaredByProvider {
            Require.notNull(kind, "kind");
            Require.nonBlank(providerId, "providerId");
            Require.nonBlank(detail, "detail");
        }

        @Override
        public Category category() {
            return Category.INCOMPATIBILITY;
        }
    }

    /** O provedor non corresponde ao perfil ou á execución. */
    record ProviderIncompatibleWithProfile(Mismatch mismatch, String detail) implements PreExecutionRejection {
        /** Que non coincide. */
        public enum Mismatch {
            /** O provedor non é o declarado no perfil ({@code ConnectionProfile.providerId}). */
            PROVIDER_ID,
            /** O provedor implementa outra versión do contrato. */
            CONTRACT_VERSION,
            /** A orixe declarada polo provedor non é a da execución (D-5). */
            DATA_ORIGIN
        }

        public ProviderIncompatibleWithProfile {
            Require.notNull(mismatch, "mismatch");
            Require.nonBlank(detail, "detail");
        }

        @Override
        public Category category() {
            return Category.CONFIGURATION;
        }
    }
}
