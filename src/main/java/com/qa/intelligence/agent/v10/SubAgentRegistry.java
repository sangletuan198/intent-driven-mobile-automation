package com.qa.intelligence.agent.v10;

/**
 * V10-SAFE Sub-Agent Registry.
 *
 * Defines the immutable set of agent types, their responsibilities,
 * and enforces spawn limits via SpawnGate checks.
 */
public final class SubAgentRegistry {

    // ── Agent types (immutable registry) ──────────────────────────────────

    public enum AgentType {
        /** Output PLAN_JSON only. Spawned once at session start. */
        PLANNER,
        /** One file OR one function per spawn. */
        CODER,
        /** Run test suite, return pass/fail result. */
        TESTER,
        /** Diagnose ONE specific bug. Spawned only after explicit FAILURE. */
        DEBUGGER,
        /** Read/write memory store only. Max 2 calls per session. */
        MEMORY
    }

    // ── Spawn limits (hard — violation = IMMEDIATE HALT) ──────────────────

    static final int MAX_TOTAL_SPAWNS      = 10;
    static final int MAX_RESPAWN_SAME_TYPE = 2;

    // Forbidden keywords per FP-5
    private static final String[] FORBIDDEN_KEYWORDS = {
        "explore", "investigate freely", "try various",
        "iterate until", "keep trying", "experiment with"
    };

    private SubAgentRegistry() {
    }

    // ── SpawnGate ──────────────────────────────────────────────────────────

    public record SpawnRequest(
            AgentType agentType,
            String goal,
            String context,
            int budget,
            String successCriteria) {
    }

    public record SpawnGateResult(boolean allowed, String blockReason) {

        static SpawnGateResult allow() {
            return new SpawnGateResult(true, null);
        }

        static SpawnGateResult block(String reason) {
            return new SpawnGateResult(false, reason);
        }
    }

    /**
     * SPAWN_GATE: validates every spawn before execution.
     * All checks must pass — first failure blocks the spawn.
     */
    public static SpawnGateResult checkSpawnGate(SpawnRequest request, CommanderSession session) {
        if (request.agentType() == null) {
            return SpawnGateResult.block("Agent type not in registry");
        }

        if (session.getTotalSpawns() >= MAX_TOTAL_SPAWNS) {
            return SpawnGateResult.block(
                    "Total spawns (" + session.getTotalSpawns() + ") >= limit " + MAX_TOTAL_SPAWNS + " (SC-9)");
        }

        if (session.getSpawnCount(request.agentType()) >= MAX_RESPAWN_SAME_TYPE) {
            return SpawnGateResult.block(
                    "Agent " + request.agentType() + " re-spawn limit reached (" + MAX_RESPAWN_SAME_TYPE + ")");
        }

        if (session.getIteration() >= session.getMaxIterations()) {
            return SpawnGateResult.block(
                    "Iteration limit reached — no new spawns allowed (FP-6/SC-2)");
        }

        if (request.successCriteria() == null || request.successCriteria().isBlank()) {
            return SpawnGateResult.block(
                    "success_criteria not defined for subtask — spawn rejected (R4)");
        }

        if (request.agentType() == AgentType.DEBUGGER && session.getEvidenceLog().isEmpty()) {
            return SpawnGateResult.block(
                    "debugger-agent requires an explicit FAILURE result first (FP-8)");
        }

        if (request.agentType() == AgentType.MEMORY
                && session.getSpawnCount(AgentType.MEMORY) >= 2) {
            return SpawnGateResult.block(
                    "memory-agent exceeded max 2 calls per session (FP-9)");
        }

        String forbidden = findForbiddenKeyword(request.goal());
        if (forbidden != null) {
            return SpawnGateResult.block(
                    "Objective contains forbidden keyword '" + forbidden + "' (FP-5)");
        }

        return SpawnGateResult.allow();
    }

    private static String findForbiddenKeyword(String objective) {
        if (objective == null) return null;
        String lower = objective.toLowerCase();
        for (String kw : FORBIDDEN_KEYWORDS) {
            if (lower.contains(kw)) return kw;
        }
        return null;
    }
}
