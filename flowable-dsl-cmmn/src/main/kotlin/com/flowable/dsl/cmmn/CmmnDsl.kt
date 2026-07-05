package com.flowable.dsl.cmmn

import com.flowable.dsl.core.FlowableDsl
import com.flowable.dsl.core.toElementId
import org.flowable.cmmn.model.Case
import org.flowable.cmmn.model.CaseTask
import org.flowable.cmmn.model.CmmnModel
import org.flowable.cmmn.model.Criterion
import org.flowable.cmmn.model.DecisionTask
import org.flowable.cmmn.model.GenericEventListener
import org.flowable.cmmn.model.HumanTask
import org.flowable.cmmn.model.IOParameter
import org.flowable.cmmn.model.ImplementationType
import org.flowable.cmmn.model.ManualActivationRule
import org.flowable.cmmn.model.Milestone
import org.flowable.cmmn.model.PlanItem
import org.flowable.cmmn.model.PlanItemControl
import org.flowable.cmmn.model.ProcessTask
import org.flowable.cmmn.model.RepetitionRule
import org.flowable.cmmn.model.RequiredRule
import org.flowable.cmmn.model.Sentry
import org.flowable.cmmn.model.SentryIfPart
import org.flowable.cmmn.model.SentryOnPart
import org.flowable.cmmn.model.ServiceTask
import org.flowable.cmmn.model.ServiceTask.JAVA_TASK
import org.flowable.cmmn.model.Stage
import org.flowable.cmmn.model.TimerEventListener

// ─── Root ────────────────────────────────────────────────────────────────────

fun cmmnModel(targetNamespace: String = "http://flowable.org/cmmn", block: @FlowableDsl CmmnModel.() -> Unit): CmmnModel =
    CmmnModel().apply {
        this.targetNamespace = targetNamespace
        block()
    }

// ─── Case ────────────────────────────────────────────────────────────────────

fun CmmnModel.case(name: String, block: @FlowableDsl Case.() -> Unit) {
    addCase(Case().apply {
        id = name.toElementId()
        this.name = name
        block()
    })
}

// ─── Plan model ──────────────────────────────────────────────────────────────

fun Case.planModel(name: String, block: @FlowableDsl Stage.() -> Unit) {
    planModel = Stage().apply {
        id = name.toElementId()
        this.name = name
        isPlanModel = true
        block()
    }
}

// ─── Stage helpers ───────────────────────────────────────────────────────────

/** Adds a [PlanItemDefinition] and its corresponding [PlanItem] to this [Stage]. */
private fun Stage.addDefinitionWithPlanItem(definition: org.flowable.cmmn.model.PlanItemDefinition): PlanItem {
    addPlanItemDefinition(definition)
    return PlanItem().apply {
        id = "planItem_${definition.id}"
        definitionRef = definition.id
        addPlanItem(this)
    }
}

// ─── Service tasks ───────────────────────────────────────────────────────────

fun Stage.javaServiceTask(name: String, delegateExpression: String): PlanItem =
    addDefinitionWithPlanItem(ServiceTask().apply {
        id = name.toElementId()
        this.name = name
        type = JAVA_TASK
        implementationType = ImplementationType.IMPLEMENTATION_TYPE_DELEGATEEXPRESSION
        implementation = delegateExpression
    })

// ─── Human task ──────────────────────────────────────────────────────────────

fun Stage.humanTask(
    name: String,
    assignee: String? = null,
    candidateUsers: List<String>? = null,
    candidateGroups: List<String>? = null,
    formKey: String? = null,
    block: (@FlowableDsl HumanTask.() -> Unit)? = null
): PlanItem =
    addDefinitionWithPlanItem(HumanTask().apply {
        id = name.toElementId()
        this.name = name
        assignee?.let { this.assignee = it }
        candidateUsers?.let { this.candidateUsers = it }
        candidateGroups?.let { this.candidateGroups = it }
        formKey?.let { this.formKey = it }
        block?.invoke(this)
    })

// ─── Milestone ───────────────────────────────────────────────────────────────

fun Stage.milestone(name: String): PlanItem =
    addDefinitionWithPlanItem(Milestone().apply {
        id = name.toElementId()
        this.name = name
    })

// ─── Nested stage ────────────────────────────────────────────────────────────

fun Stage.stage(name: String, block: @FlowableDsl Stage.() -> Unit): PlanItem {
    val nestedStage = Stage().apply {
        id = name.toElementId()
        this.name = name
        isPlanModel = false
        block()
    }
    return addDefinitionWithPlanItem(nestedStage)
}

// ─── Process task ─────────────────────────────────────────────────────────────

fun Stage.processTask(
    name: String,
    processRef: String,
    block: (@FlowableDsl ProcessTask.() -> Unit)? = null
): PlanItem =
    addDefinitionWithPlanItem(ProcessTask().apply {
        id = name.toElementId()
        this.name = name
        this.processRef = processRef
        block?.invoke(this)
    })

// ─── Case task ───────────────────────────────────────────────────────────────

fun Stage.caseTask(
    name: String,
    caseRef: String,
    block: (@FlowableDsl CaseTask.() -> Unit)? = null
): PlanItem =
    addDefinitionWithPlanItem(CaseTask().apply {
        id = name.toElementId()
        this.name = name
        this.caseRef = caseRef
        block?.invoke(this)
    })

// ─── Decision task ───────────────────────────────────────────────────────────

fun Stage.decisionTask(
    name: String,
    decisionRef: String,
    block: (@FlowableDsl DecisionTask.() -> Unit)? = null
): PlanItem =
    addDefinitionWithPlanItem(DecisionTask().apply {
        id = name.toElementId()
        this.name = name
        this.decisionRef = decisionRef
        block?.invoke(this)
    })

// ─── Event listeners ─────────────────────────────────────────────────────────

fun Stage.timerEventListener(
    name: String,
    timerExpression: String
): PlanItem =
    addDefinitionWithPlanItem(TimerEventListener().apply {
        id = name.toElementId()
        this.name = name
        this.timerExpression = timerExpression
    })

fun Stage.genericEventListener(
    name: String,
    eventType: String? = null,
    block: (@FlowableDsl GenericEventListener.() -> Unit)? = null
): PlanItem =
    addDefinitionWithPlanItem(GenericEventListener().apply {
        id = name.toElementId()
        this.name = name
        eventType?.let { this.eventType = it }
        block?.invoke(this)
    })

// ─── Criteria on PlanItem ─────────────────────────────────────────────────────

@FlowableDsl
class SentryBuilder {
    internal val sentry = Sentry()

    fun onPart(sourceRef: String, standardEvent: String) {
        sentry.addSentryOnPart(SentryOnPart().apply {
            this.sourceRef = sourceRef
            this.standardEvent = standardEvent
        })
    }

    fun ifPart(condition: String) {
        sentry.sentryIfPart = SentryIfPart().apply {
            this.condition = condition
        }
    }
}

fun PlanItem.entryCriterion(name: String, block: SentryBuilder.() -> Unit): Criterion {
    val sb = SentryBuilder().apply(block)
    val sentryId = "sentry_${id}_entry_${entryCriteria.size + 1}"
    sb.sentry.id = sentryId
    val criterion = Criterion().apply {
        id = "entryCriterion_${this@entryCriterion.id}_${entryCriteria.size + 1}"
        this.name = name
        sentryRef = sentryId
        sentry = sb.sentry
        isEntryCriterion = true
    }
    addEntryCriterion(criterion)
    return criterion
}

fun PlanItem.exitCriterion(name: String, block: SentryBuilder.() -> Unit): Criterion {
    val sb = SentryBuilder().apply(block)
    val sentryId = "sentry_${id}_exit_${exitCriteria.size + 1}"
    sb.sentry.id = sentryId
    val criterion = Criterion().apply {
        id = "exitCriterion_${this@exitCriterion.id}_${exitCriteria.size + 1}"
        this.name = name
        sentryRef = sentryId
        sentry = sb.sentry
        isExitCriterion = true
    }
    addExitCriterion(criterion)
    return criterion
}

// ─── Completion rules on PlanItem ─────────────────────────────────────────────

private fun PlanItem.ensureItemControl(): PlanItemControl {
    if (itemControl == null) itemControl = PlanItemControl()
    return itemControl
}

fun PlanItem.requiredRule(condition: String? = null) {
    ensureItemControl().requiredRule = RequiredRule().apply {
        condition?.let { this.condition = it }
    }
}

fun PlanItem.manualActivationRule(condition: String? = null) {
    ensureItemControl().manualActivationRule = ManualActivationRule().apply {
        condition?.let { this.condition = it }
    }
}

fun PlanItem.repetitionRule(condition: String? = null) {
    ensureItemControl().repetitionRule = RepetitionRule().apply {
        condition?.let { this.condition = it }
    }
}

// ─── IO parameters on child tasks (ProcessTask, CaseTask, DecisionTask) ───────

fun ProcessTask.inParameter(source: String, target: String) {
    addInParameter(IOParameter().apply { this.source = source; this.target = target })
}

fun ProcessTask.outParameter(source: String, target: String) {
    addOutParameter(IOParameter().apply { this.source = source; this.target = target })
}

fun CaseTask.inParameter(source: String, target: String) {
    addInParameter(IOParameter().apply { this.source = source; this.target = target })
}

fun CaseTask.outParameter(source: String, target: String) {
    addOutParameter(IOParameter().apply { this.source = source; this.target = target })
}
