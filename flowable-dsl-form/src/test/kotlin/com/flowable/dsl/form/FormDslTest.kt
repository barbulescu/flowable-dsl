package com.flowable.dsl.form

import org.flowable.form.model.ExpressionFormField
import org.flowable.form.model.FormContainer
import org.flowable.form.model.FormFieldTypes
import org.flowable.form.model.OptionFormField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FormDslTest {

    // ─── 6.1: formModel root builder ─────────────────────────────────────────

    @Test
    fun `formModel sets key and name`() {
        val form = formModel("leaveRequest", "Leave Request")
        assertEquals("leaveRequest", form.key)
        assertEquals("Leave Request", form.name)
    }

    @Test
    fun `formModel sets description`() {
        val form = formModel("form1", description = "My description")
        assertEquals("My description", form.description)
    }

    @Test
    fun `formModel converts to JSON`() {
        val json = formModel("form1", "Form 1").toJson()
        assertTrue(json.contains("form1"))
    }

    // ─── 6.2: textField and numberField ──────────────────────────────────────

    @Test
    fun `textField adds field with correct type`() {
        val form = formModel("f") {
            textField("firstName", "First Name", required = true)
        }
        val field = form.fields.single()
        assertEquals("firstName", field.id)
        assertEquals("First Name", field.name)
        assertEquals(FormFieldTypes.SINGLE_LINE_TEXT, field.type)
        assertTrue(field.isRequired)
    }

    @Test
    fun `textField with placeholder`() {
        val form = formModel("f") {
            textField("city", "City", placeholder = "Enter city")
        }
        assertEquals("Enter city", form.fields.single().placeholder)
    }

    @Test
    fun `numberField adds INTEGER type`() {
        val form = formModel("f") {
            numberField("age", "Age")
        }
        assertEquals(FormFieldTypes.INTEGER, form.fields.single().type)
    }

    @Test
    fun `textField and numberField convert to JSON`() {
        val json = formModel("f") {
            textField("n", "Name")
            numberField("a", "Age")
        }.toJson()
        assertTrue(json.contains("\"id\": \"n\"") || json.contains("\"id\":\"n\""))
    }

    // ─── 6.3: dateField and checkboxField ────────────────────────────────────

    @Test
    fun `dateField adds DATE type`() {
        val form = formModel("f") { dateField("dob", "Date of Birth") }
        assertEquals(FormFieldTypes.DATE, form.fields.single().type)
    }

    @Test
    fun `dateField with displayFormat stores param`() {
        val form = formModel("f") { dateField("dob", "DOB", displayFormat = "dd/MM/yyyy") }
        assertEquals("dd/MM/yyyy", form.fields.single().getParam("dateDisplayFormat"))
    }

    @Test
    fun `checkboxField adds BOOLEAN type`() {
        val form = formModel("f") { checkboxField("agree", "I Agree") }
        assertEquals(FormFieldTypes.BOOLEAN, form.fields.single().type)
    }

    @Test
    fun `date and checkbox fields convert to JSON`() {
        val json = formModel("f") {
            dateField("d", "Date")
            checkboxField("c", "Check")
        }.toJson()
        assertTrue(json.isNotEmpty())
    }

    // ─── 6.4: dropdownField and radioField with options ───────────────────────

    @Test
    fun `dropdownField adds DROPDOWN type with options`() {
        val form = formModel("f") {
            dropdownField("priority", "Priority") {
                option("Low", "low")
                option("Medium", "medium")
                option("High", "high")
            }
        }
        val field = form.fields.single() as OptionFormField
        assertEquals(FormFieldTypes.DROPDOWN, field.type)
        assertEquals(3, field.options.size)
        assertEquals("low", field.options[0].id)
        assertEquals("Low", field.options[0].name)
    }

    @Test
    fun `radioField adds RADIO_BUTTONS type with options`() {
        val form = formModel("f") {
            radioField("gender", "Gender") {
                option("Male", "M")
                option("Female", "F")
            }
        }
        val field = form.fields.single() as OptionFormField
        assertEquals(FormFieldTypes.RADIO_BUTTONS, field.type)
        assertEquals(2, field.options.size)
    }

    @Test
    fun `dropdown and radio fields convert to JSON`() {
        val json = formModel("f") {
            dropdownField("d", "Drop") { option("A") }
            radioField("r", "Radio") { option("B") }
        }.toJson()
        assertTrue(json.isNotEmpty())
    }

    // ─── 6.5: uploadField ────────────────────────────────────────────────────

    @Test
    fun `uploadField adds UPLOAD type`() {
        val form = formModel("f") { uploadField("doc", "Document") }
        assertEquals(FormFieldTypes.UPLOAD, form.fields.single().type)
    }

    @Test
    fun `uploadField with multiple stores param`() {
        val form = formModel("f") { uploadField("docs", "Documents", multiple = true) }
        assertEquals(true, form.fields.single().getParam("multiple"))
    }

    // ─── 6.6: expressionField, peopleField, groupField, headlineField ─────────

    @Test
    fun `expressionField adds EXPRESSION type with expression`() {
        val form = formModel("f") { expressionField("total", "Total", expression = "\${amount * qty}") }
        val field = form.fields.single() as ExpressionFormField
        assertEquals(FormFieldTypes.EXPRESSION, field.type)
        assertEquals("\${amount * qty}", field.expression)
    }

    @Test
    fun `peopleField adds PEOPLE type`() {
        val form = formModel("f") { peopleField("assignee", "Assignee") }
        assertEquals(FormFieldTypes.PEOPLE, form.fields.single().type)
    }

    @Test
    fun `groupField adds FUNCTIONAL_GROUP type`() {
        val form = formModel("f") { groupField("team", "Team") }
        assertEquals(FormFieldTypes.FUNCTIONAL_GROUP, form.fields.single().type)
    }

    @Test
    fun `headlineField adds HEADLINE type`() {
        val form = formModel("f") { headlineField("h1", "Section Title") }
        assertEquals(FormFieldTypes.HEADLINE, form.fields.single().type)
    }

    @Test
    fun `expression and people fields convert to JSON`() {
        val json = formModel("f") {
            expressionField("e", "Expr", "\${x}")
            peopleField("p", "Person")
            groupField("g", "Group")
        }.toJson()
        assertTrue(json.isNotEmpty())
    }

    // ─── 6.7: container and column layout ────────────────────────────────────

    @Test
    fun `container adds FormContainer with columns`() {
        val form = formModel("f") {
            container {
                column {
                    textField("firstName", "First Name")
                }
                column {
                    textField("lastName", "Last Name")
                }
            }
        }
        val container = form.fields.single() as FormContainer
        assertEquals(FormFieldTypes.CONTAINER, container.type)
        assertEquals(2, container.fields.size)
        assertEquals(1, container.fields[0].size)
        assertEquals("firstName", container.fields[0][0].id)
        assertEquals("lastName", container.fields[1][0].id)
    }

    @Test
    fun `container converts to JSON`() {
        val json = formModel("f") {
            container {
                column { textField("a", "A") }
                column { dateField("b", "B") }
            }
        }.toJson()
        assertTrue(json.isNotEmpty())
    }

    // ─── 6.8: outcomes ───────────────────────────────────────────────────────

    @Test
    fun `outcome adds FormOutcome`() {
        val form = formModel("f") {
            outcome("submit", "Submit")
            outcome("cancel", "Cancel")
        }
        assertEquals(2, form.outcomes.size)
        assertEquals("submit", form.outcomes[0].id)
        assertEquals("Submit", form.outcomes[0].name)
        assertEquals("cancel", form.outcomes[1].id)
    }

    @Test
    fun `outcomes convert to JSON`() {
        val json = formModel("f") { outcome("ok", "OK") }.toJson()
        assertTrue(json.contains("ok"))
    }

    // ─── 6.9: validation rules ────────────────────────────────────────────────

    @Test
    fun `minLength sets param on field`() {
        val form = formModel("f") {
            textField("name", "Name") { minLength(3) }
        }
        assertEquals(3, form.fields.single().getParam("minLength"))
    }

    @Test
    fun `maxLength sets param on field`() {
        val form = formModel("f") {
            textField("name", "Name") { maxLength(50) }
        }
        assertEquals(50, form.fields.single().getParam("maxLength"))
    }

    @Test
    fun `minValue and maxValue set params`() {
        val form = formModel("f") {
            numberField("age", "Age") {
                minValue(0)
                maxValue(120)
            }
        }
        assertEquals(0, form.fields.single().getParam("minValue"))
        assertEquals(120, form.fields.single().getParam("maxValue"))
    }

    @Test
    fun `pattern sets regex param on field`() {
        val form = formModel("f") {
            textField("code", "Code") {
                pattern("\\d{4}", "Must be 4 digits")
            }
        }
        val field = form.fields.single()
        assertEquals("\\d{4}", field.getParam("regexPattern"))
        assertEquals("Must be 4 digits", field.getParam("regexPatternErrorMessage"))
    }

    @Test
    fun `params are included in JSON output`() {
        val json = formModel("f") {
            textField("name", "Name") {
                minLength(3)
                maxLength(50)
                pattern("\\w+", "Letters only")
            }
        }.toJson()
        assertTrue(json.contains("minLength"))
        assertTrue(json.contains("maxLength"))
        assertTrue(json.contains("regexPattern"))
    }

    @Test
    fun `full form model converts to JSON`() {
        val json = formModel("leaveRequest", "Leave Request Form", "Employee leave request") {
            textField("employeeName", "Employee Name", required = true) { minLength(2) }
            dateField("startDate", "Start Date", required = true)
            dateField("endDate", "End Date", required = true)
            dropdownField("leaveType", "Leave Type", required = true) {
                option("Annual Leave", "annual")
                option("Sick Leave", "sick")
                option("Unpaid Leave", "unpaid")
            }
            checkboxField("halfDay", "Half Day?")
            expressionField("duration", "Duration (days)", expression = "\${endDate - startDate}")
            outcome("submit", "Submit")
            outcome("cancel", "Cancel")
        }.toJson()
        assertTrue(json.contains("leaveRequest"))
        assertTrue(json.contains("employeeName"))
        assertTrue(json.contains("annual"))
    }
}
