package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.system.PolicyRule;

/**
 * Decisión da allowlist para unha operación. Sempre leva a versión da allowlist que a tomou (a súa persistencia no
 * snapshot queda para C5, C2-D13). Unha decisión non é un elemento autorizado: os elementos só os emite
 * {@link OperationAllowlist#issue} a partir dun plan aprobado.
 */
public sealed interface AuthorizationDecision {

    CatalogOperation operation();

    String allowlistVersion();

    /** A operación pode enviarse ao provedor. */
    record Permitted(CatalogOperation operation, OperationClassification classification, String allowlistVersion)
            implements AuthorizationDecision {
        public Permitted {
            Require.notNull(operation, "operation");
            Require.notNull(classification, "classification");
            Require.nonBlank(allowlistVersion, "allowlistVersion");
        }
    }

    /**
     * A biblioteca non está en {@code allowed_libraries} (B2.2, regra 5). Non é un erro do plan: no fluxo de extracción
     * convértese exclusivamente en {@code NotAttempted(POLICY, ALLOWED_LIBRARIES)}, e a cobertura do dominio dá
     * {@code SCOPE_UNAVAILABLE_BY_POLICY}.
     */
    record LibraryNotAllowed(ListObjects operation, PolicyRule rule, String detail, String allowlistVersion)
            implements AuthorizationDecision {
        public LibraryNotAllowed {
            Require.notNull(operation, "operation");
            Require.that(rule == PolicyRule.ALLOWED_LIBRARIES, "INV-COV-4",
                    "unha biblioteca non permitida só se rexistra coa regra de bibliotecas permitidas");
            Require.nonBlank(detail, "detail");
            Require.nonBlank(allowlistVersion, "allowlistVersion");
        }

        /** Execución do dominio correspondente: o paso non se intenta por política. */
        public StepExecution.NotAttempted toNotAttempted() {
            return new StepExecution.NotAttempted(NotAttemptedReason.POLICY, rule, detail);
        }
    }

    /** Rexeitamento previo á execución: fai rexeitar o plan enteiro. */
    record Rejected(CatalogOperation operation, PreExecutionRejection reason, String allowlistVersion)
            implements AuthorizationDecision {
        public Rejected {
            Require.notNull(operation, "operation");
            Require.notNull(reason, "reason");
            Require.nonBlank(allowlistVersion, "allowlistVersion");
        }
    }
}
