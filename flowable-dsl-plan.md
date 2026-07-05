# Flowable DSL — Full Modular Plan

## Top-Level Overview

**Goal:** Evolve the current single-project CMMN prototype into a full Gradle multi-project DSL library covering BPMN, CMMN, DMN, and Form domains, each as an independently publishable subproject. The DSL uses Kotlin extension functions with receiver-lambdas (type-safe builder pattern) to produce Flowable 8.0.0 model object graphs and serialize them to XML/JSON — without any Spring or Flowable engine runtime dependency.

**Approach:** TDD throughout — write a failing test first, implement the minimal DSL to make it pass, then refactor. Each iteration within a sub-task is a self-contained red→green→refactor cycle.

**Scope:**
- 5 Gradle subprojects: `core`, `bpmn`, `cmmn`, `dmn`, `form`
- Upgrade all Flowable dependencies from 7.1.0 → 8.0.0
- Full designer-surface coverage for each domain
- `@FlowableDsl` DslMarker safety guard in `core`, used by all subprojects
- XML (BPMN/CMMN/DMN) and JSON (Form) round-trip integration tests in every subproject

**Non-goals:**
- No Flowable engine runtime, no Spring, no deployment/execution APIs
- No code generation or annotation processors
- No publishing/release pipeline configuration (can be added later)

---

## Architecture

```
settings.gradle.kts
  ├── flowable-dsl-core          (DslMarker, ID utils, shared base types)
  ├── flowable-dsl-bpmn          (BPMN 2.0 DSL — depends on core)
  ├── flowable-dsl-cmmn          (CMMN DSL — depends on core)
  ├── flowable-dsl-dmn           (DMN DSL — depends on core)
  └── flowable-dsl-form          (Form DSL — depends on core)
```

Each subproject:
- `src/main/kotlin/com/flowable/dsl/<domain>/`
- `src/test/kotlin/com/flowable/dsl/<domain>/`
- Its own Flowable model + converter 8.0.0 dependency
- Depends on `flowable-dsl-core`

---

## Sub-Tasks

---

### Sub-Task 1 — Restructure to Gradle Multi-Project Build

**Status:** `[ ] pending`

**Intent:**
Convert the current single-project layout into a Gradle multi-project build. The existing CMMN source moves into `flowable-dsl-cmmn`. Shared build logic is consolidated in the root `build.gradle.kts`. All Flowable dependencies are upgraded to 8.0.0.

**Expected Outcomes:**
- `settings.gradle.kts` declares all five subprojects
- Root `build.gradle.kts` applies shared Kotlin/JVM config, JUnit 5, Java 21 toolchain via `subprojects {}` block
- Each subproject has its own `build.gradle.kts` with domain-specific Flowable model + converter deps
- Existing CMMN source files move to `flowable-dsl-cmmn/src/.../cmmn/` with updated package declarations
- All 6 existing tests still pass after restructure (`./gradlew test`)

**Todo List:**
1. Update `settings.gradle.kts`: `rootProject.name = "flowable-dsl"`, include all five subprojects
2. Rewrite root `build.gradle.kts` with `subprojects {}` block: Kotlin JVM plugin, JUnit 5, Java 21 toolchain, test task config
3. Create `flowable-dsl-core/build.gradle.kts` (no Flowable deps initially)
4. Create `flowable-dsl-bpmn/build.gradle.kts`: `flowable-bpmn-model:8.0.0`, `flowable-bpmn-converter:8.0.0`, `project(":flowable-dsl-core")`
5. Create `flowable-dsl-cmmn/build.gradle.kts`: `flowable-cmmn-model:8.0.0`, `flowable-cmmn-converter:8.0.0`, `project(":flowable-dsl-core")`
6. Create `flowable-dsl-dmn/build.gradle.kts`: `flowable-dmn-model:8.0.0`, `flowable-dmn-converter:8.0.0`, `project(":flowable-dsl-core")`
7. Create `flowable-dsl-form/build.gradle.kts`: `flowable-form-model:8.0.0`, `flowable-form-converter:8.0.0`, `project(":flowable-dsl-core")`
8. Move `src/main/kotlin/com/flowable/dsl/CmmnDsl.kt` → `flowable-dsl-cmmn/src/main/kotlin/com/flowable/dsl/cmmn/CmmnDsl.kt`; update package to `com.flowable.dsl.cmmn`
9. Move `src/test/kotlin/com/flowable/dsl/CmmnDslTest.kt` → `flowable-dsl-cmmn/src/test/kotlin/com/flowable/dsl/cmmn/CmmnDslTest.kt`; update package + imports
10. Delete the old top-level `src/` directory
11. Run `./gradlew test` — confirm all 6 existing tests pass

**Relevant Context:**
- Current source: `src/main/kotlin/com/flowable/dsl/CmmnDsl.kt`, `src/test/kotlin/com/flowable/dsl/CmmnDslTest.kt`
- Current build: `build.gradle.kts`, `settings.gradle.kts`

---

### Sub-Task 2 — `flowable-dsl-core`: Shared Utilities and DSL Marker

**Status:** `[ ] pending`

**Intent:**
Implement the `core` subproject with everything shared across all domain DSLs: the `@FlowableDsl` DslMarker annotation and the `String.toElementId()` camelCase ID helper. TDD: write tests for `toElementId()` first, then extract and implement.

**Expected Outcomes:**
- `@FlowableDsl` annotation in `com.flowable.dsl.core`
- `String.toElementId()` in `com.flowable.dsl.core.IdUtils.kt`
- Unit tests for `toElementId()` covering: single word, multi-word, already-camelCase, numeric chars, leading/trailing spaces, punctuation
- CMMN subproject updated: imports from `core`, removes local definition, all builder lambdas annotated with `@FlowableDsl`
- `./gradlew test` passes across all subprojects

**Iterations:**

#### Iteration 2.1 — `toElementId()` TDD
1. Write failing tests in `flowable-dsl-core/src/test/.../core/IdUtilsTest.kt` for `toElementId()` edge cases
2. Create `IdUtils.kt`, implement `toElementId()` — tests go green
3. Remove private `toElementId()` from `CmmnDsl.kt`, import from core — confirm CMMN tests still pass

#### Iteration 2.2 — `@FlowableDsl` marker
1. Create `FlowableDsl.kt` with `@DslMarker @Target(...) annotation class FlowableDsl`
2. Annotate all existing CMMN builder lambda receivers with `@FlowableDsl`
3. Add a test that verifies the annotation prevents implicit outer-receiver access (compile-time check via `@Suppress` or comment)

**Relevant Context:**
- `toElementId()` currently private in `flowable-dsl-cmmn/src/main/kotlin/com/flowable/dsl/cmmn/CmmnDsl.kt`
- Kotlin `@DslMarker` docs: https://kotlinlang.org/api/latest/jvm/stdlib/kotlin/-dsl-marker/

---

### Sub-Task 3 — `flowable-dsl-cmmn`: Full CMMN DSL Coverage

**Status:** `[ ] pending`

**Intent:**
Expand the CMMN DSL from its 4-function prototype to full designer-surface coverage using TDD. Each iteration adds one new element type: write a failing test, implement the builder, verify green.

**Expected Outcomes:**
All CMMN designer elements are expressible via the DSL and produce valid XML via `CmmnXmlConverter`.

**Iterations:**

#### Iteration 3.1 — `humanTask`
1. Write failing test: `humanTask(name, assignee)` adds a `HumanTask` definition + `PlanItem` to a `Stage`; verify `assignee`, `id`, `definitionRef`
2. Implement `Stage.humanTask(name, assignee?, candidateUsers?, candidateGroups?, formKey?, block?)` builder
3. Add XML round-trip test: model converts to non-empty XML containing the human task

#### Iteration 3.2 — `milestone`
1. Write failing test: `milestone(name)` adds a `Milestone` definition + `PlanItem`
2. Implement `Stage.milestone(name)` builder
3. XML round-trip assertion

#### Iteration 3.3 — Nested `stage`
1. Write failing test: `stage(name) { }` inside a plan model creates a non-plan-model `Stage` nested inside
2. Implement `Stage.stage(name, block)` builder (isPlanModel = false)
3. Verify nested plan items are attached correctly; XML round-trip

#### Iteration 3.4 — `processTask`, `caseTask`, `decisionTask`
1. Write failing tests for each: verify task type class, ref property, id, definitionRef
2. Implement `Stage.processTask(name, processRef, block?)`, `Stage.caseTask(name, caseRef, block?)`, `Stage.decisionTask(name, decisionRef, block?)`
3. XML round-trip tests

#### Iteration 3.5 — `genericEventListener` and `timerEventListener`
1. Write failing tests for each
2. Implement `Stage.genericEventListener(name, block?)` and `Stage.timerEventListener(name, timerExpression)`
3. XML round-trip tests

#### Iteration 3.6 — Entry and Exit Criteria
1. Write failing test: `planItem` of a `humanTask` has an `entryCriterion` referencing another plan item's `complete` event
2. Implement `PlanItem.entryCriterion(name, block)` and `PlanItem.exitCriterion(name, block)` with nested `onPart(sourceRef, standardEvent)` and `ifPart(condition)` sentry builders
3. Test: verify `Criterion` and `Sentry` objects are wired correctly; XML round-trip

#### Iteration 3.7 — Completion Rules
1. Write failing tests: `requiredRule`, `manualActivationRule`, `repetitionRule` set the correct rule objects on a `PlanItem`
2. Implement the three rule builders on `PlanItem` (each accepting an optional condition expression)
3. XML round-trip tests

#### Iteration 3.8 — Case Parameters
1. Write failing test: `caseParameter(name, type, CaseParameter.Direction.IN)` adds an input parameter to `Case`
2. Implement `Case.caseParameter(name, type, direction)` builder
3. XML round-trip test

**Relevant Context:**
- Source: `flowable-dsl-cmmn/src/main/kotlin/com/flowable/dsl/cmmn/CmmnDsl.kt`
- Flowable CMMN model classes: `org.flowable.cmmn.model.*`
- `PlanItem` holds criteria and rules; `PlanItemDefinition` subclasses define the task type
- `Sentry` has `onParts` (list of `PlanItemOnPart`) and `ifPart` (a `IfPart` with condition expression)

---

### Sub-Task 4 — `flowable-dsl-bpmn`: Full BPMN DSL Coverage

**Status:** `[ ] pending`

**Intent:**
Implement a complete BPMN 2.0 DSL for constructing Flowable `BpmnModel` objects, using TDD. Each iteration adds one group of related elements.

**Expected Outcomes:**
A `bpmnModel { process { } }` DSL that produces a valid `BpmnModel` serializable via `BpmnXMLConverter`.

**Iterations:**

#### Iteration 4.1 — `bpmnModel` and `process` root builders
1. Write failing test: `bpmnModel { process("id", "name") { } }` produces a `BpmnModel` with one `Process`; verify id, name, targetNamespace default
2. Implement `bpmnModel(targetNamespace?, block)` and `BpmnModel.process(id, name, isExecutable?, block)` in `BpmnDsl.kt`
3. XML round-trip test via `BpmnXMLConverter`

#### Iteration 4.2 — `startEvent` and `endEvent`
1. Write failing tests: `startEvent(id, name?)` and `endEvent(id, name?)` are added to the process flow elements
2. Implement both builders on `FlowElementsContainer` receiver
3. XML round-trip test

#### Iteration 4.3 — `sequenceFlow`
1. Write failing test: `sequenceFlow(sourceRef, targetRef, conditionExpression?)` wires two elements; verify `sourceRef`, `targetRef`, auto-generated id
2. Implement `FlowElementsContainer.sequenceFlow(sourceRef, targetRef, name?, conditionExpression?)` builder
3. XML round-trip test

#### Iteration 4.4 — Task types: `userTask` and `serviceTask`
1. Write failing tests for `userTask(id, name, assignee?, candidateUsers?, candidateGroups?, formKey?)` and `serviceTask(id, name, implementation, implementationType?)`
2. Implement both builders; verify all properties
3. XML round-trip tests

#### Iteration 4.5 — Task types: `scriptTask`, `receiveTask`, `sendTask`, `manualTask`, `businessRuleTask`
1. Write failing tests for each
2. Implement each builder with relevant properties (scriptFormat + script for scriptTask, etc.)
3. XML round-trip tests

#### Iteration 4.6 — `callActivity`
1. Write failing test: `callActivity(id, name, calledElement, block?)` with input/output parameter mappings
2. Implement `callActivity` builder with `inParameter(source, target)` and `outParameter(source, target)` sub-builders
3. XML round-trip test

#### Iteration 4.7 — Gateways
1. Write failing tests for `exclusiveGateway`, `parallelGateway`, `inclusiveGateway`, `eventBasedGateway`, `complexGateway`
2. Implement all gateway builders (default flow support on exclusive gateway)
3. XML round-trip tests

#### Iteration 4.8 — Event definitions on start/end events
1. Write failing tests: `startEvent { timerEventDefinition { timeCycle("R/PT1H") } }`, `endEvent { errorEventDefinition(errorRef) }`, etc.
2. Implement event definition sub-builders: `timerEventDefinition`, `messageEventDefinition`, `signalEventDefinition`, `errorEventDefinition`, `escalationEventDefinition`, `compensateEventDefinition`, `conditionalEventDefinition`
3. XML round-trip tests for each

#### Iteration 4.9 — Intermediate events
1. Write failing tests: `intermediateCatchEvent(id, name, block)` and `intermediateThrowEvent(id, name, block)` with event definitions
2. Implement both builders reusing the event definition sub-builders from 4.8
3. XML round-trip tests

#### Iteration 4.10 — `boundaryEvent`
1. Write failing test: `boundaryEvent(id, attachedToRef, cancelActivity, block)` with a timer definition
2. Implement `boundaryEvent` builder on `FlowElementsContainer`
3. XML round-trip test

#### Iteration 4.11 — `subProcess` and `transaction`
1. Write failing tests: nested `subProcess(id, name, block)` containing its own flow elements; `transaction(id, name, block)`
2. Implement both as `FlowElementsContainer` recursive builders
3. XML round-trip tests

#### Iteration 4.12 — `pool`, `lane`, and text annotations
1. Write failing tests for `pool(id, name)`, `lane(id, name, flowElementRefs)`, `textAnnotation(id, text)`, `association(id, sourceRef, targetRef)`
2. Implement all four builders
3. XML round-trip tests

#### Iteration 4.13 — Field extensions and extension elements on tasks
1. Write failing test: `serviceTask { fieldExtension("myField", stringValue = "hello") }` adds the extension
2. Implement `ActivitiListener`, `FieldExtension`, and `ExtensionElement` helpers
3. XML round-trip test

**Relevant Context:**
- New file: `flowable-dsl-bpmn/src/main/kotlin/com/flowable/dsl/bpmn/BpmnDsl.kt`
- Flowable BPMN model classes: `org.flowable.bpmn.model.*`
- `BpmnModel` holds `Process` objects; `Process` extends `FlowElementsContainer`
- `SequenceFlow` sets `sourceRef` / `targetRef` to element IDs; all IDs must be unique within the model
- `BpmnXMLConverter().convertToXML(model)` is the serializer

---

### Sub-Task 5 — `flowable-dsl-dmn`: Full DMN DSL Coverage

**Status:** `[ ] pending`

**Intent:**
Implement a complete DMN DSL for constructing Flowable `DmnDefinition` objects using TDD.

**Expected Outcomes:**
A `dmnDefinition { decision { decisionTable { } } }` DSL producing a valid `DmnDefinition` serializable via `DmnXMLConverter`.

**Iterations:**

#### Iteration 5.1 — `dmnDefinition` and `decision` root builders
1. Write failing test: `dmnDefinition(namespace, name) { decision("id", "name") { } }` produces a `DmnDefinition` with one `Decision`
2. Implement `dmnDefinition(namespace?, name?, block)` and `DmnDefinition.decision(id, name, block)` in `DmnDsl.kt`
3. XML round-trip test via `DmnXMLConverter`

#### Iteration 5.2 — `decisionTable` and hit policy
1. Write failing tests: `decisionTable(hitPolicy = HitPolicy.FIRST) { }` sets the decision table expression and hit policy
2. Implement `Decision.decisionTable(hitPolicy?, aggregation?, block)` builder — all hit policies: UNIQUE, FIRST, PRIORITY, ANY, COLLECT, RULE_ORDER, OUTPUT_ORDER
3. XML round-trip test

#### Iteration 5.3 — `inputClause` and `outputClause`
1. Write failing tests: `inputClause("label", "expression", typeRef = "string")` and `outputClause("label", "name", typeRef = "integer")` are added to the decision table
2. Implement both builders on `DecisionTable` receiver
3. Test: verify label, expression, typeRef; XML round-trip

#### Iteration 5.4 — Allowed values (`inputValues`, `outputValues`)
1. Write failing tests: `inputClause { inputValues("\"low\",\"medium\",\"high\"") }` sets the allowed values
2. Implement `inputValues(text)` and `outputValues(text)` sub-builders inside the clause blocks
3. XML round-trip test

#### Iteration 5.5 — `rule` with `inputEntry` and `outputEntry`
1. Write failing test: `rule { inputEntry("-") inputEntry("< 10") outputEntry("\"approved\"") annotation("auto-approved") }` adds a `DecisionRule` with correct entries
2. Implement `DecisionTable.rule(block)` and `inputEntry(text)`, `outputEntry(text)`, `annotation(text)` builders
3. XML round-trip test with multiple rules

#### Iteration 5.6 — `decisionService`
1. Write failing test: `decisionService("id", "name") { outputDecision("decisionRef") encapsulatedDecision("decisionRef2") }` produces a `DecisionService`
2. Implement `DmnDefinition.decisionService(id, name, block)` with nested `outputDecision(ref)` and `encapsulatedDecision(ref)` builders
3. XML round-trip test

**Relevant Context:**
- New file: `flowable-dsl-dmn/src/main/kotlin/com/flowable/dsl/dmn/DmnDsl.kt`
- Flowable DMN model classes: `org.flowable.dmn.model.*`
- `DmnXMLConverter().convertToXML(definition)` is the serializer
- Hit policy and aggregation enums — confirm exact class names in 8.0.0 artifacts before implementing

---

### Sub-Task 6 — `flowable-dsl-form`: Full Form DSL Coverage

**Status:** `[ ] pending`

**Intent:**
Implement a complete Form DSL for constructing Flowable `FormModel` objects using TDD. Forms serialize to JSON via `FormJsonConverter`.

**Expected Outcomes:**
A `formModel { textField(...) dropdownField(...) { option(...) } }` DSL producing a valid `FormModel` serializable via `FormJsonConverter`.

**Iterations:**

#### Iteration 6.1 — `formModel` root builder
1. Write failing test: `formModel("key", "name") { }` produces a `FormModel` with correct key and name
2. Implement `formModel(key, name?, description?, block)` in `FormDsl.kt`
3. JSON round-trip test via `FormJsonConverter`

#### Iteration 6.2 — `textField` and `numberField`
1. Write failing tests: fields are added with correct id, label, type, required flag
2. Implement `textField(id, label, required?, placeholder?, block?)` and `numberField(id, label, required?, block?)`
3. JSON round-trip tests

#### Iteration 6.3 — `dateField` and `checkboxField`
1. Write failing tests for both
2. Implement `dateField(id, label, required?, displayFormat?, block?)` and `checkboxField(id, label, required?, block?)`
3. JSON round-trip tests

#### Iteration 6.4 — `dropdownField` and `radioField` with options
1. Write failing tests: `dropdownField("id", "label") { option("Low", "low") option("High", "high") }` produces field with option list
2. Implement both builders with `option(name, id)` sub-builder
3. JSON round-trip tests

#### Iteration 6.5 — `typeaheadField` and `uploadField`
1. Write failing tests for both
2. Implement `typeaheadField(id, label, restUrl?, block?)` and `uploadField(id, label, multiple?, block?)`
3. JSON round-trip tests

#### Iteration 6.6 — `expressionField`, `peopleField`, `groupField`, `headerField`
1. Write failing tests for each
2. Implement all four builders
3. JSON round-trip tests

#### Iteration 6.7 — Layout: `container` and `column`
1. Write failing test: `container { column(colspan = 6) { textField(...) } column(colspan = 6) { dateField(...) } }` produces correct layout structure
2. Implement `container(block)` and `column(colspan?, block)` builders
3. JSON round-trip test

#### Iteration 6.8 — `outcome` (form buttons)
1. Write failing test: `outcome("submit", "Submit")` adds a `FormOutcome` to the form
2. Implement `FormModel.outcome(id, name)` builder
3. JSON round-trip test

#### Iteration 6.9 — Validation rules
1. Write failing tests: `textField("id", "label") { minLength(3) maxLength(50) pattern("\\d+", "Must be numeric") }` sets validation constraints
2. Implement `minLength`, `maxLength`, `minValue`, `maxValue`, `pattern` builders on field blocks
3. JSON round-trip tests verifying constraints are preserved

**Relevant Context:**
- New file: `flowable-dsl-form/src/main/kotlin/com/flowable/dsl/form/FormDsl.kt`
- Flowable form model classes: `org.flowable.form.model.*`
- `FormJsonConverter` serializes to JSON (not XML)
- `FormField.type` must match `FormFieldTypes` string constants (e.g. `"text"`, `"integer"`, `"date"`, etc.)

---

### Sub-Task 7 — Documentation and CLAUDE.md Update

**Status:** `[ ] pending`

**Intent:**
Update `CLAUDE.md` and `README.md` to reflect the new multi-project structure and provide accurate usage examples for all four DSL domains.

**Expected Outcomes:**
- `CLAUDE.md` updated: new stack (Flowable 8.0.0), module overview, build commands, DSL function tables per module
- `README.md` updated: project intro, module list, Gradle dependency snippets, copy-paste usage examples per domain

**Todo List:**
1. Rewrite `CLAUDE.md` to document the multi-module architecture, dependency graph, all DSL functions per module, build/test commands
2. Rewrite `README.md` with a project introduction, module overview table, and minimal usage examples per DSL domain

**Relevant Context:**
- Existing `CLAUDE.md` and `README.md` at root
