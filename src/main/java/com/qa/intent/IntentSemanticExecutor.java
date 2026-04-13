package com.qa.intent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.qa.driver.DriverManager;
import com.qa.pages.onboarding.OnboardingPage;
import com.qa.pages.pre_login.ContactUsPage;
import com.qa.pages.pre_login.FAQsPage;
import com.qa.pages.pre_login.MorePage;
import com.qa.pages.pre_login.PreLoginPage;
import com.qa.utils.GlobalParams;
import com.qa.utils.PropertyManager;
import com.qa.utils.TestUtils;
import com.qa.utils.TextUtils;

import io.appium.java_client.AppiumDriver;

public class IntentSemanticExecutor {
    private final OnboardingPage onboardingPage = new OnboardingPage();
    private final PreLoginPage preLoginPage = new PreLoginPage();
    private final ContactUsPage contactUsPage = new ContactUsPage();
    private final FAQsPage faqsPage = new FAQsPage();
    private final MorePage morePage = new MorePage();
    private final TestUtils utils = new TestUtils();
    private final GlobalParams params = GlobalParams.getInstance();

    private final DeviceSemanticActions deviceActions = new DeviceSemanticActions(this);
    private final OnboardingSemanticActions onboardingActions = new OnboardingSemanticActions(this);
    private final PreLoginSemanticActions preLoginActions = new PreLoginSemanticActions(this);

    private final Map<String, Runnable> actions = buildActions();
    private final Map<String, Consumer<String>> valueActions = buildValueActions();
    private final Map<String, BooleanSupplier> assertions = buildAssertions();

    public void invoke(String handler, String value) {
        Runnable action = actions.get(TextUtils.normalize(handler));
        if (action != null) {
            action.run();
            return;
        }

        Consumer<String> valueAction = valueActions.get(TextUtils.normalize(handler));
        if (valueAction != null) {
            valueAction.accept(value);
            return;
        }

        throw new IllegalArgumentException("Unsupported semantic intent action: " + handler);
    }

    public void assertCondition(String handler, String message) {
        BooleanSupplier assertion = assertions.get(TextUtils.normalize(handler));
        if (assertion == null) {
            throw new IllegalArgumentException("Unsupported semantic intent assertion: " + handler);
        }

        String failureMessage = message;
        if (failureMessage == null || failureMessage.isBlank()) {
            failureMessage = "Intent semantic assertion failed: " + handler;
        }
        Assertions.assertTrue(assertion.getAsBoolean(), failureMessage);
    }

    private Map<String, Runnable> buildActions() {
        Map<String, Runnable> map = new LinkedHashMap<>();
        DeviceSemanticRegistry.registerActions(this, map);
        OnboardingSemanticRegistry.registerActions(this, map);
        PreLoginSemanticRegistry.registerActions(this, map);
        return Map.copyOf(map);
    }

    private Map<String, Consumer<String>> buildValueActions() {
        Map<String, Consumer<String>> map = new LinkedHashMap<>();
        DeviceSemanticRegistry.registerValueActions(this, map);
        OnboardingSemanticRegistry.registerValueActions(this, map);
        PreLoginSemanticRegistry.registerValueActions(this, map);
        return Map.copyOf(map);
    }

    private Map<String, BooleanSupplier> buildAssertions() {
        Map<String, BooleanSupplier> map = new LinkedHashMap<>();
        DeviceSemanticRegistry.registerAssertions(this, map);
        OnboardingSemanticRegistry.registerAssertions(this, map);
        PreLoginSemanticRegistry.registerAssertions(this, map);
        return Map.copyOf(map);
    }

    String key(String value) {
        return TextUtils.normalize(value);
    }

    AppiumDriver driver() {
        return new DriverManager().getDriver();
    }

    OnboardingPage onboardingPage() {
        return onboardingPage;
    }

    PreLoginPage preLoginPage() {
        return preLoginPage;
    }

    ContactUsPage contactUsPage() {
        return contactUsPage;
    }

    FAQsPage faqsPage() {
        return faqsPage;
    }

    MorePage morePage() {
        return morePage;
    }

    DeviceSemanticActions deviceActions() {
        return deviceActions;
    }

    OnboardingSemanticActions onboardingActions() {
        return onboardingActions;
    }

    PreLoginSemanticActions preLoginActions() {
        return preLoginActions;
    }

    TestUtils utils() {
        return utils;
    }

    GlobalParams params() {
        return params;
    }

    void swipeWithinScreen(String direction, double topRatio, double bottomRatio, double widthRatio, double percent) {
        Map<String, Object> windowSize = Map.of(
            "width", driver().manage().window().getSize().getWidth(),
            "height", driver().manage().window().getSize().getHeight());
        int width = ((Number) windowSize.get("width")).intValue();
        int height = ((Number) windowSize.get("height")).intValue();
        int swipeWidth = Math.max(1, (int) (width * widthRatio));
        int swipeHeight = Math.max(1, (int) (height * (bottomRatio - topRatio)));
        int left = Math.max(0, (width - swipeWidth) / 2);
        int top = Math.max(0, (int) (height * topRatio));
        if (isAndroid()) {
            driver().executeScript("mobile: swipeGesture", Map.of(
                "left", left,
                "top", top,
                "width", swipeWidth,
                "height", swipeHeight,
                "direction", direction,
                "percent", percent));
        } else {
            driver().executeScript("mobile: swipe", Map.of(
                "direction", direction));
        }
    }

    void hideKeyboard() {
        try {
            driver().executeScript("mobile: hideKeyboard");
        } catch (Exception ignored) {
        }
    }

    boolean isCurrentScreenStable() {
        String source = driver().getPageSource();
        return source != null && !source.isEmpty();
    }

    boolean isKeyboardVisible() {
        Object result = driver().executeScript("mobile: isKeyboardShown");
        return Boolean.TRUE.equals(result);
    }

    boolean pageSourceContainsAll(String... tokens) {
        return sourceContainsAll(driver().getPageSource(), tokens);
    }

    boolean waitUntilPageSourceContainsAll(int timeoutSeconds, String... tokens) {
        try {
            new WebDriverWait(driver(), java.time.Duration.ofSeconds(timeoutSeconds))
                .until(d -> sourceContainsAll(d.getPageSource(), tokens));
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Waits until two consecutive page-source reads are identical (animation done).
     *  Polls every {@code pollMs} ms, gives up after {@code maxSeconds}. */
    void waitUntilPageSourceStable(int maxSeconds, int pollMs) {
        long deadline = System.currentTimeMillis() + maxSeconds * 1000L;
        String prev = null;
        while (System.currentTimeMillis() < deadline) {
            String curr = driver().getPageSource();
            if (curr != null && curr.equals(prev)) return;
            prev = curr;
            try { Thread.sleep(pollMs); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
        }
    }

    /** Waits until the iOS keyboard is no longer shown (max {@code maxSeconds}). */
    void waitUntilKeyboardHidden(int maxSeconds) {
        try {
            new WebDriverWait(driver(), java.time.Duration.ofSeconds(maxSeconds))
                .until(d -> !isKeyboardVisible());
        } catch (Exception ignored) {}
    }

    boolean sourceContainsAll(String source, String... tokens) {
        if (source == null || source.isBlank()) {
            return false;
        }
        String normalizedSource = source.toLowerCase();
        for (String token : tokens) {
            if (token == null || token.isBlank()) {
                continue;
            }
            if (!normalizedSource.contains(token.toLowerCase())) {
                return false;
            }
        }
        return true;
    }

    void tapVisibleElement(By primaryLocator, By fallbackLocator) {
        if (tapVisibleElement(primaryLocator)) {
            return;
        }
        if (tapVisibleElement(fallbackLocator)) {
            return;
        }
        new WebDriverWait(driver(), java.time.Duration.ofSeconds(5))
            .until(ExpectedConditions.visibilityOfElementLocated(fallbackLocator))
            .click();
    }

    private boolean tapVisibleElement(By locator) {
        try {
            new WebDriverWait(driver(), java.time.Duration.ofSeconds(5))
                .until(ExpectedConditions.elementToBeClickable(locator))
                .click();
            return true;
        } catch (Exception ignored) {
        }

        try {
            var element = new WebDriverWait(driver(), java.time.Duration.ofSeconds(5))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
            try {
                element.click();
            } catch (Exception ignored) {
                var rect = element.getRect();
                String gesture = isAndroid() ? "mobile: clickGesture" : "mobile: tap";
                driver().executeScript(gesture, Map.of(
                    "x", rect.getX() + Math.max(1, rect.getWidth() / 2),
                    "y", rect.getY() + Math.max(1, rect.getHeight() / 2)));
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    boolean isVisibleText(String value) {
        String escaped = TextUtils.escapeXpath(value);
        String xpath = isAndroid()
            ? "//*[@content-desc=\"" + escaped + "\" or @text=\"" + escaped + "\"]"
            : "//*[@name=\"" + escaped + "\" or @label=\"" + escaped + "\"]";
        return !driver().findElements(By.xpath(xpath)).isEmpty();
    }

    String safeCurrentActivity() {
        try {
            Object value = driver().getCapabilities().getCapability("appium:appActivity");
            if (driver().getClass().getName().contains("AndroidDriver")) {
                Object activity = driver().getClass().getMethod("currentActivity").invoke(driver());
                return activity == null ? String.valueOf(value) : activity.toString();
            }
            return value == null ? "" : value.toString();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return "";
        }
    }

    String safeCurrentPackage() {
        try {
            Object value = driver().getCapabilities().getCapability("appium:appPackage");
            if (driver().getClass().getName().contains("AndroidDriver")) {
                Object currentPackage = driver().getClass().getMethod("getCurrentPackage").invoke(driver());
                return currentPackage == null ? String.valueOf(value) : currentPackage.toString();
            }
            return value == null ? "" : value.toString();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return "";
        }
    }

    String compactSourceSnippet(String source) {
        if (source == null || source.isBlank()) {
            return "";
        }
        return source.lines()
            .map(String::trim)
            .filter(line -> !line.isEmpty())
            .limit(8)
            .collect(Collectors.joining(" "))
            .replaceAll("\\s+", " ")
            .trim();
    }

    org.openqa.selenium.WebElement findCalculatorEditText(int index) {
        String editTextClass = isAndroid() ? "android.widget.EditText" : "XCUIElementTypeTextField";
        List<org.openqa.selenium.WebElement> fields = driver().findElements(By.className(editTextClass));
        // iOS: wait for field to render if not yet visible (exchange rate screens render async)
        if (!isAndroid() && fields.isEmpty()) {
            try {
                new WebDriverWait(driver(), java.time.Duration.ofSeconds(5))
                    .until(d -> !d.findElements(By.className("XCUIElementTypeTextField")).isEmpty());
            } catch (Exception ignored) {}
            fields = driver().findElements(By.className(editTextClass));
        }
        // iOS fallback: some calculator screens use XCUIElementTypeTextView instead
        if (!isAndroid() && fields.isEmpty()) {
            editTextClass = "XCUIElementTypeTextView";
            fields = driver().findElements(By.className(editTextClass));
        }
        if (!isAndroid() && fields.isEmpty()) {
            editTextClass = "XCUIElementTypeSearchField";
            fields = driver().findElements(By.className(editTextClass));
        }
        if (index < 0 || index >= fields.size()) {
            throw new IllegalStateException("Calculator input field index out of range: " + index
                + " (found " + fields.size() + " fields)");
        }
        By indexedLocator = By.xpath("(//" + editTextClass + ")[" + (index + 1) + "]");
        return new WebDriverWait(driver(), java.time.Duration.ofSeconds(5))
            .until(ExpectedConditions.visibilityOfElementLocated(indexedLocator));
    }

    boolean elementWithSelectedStateExists(By primaryLocator, By fallbackLocator) {
        try {
            return !driver().findElements(primaryLocator).isEmpty();
        } catch (Exception ignored) {
        }
        try {
            return !driver().findElements(fallbackLocator).isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    boolean isAndroid() {
        return "android".equalsIgnoreCase(params.getPlatformName());
    }

    void requireLocalAndroid(String capability) {
        Assumptions.assumeTrue(params.isLocal() && isAndroid(),
            capability + " is supported only on local Android devices. BrowserStack uses session-level config.");
    }

    String getAppId() {
        String capabilityKey = isAndroid() ? "appPackage" : "bundleId";
        Object capabilityValue = driver().getCapabilities().getCapability(capabilityKey);
        if (capabilityValue != null) {
            String resolved = capabilityValue.toString().trim();
            if (!resolved.isEmpty()) {
                return resolved;
            }
        }

        var props = new PropertyManager().getProps();
        return isAndroid()
            ? props.getProperty("android.appPackage")
            : props.getProperty("ios.bundleId");
    }

    void activateCurrentApp() {
        if (isAndroid()) {
            Object activityCap = driver().getCapabilities().getCapability("appActivity");
            String appActivity = activityCap != null ? activityCap.toString() : "";
            driver().executeScript("mobile: startActivity", Map.of(
                "appPackage", getAppId(),
                "appActivity", appActivity
            ));
        } else {
            driver().executeScript("mobile: activateApp", Map.of("bundleId", getAppId()));
        }
    }
}
