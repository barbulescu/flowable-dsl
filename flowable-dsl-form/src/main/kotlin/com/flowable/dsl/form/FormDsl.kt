package com.flowable.dsl.form

import com.flowable.dsl.core.FlowableDsl
import org.flowable.form.model.ExpressionFormField
import org.flowable.form.model.FormContainer
import org.flowable.form.model.FormField
import org.flowable.form.model.FormFieldTypes
import org.flowable.form.model.FormOutcome
import org.flowable.form.model.Option
import org.flowable.form.model.OptionFormField
import org.flowable.form.model.SimpleFormModel

// ─── Root ─────────────────────────────────────────────────────────────────────

fun formModel(
    key: String,
    name: String = key,
    description: String? = null,
    block: @FlowableDsl SimpleFormModel.() -> Unit = {}
): SimpleFormModel = SimpleFormModel().apply {
    this.key = key
    this.name = name
    description?.let { this.description = it }
    if (fields == null) fields = mutableListOf()
    if (outcomes == null) outcomes = mutableListOf()
    block()
}

// ─── Internal helpers ─────────────────────────────────────────────────────────

private fun SimpleFormModel.addField(field: FormField): FormField {
    if (fields == null) fields = mutableListOf()
    (fields as MutableList).add(field)
    return field
}

// ─── Text / number / date / checkbox ──────────────────────────────────────────

fun SimpleFormModel.textField(
    id: String,
    label: String,
    required: Boolean = false,
    placeholder: String? = null,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.SINGLE_LINE_TEXT
    this.isRequired = required
    placeholder?.let { this.placeholder = it }
    block?.invoke(this)
})

fun SimpleFormModel.multiLineTextField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.MULTI_LINE_TEXT
    this.isRequired = required
    block?.invoke(this)
})

fun SimpleFormModel.numberField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.INTEGER
    this.isRequired = required
    block?.invoke(this)
})

fun SimpleFormModel.decimalField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.DECIMAL
    this.isRequired = required
    block?.invoke(this)
})

fun SimpleFormModel.dateField(
    id: String,
    label: String,
    required: Boolean = false,
    displayFormat: String? = null,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.DATE
    this.isRequired = required
    displayFormat?.let { setParam("dateDisplayFormat", it) }
    block?.invoke(this)
})

fun SimpleFormModel.checkboxField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.BOOLEAN
    this.isRequired = required
    block?.invoke(this)
})

// ─── Option-based fields ──────────────────────────────────────────────────────

@FlowableDsl
class OptionFieldBuilder(private val field: OptionFormField) {
    fun option(name: String, id: String = name) {
        if (field.options == null) field.options = mutableListOf()
        (field.options as MutableList).add(Option().apply {
            this.id = id
            this.name = name
        })
    }
}

fun SimpleFormModel.dropdownField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (OptionFieldBuilder.() -> Unit)? = null
): OptionFormField = OptionFormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.DROPDOWN
    this.isRequired = required
    block?.let { OptionFieldBuilder(this).apply(it) }
}.also { addField(it) } as OptionFormField

fun SimpleFormModel.radioField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (OptionFieldBuilder.() -> Unit)? = null
): OptionFormField = OptionFormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.RADIO_BUTTONS
    this.isRequired = required
    block?.let { OptionFieldBuilder(this).apply(it) }
}.also { addField(it) } as OptionFormField

// ─── Upload / typeahead / expression / people / group / header ────────────────

fun SimpleFormModel.uploadField(
    id: String,
    label: String,
    multiple: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.UPLOAD
    setParam("multiple", multiple)
    block?.invoke(this)
})

fun SimpleFormModel.expressionField(
    id: String,
    label: String,
    expression: String,
    block: (@FlowableDsl ExpressionFormField.() -> Unit)? = null
): ExpressionFormField = ExpressionFormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.EXPRESSION
    this.expression = expression
    block?.invoke(this)
}.also { addField(it) } as ExpressionFormField

fun SimpleFormModel.peopleField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.PEOPLE
    this.isRequired = required
    block?.invoke(this)
})

fun SimpleFormModel.groupField(
    id: String,
    label: String,
    required: Boolean = false,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.FUNCTIONAL_GROUP
    this.isRequired = required
    block?.invoke(this)
})

fun SimpleFormModel.headlineField(
    id: String,
    label: String
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.HEADLINE
})

fun SimpleFormModel.hyperlinkField(
    id: String,
    label: String,
    url: String? = null,
    block: (@FlowableDsl FormField.() -> Unit)? = null
): FormField = addField(FormField().apply {
    this.id = id
    this.name = label
    this.type = FormFieldTypes.HYPERLINK
    url?.let { setParam("hyperlinkUrl", it) }
    block?.invoke(this)
})

// ─── Layout: container and column ─────────────────────────────────────────────

@FlowableDsl
class ContainerBuilder {
    internal val columns: MutableList<MutableList<FormField>> = mutableListOf()

    fun column(block: (@FlowableDsl ColumnBuilder.() -> Unit)) {
        val col = ColumnBuilder().apply(block)
        columns.add(col.fields)
    }
}

@FlowableDsl
class ColumnBuilder {
    internal val fields: MutableList<FormField> = mutableListOf()

    fun textField(id: String, label: String, required: Boolean = false): FormField =
        FormField().apply {
            this.id = id; this.name = label
            this.type = FormFieldTypes.SINGLE_LINE_TEXT; this.isRequired = required
        }.also { fields.add(it) }

    fun numberField(id: String, label: String, required: Boolean = false): FormField =
        FormField().apply {
            this.id = id; this.name = label
            this.type = FormFieldTypes.INTEGER; this.isRequired = required
        }.also { fields.add(it) }

    fun dateField(id: String, label: String, required: Boolean = false): FormField =
        FormField().apply {
            this.id = id; this.name = label
            this.type = FormFieldTypes.DATE; this.isRequired = required
        }.also { fields.add(it) }

    fun checkboxField(id: String, label: String, required: Boolean = false): FormField =
        FormField().apply {
            this.id = id; this.name = label
            this.type = FormFieldTypes.BOOLEAN; this.isRequired = required
        }.also { fields.add(it) }
}

fun SimpleFormModel.container(block: ContainerBuilder.() -> Unit): FormContainer =
    FormContainer().apply {
        this.id = "container_${(fields?.size ?: 0) + 1}"
        this.type = FormFieldTypes.CONTAINER
        this.fields = ContainerBuilder().apply(block).columns
    }.also { addField(it) } as FormContainer

// ─── Outcomes ─────────────────────────────────────────────────────────────────

fun SimpleFormModel.outcome(id: String, name: String): FormOutcome =
    FormOutcome().apply {
        this.id = id
        this.name = name
    }.also {
        if (outcomes == null) outcomes = mutableListOf()
        (outcomes as MutableList).add(it)
    }

// ─── Validation parameters on FormField ──────────────────────────────────────

fun FormField.setParam(key: String, value: Any) {
    if (params == null) params = mutableMapOf()
    (params as MutableMap)[key] = value
}

fun FormField.minLength(value: Int) = setParam("minLength", value)
fun FormField.maxLength(value: Int) = setParam("maxLength", value)
fun FormField.minValue(value: Number) = setParam("minValue", value)
fun FormField.maxValue(value: Number) = setParam("maxValue", value)
fun FormField.pattern(regex: String, errorMessage: String? = null) {
    setParam("regexPattern", regex)
    errorMessage?.let { setParam("regexPatternErrorMessage", it) }
}
