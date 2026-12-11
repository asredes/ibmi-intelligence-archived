package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/**
 * Resultado do preflight do plan completo. Conserva sempre todas as decisións, na orde do plan: as autorizadas, as
 * de biblioteca non permitida e os rexeitamentos.
 */
public sealed interface PreflightResult {

    List<AuthorizationDecision> decisions();

    /** Ningún rexeitamento: o plan pode executarse. Os elementos autorizados emítense despois, un a un. */
    record Approved(OperationAllowlist.ApprovedPlan plan) implements PreflightResult {
        public Approved {
            Require.notNull(plan, "plan");
        }

        @Override
        public List<AuthorizationDecision> decisions() {
            return plan.decisions();
        }
    }

    /**
     * Polo menos un rexeitamento previo á execución. O plan non se executa: non se chama o provedor nin se crea
     * ExtractionRun nin snapshot.
     */
    record PlanRejected(List<AuthorizationDecision> decisions) implements PreflightResult {
        public PlanRejected {
            decisions = List.copyOf(Require.noNullElements(decisions, "decisions"));
            Require.that(decisions.stream().anyMatch(d -> d instanceof AuthorizationDecision.Rejected), "C2-D8",
                    "un plan rexeitado debe ter polo menos un rexeitamento");
        }

        /** Só os rexeitamentos. */
        public List<AuthorizationDecision.Rejected> rejections() {
            return decisions.stream().filter(d -> d instanceof AuthorizationDecision.Rejected)
                    .map(d -> (AuthorizationDecision.Rejected) d).toList();
        }
    }
}
