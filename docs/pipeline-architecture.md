# Pipeline Map — SuperApp Cucumber Automation

> Updated: 2026-04-13. Single source of truth cho toan bo pipeline architecture.
> Claude PHAI doc file nay khi can hieu pipeline, skill routing, hoac debug cross-layer issues.

---

## Table of Contents

1. [Tong quan Pipeline](#1-tong-quan-pipeline)
2. [Storage Layers](#2-storage-layers---dependency-chain)
3. [Java Execution Pipeline](#3-java-execution-pipeline)
4. [MCP Servers](#4-mcp-servers---device-integration)
5. [Skill Catalog (17 skills)](#5-skill-catalog---17-skills)
6. [Sub-agent Architecture](#6-sub-agent-architecture)
7. [Hooks & Guards](#7-hooks--guards)
8. [Loop Orchestration (7 loops)](#8-loop-orchestration---7-loops)
9. [Memory System](#9-memory-system)
10. [V10-SAFE Commander (Java Runtime)](#10-v10-safe-commander---java-runtime)
11. [Cross-layer Impact Rules](#11-cross-layer-impact-rules)
12. [End-to-End Flow](#12-end-to-end-flow)
13. [Constraints & Invariants](#13-constraints--invariants)

---

## 1. Tong quan Pipeline

```
                        +==========================================+
                        |           USER INPUT                     |
                        |  (skill command / natural language)      |
                        +==========================================+
                                        |
                                        v
                +-----------------------------------------------+
                |              /master (ENTRY POINT)            |
                |    boot -> classify intent -> route skill     |
                +-----------------------------------------------+
                        |                       |
              +---------+---------+    +--------+--------+
              |  CLAUDE.md Rules  |    |  routing.md     |
              |  (architecture    |    |  (command ->     |
              |   constraints)    |    |   agent map)     |
              +---------+---------+    +--------+--------+
                        |                       |
                        v                       v
        +----------------------------------------------+
        |          AGENT DISPATCH LAYER                 |
        |  6 agent types x model tiers (haiku/sonnet)  |
        +----------------------------------------------+
          |        |        |        |        |       |
          v        v        v        v        v       v
     runner   patcher   infra   analysis  codegen  domain
     agent    agent     agent   agent     agent    agent
          |        |        |        |        |       |
          v        v        v        v        v       v
        +----------------------------------------------+
        |           STORAGE LAYERS [1..5]              |
        |  cache -> ui-map -> intent -> feature -> oracle |
        +----------------------------------------------+
                        |
                        v
        +----------------------------------------------+
        |          HOOKS & GUARDS                      |
        |  PreToolUse: block-locked, pre-commit        |
        |  PostToolUse: auto-compile, validate-ui-map  |
        +----------------------------------------------+
                        |
                        v
        +----------------------------------------------+
        |          JAVA RUNTIME (Appium + Cucumber)    |
        |  Feature -> StepDef -> GoalExecutor ->       |
        |  IntentPlanner -> IntentExecutor ->           |
        |  SemanticActions -> Appium Driver -> Device   |
        +----------------------------------------------+
                        |
                        v
        +----------------------------------------------+
        |          OUTPUT                              |
        |  surefire-reports -> test-runs/*.json         |
        |  -> /self-learn -> memory enrichment         |
        +----------------------------------------------+
```

### Pipeline Philosophy

- **Human-in-the-loop:** Moi decision point co Human Gate — agent khong tu y thay doi
- **Cache-first:** reuse -> diff -> capture (full chi khi missing/corrupted)
- **Bounded loops:** Max 3 iterations, stuck detection, escalation
- **Ownership isolation:** Moi file chi co 1 skill owner duy nhat
- **Compile-before-commit:** Bat buoc, khong ngoai le

---

## 2. Storage Layers — Dependency Chain

```
    [Layer 1]                [Layer 2]              [Layer 3]              [Layer 4]              [Layer 5]
+------------------+    +-----------------+    +------------------+    +------------------+    +------------------+
| MCP Cache        |    | ui-map.json     |    | intent_library   |    | .feature files   |    | Oracle           |
| artifacts/       |--->| target name ->  |--->| intent name ->   |--->| Gherkin scenarios|--->| assertions       |
| mcp-cache/       |    | Appium selector |    | steps + actions  |    | using intents    |    | expected results |
| <platform>/      |    | (platform-split)|    | + targets        |    |                  |    | in registries    |
| local-dev/auto/en|    |                 |    |                  |    |                  |    |                  |
+------------------+    +-----------------+    +------------------+    +------------------+    +------------------+
       |                       |                       |                       |                       |
  OWNER:                  OWNER:                  OWNER:                  OWNER:                  OWNER:
  /capture                /locator                /intent                 /testcase               /oracle
  infra-agent             patcher-agent           patcher-agent           codegen-agent           analysis-agent
```

### Layer 1: MCP Cache (`artifacts/mcp-cache/`)

```
artifacts/mcp-cache/<platform>/<build>/<profile>/<locale>/
  |
  +-- screens/                   # Screenshot + page source per screen
  |     +-- <screen_name>/
  |           +-- screenshot.png
  |           +-- page-source.xml
  |           +-- locator-candidates.json
  |
  +-- elements/                  # Semantic candidates (locator hints)
  |     +-- <screen_name>/
  |           +-- semantic-candidates.json
  |
  +-- graph/                     # App knowledge graph
  |     +-- app-knowledge-graph.json
  |     +-- transitions.json     # Screen-to-screen navigation
  |
  +-- runs/                      # Run history + diff reports
        +-- <timestamp>/
              +-- diff-report.json
              +-- run-summary.json
```

- **Input:** Device screen (via Appium), MCP server capture tools
- **Output:** Screenshots, page-source XML, locator candidates, knowledge graph
- **Freshness:** < 24h = fresh (reuse), >= 24h = stale (diff), missing = full capture
- **Tac dong boi:** App updates, device state changes, new build deployments
- **Tac dong den:** Layer 2 (locator candidates), Layer 5 (diff-based oracle diagnosis)

### Layer 2: UI Map (`ui-map.json`)

```json
{
  "element_key": {
    "android": { "strategy": "accessibility id", "selector": "element_text" },
    "ios": { "strategy": "iOSNsPredicateString", "selector": "label == 'element_text'" }
  }
}
```

- **Input:** Layer 1 semantic candidates (confidence >= 0.60), manual review
- **Output:** Appium `By` locators consumed by `UiMapLookupService.java`
- **Priority:** `accessibility id` > `id/resource-id` > `xpath`
- **iOS MUST:** Every entry MUST have `"ios"` override
- **Tac dong boi:** Layer 1 capture results, app UI changes
- **Tac dong den:** Layer 3 (intent targets reference ui-map keys), Layer 5 (oracle locator dependencies), Java `Loc_*.java` classes

### Layer 3: Intent Library (`intent_library.json`)

```json
{
  "intent_key": {
    "aliases": ["alias1", "alias2"],
    "steps": [
      { "action": "tap", "target": "ui_map_key", "value": "" },
      { "action": "enter_text", "target": "input_field", "value": "{param}" }
    ]
  }
}
```

- **Input:** Manual authoring, `/testcase` codegen, `/intent` patching
- **Output:** Consumed by `IntentPlanner.java` -> `IntentExecutor.java`
- **Resolution tiers:** Tier 1 = exact key/alias, Tier 2 = graph-aware, Tier 3 = regex fallback
- **Constraint:** `steps[].target` MUST exist as key in `ui-map.json`
- **Tac dong boi:** Layer 2 key changes, new features needing new intents
- **Tac dong den:** Layer 4 (features reference intent names), Java execution pipeline

### Layer 4: Feature Files (`features/*.feature`)

```gherkin
@pre_login @smoke @tc_pl_01
Feature: Pre-login smoke tests
  Scenario: Check exchange rate
    Given user is on pre-login screen
    When user performs intent "check_exchange_rate"
    Then user should see exchange rate screen
```

- **Input:** Manual testcase Excel -> `/testcase` codegen -> draft -> promote
- **Output:** Cucumber runner input
- **Lifecycle:** `testcases/generated/` (draft) -> user review -> `src/test/resources/features/` (promoted)
- **Tac dong boi:** Layer 3 intent names, business requirements
- **Tac dong den:** Test execution, runner results

### Layer 5: Oracle Assertions (Semantic Registries)

```java
// PreLoginSemanticRegistry.java
assertions.put("exchange_rate_screen_visible", () ->
    driver.findElement(lookup("exchange_rate_title")).isDisplayed()
);
```

- **Input:** Business requirements, UI state expectations
- **Output:** Boolean verification results in test execution
- **Location:** `PreLoginSemanticRegistry.java`, `OnboardingSemanticRegistry.java`, `DeviceSemanticRegistry.java`
- **Tac dong boi:** Layer 2 locator changes, app UI changes, Layer 1 diff results
- **Tac dong den:** Test pass/fail results, `/oracle` diagnosis

### Dependency Rule

```
Change at Layer N -> INVALIDATE Layers N+1 .. 5 downstream

   [1] Cache -----> [2] ui-map -----> [3] Intent -----> [4] Feature -----> [5] Oracle
       |                |                  |                  |                  |
    /capture         /locator           /intent           /testcase          /oracle
```

---

## 3. Java Execution Pipeline

```
+-------------------+     +------------------------+     +------------------+
| Feature file      |---->| GoalDrivenStepDef /    |---->| GoalExecutor     |
| (.feature)        |     | IntentDrivenStepDef    |     | (goal -> plan)   |
+-------------------+     | (src/test/java/        |     +--------+---------+
                          |  com/qa/stepdef/)      |              |
                          +------------------------+              v
                                                         +------------------+
                                                         | IntentPlanner    |
                                                         | (intent -> steps)|
                                                         | PROTECTED: query |
                                                         | callers before   |
                                                         | any change       |
                                                         +--------+---------+
                                                                  |
                                                                  v
                                                         +------------------+
                                                         | IntentExecutor   |
                                                         | (step executor)  |
                                                         +--------+---------+
                                                                  |
                                                                  v
                                                    +---------------------------+
                                                    | IntentSemanticExecutor    |
                                                    | (semantic action dispatch)|
                                                    +------+--------+----------+
                                                           |        |
                              +----------------------------+        +----------------------------+
                              |                                                                  |
                    +---------v----------+                                              +---------v----------+
                    | SemanticActions    |                                              | UiMapLookupService |
                    | (3 domains)       |                                              | (locator resolve)  |
                    +-------------------+                                              +--------+-----------+
                    | PreLogin          |                                                       |
                    | Onboarding        |                                                       v
                    | Device            |                                              +---------v----------+
                    +---+--------+------+                                              | ui-map.json        |
                        |        |                                                     | -> Appium By       |
                        v        v                                                     +--------+-----------+
              +---------+--+ +---+----------+                                                   |
              | Semantic   | | Semantic     |                                                   v
              | Registry   | | Registry     |                                          +--------+-----------+
              | (assertions| | (assertions  |                                          | AppiumDriver       |
              |  prelogin) | |  onboarding) |                                          | -> Mobile Device   |
              +------------+ +--------------+                                          +--------------------+
```

### Key Classes

| Class | Package | Role | Protection |
|-------|---------|------|------------|
| `GoalDrivenStepDef` | `com.qa.stepdef` | Cucumber step -> GoalExecutor | - |
| `IntentDrivenStepDef` | `com.qa.stepdef` | Direct intent execution | - |
| `GoalExecutor` | `com.qa.intent` | Goal decomposition | PROTECTED (query callers) |
| `IntentPlanner` | `com.qa.intent` | Intent resolution (3 tiers) | PROTECTED (query callers) |
| `IntentExecutor` | `com.qa.intent` | Step-by-step execution | - |
| `IntentSemanticExecutor` | `com.qa.intent` | Semantic action dispatch | - |
| `PreLoginSemanticActions` | `com.qa.intent` | Pre-login domain actions | - |
| `OnboardingSemanticActions` | `com.qa.intent` | Onboarding domain actions | - |
| `DeviceSemanticActions` | `com.qa.intent` | Device state actions | - |
| `PreLoginSemanticRegistry` | `com.qa.intent` | Pre-login assertions (oracle) | DO NOT REPLACE |
| `OnboardingSemanticRegistry` | `com.qa.intent` | Onboarding assertions (oracle) | DO NOT REPLACE |
| `DeviceSemanticRegistry` | `com.qa.intent` | Device assertions | DO NOT REPLACE |
| `UiMapLookupService` | `com.qa.intent` | ui-map.json -> Appium By | - |
| `LoopGuard` | `com.qa.intelligence` | Loop termination logic | **LOCKED** |
| `ResourceGovernor` | `com.qa.intelligence` | Resource budget gate | **LOCKED** |
| `SubAgentRegistry` | `com.qa.intelligence` | Agent type registry | **LOCKED** |
| `CommanderOrchestrator` | `com.qa.intelligence` | V10-SAFE main orchestrator | - |
| `AgentWorkflowCli` | `com.qa.intelligence` | CLI entry point (WorkflowCommand) | - |

### Graph Gaps (MCP query returns empty)

These classes use lambda/map dispatch — `trace_call_path` returns nothing:
- `Loc_*.java` (40+ files) — all locator classes
- `*SemanticRegistry.java` — 3 registries
- `FactoryOnboardingLocator.java`

-> Use `Read` or `get_code_snippet` with qualified name from `search_graph`.

---

## 4. MCP Servers — Device Integration

### Server Map

| Server | Platform | Mode | When to Use |
|--------|----------|------|-------------|
| `android-appium-cache` | Android | base (full capture) | No cache / corrupted |
| `android-appium-cache-reuse` | Android | reuse | Cache < 24h |
| `android-appium-cache-diff` | Android | diff | Cache >= 24h / app updated |
| `ios-appium-cache` | iOS | base (full capture) | No cache / corrupted |
| `ios-appium-cache-reuse` | iOS | reuse | Cache < 24h |
| `ios-appium-cache-diff` | iOS | diff | Cache >= 24h / app updated |

### MCP Tool Categories

| Category | Tools | Used By |
|----------|-------|---------|
| Device health | `health_check_android_device`, device info | `/device`, `/capture` |
| Device restore | `restore_device_state` | `/device`, `/runner` |
| Capture | `capture_android_scope`, `capture_ios_scope` | `/capture` |
| Cache query | `list_cached_screens`, `get_live_page_source` | `/capture`, `/locator` |
| Semantic export | `export_semantic_candidates` | `/capture`, `/locator` |
| Graph | `query_app_graph`, `graph-rebuild`, `predict_flow` | `/capture`, `/mobile-ui-diff` |
| Auto-patch | `auto_patch_locators` (dryRun available) | `/mobile-ui-diff` |
| Intent suggest | `suggest_intents_from_graph` | `/intent` |

### Cache-First Policy (mandatory)

```
Before ANY capture action:
1. Check artifacts/mcp-cache/<platform>/<build>/<profile>/<locale>/
2. Cache exists AND < 24h  -> RECOMMEND REUSE to user
3. Cache exists AND >= 24h -> RECOMMEND DIFF to user
4. No cache                -> RECOMMEND CAPTURE to user
5. User ALWAYS decides. Agent NEVER auto-captures.
```

### Autopilot Policy

| Allowed | NOT Allowed |
|---------|-------------|
| Open app, reset state | Edit feature files |
| Navigate pre-login / onboarding-core | Edit pages/stepdefs/intent runtime |
| Capture screenshot + page source | Self-add to `intent_library.json` |
| Write artifact cache + transition graph | Self-merge to `ui-map.json` |
| Rebuild graph, `predict-flow` | |

`artifacts/mcp-cache/` = **evidence tho**, KHONG phai approved runtime source.

---

## 5. Skill Catalog — 17 Skills

### Skill Classification

```
+------------------------------------------------------------------+
|                        SESSION LAYER                              |
|  /master (boot|health|sync|orient) -- entry point duy nhat       |
+------------------------------------------------------------------+
         |
         v
+------------------------------------------------------------------+
|                      OPERATION SKILLS                             |
|                                                                   |
|  +-----------+  +-----------+  +-----------+  +-----------+      |
|  | /runner   |  | /locator  |  | /intent   |  | /oracle   |      |
|  | test exec |  | ui-map    |  | intent    |  | assertion |      |
|  | + triage  |  | patching  |  | patching  |  | diagnosis |      |
|  +-----------+  +-----------+  +-----------+  +-----------+      |
|                                                                   |
|  +-----------+  +-----------+  +-----------+                     |
|  | /capture  |  | /device   |  | /testcase |                     |
|  | cache +   |  | health +  |  | Excel ->  |                     |
|  | graph     |  | restore   |  | Gherkin   |                     |
|  +-----------+  +-----------+  +-----------+                     |
+------------------------------------------------------------------+
         |
         v
+------------------------------------------------------------------+
|                      ANALYSIS SKILLS                              |
|                                                                   |
|  +-----------+  +-----------+  +-----------+  +-----------+      |
|  | /self-    |  | /review-  |  | /review-  |  | /skill-   |      |
|  | learn     |  | code      |  | pipeline  |  | audit     |      |
|  | trends    |  | convention|  | structural|  | ROI       |      |
|  +-----------+  +-----------+  +-----------+  +-----------+      |
|                                                                   |
|  +-----------+  +-----------+                                    |
|  | /docs-    |  | /mobile-  |                                    |
|  | sync      |  | ui-diff   |                                    |
|  | doc maint |  | regression|                                    |
|  +-----------+  +-----------+                                    |
+------------------------------------------------------------------+
         |
         v
+------------------------------------------------------------------+
|                      ORCHESTRATION SKILLS                         |
|  /app-sync (cross-layer propagation after app update)            |
+------------------------------------------------------------------+
         |
         v
+------------------------------------------------------------------+
|                      DOMAIN SKILLS (gateway: /master only)       |
|  /prelogin (pre-login scope)  |  /onboarding (onboarding scope) |
+------------------------------------------------------------------+
```

---

### 5.1 `/master` — Session Orchestrator

| | Detail |
|---|---|
| **Role** | Entry point duy nhat. Boot, health check, gap detection, domain routing |
| **Modes** | `boot` / `health` / `sync` / `orient` |
| **Input** | User message (any), system state files |
| **Output** | System status, gap report, skill delegation |
| **Reads** | `.claude/`, `CLAUDE.md`, git log, `system_health.md`, `MEMORY.md` |
| **Writes** | `system_health.md`, `routing.md` entries, `CLAUDE.md` routing table |
| **Agent** | analysis-agent (sonnet) |
| **Triggers** | Session start (boot mandatory), > 7 days since last health, after add/delete skill |
| **Delegates to** | Any skill via routing table |
| **Tac dong den** | Toan bo pipeline — gateway cho moi skill |
| **Bi tac dong boi** | Skill changes, CLAUDE.md changes, system state |

**Domain Gateway Logic:**

```
User input -> /master boot
  |
  +-- User goi /prelogin explicit       -> delegate /prelogin
  +-- User goi /onboarding explicit     -> delegate /onboarding
  +-- Runner fail + tag @pre_login      -> delegate /prelogin
  +-- Runner fail + tag @onboarding     -> delegate /onboarding
  +-- Normal task on pre-login files    -> operation skill (NOT domain)
  +-- Ambiguous                         -> classify -> operation skill
```

---

### 5.2 `/runner` — Test Execution & Triage

| | Detail |
|---|---|
| **Role** | Chay test Cucumber, classify failures, delegate fix skills |
| **Input** | Tags (e.g. `@pre_login and @smoke`), profile, platform |
| **Output** | `{pass_rate, failures[], rerun_tag, delegation_needed}` |
| **Reads** | `target/surefire-reports/`, `artifacts/test-runs/*.json` |
| **Writes** | KHONG — read-only triage |
| **Agent** | runner-agent (haiku) |
| **Triggers** | User "chay test", after patch verification, domain loop step |
| **Delegates to** | `/intent`, `/locator`, `/oracle`, `/device` (theo fail category) |
| **Tac dong den** | Kich hoat toan bo fix pipeline |
| **Bi tac dong boi** | Layer 1-5 state, device health, app state |

**Fail Category Decision Tree:**

```
runner output -> classify
  |
  +-- intent    -> /intent  (add alias / new intent)
  +-- locator   -> /locator (patch ui-map.json + Loc_*.java)
  +-- oracle    -> /oracle  (diagnose assertion logic)
  +-- device    -> /device  (restore state, auto no gate)
  +-- unknown   -> /capture + graph-query -> reclassify (Loop 5)
```

**Pre-gate Auto-classify:** `NoSuchElement` + key EXISTS in ui-map -> auto `locator`, skip human gate.

---

### 5.3 `/capture` — Cache & Knowledge Graph

| | Detail |
|---|---|
| **Role** | Capture device screens, build semantic candidates, rebuild knowledge graph |
| **Input** | Platform, scope (pre-login/onboarding-core), mode (reuse/diff/capture) |
| **Output** | `{screens_captured, cache_hits, candidates_exported, graph_screens}` |
| **Reads** | Device screen via Appium + MCP |
| **Writes** | `artifacts/mcp-cache/` — cache artifacts ONLY |
| **Agent** | infra-agent (haiku) |
| **MCP Servers** | `*-appium-cache` (base), `*-reuse` (reuse), `*-diff` (diff) |
| **Triggers** | Cache stale, app update, domain loop step, `/locator` pre-gate fail |
| **Delegates to** | KHONG — endpoint skill |
| **Tac dong den** | Layer 1 -> cascades to Layer 2-5 |
| **Bi tac dong boi** | Device state, app version, `/device` health |

**Post-capture Checklist:**
1. `list_cached_screens` — verify
2. `export_semantic_candidates` — review locators
3. [ASYNC] `graph-rebuild` — background
4. Review candidates truoc khi merge
5. If stale-loop (AP-5) -> auto-dispatch `/locator`

---

### 5.4 `/locator` — UI Map Patching

| | Detail |
|---|---|
| **Role** | Merge semantic candidates vao ui-map.json, patch Java Loc_*.java |
| **Input** | Fail context from `/runner`, candidates from `/capture` |
| **Output** | `{entries_modified, entries_added, files_modified, compile_status, verification_tag}` |
| **Reads** | `artifacts/mcp-cache/*/elements/`, page-source.xml |
| **Writes** | `ui-map.json`, `src/main/java/com/qa/locators/**/*.java` |
| **Agent** | patcher-agent (haiku) |
| **Triggers** | Runner classify = locator, domain skill delegate, `/app-sync` phase 4 |
| **Delegates to** | `/capture` (if cache stale/missing) |
| **Parallel safe** | Yes — with patcher-agent(intent) |
| **Tac dong den** | Layer 2 -> invalidates Layer 3-5 |
| **Bi tac dong boi** | Layer 1 capture freshness, app UI changes |

**Confidence Thresholds:**
- >= 0.90: strong candidate (still requires user approval)
- 0.60-0.89: moderate (review)
- < 0.60: skip

**Pre-gate:** Cache < 24h -> proceed | Cache >= 24h -> try `get_live_page_source` | No session -> delegate `/capture`

---

### 5.5 `/intent` — Intent Library Patching

| | Detail |
|---|---|
| **Role** | Them/sua intent trong intent_library.json, alias management |
| **Input** | Fail context from `/runner`, graph suggestions |
| **Output** | `{entries_modified, entries_added, files_modified, compile_status, verification_tag}` |
| **Reads** | `intent_library.json`, MCP graph hints |
| **Writes** | `src/test/resources/intent/intent_library.json` — ONLY |
| **Agent** | patcher-agent (sonnet) |
| **Triggers** | Runner classify = intent, `/testcase` needs new intent, `/app-sync` phase 4 |
| **Delegates to** | `/locator` (if steps need new locator target) |
| **Parallel safe** | Yes — with patcher-agent(locator) |
| **Tac dong den** | Layer 3 -> invalidates Layer 4-5 |
| **Bi tac dong boi** | Layer 2 key changes, new business flows |

**Validation:** No duplicate key, `steps[]` non-empty, no cross-intent alias collision.
**Escalate:** Intent needs Java action that doesn't exist -> escalate, DO NOT self-add.

---

### 5.6 `/oracle` — Assertion Diagnosis

| | Detail |
|---|---|
| **Role** | Diagnose assertion failures, cross-check UI diff vs assertion logic |
| **Input** | Assertion key from runner output, test report |
| **Output** | `{root_cause, confidence, recommended_patch, delegation_needed}` |
| **Reads** | Registries (read-only), `artifacts/mcp-cache/`, `target/surefire-reports/` |
| **Writes** | KHONG — read-only diagnosis, output recommendation only |
| **Agent** | analysis-agent (sonnet) |
| **Triggers** | Runner classify = oracle, `/app-sync` phase 5, `/mobile-ui-diff` gate 3 |
| **Delegates to** | `/locator` (if root cause = locator), `/intent` (if target changed) |
| **Tac dong den** | Layer 5 assertion fixes (via user-approved patch) |
| **Bi tac dong boi** | Layer 1-2 changes, app UI changes |

**Diagnosis Steps:** Parse assertion key -> Locate source (search_graph) -> Capture diff -> DiffReport analysis -> Cross-check -> Recommendation -> User approval -> Patch.

---

### 5.7 `/device` — Device Management

| | Detail |
|---|---|
| **Role** | Health check device, restore clean state |
| **Input** | Action (health/restore), platform |
| **Output** | `{device_healthy}` |
| **Reads** | Device state via ADB/simctl/ideviceinfo |
| **Writes** | Device state only (no files) |
| **Agent** | infra-agent (haiku) |
| **Triggers** | Before any run, after network/location test, device crash |
| **Delegates to** | KHONG — endpoint skill |
| **Tac dong den** | Device readiness for all skills |
| **Bi tac dong boi** | Test execution, app crashes, network changes |

**Android:** ADB + Appium reachable + app launchable + network OK
**iOS:** ideviceinfo/simctl + Appium + limited restore (no WiFi toggle, no rotation, no screen-awake)
**Stop:** App crash after restore, permission unfixable, Appium unstable, device unresponsive 2x

---

### 5.8 `/testcase` — Test Case Code Generation

| | Detail |
|---|---|
| **Role** | Convert manual test cases (Excel/CSV) -> Gherkin feature + intent JSON |
| **Input** | `testcases/manual/source/<name>.xlsx` or `.csv` |
| **Output** | `{features_generated, output_files, traceability_tags}` |
| **Writes** | `testcases/generated/manual-testcase-codegen/` — draft only |
| **Agent** | codegen-agent (haiku) |
| **Triggers** | New Excel testcase file, review draft, promote request |
| **Delegates to** | `/intent` (for new intents needed by generated features) |
| **Tac dong den** | Layer 4 (after promote) |
| **Bi tac dong boi** | Layer 3 intent patterns, business requirements |

**Lifecycle:**
```
Excel -> /testcase codegen -> testcases/generated/ (DRAFT)
  -> user review report
  -> user approve promote -> src/test/resources/features/ (PROMOTED)
```

**NL Duplicate Detection:** Jaccard >= 0.75 = LIKELY DUPLICATE (flag), 0.50-0.74 = POSSIBLE OVERLAP (warn).

---

### 5.9 `/self-learn` — Pipeline Intelligence

| | Detail |
|---|---|
| **Role** | Phan tich test results, failure trends, pipeline efficiency, enrich memory |
| **Modes** | `single` / `analyze` / `suggest` / `apply` / `report` / `proactive` |
| **Input** | `artifacts/test-runs/*.json`, skill memories, git diff |
| **Output** | `{runs_analyzed, pass_rate_trend, memories_enriched, token_audit}` |
| **Writes** | `patterns/anti_patterns.md`, `skill/*.md` (factual), `artifacts/optimization/` |
| **Agent** | analysis-agent (haiku) |
| **Triggers** | After test run, periodic review, end of session |
| **Delegates to** | `/locator`, `/intent` (output invocation for fixes) |
| **Tac dong den** | Memory system, anti-pattern knowledge, CLAUDE.md suggestions |
| **Bi tac dong boi** | Test run results, pipeline state |

**Single Run Health:** `invalid_run` = `skipped/(total-errors) > 0.90 AND passed == 0` -> WASTED RUN warning.

---

### 5.10 `/review-code` — Code Convention Review

| | Detail |
|---|---|
| **Role** | Review Java code cho convention, anti-pattern, architecture boundary |
| **Modes** | `check` (default) / `fix` (auto-fix safe) / `staged` |
| **Input** | Changed files (git diff or staged) |
| **Output** | `{violations[], auto_fixed, manual_required}` |
| **Writes** | `.java` — remove imports/println ONLY (fix mode, user approve) |
| **Agent** | analysis-agent (sonnet) |
| **Triggers** | Truoc commit, sau batch edit, review PR |
| **Verdict** | ERROR > 0 -> BLOCK COMMIT | WARN/INFO -> REVIEW | Clean -> READY |

**Rule Categories:** CONV-01..08 (convention), ARCH-01..03 (architecture), QUAL-01..04 (quality)

---

### 5.11 `/review-pipeline` — Pipeline Structural Review

| | Detail |
|---|---|
| **Role** | Danh gia skills/MCPs/hooks/routing theo 4 chieu |
| **Modes** | `check` / `deep` / `fix` / `knowledge` |
| **Input** | All `.claude/` config files |
| **Output** | `{findings[], scores{token,runtime,reuse,alignment}, recommendations[]}` |
| **Writes** | SKILL.md frontmatter (fix mode only) |
| **Agent** | analysis-agent (sonnet) |
| **4 Dimensions** | Token Cost, Runtime, Reusability, Alignment |
| **Score** | `10 - (ERROR*2 + WARN*1 + INFO*0.25)` per dimension |

**Rules:** PIPE-01..17 + ALIGN-01..06. Mode `knowledge` exports full pipeline document.

---

### 5.12 `/skill-audit` — Skill ROI Analysis

| | Detail |
|---|---|
| **Role** | Danh gia hieu qua, token cost, staleness cua tung skill |
| **Modes** | `snapshot` (default) / `trend` / `deadcode` / `report` |
| **Input** | `.claude/skills/*/SKILL.md`, git log |
| **Output** | `{skills_audited, scores{cost,activity,effectiveness,roi}, retire_candidates[]}` |
| **Writes** | KHONG — read-only audit |
| **Agent** | analysis-agent (sonnet) |
| **Complement** | `/review-pipeline` (structural) -> `/skill-audit` (dynamic) -> `/self-learn` (outcomes) |

---

### 5.13 `/docs-sync` — Documentation Maintenance

| | Detail |
|---|---|
| **Role** | Detect code changes, classify impact, update relevant docs |
| **Modes** | `check` / `sync` / `full` |
| **Input** | `git diff --name-only`, `.claude/` files |
| **Output** | `{changes_detected[], docs_updated[], reindex_triggered}` |
| **Writes** | `.claude/docs/*.md`, `routing.md`, CLAUDE.md S1/S3/S4 |
| **Agent** | analysis-agent (haiku) |
| **NEVER writes** | CLAUDE.md S5, Java, intent_library.json, ui-map.json |
| **Owns** | `directory_structure_full.md`, `routing.md` routing entries |

---

### 5.14 `/mobile-ui-diff` — UI Regression Detection

| | Detail |
|---|---|
| **Role** | Diff live device vs baseline cache, classify severity, report breaks |
| **Input** | Platform, scope |
| **Output** | `{screens_compared, severity_counts, findings[], navigation_changes[]}` |
| **Reads** | `artifacts/mcp-cache/` (baseline vs current) |
| **Writes** | KHONG — report only (auto-patch via user approval) |
| **Agent** | infra-agent (haiku) |
| **Delegates to** | `/locator` (broken locators), `/intent` (target changes), `/oracle` (assertion impact) |
| **Severity** | CRITICAL (missing element) > HIGH (type/enabled changed) > MEDIUM (label/value) > LOW (position) > INFO (new) |

---

### 5.15 `/app-sync` — Cross-Layer Change Propagation

| | Detail |
|---|---|
| **Role** | Detect stale layers after app update, orchestrate full pipeline resync |
| **Input** | Platform, trigger (app update / UI change), stale_layers[] |
| **Output** | `{stale_layers[], changes[], impact_map{}, delegated_skills[], verification_tags[]}` |
| **Reads** | All 5 storage layers |
| **Writes** | KHONG truc tiep — TAT CA writes di qua skill chuyen biet |
| **Agent** | analysis-agent (sonnet) |
| **Delegates** | `/capture` -> `/mobile-ui-diff` -> `/locator` -> `/intent` -> `/oracle` (sequence) |
| **Tac dong den** | Toan bo pipeline — cascading sync |
| **Bi tac dong boi** | App updates, build deployments |

**Staleness Classification:**
- `STALE_CACHE` — cache > 24h hoac build moi
- `STALE_LOCATOR` — ui-map entries khong co trong cache elements
- `STALE_INTENT` — intent targets reference locator key da doi
- `STALE_ORACLE` — expected results reference element da thay doi

---

### 5.16 `/prelogin` — Pre-Login Domain

| | Detail |
|---|---|
| **Role** | Debug pre-login test failures, manage pre-login locators/registry |
| **Gateway** | Chi invoke qua `/master`. KHONG auto-trigger |
| **Input** | User explicit `/prelogin` OR runner fail `@pre_login` |
| **Scope** | `features/pre-login/`, `locators/pre_login/`, `PreLoginSemanticRegistry` |
| **Agent** | domain-agent (sonnet) |
| **Delegates** | `/locator`, `/intent`, `/device`, `/capture` |
| **Parallel safe** | Yes — with domain-agent(onboarding) |
| **KHONG sua** | Onboarding files |

---

### 5.17 `/onboarding` — Onboarding Domain

| | Detail |
|---|---|
| **Role** | Capture onboarding flow, manage 13-level locator chain, debug onboarding tests |
| **Gateway** | Chi invoke qua `/master`. KHONG auto-trigger |
| **Input** | User explicit `/onboarding` OR runner fail `@onboarding` |
| **Scope** | `features/onboarding/`, `locators/onboarding/` (Loc_00..Loc_12), `OnboardingSemanticRegistry` |
| **Agent** | domain-agent (sonnet) |
| **Delegates** | `/locator`, `/intent`, `/device`, `/capture` |
| **Parallel safe** | Yes — with domain-agent(prelogin) |
| **KHONG sua** | Pre-login files |

---

### Skill Ownership Matrix (Who Owns What)

```
FILE / RESOURCE             OWNER SKILL        CAN READ          NEVER TOUCHES
-----------------------     ----------------   ----------------  ------------------
artifacts/mcp-cache/        /capture           /locator,/oracle  /intent,/testcase
ui-map.json                 /locator           /intent,/oracle   /capture,/testcase
intent_library.json         /intent            /oracle,/runner   /locator,/capture
features/*.feature          /testcase          /runner           /locator,/intent
SemanticRegistries          DO NOT REPLACE     /oracle           /locator,/intent
Loc_*.java                  /locator           /review-code      /intent,/oracle
system_health.md            /master            /skill-audit      all others
routing.md entries          /docs-sync         /review-pipeline  /runner,/locator
directory_structure.md      /docs-sync         all               all others
CLAUDE.md S1/S3/S4          /docs-sync         all               all others
CLAUDE.md S5 (rules)        MANUAL ONLY        all               all skills
LOCKED files                NOBODY             all               ALL SKILLS
```

---

## 6. Sub-agent Architecture

### Agent Types & Model Tiers

```
+---------------------------------------------+
|              ORCHESTRATOR (Claude)            |
|  Reads routing.md -> dispatches agents       |
|  Maintains loop state, human gates           |
+-----+-------+-------+-------+-------+-------+
      |       |       |       |       |       |
      v       v       v       v       v       v

+--------+ +--------+ +--------+ +--------+ +--------+ +--------+
| runner | |patcher | | infra  | |analysis| |codegen | | domain |
| agent  | | agent  | | agent  | | agent  | | agent  | | agent  |
+--------+ +--------+ +--------+ +--------+ +--------+ +--------+
| haiku  | |haiku/  | | haiku  | |haiku/  | | haiku  | | sonnet |
|        | |sonnet  | |        | |sonnet  | |        | |        |
+--------+ +--------+ +--------+ +--------+ +--------+ +--------+
| /runner| |/locator| |/capture| |/oracle | |/testcase| |/prelogin|
|        | |/intent | |/device | |/review | |        | |/onboard|
|        | |        | |/mobile | |/self-  | |        | |        |
|        | |        | |ui-diff | |learn   | |        | |        |
|        | |        | |        | |/review | |        | |        |
|        | |        | |        | |pipeline| |        | |        |
|        | |        | |        | |/skill  | |        | |        |
|        | |        | |        | |audit   | |        | |        |
|        | |        | |        | |/master | |        | |        |
|        | |        | |        | |/docs   | |        | |        |
|        | |        | |        | |sync    | |        | |        |
|        | |        | |        | |/app-   | |        | |        |
|        | |        | |        | |sync    | |        | |        |
+--------+ +--------+ +--------+ +--------+ +--------+ +--------+
```

### Model Selection Rationale

| Agent | Model | Reason |
|-------|-------|--------|
| runner-agent | haiku | Pattern-match classification, fixed-format report parsing |
| infra-agent | haiku | Procedural: cache check, MCP calls, health status |
| patcher-agent (locator) | haiku | Rule-based JSON merge, confidence thresholds predefined |
| codegen-agent | haiku | Mechanical Excel -> Gherkin transformation |
| analysis-agent (self-learn) | haiku | Structured log aggregation, simple trend calc |
| patcher-agent (intent) | sonnet | Alias collision check, semantic intent reasoning |
| analysis-agent (oracle) | sonnet | Deep diagnosis: page source diff, UI change context |
| analysis-agent (review-code) | sonnet | Java code comprehension, anti-pattern detection |
| analysis-agent (app-sync) | sonnet | Multi-layer staleness audit, cross-layer impact |
| analysis-agent (master) | sonnet | Judgment calls, gap detection |
| domain-agent | sonnet | Multi-step loop orchestration, judgment calls |

### Parallel-Safe Pairs

```
CAN RUN PARALLEL (different file ownership):
  patcher(locator)  ||  patcher(intent)        <- different files
  domain(prelogin)  ||  domain(onboarding)     <- different scope
  analysis(oracle)  ||  analysis(review-code)  <- both read-only
  analysis(review-pipeline) || analysis(self-learn) <- both read-only
  infra(health)     ||  analysis(self-learn)   <- no overlap
  patcher(locator)  ||  patcher(intent) in Loop 7 Phase 4

MUST RUN SEQUENTIAL (dependency chain):
  health -> restore -> capture                  <- state dependency
  classify -> patch -> compile -> rerun         <- data dependency
  capture -> export -> merge                    <- data dependency
  staleness audit -> capture -> diff -> patch   <- cascade dependency
```

### Communication Contracts

**Request Envelope (orchestrator -> subagent):**
```json
{
  "agent_type": "runner-agent | patcher-agent | ...",
  "task_id": "short-uuid",
  "parameters": {},
  "context": { "platform": "android|ios", "locale": "en", "prior_results": [] },
  "constraints": { "compile_after_edit": true }
}
```

**Response Envelope (subagent -> orchestrator):**
```json
{
  "task_id": "short-uuid",
  "status": "SUCCESS | FAILURE | PARTIAL | BLOCKED | PENDING_APPROVAL",
  "result": {},
  "files_modified": [],
  "compile_status": "PASS | FAIL | SKIPPED",
  "delegation_needed": [],
  "human_gates": [{ "gate_id": "...", "type": "...", "options": [...], "recommendation": "..." }]
}
```

**Human Gate Types:**

| Type | When | Presented Data |
|------|------|----------------|
| `approve_classification` | runner classified failures | `{failures[{scenario, category, confidence}]}` |
| `approve_patch` | patcher proposes changes | `{patch_diff, files[], entries[]}` |
| `approve_rerun` | after patch, before rerun | `{rerun_tag, iteration, max}` |
| `approve_capture` | before any capture | `{cache_status, age, recommendation}` |
| `review_diff` | after edit, before compile | `{file, diff}` |
| `manual_classify` | category = unknown | `{error_snippet, suggestions[]}` |

### Fallback Strategy

If subagent dispatch fails -> load SKILL.md inline (monolith mode).
Log fallback event for `/self-learn` tracking.

---

## 7. Hooks & Guards

### Hook Configuration (`.claude/settings.json`)

```
+-----------------------------------------------------------------+
|                      PreToolUse HOOKS                            |
|  (fire BEFORE tool executes — can BLOCK)                        |
+-----------------------------------------------------------------+
|                                                                   |
|  [1] Edit|Write (any file)                                       |
|      -> block-locked-files.sh                                    |
|      Effect: BLOCK if target is LOCKED file                      |
|      LOCKED: LoopGuard.java, ResourceGovernor.java,              |
|              SubAgentRegistry.java                                |
|                                                                   |
|  [2] Bash(git commit*)                                           |
|      -> pre-commit-compile.sh                                    |
|      Effect: BLOCK if mvn compile fails                          |
|                                                                   |
|  [3] Bash(git commit*)                                           |
|      -> validate-ui-map.sh                                       |
|      Effect: BLOCK if ui-map.json is invalid JSON / schema       |
|                                                                   |
+-----------------------------------------------------------------+

+-----------------------------------------------------------------+
|                      PostToolUse HOOKS                            |
|  (fire AFTER tool executes — validate/auto-action)               |
+-----------------------------------------------------------------+
|                                                                   |
|  [4] Edit(*.java)|Write(*.java)                                  |
|      -> auto-compile-java.sh                                     |
|      Effect: Auto compile after every Java edit                  |
|                                                                   |
|  [5] Edit(*ui-map.json*)|Write(*ui-map.json*)                   |
|      -> validate-ui-map.sh                                       |
|      Effect: Validate JSON schema immediately after edit         |
|                                                                   |
+-----------------------------------------------------------------+
```

### Hook Execution Flow

```
Claude wants to edit LoopGuard.java
  -> [Hook 1] block-locked-files.sh -> BLOCKED! Edit rejected

Claude edits SomeFile.java
  -> [Hook 1] block-locked-files.sh -> PASS (not locked)
  -> Edit executes
  -> [Hook 4] auto-compile-java.sh -> mvn test-compile runs

Claude edits ui-map.json
  -> [Hook 1] block-locked-files.sh -> PASS
  -> Edit executes
  -> [Hook 5] validate-ui-map.sh -> Validates JSON structure

Claude runs git commit
  -> [Hook 2] pre-commit-compile.sh -> mvn compile -> PASS/BLOCK
  -> [Hook 3] validate-ui-map.sh -> JSON valid -> PASS/BLOCK
  -> Commit executes (only if both pass)
```

### Guard Principles

1. **LOCKED files are immutable** — no exception, no override
2. **Compile check is mandatory** — every Java edit, every commit
3. **ui-map.json validation** — after every edit AND before commit
4. **No bypass** — hooks cannot be skipped with `--no-verify`

---

## 8. Loop Orchestration — 7 Loops

### Loop Overview

```
+--------+----------------------------------+-------------------+-----------+------------------+
| Loop   | Name                             | Trigger           | Max Iter  | Key Skills       |
+--------+----------------------------------+-------------------+-----------+------------------+
|   1    | Run-Classify-Patch-Rerun         | /runner fail      |    3      | runner->patcher  |
|   2    | Prelogin Debug                   | /prelogin         |    -      | device->capture  |
|   3    | Onboarding Capture               | /onboarding       |    -      | device->capture  |
|   4    | Capture-Patch                    | locator refresh   |    -      | capture->locator |
|   5    | Unknown Reclassify               | category=unknown  |    2      | capture->graph   |
|   6    | Mobile UI Diff                   | /mobile-ui-diff   |    -      | infra->patcher   |
|   7    | App-Sync Propagation             | /app-sync         |    -      | all layers       |
+--------+----------------------------------+-------------------+-----------+------------------+
```

### Loop Relationship Map

```
/master boot
  |
  +-- User: "chay test" -------> Loop 1 (Run-Classify-Patch-Rerun)
  |                                   |
  |                                   +-- category=unknown -> Loop 5
  |
  +-- User: "/prelogin" -------> Loop 2 (Prelogin Debug)
  |                                   |
  |                                   +-- runs test -> Loop 1
  |
  +-- User: "/onboarding" -----> Loop 3 (Onboarding Capture)
  |                                   |
  |                                   +-- runs test -> Loop 1
  |
  +-- User: "refresh locator" -> Loop 4 (Capture-Patch)
  |
  +-- User: "/mobile-ui-diff" -> Loop 6 (Mobile UI Diff)
  |                                   |
  |                                   +-- CRITICAL/HIGH -> Gate 3 -> /intent + /oracle
  |
  +-- User: "/app-sync" -------> Loop 7 (App-Sync Propagation)
                                      |
                                      +-- phases: capture -> diff -> locator||intent -> oracle -> verify
```

---

### Loop 1: Run-Classify-Patch-Rerun (primary debug loop)

```
+=====================================================================+
|  LOOP 1 — Run-Classify-Patch-Rerun                                  |
|  Max: 3 iterations | Agents: runner, patcher, analysis, infra       |
+=====================================================================+
|                                                                      |
|  STEP 1: runner-agent(tags, profile)                                |
|    Input:  Cucumber tags, test profile                               |
|    Action: mvn test -> read surefire report                          |
|    Output: pass_rate, failures[]                                     |
|                                                                      |
|  -- PRE-GATE AUTO-CLASSIFY (no user input needed) ----------------  |
|    IF all failures match:                                            |
|      error = NoSuchElementException OR ElementNotInteractable        |
|      AND locator key EXISTS in ui-map.json                           |
|    THEN: auto-classify = locator, SKIP Gate 1                        |
|    ELSE: fall through to Human Gate 1                                |
|                                                                      |
|  == HUMAN GATE 1 == Classification Review ==========================|
|    Show: pass_rate, each failure with error_snippet + category       |
|    Ask: "Classification dung khong? Proceed fix?"                    |
|    User: [Approve] [Override category] [Skip] [Stop]                 |
|                                                                      |
|  STEP 2: Route by approved category (parallel if safe)              |
|    intent  -> patcher-agent(intent)  -- GATE 2a --                  |
|    locator -> patcher-agent(locator) -- GATE 2b --                  |
|    oracle  -> analysis-agent(oracle) -- GATE 2c --                  |
|    device  -> infra-agent(restore)   (auto, no gate)                |
|    unknown -> Loop 5 (reclassify)                                    |
|                                                                      |
|  == HUMAN GATE 2 == Patch Review ===================================|
|    Show: exact diff, which files change                              |
|    Ask: "Apply patch nay khong?"                                     |
|    User: [Approve all] [Approve partial] [Modify] [Reject]          |
|                                                                      |
|  STEP 3: Compile check (auto after approved patch)                  |
|    mvn -q -DskipTests=true test-compile                              |
|    Fail -> show error, ask user how to fix                           |
|                                                                      |
|  == HUMAN GATE 3 == Rerun Decision =================================|
|    Show: patches applied, compile status                             |
|    Ask: "Rerun tag [X] de verify khong?"                             |
|    User: [Approve rerun] [Change tag] [Stop]                        |
|                                                                      |
|  STEP 4: Rerun (narrowest tag only) -> back to STEP 1              |
|                                                                      |
|  TERMINATION CONDITIONS:                                             |
|    - pass_rate == 100%           -> DONE                             |
|    - User says stop              -> STOP                             |
|    - Max 3 iterations reached    -> ESCALATE with summary            |
|    - Same failure repeats 2x     -> BLOCKED, ask user                |
+=====================================================================+
```

---

### Loop 2: Prelogin Debug Loop

```
+=====================================================================+
|  LOOP 2 — Prelogin Debug                                            |
|  Triggered by: /prelogin (via /master gateway)                      |
+=====================================================================+
|                                                                      |
|  STEP 1: infra-agent(health)                                       |
|    Auto, no gate. Diagnostic only.                                   |
|    Unhealthy -> GATE: "Device unhealthy. Restore?"                  |
|                                                                      |
|  STEP 2: infra-agent(restore) — only if user approved               |
|                                                                      |
|  == HUMAN GATE == Cache Decision ===================================|
|    Show: cache age + scope coverage + screen count                   |
|    Recommend: reuse/diff/capture based on staleness                  |
|    User: [Reuse] [Diff] [Full capture] [Skip]                       |
|                                                                      |
|  STEP 3: infra-agent(capture) — mode from user choice              |
|    Skip if user chose "reuse" and cache valid                        |
|                                                                      |
|  STEP 4: graph-query (auto, read-only)                              |
|    Present hints found to user                                       |
|                                                                      |
|  == HUMAN GATE == Run Decision =====================================|
|    Show: graph hints, suggested tags                                 |
|    Ask: "Chay test voi tag nao?"                                     |
|    User: [Approve tag] [Change] [Skip]                               |
|                                                                      |
|  STEP 5: -> Enter Loop 1 (Run-Classify-Patch-Rerun)                |
|                                                                      |
|  STEP 6: infra-agent(restore) — cleanup after loop                  |
|                                                                      |
|  TERMINATION: Loop 1 termination conditions apply                   |
+=====================================================================+
```

---

### Loop 3: Onboarding Capture Loop

```
+=====================================================================+
|  LOOP 3 — Onboarding Capture                                       |
|  Same structure as Loop 2, with:                                    |
|    - scope = "onboarding-core"                                      |
|    - domain-agent(onboarding) for domain-specific logic             |
|    - 13-level locator chain awareness (Loc_00..Loc_12)             |
|    - All Human Gates identical to Loop 2                             |
+=====================================================================+
```

---

### Loop 4: Capture-Patch (locator refresh, standalone)

```
+=====================================================================+
|  LOOP 4 — Capture-Patch                                             |
|  No iterative rerun. Standalone locator refresh.                    |
+=====================================================================+
|                                                                      |
|  == HUMAN GATE == Cache Check ======================================|
|    Show: cache status, age, screen count                             |
|    Default: REUSE if < 1 day                                        |
|    User: [Reuse] [Diff] [Full capture]                               |
|                                                                      |
|  STEP 1: infra-agent(capture) — only if user approved               |
|                                                                      |
|  STEP 2: export_semantic_candidates                                 |
|                                                                      |
|  == HUMAN GATE == Candidate Review =================================|
|    Show: each candidate with confidence, current vs new              |
|    User: [Approve all] [Select specific] [Reject all]               |
|                                                                      |
|  STEP 3: patcher-agent(locator) — only approved entries             |
|                                                                      |
|  == HUMAN GATE == Review Diff ======================================|
|    Show: ui-map.json diff                                            |
|    User: [Confirm] [Modify] [Reject]                                 |
|                                                                      |
|  STEP 4: Compile check                                              |
|                                                                      |
|  TERMINATION: After compile. No rerun.                              |
+=====================================================================+
```

---

### Loop 5: Unknown Reclassify

```
+=====================================================================+
|  LOOP 5 — Unknown Reclassify                                       |
|  Max: 2 rounds of evidence gathering before forcing classification  |
+=====================================================================+
|                                                                      |
|  Triggered: runner-agent returns category "unknown"                  |
|                                                                      |
|  == HUMAN GATE == Present Evidence =================================|
|    Show: error_snippet, stack trace, screen state                    |
|    Options:                                                          |
|      a) "Capture scope [X] de lay them context"                     |
|      b) "Query graph cho hint"                                       |
|      c) "Toi classify manual: [category]"                           |
|      d) "Skip scenario nay"                                         |
|                                                                      |
|    If (a): infra-agent(capture, reuse first) -> re-present          |
|    If (b): graph-query -> re-present with hints                     |
|    If (c): route to appropriate agent in Loop 1                     |
|    If (d): mark skipped, continue                                    |
|                                                                      |
|  TERMINATION: After user classifies or skips.                       |
|  Max 2 rounds of (a)/(b) before forcing (c)/(d).                   |
+=====================================================================+
```

---

### Loop 6: Mobile UI Diff (standalone)

```
+=====================================================================+
|  LOOP 6 — Mobile UI Diff                                           |
|  Standalone diff + decision. No iterative rerun.                    |
+=====================================================================+
|                                                                      |
|  STEP 1: infra-agent(ui-diff, platform, scope)                     |
|    Compare live device vs baseline cache                             |
|    Output: severity map, locator breaks[], nav changes[]            |
|                                                                      |
|  == HUMAN GATE 1 == Diff Report ====================================|
|    Show: severity map, changed elements, broken locators             |
|    Options:                                                          |
|      a) "Patch locators" -> patcher-agent(locator)                  |
|      b) "Update baseline cache" -> infra-agent(capture)             |
|      c) "Skip — informational only"                                 |
|                                                                      |
|  STEP 2 (if a): patcher-agent(locator) for breaks only             |
|    -> HUMAN GATE 2: approve diff before applying                     |
|                                                                      |
|  == HUMAN GATE 3 (Gate 3 — if CRITICAL/HIGH) ======================|
|    "Co intent/oracle can review theo thay doi nay?"                  |
|    Options:                                                          |
|      a) "Review intent targets" -> patcher-agent(intent)            |
|      b) "Review oracle"         -> analysis-agent(oracle)           |
|      c) "Skip — locator du roi"                                     |
|    (parallel safe neu user chon ca a + b)                            |
|                                                                      |
|  STEP 2 (if b): infra-agent(capture, full)                         |
|    Baseline updated, no further action                               |
|                                                                      |
|  TERMINATION: After user decision. No rerun loop.                   |
+=====================================================================+
```

---

### Loop 7: App-Sync Propagation (after app update)

```
+=====================================================================+
|  LOOP 7 — App-Sync Propagation                                     |
|  Full pipeline resync. Linear phases, not iterative.                |
+=====================================================================+
|                                                                      |
|  PHASE 1: analysis-agent(app-sync) — Staleness Audit               |
|    Check cache age, classify stale layers:                           |
|      STALE_CACHE / STALE_LOCATOR / STALE_INTENT / STALE_ORACLE     |
|    Output: stale_layers[], change_trigger                            |
|    (auto, no gate)                                                   |
|                                                                      |
|  == HUMAN GATE 1 == Staleness Report ===============================|
|    Show: stale layers, last capture date, build delta                |
|    Ask: "Proceed sync? Scope: [platform]"                            |
|    User: [Approve] [Narrow scope] [Stop]                             |
|                                                                      |
|  PHASE 2 (if STALE_CACHE): infra-agent(capture)                    |
|    -> HUMAN GATE: cache mode (reuse/diff/full)                      |
|    -> Wait for capture before proceeding                             |
|                                                                      |
|  PHASE 3: infra-agent(ui-diff)                                     |
|    Output: missing[], changed[], added[]                             |
|    Build impact_map: element -> affected layers                      |
|                                                                      |
|  == HUMAN GATE 2 == Impact Map =====================================|
|    Show: change summary per element + layer impact                   |
|    Example: "YouTube button: locator+intent+oracle"                  |
|    Ask: "Fix nao muon apply?"                                        |
|    User: [All layers] [Locator only] [Select per element]           |
|                                                                      |
|  PHASE 4: Dispatch (parallel where safe)                            |
|    patcher-agent(locator)  [PARALLEL]                               |
|    patcher-agent(intent)   [PARALLEL]                               |
|    -> HUMAN GATE 3: approve each patch diff                         |
|                                                                      |
|  PHASE 5: analysis-agent(oracle)                                    |
|    Only for elements with expected result impact                     |
|    -> HUMAN GATE 4: review oracle assertion changes                  |
|                                                                      |
|  PHASE 6: Compile + narrow rerun                                    |
|    -> HUMAN GATE 5: "Rerun impacted tags?"                          |
|                                                                      |
|  TERMINATION:                                                        |
|    - All approved layers patched + compile PASS                      |
|    - User stops at any gate                                          |
|    - No max iteration (linear phases)                                |
+=====================================================================+
```

### Loop State Contract

Orchestrator maintains state between iterations:

```json
{
  "loop_type": "run-classify-patch-rerun",
  "iteration": 1,
  "max_iterations": 3,
  "prior_results": [
    {"iteration": 1, "pass_rate": 84.2, "failures_fixed": 2, "failures_remaining": 1}
  ],
  "stuck_detector": {
    "last_failure_hashes": ["hash1"],
    "repeat_count": 0
  },
  "user_decisions": [
    {"gate": "classify", "decision": "approved", "overrides": null}
  ],
  "cache_used": {"mode": "reuse", "age_hours": 4, "screens": 12}
}
```

---

## 9. Memory System

### Architecture

```
.claude/memory/
  |
  +-- MEMORY.md                    # INDEX — luon load vao context
  |                                 # Pointers to all memory files
  |
  +-- system_health.md              # /master owns — pipeline health snapshot
  +-- java_code_graph_cache.md      # Code graph snapshot (2,971 nodes)
  +-- app_knowledge_graph_cache.md  # App graph snapshot (54 screens)
  |
  +-- skill/                        # Per-skill operational memory
  |     +-- skill_runner.md         # Fail patterns, profiles, iOS notes
  |     +-- skill_prelogin.md       # VNeID detection, FAQ namespace
  |     +-- skill_capture.md        # iOS getAttribute, platform support
  |     +-- skill_locator.md        # iOS patterns, confidence thresholds
  |     +-- skill_device.md         # iOS management, restore limits
  |     +-- skill_onboarding.md     # 13-level chain, testcase status
  |     +-- skill_mobile_ui_diff.md # Known noise, dynamic IDs
  |     +-- skill_docs_sync.md      # Sync history, condensation
  |     +-- skill_self_learn.md     # Optimization, trend analysis
  |     +-- skill_testcase.md       # Platform-agnostic codegen
  |     +-- skill_oracle.md         # Assertion patterns, false positives
  |     +-- skill_intent.md         # Namespace, alias collision
  |     +-- skill_review_code.md    # AP checklist, boilerplate
  |     +-- skill_skill_audit.md    # ROI formula, retire criteria
  |     +-- skill_app_sync.md       # App change propagation
  |     +-- skill_review_pipeline.md
  |
  +-- domains/                      # Domain knowledge
  |     +-- app_knowledge.md        # Login vs Onboarding flow
  |     +-- prelogin.md             # Prelogin workflow
  |     +-- onboarding.md           # 13-level chain
  |
  +-- ops/                          # Operational patterns
  |     +-- intent.md               # Intent patterns
  |     +-- oracle.md               # Oracle patterns
  |
  +-- patterns/                     # Anti-patterns & optimization
        +-- anti_patterns.md        # TU-1..6, AP-1..10, TU-7
        +-- token_optimization.md   # MCP navigation rules
        +-- request_analysis_gate.md # Message classification
```

### Memory Load Strategy

| Level | When | Files |
|-------|------|-------|
| L1 (Always) | Session boot | `MEMORY.md`, `system_health.md`, `java_code_graph_cache.md`, `pipeline_map.md` |
| L2 (On demand) | Skill invoked | `skill/skill_<name>.md` |
| L3 (Domain) | Domain task | `domains/<domain>.md` |
| L4 (Debug) | Pattern matching | `patterns/*.md`, `ops/*.md` |

### Memory Enrichment Flow

```
Test run -> /self-learn
  -> analyze failures, trends
  -> enrich skill/skill_*.md (factual only)
  -> update patterns/anti_patterns.md (new patterns)
  -> SUGGEST CLAUDE.md changes (never self-edit)
```

---

## 10. V10-SAFE Commander — Java Runtime

### Architecture

```
User Goal
  -> ResourceGovernor (GATE — budget check)
  -> Commander analyze
  -> PLAN_JSON (max 5 subtasks)
  -> SpawnGate (LoopGuard check)
  -> Sub-Agent Execute
  -> Result Classify (SUCCESS/PARTIAL/FAILURE)
  -> LoopGuard (stop condition check)
  -> Continue / HALT
  -> FINAL_REPORT
```

### Sub-Agent Registry (Java-side, immutable)

| Agent | Java Mapping | Role |
|-------|-------------|------|
| PLANNER | `IntentPlanner` + `GraphAwareExecutionAdvisor` | plan-intent, graph-query |
| TESTER | `AndroidMcpCacheService` / mvn test | capture-scope, run-runner |
| DEBUGGER | `classifyFailure()` | Spawn only after FAILURE |
| MEMORY | `AppKnowledgeGraphRepository` | graph-rebuild, graph load/write |
| CODER | `UiMapPatchEngine` | auto-patch locators (single-pass) |

### Stop Conditions (mandatory, no exception)

| SC | Condition | Action |
|----|-----------|--------|
| SC-2 | `iteration >= maxIterations` | HALT -> FINAL_REPORT |
| SC-3 | Duplicate `action_hash` | HALT -> FINAL_REPORT |
| SC-4 | Evidence unchanged | HALT -> FINAL_REPORT |
| SC-5 | `confidence < 0.4` | HALT -> FINAL_REPORT |
| SC-7 | Token budget exhausted | HALT -> FINAL_REPORT |
| SC-9 | Total spawns >= 10 | HALT -> FINAL_REPORT |
| SC-10 | `reflection_used=true` + PARTIAL again | HALT immediately |
| - | SUCCESS | COMPLETED -> FINAL_REPORT |

### Reflection Protocol (PARTIAL_SUCCESS only)

Max 1 per session. Conservative default: HALT.

| Question | YES when | NO when |
|----------|----------|---------|
| Q1: New failure signal? | Different category from before | Same category |
| Q2: Root cause classifiable? | category != "unknown" | category = "unknown" |
| Q3: Budget sufficient? | remaining >= 1200 tokens | remaining < 1200 |

Any NO -> HALT. After reflection -> `session.markReflectionUsed()` -> no re-enter.

---

## 11. Cross-layer Impact Rules

### Change Impact Matrix

| Change Type | Layers Affected | Skill to Use | Loop |
|-------------|----------------|--------------|------|
| App UI element doi label | [1][2][5] | `/app-sync` | Loop 7 |
| App UI element doi locator type | [1][2] | `/locator` or `/app-sync` | Loop 4 or 7 |
| App UI element bi xoa | [1][2][3][5] | `/app-sync` | Loop 7 (full) |
| Intent target doi ten | [2][3] | `/intent` (sau `/locator`) | - |
| Feature scenario them moi | [3][4] | `/testcase` (intent phai co truoc) | - |
| Locator fail don le | [2] | `/locator` truc tiep | Loop 1 |
| Oracle assertion sai | [5] | `/oracle` truc tiep | Loop 1 |
| App update / new build | [1][2][3][5] | `/app-sync` | Loop 7 |
| Multiple scenarios fail cung luc | [2] | `/runner` -> `/locator` | Loop 1 |

### Cascade Visualization

```
App Update
  |
  v
[1] Cache stale ----+
  |                  |
  v                  v
/capture        /mobile-ui-diff
  |                  |
  v                  v
[2] ui-map may ----+-----> Locator breaks detected
  need update       |
  |                 v
  v            /locator patches ui-map
[3] Intent targets -----> /intent patches aliases
  may be broken     |
  |                 v
  v            [5] Oracle assertions
[4] Features         may fail
  still valid        |
  (usually)          v
                /oracle diagnoses + recommends
                     |
                     v
                User approves patch
                     |
                     v
                Compile + Rerun (narrowest tag)
```

---

## 12. End-to-End Flow

### Normal Test Cycle

```
User input
  |
  v
/master (boot + classify)
  |
  v
routing.md -> agent dispatch
  |
  v
+-------------------------------------------------------------+
|  NORMAL PATH (test cycle)                                    |
|                                                               |
|  runner-agent -> classify failures                           |
|    |                                                          |
|    +-- locator -> patcher(locator) -> compile -> rerun       |
|    +-- intent  -> patcher(intent)  -> compile -> rerun       |
|    +-- oracle  -> analysis(oracle) -> recommend -> patch     |
|    +-- device  -> infra(restore)   -> rerun                  |
|    +-- unknown -> Loop 5 -> reclassify -> route              |
|                                                               |
|  Each step has HUMAN GATE for user approval                  |
|  Max 3 iterations of Loop 1                                  |
+-------------------------------------------------------------+
```

### App Update Path

```
App update detected / User triggers /app-sync
  |
  v
+-------------------------------------------------------------+
|  APP UPDATE PATH (Loop 7)                                    |
|                                                               |
|  Phase 1: Staleness audit -> classify stale layers           |
|    |                                                          |
|  Phase 2: /capture (if STALE_CACHE)                          |
|    |                                                          |
|  Phase 3: /mobile-ui-diff -> impact map                      |
|    |                                                          |
|  Phase 4: /locator || /intent (parallel, user approve each)  |
|    |                                                          |
|  Phase 5: /oracle (assertion review)                         |
|    |                                                          |
|  Phase 6: Compile + rerun impacted tags                      |
+-------------------------------------------------------------+
```

### Domain Path

```
/prelogin or /onboarding (via /master gateway)
  |
  v
+-------------------------------------------------------------+
|  DOMAIN PATH                                                 |
|                                                               |
|  /prelogin  -> Loop 2 -> health -> cache -> capture          |
|                       -> graph -> run -> Loop 1 -> restore   |
|                                                               |
|  /onboarding -> Loop 3 -> health -> cache -> capture         |
|                        -> graph -> run -> Loop 1 -> restore  |
+-------------------------------------------------------------+
```

### Every Write — Guard Chain

```
Every write operation:
  |
  +-- Edit/Write any file ----> [Hook] block-locked-files.sh (PreToolUse)
  |                              BLOCK if LOCKED
  |
  +-- *.java edit ------------> [Hook] auto-compile-java.sh (PostToolUse)
  |                              Auto mvn test-compile
  |
  +-- ui-map.json edit -------> [Hook] validate-ui-map.sh (PostToolUse)
  |                              Validate JSON schema
  |
  +-- git commit -------------> [Hook] pre-commit-compile.sh (PreToolUse)
  |                           -> [Hook] validate-ui-map.sh (PreToolUse)
  |                              BLOCK if either fails
```

---

## 13. Constraints & Invariants

### Hard Rules (KHONG ngoai le)

| # | Rule | Enforcement |
|---|------|-------------|
| R1 | Moi edit `ui-map.json` -> validate ngay | Hook PostToolUse |
| R2 | Khong hardcode locator trong Java — phai qua ui-map.json | /review-code CONV-01 |
| R3 | Cache-first: reuse -> diff -> capture | /capture Step 0, cache-first policy |
| R4 | Human gate tai moi decision point | All loops, all agents |
| R5 | Sau them/xoa `.java` -> re-index codebase-memory-mcp | CLAUDE.md Rule 5 |
| R6 | Compile check bat buoc truoc commit | Hook PreToolUse |
| R7 | Edit intent_library.json BEFORE writing Java | CLAUDE.md Rule 1 |
| R8 | LOCKED files KHONG duoc modify | Hook PreToolUse |
| R9 | Rerun sau fix: tag HEP NHAT chi cover fail scenarios | /runner rerun rules |
| R10 | Domain skills chi invoke qua /master gateway | /master domain routing |

### LOCKED Files (immutable)

- `LoopGuard.java` — loop termination logic
- `ResourceGovernor.java` — resource budget gate
- `SubAgentRegistry.java` — agent type registry

### Protected Files (query callers before change)

- `IntentPlanner.java` — intent resolution engine
- `GoalExecutor.java` — goal decomposition engine

### Files NOT to Replace

- `PreLoginSemanticRegistry.java`
- `OnboardingSemanticRegistry.java`
- `DeviceSemanticRegistry.java`

---

## See also

- **Architecture:** `CLAUDE.md` (rules, routing table, directory structure)
- **Subagent routing:** `.claude/subagents/routing.md`
- **Subagent contracts:** `.claude/subagents/contracts.md`
- **Orchestrator guide:** `.claude/subagents/orchestrator.md`
- **Anti-patterns:** `.claude/memory/patterns/anti_patterns.md`
- **Skill memories:** `.claude/memory/skill/`
- **MCP cache policy:** `.claude/docs/mcp_cache_policy.md`
- **V10-SAFE:** `.claude/docs/v10_safe_commander.md`
- **iOS reference:** `.claude/docs/ios_reference.md`
- **Directory structure:** `.claude/docs/directory_structure_full.md`
- **CLI commands:** `.claude/docs/cli_commands.md`
