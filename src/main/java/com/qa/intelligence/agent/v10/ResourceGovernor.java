package com.qa.intelligence.agent.v10;

/**
 * V10-SAFE Resource Governor (GATE).
 *
 * Non-negotiable gate enforced BEFORE any execution begins.
 * Rules R1-R5 must all pass; first failure blocks execution.
 */
public final class ResourceGovernor {

    private ResourceGovernor() {
    }

    public enum RejectionCode {
        R1, // plan subtasks > 5
        R2, // single subtask tokens > 2000
        R3, // session budget exhausted
        R4, // subtask missing success_criteria
        R5  // subtask missing expected_artifact
    }

    public record GovernorResult(boolean passed, RejectionCode code, String reason) {

        static GovernorResult pass() {
            return new GovernorResult(true, null, null);
        }

        static GovernorResult reject(RejectionCode code, String reason) {
            return new GovernorResult(false, code, reason);
        }
    }

    // ── Individual rules ───────────────────────────────────────────────────

    /**
     * R1: subtasks.length > max_plan_subtasks → REJECT plan.
     */
    public static GovernorResult checkPlanSize(CommanderReport.PlanJson plan, CommanderSession session) {
        int max = session.getMaxPlanSubtasks();
        if (plan.subtasks().size() > max) {
            return GovernorResult.reject(
                    RejectionCode.R1,
                    "Plan has " + plan.subtasks().size() + " subtasks — max is " + max
                            + " (R1). Request a condensed version.");
        }
        return GovernorResult.pass();
    }

    /**
     * R2: single subtask token_estimate > max_tokens_per_agent → SPLIT required.
     */
    public static GovernorResult checkSubtaskSize(CommanderReport.SubTask subtask, CommanderSession session) {
        int max = session.getMaxTokensPerAgent();
        if (subtask.tokenEstimate() > max) {
            return GovernorResult.reject(
                    RejectionCode.R2,
                    "Subtask '" + subtask.id() + "' estimated " + subtask.tokenEstimate()
                            + " tokens — exceeds " + max + " (R2). Split before spawning.");
        }
        return GovernorResult.pass();
    }

    /**
     * R3: session token budget exhausted → HALT immediately.
     */
    public static GovernorResult checkBudget(CommanderSession session) {
        if (session.getTokensRemaining() <= 0) {
            return GovernorResult.reject(
                    RejectionCode.R3,
                    "Session token budget exhausted ("
                            + session.getTokenUsed() + "/" + session.getSessionTokenBudget()
                            + ") — HALT (R3/SC-7)");
        }
        return GovernorResult.pass();
    }

    /**
     * R4: subtask without measurable success_criteria → REJECT.
     */
    public static GovernorResult checkSuccessCriteria(CommanderReport.SubTask subtask) {
        if (subtask.successCriteria() == null || subtask.successCriteria().isBlank()) {
            return GovernorResult.reject(
                    RejectionCode.R4,
                    "Subtask '" + subtask.id() + "' has no success_criteria — rejected (R4)");
        }
        return GovernorResult.pass();
    }

    /**
     * R5: subtask without expected_artifact → REJECT (FP-1).
     */
    public static GovernorResult checkArtifactTarget(CommanderReport.SubTask subtask) {
        if (subtask.expectedArtifact() == null || subtask.expectedArtifact().isBlank()) {
            return GovernorResult.reject(
                    RejectionCode.R5,
                    "Subtask '" + subtask.id() + "' has no expected_artifact — spawn rejected (R5/FP-1)");
        }
        return GovernorResult.pass();
    }

    // ── Full plan validation ───────────────────────────────────────────────

    /**
     * Validates the full PLAN_JSON: budget + R1 + R2 + R4 + R5 for all subtasks.
     * Returns the first failing result, or pass if all checks succeed.
     */
    public static GovernorResult validatePlan(CommanderReport.PlanJson plan, CommanderSession session) {
        GovernorResult budget = checkBudget(session);
        if (!budget.passed()) return budget;

        GovernorResult size = checkPlanSize(plan, session);
        if (!size.passed()) return size;

        for (CommanderReport.SubTask subtask : plan.subtasks()) {
            GovernorResult criteria = checkSuccessCriteria(subtask);
            if (!criteria.passed()) return criteria;

            GovernorResult artifact = checkArtifactTarget(subtask);
            if (!artifact.passed()) return artifact;

            GovernorResult tokens = checkSubtaskSize(subtask, session);
            if (!tokens.passed()) return tokens;
        }

        return GovernorResult.pass();
    }
}
