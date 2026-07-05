# flowable-dsl

Kotlin DSL library for constructing Flowable 8.0.0 model objects programmatically — covering **BPMN, CMMN, DMN, and Form** domains. The DSL uses Kotlin extension functions with receiver-lambdas (type-safe builder pattern) to produce model object graphs without any Spring or Flowable engine runtime dependency.

## Stack

- Kotlin 2.1.20, Gradle 9.5.1 (wrapper), Java 21
- Flowable 8.0.0 model + converter artifacts (no engine runtime)
- JUnit 5 + `kotlin("test")`
- Jackson Databind 2.17.0 (Form JSON serialization)

## Multi-project structure

| Subproject | Artifact purpose | Flowable dependency |
|---|---|---|
| `flowable-dsl-core` | `@FlowableDsl` marker, `String.toElementId()` | none |
| `flowable-dsl-bpmn` | BPMN 2.0 DSL → `BpmnModel` | `flowable-bpmn-model`, `flowable-bpmn-converter` |
| `flowable-dsl-cmmn` | CMMN DSL → `CmmnModel` | `flowable-cmmn-model`, `flowable-cmmn-converter` |
| `flowable-dsl-dmn` | DMN DSL → `DmnDefinition` | `flowable-dmn-model`, `flowable-dmn-xml-converter` |
| `flowable-dsl-form` | Form DSL → `SimpleFormModel` | `flowable-form-model` |

## Running tests

```bash
# All modules
./gradlew test

# Single module
./gradlew :flowable-dsl-cmmn:test
```

## Test counts (as of last run)

| Module | Tests |
|---|---|
| `core` | 10 |
| `cmmn` | 26 |
| `bpmn` | 47 |
| `dmn` | 16 |
| `form` | 30 |
| **Total** | **129** |

---

## DSL Reference

### `flowable-dsl-core`

Package: `com.flowable.dsl.core`

| Symbol | Purpose |
|---|---|
| `@FlowableDsl` | `@DslMarker` annotation — annotated on all builder lambda receivers to prevent implicit outer-scope access |
| `String.toElementId()` | Converts `"Hello Task"` → `"helloTask"` (camelCase element ID) |

---

### `flowable-dsl-cmmn`

Package: `com.flowable.dsl.cmmn`  
Root type: `CmmnModel`  
Serializer: `org.flowable.cmmn.converter.CmmnXmlConverter`

| Function | Receiver | Produces |
|---|---|---|
| `cmmnModel(targetNamespace?, block)` | — | `CmmnModel` |
| `case(name, block)` | `CmmnModel` | adds `Case` |
| `planModel(name, block)` | `Case` | sets root `Stage` (isPlanModel=true) |
| `javaServiceTask(name, delegateExpression)` | `Stage` | `ServiceTask` + `PlanItem` |
| `humanTask(name, assignee?, candidateUsers?, candidateGroups?, formKey?, block?)` | `Stage` | `HumanTask` + `PlanItem` |
| `milestone(name)` | `Stage` | `Milestone` + `PlanItem` |
| `stage(name, block)` | `Stage` | nested `Stage` (isPlanModel=false) + `PlanItem` |
| `processTask(name, processRef, block?)` | `Stage` | `ProcessTask` + `PlanItem` |
| `caseTask(name, caseRef, block?)` | `Stage` | `CaseTask` + `PlanItem` |
| `decisionTask(name, decisionRef, block?)` | `Stage` | `DecisionTask` + `PlanItem` |
| `timerEventListener(name, timerExpression)` | `Stage` | `TimerEventListener` + `PlanItem` |
| `genericEventListener(name, eventType?, block?)` | `Stage` | `GenericEventListener` + `PlanItem` |
| `entryCriterion(name, block)` | `PlanItem` | `Criterion` (entry) with `Sentry` |
| `exitCriterion(name, block)` | `PlanItem` | `Criterion` (exit) with `Sentry` |
| `onPart(sourceRef, standardEvent)` | `SentryBuilder` | adds `SentryOnPart` |
| `ifPart(condition)` | `SentryBuilder` | sets `SentryIfPart` condition |
| `requiredRule(condition?)` | `PlanItem` | sets `RequiredRule` on `ItemControl` |
| `manualActivationRule(condition?)` | `PlanItem` | sets `ManualActivationRule` |
| `repetitionRule(condition?)` | `PlanItem` | sets `RepetitionRule` |
| `inParameter(source, target)` | `ProcessTask` / `CaseTask` | adds `IOParameter` |
| `outParameter(source, target)` | `ProcessTask` / `CaseTask` | adds `IOParameter` |

**Usage:**
```kotlin
val model = cmmnModel {
    case("Loan Application") {
        planModel("Loan Plan") {
            val review = humanTask("Review Application", assignee = "manager")
            val decide = humanTask("Make Decision", candidateGroups = listOf("underwriters"))
            decide.entryCriterion("After Review") {
                onPart(sourceRef = review.id, standardEvent = "complete")
            }
            decide.requiredRule()
            milestone("Decision Made")
        }
    }
}
val xml = String(CmmnXmlConverter().convertToXML(model))
```

---

### `flowable-dsl-bpmn`

Package: `com.flowable.dsl.bpmn`  
Root type: `BpmnModel`  
Serializer: `org.flowable.bpmn.converter.BpmnXMLConverter`

| Function | Receiver | Produces |
|---|---|---|
| `bpmnModel(targetNamespace?, block)` | — | `BpmnModel` |
| `process(id, name, isExecutable?, block)` | `BpmnModel` | adds `Process` |
| `startEvent(id, name?, block?)` | `FlowElementsContainer` | `StartEvent` |
| `endEvent(id, name?, block?)` | `FlowElementsContainer` | `EndEvent` |
| `sequenceFlow(sourceRef, targetRef, name?, conditionExpression?)` | `FlowElementsContainer` | `SequenceFlow` |
| `userTask(id, name?, assignee?, candidateUsers?, candidateGroups?, formKey?, block?)` | `FlowElementsContainer` | `UserTask` |
| `serviceTask(id, name?, implementation?, implementationType?, block?)` | `FlowElementsContainer` | `ServiceTask` |
| `scriptTask(id, name?, scriptFormat?, script?, resultVariable?, block?)` | `FlowElementsContainer` | `ScriptTask` |
| `receiveTask(id, name?, block?)` | `FlowElementsContainer` | `ReceiveTask` |
| `sendTask(id, name?, block?)` | `FlowElementsContainer` | `SendTask` |
| `manualTask(id, name?, block?)` | `FlowElementsContainer` | `ManualTask` |
| `businessRuleTask(id, name?, block?)` | `FlowElementsContainer` | `BusinessRuleTask` |
| `callActivity(id, name?, calledElement, block?)` | `FlowElementsContainer` | `CallActivity` |
| `inParameter(source, target)` | `CallActivity` | adds in `IOParameter` |
| `outParameter(source, target)` | `CallActivity` | adds out `IOParameter` |
| `exclusiveGateway(id, name?, defaultFlow?)` | `FlowElementsContainer` | `ExclusiveGateway` |
| `parallelGateway(id, name?)` | `FlowElementsContainer` | `ParallelGateway` |
| `inclusiveGateway(id, name?, defaultFlow?)` | `FlowElementsContainer` | `InclusiveGateway` |
| `eventBasedGateway(id, name?)` | `FlowElementsContainer` | `EventGateway` |
| `complexGateway(id, name?)` | `FlowElementsContainer` | `ComplexGateway` |
| `timerEventDefinition(block?)` | `Event` | adds `TimerEventDefinition` |
| `messageEventDefinition(messageRef?)` | `Event` | adds `MessageEventDefinition` |
| `signalEventDefinition(signalRef?)` | `Event` | adds `SignalEventDefinition` |
| `errorEventDefinition(errorCode?)` | `Event` | adds `ErrorEventDefinition` |
| `escalationEventDefinition(escalationCode?)` | `Event` | adds `EscalationEventDefinition` |
| `compensateEventDefinition(activityRef?, waitForCompletion?)` | `Event` | adds `CompensateEventDefinition` |
| `conditionalEventDefinition(conditionExpression)` | `Event` | adds `ConditionalEventDefinition` |
| `terminateEventDefinition(terminateAll?)` | `Event` | adds `TerminateEventDefinition` |
| `cancelEventDefinition()` | `Event` | adds `CancelEventDefinition` |
| `intermediateCatchEvent(id, name?, block?)` | `FlowElementsContainer` | `IntermediateCatchEvent` |
| `intermediateThrowEvent(id, name?, block?)` | `FlowElementsContainer` | `ThrowEvent` |
| `boundaryEvent(id, attachedToRefId, cancelActivity?, block?)` | `FlowElementsContainer` | `BoundaryEvent` |
| `subProcess(id, name?, block)` | `FlowElementsContainer` | `SubProcess` |
| `transaction(id, name?, block)` | `FlowElementsContainer` | `Transaction` |
| `adhocSubProcess(id, name?, block)` | `FlowElementsContainer` | `AdhocSubProcess` |
| `eventSubProcess(id, name?, block)` | `FlowElementsContainer` | `EventSubProcess` |
| `pool(id, name?, processRef?)` | `BpmnModel` | adds `Pool` |
| `lane(id, name?, flowReferences?)` | `Process` | adds `Lane` |
| `textAnnotation(id, text)` | `FlowElementsContainer` | adds `TextAnnotation` artifact |
| `association(id, sourceRef, targetRef)` | `FlowElementsContainer` | adds `Association` artifact |
| `fieldExtension(fieldName, stringValue?, expression?)` | `TaskWithFieldExtensions` | adds `FieldExtension` |

**Usage:**
```kotlin
val model = bpmnModel {
    process("orderProcess", "Order Process") {
        startEvent("start")
        userTask("review", "Review Order", assignee = "manager")
        exclusiveGateway("decision")
        serviceTask("sendConfirmation", implementation = "\${confirmationService}")
        endEvent("end")
        sequenceFlow("start", "review")
        sequenceFlow("review", "decision")
        sequenceFlow("decision", "sendConfirmation", conditionExpression = "\${approved}")
        sequenceFlow("sendConfirmation", "end")
    }
}
val xml = String(BpmnXMLConverter().convertToXML(model))
```

---

### `flowable-dsl-dmn`

Package: `com.flowable.dsl.dmn`  
Root type: `DmnDefinition`  
Serializer: `org.flowable.dmn.xml.converter.DmnXMLConverter`

| Function | Receiver | Produces |
|---|---|---|
| `dmnDefinition(id?, namespace?, name?, block)` | — | `DmnDefinition` |
| `decision(id, name?, block)` | `DmnDefinition` | adds `Decision` |
| `decisionTable(hitPolicy?, aggregation?, block)` | `Decision` | sets `DecisionTable` expression |
| `inputClause(label, inputExpression, typeRef?, block?)` | `DecisionTable` | adds `InputClause` |
| `outputClause(label, name, typeRef?, block?)` | `DecisionTable` | adds `OutputClause` |
| `inputValues(text)` | `InputClause` | sets allowed input values |
| `outputValues(text)` | `OutputClause` | sets allowed output values |
| `rule(block)` | `DecisionTable` | adds `DecisionRule` |
| `inputEntry(text)` | `DecisionRuleBuilder` | adds `RuleInputClauseContainer` |
| `outputEntry(text)` | `DecisionRuleBuilder` | adds `RuleOutputClauseContainer` |
| `annotation(text)` | `DecisionRuleBuilder` | sets rule description |
| `decisionService(id, name?, block)` | `DmnDefinition` | adds `DecisionService` |
| `outputDecision(ref)` | `DecisionService` | adds output decision reference |
| `encapsulatedDecision(ref)` | `DecisionService` | adds encapsulated decision reference |

Hit policies: `HitPolicy.UNIQUE`, `FIRST`, `PRIORITY`, `ANY`, `UNORDERED`, `RULE_ORDER`, `OUTPUT_ORDER`, `COLLECT`  
Aggregations: `BuiltinAggregator.SUM`, `COUNT`, `MIN`, `MAX`

**Usage:**
```kotlin
val definition = dmnDefinition(name = "Loan Approval") {
    decision("loanDecision", "Loan Decision") {
        decisionTable(hitPolicy = HitPolicy.FIRST) {
            inputClause("Amount", "amount", typeRef = "integer")
            inputClause("Risk", "risk", typeRef = "string") {
                inputValues("\"low\",\"medium\",\"high\"")
            }
            outputClause("Approved", "approved", typeRef = "boolean")
            rule {
                inputEntry("< 1000"); inputEntry("\"low\"")
                outputEntry("true"); annotation("Small low-risk loan")
            }
        }
    }
}
val xml = String(DmnXMLConverter().convertToXML(definition))
```

---

### `flowable-dsl-form`

Package: `com.flowable.dsl.form`  
Root type: `SimpleFormModel`
Serialization: `kotlinx.serialization` JSON via `SimpleFormModel.toJson()`

| Function | Receiver | Produces |
|---|---|---|
| `formModel(key, name?, description?, block)` | — | `SimpleFormModel` |
| `textField(id, label, required?, placeholder?, block?)` | `SimpleFormModel` | `SINGLE_LINE_TEXT` `FormField` |
| `multiLineTextField(id, label, required?, block?)` | `SimpleFormModel` | `MULTI_LINE_TEXT` `FormField` |
| `numberField(id, label, required?, block?)` | `SimpleFormModel` | `INTEGER` `FormField` |
| `decimalField(id, label, required?, block?)` | `SimpleFormModel` | `DECIMAL` `FormField` |
| `dateField(id, label, required?, displayFormat?, block?)` | `SimpleFormModel` | `DATE` `FormField` |
| `checkboxField(id, label, required?, block?)` | `SimpleFormModel` | `BOOLEAN` `FormField` |
| `dropdownField(id, label, required?, block?)` | `SimpleFormModel` | `DROPDOWN` `OptionFormField` |
| `radioField(id, label, required?, block?)` | `SimpleFormModel` | `RADIO_BUTTONS` `OptionFormField` |
| `option(name, id?)` | `OptionFieldBuilder` | adds `Option` to dropdown/radio |
| `uploadField(id, label, multiple?, block?)` | `SimpleFormModel` | `UPLOAD` `FormField` |
| `expressionField(id, label, expression, block?)` | `SimpleFormModel` | `EXPRESSION` `ExpressionFormField` |
| `peopleField(id, label, required?, block?)` | `SimpleFormModel` | `PEOPLE` `FormField` |
| `groupField(id, label, required?, block?)` | `SimpleFormModel` | `FUNCTIONAL_GROUP` `FormField` |
| `headlineField(id, label)` | `SimpleFormModel` | `HEADLINE` `FormField` |
| `hyperlinkField(id, label, url?, block?)` | `SimpleFormModel` | `HYPERLINK` `FormField` |
| `container(block)` | `SimpleFormModel` | `FormContainer` with columns |
| `column(block)` | `ContainerBuilder` | adds a column of fields to container |
| `outcome(id, name)` | `SimpleFormModel` | adds `FormOutcome` |
| `minLength(value)` | `FormField` | sets `minLength` param |
| `maxLength(value)` | `FormField` | sets `maxLength` param |
| `minValue(value)` | `FormField` | sets `minValue` param |
| `maxValue(value)` | `FormField` | sets `maxValue` param |
| `pattern(regex, errorMessage?)` | `FormField` | sets `regexPattern` param |

**Usage:**
```kotlin
val form = formModel("leaveRequest", "Leave Request") {
    textField("employeeName", "Employee Name", required = true) { minLength(2) }
    dateField("startDate", "Start Date", required = true)
    dropdownField("leaveType", "Leave Type", required = true) {
        option("Annual Leave", "annual")
        option("Sick Leave", "sick")
    }
    checkboxField("halfDay", "Half Day?")
    outcome("submit", "Submit")
    outcome("cancel", "Cancel")
}
val json = form.toJson()
```

---

## Package layout

```
flowable-dsl-core/
  src/main/kotlin/com/flowable/dsl/core/
    FlowableDsl.kt       @DslMarker annotation
    IdUtils.kt           String.toElementId()

flowable-dsl-bpmn/
  src/main/kotlin/com/flowable/dsl/bpmn/
    BpmnDsl.kt           All BPMN builder functions

flowable-dsl-cmmn/
  src/main/kotlin/com/flowable/dsl/cmmn/
    CmmnDsl.kt           All CMMN builder functions

flowable-dsl-dmn/
  src/main/kotlin/com/flowable/dsl/dmn/
    DmnDsl.kt            All DMN builder functions

flowable-dsl-form/
  src/main/kotlin/com/flowable/dsl/form/
    FormDsl.kt           All Form builder functions
```
