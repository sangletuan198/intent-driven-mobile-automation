package com.qa.intelligence.agent.v10;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * V10-SAFE Loop Guard.
 *
 * Prevents infinite agent loops via:
 * - action_hash deduplication (SC-3)
 * - evidence change detection (SC-4)
 * - iteration limit enforcement (SC-2)
 * - confidence threshold (SC-5)
 */
public final class LoopGuard {

    private LoopGuard() {
    }

    public enum HaltReason {
        LOOP_DETECTED,
        NO_NEW_EVIDENCE,
        ITERATION_LIMIT,
        LOW_CONFIDENCE
    }

    public record GuardResult(boolean shouldHalt, HaltReason reason, String detail) {

        static GuardResult pass() {
            return new GuardResult(false, null, null);
        }

        static GuardResult halt(HaltReason reason, String detail) {
            return new GuardResult(true, reason, detail);
        }
    }

    // ── Hash computation ───────────────────────────────────────────────────

    /**
     * action_hash = SHA-256(agentType + "|" + objective + "|" + contextSummary).
     * Returns first 16 hex chars — sufficient for dedup within a session.
     */
    public static String computeActionHash(
            SubAgentRegistry.AgentType agentType,
            String objective,
            String contextSummary) {

        String raw = agentType.name()
                + "|" + normalize(objective)
                + "|" + normalize(contextSummary);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(raw.hashCode());
        }
    }

    // ── Guard checks ───────────────────────────────────────────────────────

    /** SC-3: HALT if action_hash already seen this session. */
    public static GuardResult checkHash(String actionHash, CommanderSession session) {
        if (session.hasHash(actionHash)) {
            return GuardResult.halt(
                    HaltReason.LOOP_DETECTED,
                    "Duplicate action_hash detected: " + actionHash + " (SC-3)");
        }
        return GuardResult.pass();
    }

    /** SC-4: HALT if no new evidence or same evidence as last iteration. */
    public static GuardResult checkEvidence(String newEvidence, CommanderSession session) {
        if (newEvidence == null || newEvidence.isBlank()) {
            return GuardResult.halt(
                    HaltReason.NO_NEW_EVIDENCE,
                    "No evidence produced this iteration (SC-4)");
        }
        String last = session.getLastEvidence();
        if (last != null && last.equals(newEvidence)) {
            return GuardResult.halt(
                    HaltReason.NO_NEW_EVIDENCE,
                    "Evidence unchanged from previous iteration (SC-4): " + newEvidence);
        }
        return GuardResult.pass();
    }

    /** SC-2: HALT if iteration >= max_iterations. */
    public static GuardResult checkIteration(CommanderSession session) {
        if (session.getIteration() >= session.getMaxIterations()) {
            return GuardResult.halt(
                    HaltReason.ITERATION_LIMIT,
                    "iteration " + session.getIteration()
                            + " >= max " + session.getMaxIterations() + " (SC-2)");
        }
        return GuardResult.pass();
    }

    /** SC-5: HALT if confidence < 0.4. */
    public static GuardResult checkConfidence(double confidence) {
        if (confidence < 0.4) {
            return GuardResult.halt(
                    HaltReason.LOW_CONFIDENCE,
                    "confidence " + confidence + " < 0.4 threshold (SC-5)");
        }
        return GuardResult.pass();
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}
