package com.flowable.dsl.bpmn

import com.flowable.dsl.core.FlowableDsl
import com.flowable.dsl.core.toElementId
import org.flowable.bpmn.model.AdhocSubProcess
import org.flowable.bpmn.model.Association
import org.flowable.bpmn.model.BoundaryEvent
import org.flowable.bpmn.model.BpmnModel
import org.flowable.bpmn.model.BusinessRuleTask
import org.flowable.bpmn.model.CallActivity
import org.flowable.bpmn.model.CancelEventDefinition
import org.flowable.bpmn.model.CompensateEventDefinition
import org.flowable.bpmn.model.ComplexGateway
import org.flowable.bpmn.model.ConditionalEventDefinition
import org.flowable.bpmn.model.EndEvent
import org.flowable.bpmn.model.ErrorEventDefinition
import org.flowable.bpmn.model.EscalationEventDefinition
import org.flowable.bpmn.model.Event
import org.flowable.bpmn.model.EventGateway
import org.flowable.bpmn.model.EventSubProcess
import org.flowable.bpmn.model.ExclusiveGateway
import org.flowable.bpmn.model.FieldExtension
import org.flowable.bpmn.model.FlowElementsContainer
import org.flowable.bpmn.model.IOParameter
import org.flowable.bpmn.model.ImplementationType
import org.flowable.bpmn.model.InclusiveGateway
import org.flowable.bpmn.model.IntermediateCatchEvent
import org.flowable.bpmn.model.Lane
import org.flowable.bpmn.model.ManualTask
import org.flowable.bpmn.model.MessageEventDefinition
import org.flowable.bpmn.model.ParallelGateway
import org.flowable.bpmn.model.Pool
import org.flowable.bpmn.model.Process
import org.flowable.bpmn.model.ReceiveTask
import org.flowable.bpmn.model.ScriptTask
import org.flowable.bpmn.model.SendTask
import org.flowable.bpmn.model.SequenceFlow
import org.flowable.bpmn.model.ServiceTask
import org.flowable.bpmn.model.SignalEventDefinition
import org.flowable.bpmn.model.StartEvent
import org.flowable.bpmn.model.SubProcess
import org.flowable.bpmn.model.TaskWithFieldExtensions
import org.flowable.bpmn.model.TerminateEventDefinition
import org.flowable.bpmn.model.TextAnnotation
import org.flowable.bpmn.model.ThrowEvent
import org.flowable.bpmn.model.TimerEventDefinition
import org.flowable.bpmn.model.Transaction
import org.flowable.bpmn.model.UserTask

// ─── Root ─────────────────────────────────────────────────────────────────────

fun bpmnModel(
    targetNamespace: String = "http://flowable.org/bpmn",
    block: @FlowableDsl BpmnModel.() -> Unit
): BpmnModel = BpmnModel().apply {
    this.targetNamespace = targetNamespace
    block()
}

// ─── Process ──────────────────────────────────────────────────────────────────

fun BpmnModel.process(
    id: String,
    name: String = id,
    isExecutable: Boolean = true,
    block: @FlowableDsl Process.() -> Unit = {}
) {
    addProcess(Process().apply {
        this.id = id
        this.name = name
        setExecutable(isExecutable)
        block()
    })
}

// ─── Start / End events ───────────────────────────────────────────────────────

fun FlowElementsContainer.startEvent(
    id: String,
    name: String = "",
    block: (@FlowableDsl StartEvent.() -> Unit)? = null
): StartEvent = StartEvent().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.endEvent(
    id: String,
    name: String = "",
    block: (@FlowableDsl EndEvent.() -> Unit)? = null
): EndEvent = EndEvent().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

// ─── Sequence flow ────────────────────────────────────────────────────────────

fun FlowElementsContainer.sequenceFlow(
    sourceRef: String,
    targetRef: String,
    name: String = "",
    conditionExpression: String? = null
): SequenceFlow = SequenceFlow(sourceRef, targetRef).apply {
    this.id = "flow_${sourceRef}_to_${targetRef}"
    this.name = name
    conditionExpression?.let { this.conditionExpression = it }
}.also { addFlowElement(it) }

// ─── Tasks ────────────────────────────────────────────────────────────────────

fun FlowElementsContainer.userTask(
    id: String,
    name: String = id,
    assignee: String? = null,
    candidateUsers: List<String>? = null,
    candidateGroups: List<String>? = null,
    formKey: String? = null,
    block: (@FlowableDsl UserTask.() -> Unit)? = null
): UserTask = UserTask().apply {
    this.id = id
    this.name = name
    assignee?.let { this.assignee = it }
    candidateUsers?.let { this.candidateUsers = it }
    candidateGroups?.let { this.candidateGroups = it }
    formKey?.let { this.formKey = it }
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.serviceTask(
    id: String,
    name: String = id,
    implementation: String? = null,
    implementationType: String = ImplementationType.IMPLEMENTATION_TYPE_EXPRESSION,
    block: (@FlowableDsl ServiceTask.() -> Unit)? = null
): ServiceTask = ServiceTask().apply {
    this.id = id
    this.name = name
    implementation?.let { this.implementation = it }
    this.implementationType = implementationType
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.scriptTask(
    id: String,
    name: String = id,
    scriptFormat: String = "groovy",
    script: String? = null,
    resultVariable: String? = null,
    block: (@FlowableDsl ScriptTask.() -> Unit)? = null
): ScriptTask = ScriptTask().apply {
    this.id = id
    this.name = name
    this.scriptFormat = scriptFormat
    script?.let { this.script = it }
    resultVariable?.let { this.resultVariable = it }
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.receiveTask(
    id: String,
    name: String = id,
    block: (@FlowableDsl ReceiveTask.() -> Unit)? = null
): ReceiveTask = ReceiveTask().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.sendTask(
    id: String,
    name: String = id,
    block: (@FlowableDsl SendTask.() -> Unit)? = null
): SendTask = SendTask().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.manualTask(
    id: String,
    name: String = id,
    block: (@FlowableDsl ManualTask.() -> Unit)? = null
): ManualTask = ManualTask().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.businessRuleTask(
    id: String,
    name: String = id,
    block: (@FlowableDsl BusinessRuleTask.() -> Unit)? = null
): BusinessRuleTask = BusinessRuleTask().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

// ─── Call activity ────────────────────────────────────────────────────────────

fun FlowElementsContainer.callActivity(
    id: String,
    name: String = id,
    calledElement: String,
    block: (@FlowableDsl CallActivity.() -> Unit)? = null
): CallActivity = CallActivity().apply {
    this.id = id
    this.name = name
    this.calledElement = calledElement
    block?.invoke(this)
}.also { addFlowElement(it) }

fun CallActivity.inParameter(source: String, target: String) {
    addInParameter(IOParameter().apply { this.source = source; this.target = target })
}

fun CallActivity.outParameter(source: String, target: String) {
    addOutParameter(IOParameter().apply { this.source = source; this.target = target })
}

// ─── Gateways ─────────────────────────────────────────────────────────────────

fun FlowElementsContainer.exclusiveGateway(
    id: String,
    name: String = id,
    defaultFlow: String? = null
): ExclusiveGateway = ExclusiveGateway().apply {
    this.id = id
    this.name = name
    defaultFlow?.let { this.defaultFlow = it }
}.also { addFlowElement(it) }

fun FlowElementsContainer.parallelGateway(id: String, name: String = id): ParallelGateway =
    ParallelGateway().apply { this.id = id; this.name = name }.also { addFlowElement(it) }

fun FlowElementsContainer.inclusiveGateway(
    id: String,
    name: String = id,
    defaultFlow: String? = null
): InclusiveGateway = InclusiveGateway().apply {
    this.id = id
    this.name = name
    defaultFlow?.let { this.defaultFlow = it }
}.also { addFlowElement(it) }

fun FlowElementsContainer.eventBasedGateway(id: String, name: String = id): EventGateway =
    EventGateway().apply { this.id = id; this.name = name }.also { addFlowElement(it) }

fun FlowElementsContainer.complexGateway(id: String, name: String = id): ComplexGateway =
    ComplexGateway().apply { this.id = id; this.name = name }.also { addFlowElement(it) }

// ─── Event definition builders (used inside event blocks) ─────────────────────

@FlowableDsl
class TimerEventDefinitionBuilder {
    internal val definition = TimerEventDefinition()
    fun timeCycle(value: String) { definition.timeCycle = value }
    fun timeDuration(value: String) { definition.timeDuration = value }
    fun timeDate(value: String) { definition.timeDate = value }
}

fun Event.timerEventDefinition(block: TimerEventDefinitionBuilder.() -> Unit = {}) {
    eventDefinitions.add(TimerEventDefinitionBuilder().apply(block).definition)
}

fun Event.messageEventDefinition(messageRef: String = "") {
    eventDefinitions.add(MessageEventDefinition().apply { this.messageRef = messageRef })
}

fun Event.signalEventDefinition(signalRef: String = "") {
    eventDefinitions.add(SignalEventDefinition().apply { this.signalRef = signalRef })
}

fun Event.errorEventDefinition(errorCode: String = "") {
    eventDefinitions.add(ErrorEventDefinition().apply { this.errorCode = errorCode })
}

fun Event.escalationEventDefinition(escalationCode: String = "") {
    eventDefinitions.add(EscalationEventDefinition().apply { this.escalationCode = escalationCode })
}

fun Event.compensateEventDefinition(activityRef: String = "", waitForCompletion: Boolean = true) {
    eventDefinitions.add(CompensateEventDefinition().apply {
        this.activityRef = activityRef
        setWaitForCompletion(waitForCompletion)
    })
}

fun Event.conditionalEventDefinition(conditionExpression: String) {
    eventDefinitions.add(ConditionalEventDefinition().apply { this.conditionExpression = conditionExpression })
}

fun Event.terminateEventDefinition(terminateAll: Boolean = false) {
    eventDefinitions.add(TerminateEventDefinition().apply { this.isTerminateAll = terminateAll })
}

fun Event.cancelEventDefinition() {
    eventDefinitions.add(CancelEventDefinition())
}

// ─── Intermediate events ──────────────────────────────────────────────────────

fun FlowElementsContainer.intermediateCatchEvent(
    id: String,
    name: String = id,
    block: (@FlowableDsl IntermediateCatchEvent.() -> Unit)? = null
): IntermediateCatchEvent = IntermediateCatchEvent().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

fun FlowElementsContainer.intermediateThrowEvent(
    id: String,
    name: String = id,
    block: (@FlowableDsl ThrowEvent.() -> Unit)? = null
): ThrowEvent = ThrowEvent().apply {
    this.id = id
    this.name = name
    block?.invoke(this)
}.also { addFlowElement(it) }

// ─── Boundary event ───────────────────────────────────────────────────────────

fun FlowElementsContainer.boundaryEvent(
    id: String,
    attachedToRefId: String,
    cancelActivity: Boolean = true,
    block: (@FlowableDsl BoundaryEvent.() -> Unit)? = null
): BoundaryEvent = BoundaryEvent().apply {
    this.id = id
    this.attachedToRefId = attachedToRefId
    this.isCancelActivity = cancelActivity
    block?.invoke(this)
}.also { addFlowElement(it) }

// ─── SubProcess / Transaction / AdhocSubProcess ───────────────────────────────

fun FlowElementsContainer.subProcess(
    id: String,
    name: String = id,
    block: @FlowableDsl SubProcess.() -> Unit = {}
): SubProcess = SubProcess().apply {
    this.id = id
    this.name = name
    block()
}.also { addFlowElement(it) }

fun FlowElementsContainer.transaction(
    id: String,
    name: String = id,
    block: @FlowableDsl Transaction.() -> Unit = {}
): Transaction = Transaction().apply {
    this.id = id
    this.name = name
    block()
}.also { addFlowElement(it) }

fun FlowElementsContainer.adhocSubProcess(
    id: String,
    name: String = id,
    block: @FlowableDsl AdhocSubProcess.() -> Unit = {}
): AdhocSubProcess = AdhocSubProcess().apply {
    this.id = id
    this.name = name
    block()
}.also { addFlowElement(it) }

fun FlowElementsContainer.eventSubProcess(
    id: String,
    name: String = id,
    block: @FlowableDsl EventSubProcess.() -> Unit = {}
): EventSubProcess = EventSubProcess().apply {
    this.id = id
    this.name = name
    block()
}.also { addFlowElement(it) }

// ─── Pool / Lane ──────────────────────────────────────────────────────────────

fun BpmnModel.pool(id: String, name: String = id, processRef: String = ""): Pool =
    Pool().apply {
        this.id = id
        this.name = name
        this.processRef = processRef
    }.also { pools.add(it) }

fun Process.lane(id: String, name: String = id, flowReferences: List<String> = emptyList()): Lane =
    Lane().apply {
        this.id = id
        this.name = name
        this.flowReferences = flowReferences.toMutableList()
        this.parentProcess = this@lane
    }.also { lanes.add(it) }

// ─── Text annotation / Association ───────────────────────────────────────────

fun FlowElementsContainer.textAnnotation(id: String, text: String): TextAnnotation =
    TextAnnotation().apply {
        this.id = id
        this.text = text
    }.also { addArtifact(it) }

fun FlowElementsContainer.association(id: String, sourceRef: String, targetRef: String): Association =
    Association().apply {
        this.id = id
        this.sourceRef = sourceRef
        this.targetRef = targetRef
    }.also { addArtifact(it) }

// ─── Field extensions on tasks with field extensions ─────────────────────────

fun TaskWithFieldExtensions.fieldExtension(
    fieldName: String,
    stringValue: String? = null,
    expression: String? = null
) {
    fieldExtensions.add(FieldExtension().apply {
        this.fieldName = fieldName
        stringValue?.let { this.stringValue = it }
        expression?.let { this.expression = it }
    })
}
