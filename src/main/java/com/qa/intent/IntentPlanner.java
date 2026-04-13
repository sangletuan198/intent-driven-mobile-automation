package com.qa.intent;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.qa.utils.TextUtils;

public class IntentPlanner {
    private static final Map<Pattern, String> FALLBACK_MAPPINGS = buildFallbackMappings();
    private static final Path CACHE_ROOT = Path.of("artifacts", "mcp-cache");

    private final IntentLibraryRepository intentLibraryRepository = new IntentLibraryRepository();

    public List<String> plan(String goal) {
        return planDetailed(goal, null).resolvedIntents();
    }

    public PlanResult planDetailed(String goal) {
        return planDetailed(goal, null);
    }

    public PlanResult planDetailed(String goal, String currentScreenFingerprint) {
        Object graph = GraphPlannerBridge.loadGraph(CACHE_ROOT.toAbsolutePath().normalize());
        return planDetailed(goal, currentScreenFingerprint, graph);
    }

    public PlanResult planDetailed(String goal, String currentScreenFingerprint, Object graph) {
        Map<String, IntentDefinition> definitions = intentLibraryRepository.loadAll();
        String resolvedIntent = intentLibraryRepository.resolveIntentName(goal, definitions);
        if (resolvedIntent != null) {
            return new PlanResult(
                goal,
                List.of(resolvedIntent),
                TextUtils.normalize(currentScreenFingerprint),
                List.of(),
                GraphPlannerBridge.nextActions(currentScreenFingerprint, graph),
                "intent-library-exact");
        }

        // Tier 2 — graph-aware (via GraphPlannerBridge → GraphAwareExecutionAdvisor)
        GraphPlannerBridge.GraphResult graphResult = GraphPlannerBridge.queryGraph(
                goal, currentScreenFingerprint, graph, intentLibraryRepository, definitions);
        if (graphResult.hasResults()) {
            return new PlanResult(
                goal,
                graphResult.resolvedIntents(),
                TextUtils.normalize(currentScreenFingerprint),
                graphResult.likelyScreenLabels(),
                GraphPlannerBridge.nextActions(currentScreenFingerprint, graph),
                "graph-aware");
        }

        // Tier 3 — regex fallback
        String normalizedGoal = TextUtils.normalize(goal);
        for (Map.Entry<Pattern, String> entry : FALLBACK_MAPPINGS.entrySet()) {
            if (!entry.getKey().matcher(normalizedGoal).find()) {
                continue;
            }

            String mappedIntent = intentLibraryRepository.resolveIntentName(entry.getValue(), definitions);
            if (mappedIntent != null) {
                return new PlanResult(
                    goal,
                    List.of(mappedIntent),
                    TextUtils.normalize(currentScreenFingerprint),
                    List.of(),
                    GraphPlannerBridge.nextActions(currentScreenFingerprint, graph),
                    "fallback-regex");
            }
        }

        String graphStatus = GraphPlannerBridge.graphStatus(graph);
        List<String> triedPatterns = FALLBACK_MAPPINGS.keySet().stream()
            .map(Pattern::pattern)
            .limit(5)
            .toList();
        throw new IllegalStateException(String.format(
            "Goal '%s' (normalized='%s') does not match any intent.%n" +
            "  Tier 1: no exact/alias match in intent_library.json%n" +
            "  Tier 2: graph=%s%n" +
            "  Tier 3: tried %d regex patterns (first 5: %s)%n" +
            "  Fix: add to intent_library.json or add alias.",
            goal, normalizedGoal, graphStatus,
            FALLBACK_MAPPINGS.size(), triedPatterns));
    }

    private static Map<Pattern, String> buildFallbackMappings() {
        Map<Pattern, String> mappings = new LinkedHashMap<>();
        mappings.put(Pattern.compile("pre.?login.*(display|screen|customer)|display ui pre.?login"),
            "display UI Pre-Login với customer");
        mappings.put(Pattern.compile("contact us.*buttons?|buttons?.*contact us"), "verify contact us buttons");
        mappings.put(Pattern.compile("contact us.*(info|information)|contact information"), "verify contact us information");
        mappings.put(Pattern.compile("faq.*categor|display faq|faq.*display"), "verify faqs categories");
        mappings.put(Pattern.compile("more.*(quick actions|popup|buttons)"), "verify more popup quick actions");
        mappings.put(Pattern.compile("onboarding.*get started"), "verify onboarding get started screen");
        mappings.put(Pattern.compile("onboarding.*phone number screen"), "verify onboarding phone number screen");
        mappings.put(Pattern.compile("invalid phone"), "verify onboarding invalid phone number error");
        mappings.put(Pattern.compile("verify your number"), "verify onboarding verify your number popup");
        mappings.put(Pattern.compile("existing phone|already exist popup|already linked"), "verify onboarding existing phone popup");
        mappings.put(Pattern.compile("terms? and conditions"), "verify onboarding terms and conditions sheet");
        mappings.put(Pattern.compile("sms message"), "verify onboarding sms message screen");
        mappings.put(Pattern.compile("verified.*identity verification|identity verification.*verified"),
            "verify onboarding verified and identity verification flow");
        mappings.put(Pattern.compile("not verified"), "verify onboarding not verified screen");
        mappings.put(Pattern.compile("link with vneid"), "verify onboarding link with vneid screen interactions");
        return Map.copyOf(mappings);
    }

    public record PlanResult(
        String goal,
        List<String> resolvedIntents,
        String currentScreenFingerprint,
        List<String> likelyScreens,
        List<String> nextActions,
        String planningSource
    ) {
    }
}
