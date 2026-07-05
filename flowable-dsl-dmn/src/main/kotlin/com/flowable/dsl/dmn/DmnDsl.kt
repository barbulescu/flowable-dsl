package com.flowable.dsl.dmn

import com.flowable.dsl.core.FlowableDsl
import com.flowable.dsl.core.toElementId
import org.flowable.dmn.model.BuiltinAggregator
import org.flowable.dmn.model.Decision
import org.flowable.dmn.model.DecisionRule
import org.flowable.dmn.model.DecisionService
import org.flowable.dmn.model.DecisionTable
import org.flowable.dmn.model.DmnDefinition
import org.flowable.dmn.model.DmnElementReference
import org.flowable.dmn.model.HitPolicy
import org.flowable.dmn.model.InputClause
import org.flowable.dmn.model.LiteralExpression
import org.flowable.dmn.model.OutputClause
import org.flowable.dmn.model.RuleInputClauseContainer
import org.flowable.dmn.model.RuleOutputClauseContainer
import org.flowable.dmn.model.UnaryTests

// ─── Root ─────────────────────────────────────────────────────────────────────

fun dmnDefinition(
    id: String = "definitions",
    namespace: String = "http://flowable.org/dmn",
    name: String = "",
    block: @FlowableDsl DmnDefinition.() -> Unit = {}
): DmnDefinition = DmnDefinition().apply {
    this.id = id
    this.namespace = namespace
    if (name.isNotEmpty()) this.name = name
    block()
}

// ─── Decision ─────────────────────────────────────────────────────────────────

fun DmnDefinition.decision(
    id: String,
    name: String = id,
    block: @FlowableDsl Decision.() -> Unit = {}
): Decision = Decision().apply {
    this.id = id
    this.name = name
    this.dmnDefinition = this@decision
    block()
}.also { addDecision(it) }

// ─── Decision table ────────────────────────────────────────────────────────────

fun Decision.decisionTable(
    hitPolicy: HitPolicy = HitPolicy.UNIQUE,
    aggregation: BuiltinAggregator? = null,
    block: @FlowableDsl DecisionTable.() -> Unit = {}
): DecisionTable = DecisionTable().apply {
    this.id = "${this@decisionTable.id}_decisionTable"
    this.hitPolicy = hitPolicy
    aggregation?.let { this.aggregation = it }
    block()
}.also { expression = it }

// ─── Input clause ──────────────────────────────────────────────────────────────

fun DecisionTable.inputClause(
    label: String,
    inputExpression: String,
    typeRef: String? = null,
    block: (@FlowableDsl InputClause.() -> Unit)? = null
): InputClause = InputClause().apply {
    this.label = label
    this.inputExpression = LiteralExpression().apply {
        text = inputExpression
        typeRef?.let { this.typeRef = typeRef }
    }
    block?.invoke(this)
}.also { addInput(it) }

// ─── Output clause ─────────────────────────────────────────────────────────────

fun DecisionTable.outputClause(
    label: String,
    name: String,
    typeRef: String? = null,
    block: (@FlowableDsl OutputClause.() -> Unit)? = null
): OutputClause = OutputClause().apply {
    this.label = label
    this.name = name
    typeRef?.let { this.typeRef = it }
    block?.invoke(this)
}.also { addOutput(it) }

// ─── Allowed values ────────────────────────────────────────────────────────────

fun InputClause.inputValues(text: String) {
    inputValues = UnaryTests().apply { this.text = text }
}

fun OutputClause.outputValues(text: String) {
    outputValues = UnaryTests().apply { this.text = text }
}

// ─── Rules ────────────────────────────────────────────────────────────────────

@FlowableDsl
class DecisionRuleBuilder(private val table: DecisionTable) {
    internal val rule = DecisionRule()
    private var inputIndex = 0
    private var outputIndex = 0

    fun inputEntry(text: String) {
        val clause = table.inputs.getOrNull(inputIndex)
        val ruleNum = table.rules.size + 1
        val entryId = "inputEntry_${table.id}_${ruleNum}_${inputIndex + 1}"
        rule.addInputEntry(RuleInputClauseContainer().apply {
            inputClause = clause
            inputEntry = UnaryTests().apply {
                id = entryId
                this.text = text
            }
        })
        inputIndex++
    }

    fun outputEntry(text: String) {
        val clause = table.outputs.getOrNull(outputIndex)
        val ruleNum = table.rules.size + 1
        val entryId = "outputEntry_${table.id}_${ruleNum}_${outputIndex + 1}"
        rule.addOutputEntry(RuleOutputClauseContainer().apply {
            outputClause = clause
            outputEntry = LiteralExpression().apply {
                id = entryId
                this.text = text
            }
        })
        outputIndex++
    }

    fun annotation(text: String) {
        rule.description = text
    }
}

fun DecisionTable.rule(block: DecisionRuleBuilder.() -> Unit): DecisionRule =
    DecisionRuleBuilder(this).apply(block).rule.also { it.id = "${id}_rule_${rules.size + 1}"; addRule(it) }

// ─── Decision service ──────────────────────────────────────────────────────────

fun DmnDefinition.decisionService(
    id: String,
    name: String = id,
    block: @FlowableDsl DecisionService.() -> Unit = {}
): DecisionService = DecisionService().apply {
    this.id = id
    this.name = name
    block()
}.also { addDecisionService(it) }

fun DecisionService.outputDecision(ref: String) {
    addOutputDecision(DmnElementReference().apply { href = ref })
}

fun DecisionService.encapsulatedDecision(ref: String) {
    addEncapsulatedDecision(DmnElementReference().apply { href = ref })
}
