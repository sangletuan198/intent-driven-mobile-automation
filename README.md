# Intent-Driven Mobile Automation

**Cross-platform BDD framework for mobile banking super-applications**

> Java 21 / Maven | Cucumber 7 + JUnit 5 | Appium 10.1.0 + Selenium 4 | BrowserStack

---

## Overview

A five-layer pipeline framework that replaces fragile locator-coupled mobile tests with **intent-driven execution**. Gherkin scenarios reference business intents (e.g. `"check_exchange_rate"`) instead of Appium selectors — the framework resolves intents to platform-specific actions at runtime via a centrally governed `ui-map.json`.

**Key metrics:**
- **1,100+ LOC** core Java engine (intent resolution + orchestration)
- **5,000+ lines** of configuration (ui-map + intent library)
- **5 storage layers** with dependency-chain invalidation
- **17 AI-assisted skills** for automated diagnosis and patching
- **6 sub-agent types** with parallel-safe execution
- **7 named orchestration loops** with human gates at every decision point

---

## Architecture

```
Feature (.feature)
  |
  v
GoalDrivenStepDef / IntentDrivenStepDef
  |
  v
GoalExecutor (goal decomposition)
  |
  v
IntentPlanner (3-tier resolution: exact key -> graph-aware -> regex)
  |
  v
IntentExecutor (step-by-step execution)
  |
  v
IntentSemanticExecutor (semantic action dispatch)
  |                          |
  v                          v
SemanticActions          UiMapLookupService
(PreLogin / Onboarding   (ui-map.json -> Appium By)
 / Device)                   |
  |                          v
  v                     AppiumDriver -> Device
SemanticRegistry
(oracle assertions)
```

### Five-Layer Storage Architecture

```
[Layer 1]           [Layer 2]          [Layer 3]          [Layer 4]          [Layer 5]
MCP Cache    --->   ui-map.json  --->  Intent Library --> .feature     ---> Oracle
(screenshots,       (element key ->    (intent name ->    (Gherkin          (semantic
 page-source,        Appium selector,   steps + actions    scenarios)        assertions)
 candidates)         platform-split)    + targets)

OWNER:              OWNER:             OWNER:             OWNER:             OWNER:
/capture            /locator           /intent            /testcase          /oracle
```

**Dependency rule:** Change at layer N invalidates layers N+1 through 5 downstream.

---

## Core Components

| Component | LOC | Purpose |
|-----------|-----|---------|
| `IntentPlanner.java` | 121 | Three-tier intent resolution (exact, graph-aware, regex) |
| `IntentExecutor.java` | 97 | Step-by-step action execution (tap, input, verify, wait, scroll) |
| `IntentSemanticExecutor.java` | 403 | Semantic action dispatch across three domains |
| `GoalExecutor.java` | 22 | Goal decomposition into intent sequences |
| `UiMapLookupService.java` | 84 | Four-tier locator lookup from ui-map.json |
| `LoopGuard.java` | 118 | Loop termination: SHA-256 dedup, confidence checks, iteration caps |
| `ResourceGovernor.java` | 128 | Resource budget gating for sub-agent spawns |
| `SubAgentRegistry.java` | 135 | Agent type registry (planner, tester, debugger, memory, coder) |
| `ui-map.json` | ~700 entries | Platform-split locator configuration (Android + iOS) |
| `intent_library.json` | ~200 intents | Intent definitions with aliases, steps, and targets |

---

## Technical Highlights

### Intent-Driven Execution

Gherkin scenarios are completely decoupled from Appium locators:

```gherkin
@pre_login @smoke
Scenario: Check exchange rate
  Given user is on pre-login screen
  When user performs intent "check_exchange_rate"
  Then user should see exchange rate screen
```

The framework resolves `"check_exchange_rate"` through:
1. **Exact match** — key or alias in `intent_library.json`
2. **Graph-aware** — semantic similarity via app knowledge graph
3. **Regex fallback** — pattern matching for dynamic intents

### Platform-Agnostic Locator Resolution

`ui-map.json` provides platform-specific selectors behind element keys:

```json
{
  "exchange_rate_button": {
    "android": { "strategy": "accessibility id", "selector": "Exchange Rate" },
    "ios": { "strategy": "iOSNsPredicateString", "selector": "label == 'Exchange Rate'" }
  }
}
```

Priority: `accessibility id` > `id/resource-id` > `xpath`

### AI-Assisted Orchestration (17 Skills)

```
SESSION:      /master (boot | health | sync | orient)
                |
OPERATION:    /runner  /locator  /intent  /oracle  /capture  /device  /testcase
                |
ANALYSIS:     /self-learn  /review-code  /review-pipeline  /skill-audit  /docs-sync  /mobile-ui-diff
                |
ORCHESTRATION: /app-sync (cross-layer change propagation)
                |
DOMAIN:       /prelogin  /onboarding (gateway: /master only)
```

### Sub-Agent Architecture (6 Types)

| Agent | Model Tier | Skills |
|-------|-----------|--------|
| runner-agent | haiku | /runner |
| patcher-agent | haiku/sonnet | /locator, /intent |
| infra-agent | haiku | /capture, /device, /mobile-ui-diff |
| analysis-agent | haiku/sonnet | /oracle, /review-code, /self-learn, /master, /app-sync |
| codegen-agent | haiku | /testcase |
| domain-agent | sonnet | /prelogin, /onboarding |

### Seven Orchestration Loops

| # | Loop | Max Iter | Trigger |
|---|------|----------|---------|
| 1 | Run-Classify-Patch-Rerun | 3 | Test failure |
| 2 | Prelogin Debug | - | /prelogin |
| 3 | Onboarding Capture | - | /onboarding |
| 4 | Capture-Patch | - | Locator refresh |
| 5 | Unknown Reclassify | 2 | Unclassified failure |
| 6 | Mobile UI Diff | - | UI regression check |
| 7 | App-Sync Propagation | - | App update |

### Safety Guards

- **Locked files** — `LoopGuard.java`, `ResourceGovernor.java`, `SubAgentRegistry.java` immutable via hooks
- **Compile-before-commit** — mandatory `mvn test-compile` before every commit
- **Post-edit validation** — automatic JSON schema validation on `ui-map.json` edits
- **Human gates** — user approval required at every decision point (classification, patching, rerun)

---

## Project Structure

```
intent-driven-mobile-automation/
|
+-- src/main/java/com/qa/
|     +-- intent/                    # Core execution engine
|     |     +-- IntentPlanner.java         # Three-tier intent resolution
|     |     +-- IntentExecutor.java        # Step execution
|     |     +-- IntentSemanticExecutor.java # Semantic dispatch
|     |     +-- GoalExecutor.java          # Goal decomposition
|     |     +-- UiMapLookupService.java    # Locator lookup service
|     +-- intelligence/agent/v10/    # Orchestration guards
|     |     +-- LoopGuard.java             # Loop termination logic
|     |     +-- ResourceGovernor.java      # Resource budget gate
|     |     +-- SubAgentRegistry.java      # Agent type registry
|     +-- driver/                    # Appium driver management
|     +-- device/                    # Device state management
|     +-- locators/                  # Locator page objects (40+ classes)
|     +-- utils/                     # Shared utilities
|
+-- src/test/java/com/qa/
|     +-- stepdef/                   # Cucumber step definitions
|     +-- runners/                   # JUnit 5 test runners
|
+-- src/test/resources/
|     +-- features/                  # Gherkin feature files
|     |     +-- pre-login/                 # Pre-login test scenarios
|     |     +-- onboarding/                # Onboarding test scenarios
|     +-- intent/
|           +-- intent_library.json        # Intent definitions (~200 intents)
|           +-- ui-map.json                # Locator map (~700 entries)
|
+-- artifacts/mcp-cache/             # Device capture cache
+-- docs/                           # Architecture documentation
+-- pom.xml                         # Maven build configuration
```

---

## Tech Stack

| Category | Technologies |
|----------|-------------|
| Language | Java 21 |
| Build | Maven |
| BDD | Cucumber 7 + JUnit 5 |
| Mobile | Appium 10.1.0 + Selenium 4 |
| Cloud | BrowserStack |
| AI Integration | MCP (Model Context Protocol) servers |
| Serialization | Jackson |
| Logging | Log4j2 |

---

## Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+
- Appium 2.x server
- Android SDK / Xcode (for local devices)

### Build

```bash
mvn clean test-compile
```

### Run Tests

```bash
# Run pre-login smoke tests
mvn test -Dcucumber.filter.tags="@pre_login and @smoke"

# Run onboarding tests
mvn test -Dcucumber.filter.tags="@onboarding"

# Run specific scenario
mvn test -Dcucumber.filter.tags="@tc_pl_01"
```

---

## Documentation

- [Pipeline Architecture](docs/pipeline-architecture.md) — complete pipeline reference (storage layers, hooks, loops, agents)

---

## License

This repository is published for **portfolio demonstration purposes**. The code represents a sanitised extract of a production framework — client-specific data, credentials, and proprietary business logic have been removed or replaced with generic equivalents.
