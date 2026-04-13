package com.qa.intent;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.By;

import com.qa.pages.base.BasePage;

import io.appium.java_client.AppiumBy;

// TECH DEBT: IntentExecutor extends BasePage only for click/sendKeys/isVisible/hideKeyboard helpers.
// Consider extracting those into a composition-based helper instead of inheritance.
public class IntentExecutor extends BasePage {
    private static final int MAX_INTENT_DEPTH = 10;
    private final IntentExpander expander = new IntentExpander();
    private final IntentSemanticExecutor semanticExecutor = new IntentSemanticExecutor();

    public void execute(String intent) {
        execute(intent, null, null);
    }

    public void execute(String intent, String screenHash, Map<String, String> variables) {
        execute(intent, screenHash, variables, new java.util.LinkedHashSet<>());
    }

    private void execute(String intent, String screenHash, Map<String, String> variables, java.util.Set<String> visited) {
        if (visited.size() >= MAX_INTENT_DEPTH) {
            throw new IllegalStateException("Intent execution depth exceeded " + MAX_INTENT_DEPTH + ". Chain: " + visited);
        }
        if (!visited.add(intent)) {
            throw new IllegalStateException("Circular intent reference detected: '" + intent + "'. Chain: " + visited);
        }
        List<IntentStep> steps = expander.expand(intent, screenHash, variables);
        for (IntentStep step : steps) {
            executeStep(step, variables, visited);
        }
    }

    public void verify(String intent) {
        execute(intent);
    }

    public void verify(String intent, String screenHash, Map<String, String> variables) {
        execute(intent, screenHash, variables);
    }

    private void executeStep(IntentStep step, Map<String, String> variables, java.util.Set<String> visited) {
        String action = step.getAction();
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Intent step action must not be blank");
        }

        switch (action) {
            case "tap" -> click(toBy(step));
            case "input" -> {
                Objects.requireNonNull(step.getValue(), "Intent input step requires a value for target " + step.getTarget());
                sendKeys(toBy(step), step.getValue());
                hideKeyboard();
            }
            case "verify" -> Assertions.assertTrue(
                    isVisible(toBy(step), LONG_WAIT_SECONDS),
                    "Intent verify failed for target " + readableTarget(step));
            case "invoke" -> semanticExecutor.invoke(step.getTarget(), step.getValue());
            case "assert" -> semanticExecutor.assertCondition(step.getTarget(), step.getValue());
            case "intent" -> execute(step.getTarget(), step.getScreenHash(), variables, visited);
            default -> throw new IllegalArgumentException("Unsupported intent action: " + action);
        }
    }

    private By toBy(IntentStep step) {
        String strategy = step.getStrategy();
        String locator = step.getLocator();
        if (strategy == null || locator == null || strategy.isBlank() || locator.isBlank()) {
            throw new IllegalArgumentException("Intent step is missing locator information for target " + readableTarget(step));
        }

        return switch (strategy) {
            case "accessibility id" -> AppiumBy.accessibilityId(locator);
            case "id", "resource-id" -> By.id(locator);
            case "xpath" -> By.xpath(locator);
            case "iOSNsPredicateString" -> AppiumBy.iOSNsPredicateString(locator);
            case "iOSClassChain" -> AppiumBy.iOSClassChain(locator);
            default -> throw new IllegalArgumentException("Unsupported locator strategy: " + strategy);
        };
    }

    private String readableTarget(IntentStep step) {
        if (step.getResolvedTarget() != null && !step.getResolvedTarget().isBlank()) {
            return step.getResolvedTarget();
        }
        return step.getTarget();
    }
}
