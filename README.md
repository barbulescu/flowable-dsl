# flowable-dsl

A Kotlin type-safe builder DSL for constructing [Flowable](https://github.com/flowable/flowable-engine) 8.0.0 model objects — covering the full designer surface for **BPMN, CMMN, DMN, and Forms** — without any Spring or engine runtime dependency.

## Modules

| Module | Domain | Output type | Serialization |
|---|---|---|---|
| `flowable-dsl-core` | Shared utilities | — | — |
| `flowable-dsl-bpmn` | BPMN 2.0 processes | `BpmnModel` | XML via `BpmnXMLConverter` |
| `flowable-dsl-cmmn` | Case Management | `CmmnModel` | XML via `CmmnXmlConverter` |
| `flowable-dsl-dmn` | Decision Tables | `DmnDefinition` | XML via `DmnXMLConverter` |
| `flowable-dsl-form` | User Forms | `SimpleFormModel` | JSON via Jackson |

## Quick start

### BPMN

```kotlin
val model = bpmnModel {
    process("orderProcess", "Order Process") {
        startEvent("start")
        userTask("review", "Review Order", assignee = "manager")
        exclusiveGateway("gw")
        serviceTask("notify", implementation = "\${notifyService}")
        endEvent("end")
        sequenceFlow("start", "review")
        sequenceFlow("review", "gw")
        sequenceFlow("gw", "notify", conditionExpression = "\${approved}")
        sequenceFlow("notify", "end")
    }
}
val xml = String(BpmnXMLConverter().convertToXML(model))
```

### CMMN

```kotlin
val model = cmmnModel {
    case("Loan Application") {
        planModel("Loan Plan") {
            val review = humanTask("Review", assignee = "manager")
            val decide = humanTask("Decide", candidateGroups = listOf("underwriters"))
            decide.entryCriterion("After Review") {
                onPart(sourceRef = review.id, standardEvent = "complete")
            }
            milestone("Decision Made")
        }
    }
}
val xml = String(CmmnXmlConverter().convertToXML(model))
```

### DMN

```kotlin
val definition = dmnDefinition(name = "Loan Approval") {
    decision("loanDecision", "Loan Decision") {
        decisionTable(hitPolicy = HitPolicy.FIRST) {
            inputClause("Amount", "amount", typeRef = "integer")
            outputClause("Approved", "approved", typeRef = "boolean")
            rule { inputEntry("< 1000"); outputEntry("true") }
            rule { inputEntry(">= 1000"); outputEntry("false") }
        }
    }
}
val xml = String(DmnXMLConverter().convertToXML(definition))
```

### Form

```kotlin
val form = formModel("leaveRequest", "Leave Request") {
    textField("name", "Employee Name", required = true) { minLength(2) }
    dateField("startDate", "Start Date", required = true)
    dropdownField("type", "Leave Type") {
        option("Annual Leave", "annual")
        option("Sick Leave", "sick")
    }
    outcome("submit", "Submit")
    outcome("cancel", "Cancel")
}
val json = form.toJson()
```

## Build & test

```bash
./gradlew test                           # all modules
./gradlew :flowable-dsl-bpmn:test       # single module
```

## Design principles

- **Type-safe builders** — Kotlin receiver-lambdas with `@FlowableDsl` DslMarker prevent implicit outer-scope access
- **No runtime dependency** — only Flowable model + converter artifacts; no engine, no Spring
- **TDD** — every DSL function has at least one unit test + XML/JSON round-trip integration test
- **Minimal** — one Kotlin file per module, no frameworks, no code generation
