package com.flowable.dsl.form

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.flowable.form.model.ExpressionFormField
import org.flowable.form.model.FormContainer
import org.flowable.form.model.FormField
import org.flowable.form.model.FormOutcome
import org.flowable.form.model.OptionFormField
import org.flowable.form.model.SimpleFormModel

// ─── @Serializable mirrors ────────────────────────────────────────────────────

@Serializable
data class FormModelJson(
    val key: String,
    val name: String,
    val description: String? = null,
    val version: Int = 0,
    val fields: List<FormFieldJson> = emptyList(),
    val outcomes: List<FormOutcomeJson> = emptyList()
)

@Serializable
data class FormFieldJson(
    val id: String,
    val name: String,
    val type: String,
    val required: Boolean = false,
    val readOnly: Boolean = false,
    val placeholder: String? = null,
    val expression: String? = null,
    val options: List<OptionJson>? = null,
    val fields: List<List<FormFieldJson>>? = null,   // container columns
    val params: Map<String, JsonElement>? = null
)

@Serializable
data class OptionJson(val id: String, val name: String)

@Serializable
data class FormOutcomeJson(val id: String, val name: String)

// ─── Mapping helpers ──────────────────────────────────────────────────────────

private fun FormField.toJson(): FormFieldJson = FormFieldJson(
    id = id ?: "",
    name = name ?: "",
    type = type ?: "",
    required = isRequired,
    readOnly = isReadOnly,
    placeholder = placeholder,
    expression = (this as? ExpressionFormField)?.expression,
    options = (this as? OptionFormField)?.options?.map { OptionJson(it.id ?: "", it.name ?: "") },
    fields = (this as? FormContainer)?.fields?.map { col -> col.map { it.toJson() } },
    params = params?.takeIf { it.isNotEmpty() }?.entries?.associate { (k, v) ->
        k to when (v) {
            is Boolean -> JsonPrimitive(v)
            is Number  -> JsonPrimitive(v)
            is String  -> JsonPrimitive(v)
            null       -> JsonNull
            else       -> JsonPrimitive(v.toString())
        }
    }
)

private fun FormOutcome.toJson() = FormOutcomeJson(id ?: "", name ?: "")

// ─── Public API ───────────────────────────────────────────────────────────────

private val json = Json { prettyPrint = true; encodeDefaults = false }

/** Serializes this [SimpleFormModel] to a JSON string using kotlinx.serialization. */
fun SimpleFormModel.toJson(): String = json.encodeToString(
    FormModelJson(
        key = key ?: "",
        name = name ?: "",
        description = description,
        version = version,
        fields = fields?.map { it.toJson() } ?: emptyList(),
        outcomes = outcomes?.map { it.toJson() } ?: emptyList()
    )
)
