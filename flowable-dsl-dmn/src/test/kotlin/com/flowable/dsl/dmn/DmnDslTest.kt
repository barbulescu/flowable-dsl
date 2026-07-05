package com.flowable.dsl.dmn

import org.flowable.dmn.model.BuiltinAggregator
import org.flowable.dmn.model.DecisionService
import org.flowable.dmn.model.DecisionTable
import org.flowable.dmn.model.HitPolicy
import org.flowable.dmn.xml.converter.DmnXMLConverter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DmnDslTest {

    private fun xmlOf(def: org.flowable.dmn.model.DmnDefinition): String {
        val bytes = DmnXMLConverter().convertToXML(def)
        return String(bytes)
    }

    // ─── 5.1: dmnDefinition and decision ─────────────────────────────────────

    @Test
    fun `dmnDefinition sets namespace`() {
        val def = dmnDefinition(namespace = "http://flowable.org/dmn") {}
        assertEquals("http://flowable.org/dmn", def.namespace)
    }

    @Test
    fun `decision is added to DmnDefinition`() {
        val def = dmnDefinition {
            decision("decide1", "My Decision") {}
        }
        val d = def.decisions.single()
        assertEquals("decide1", d.id)
        assertEquals("My Decision", d.name)
    }

    @Test
    fun `dmnDefinition with decision converts to XML`() {
        val def = dmnDefinition {
            decision("d1", "Decision 1") {}
        }
        val xml = xmlOf(def)
        assertTrue(xml.isNotEmpty())
        assertTrue(xml.contains("d1"))
    }

    // ─── 5.2: decisionTable and hit policy ───────────────────────────────────

    @Test
    fun `decisionTable sets UNIQUE hit policy by default`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {}
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals(HitPolicy.UNIQUE, dt.hitPolicy)
    }

    @Test
    fun `decisionTable with FIRST hit policy`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable(hitPolicy = HitPolicy.FIRST) {}
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals(HitPolicy.FIRST, dt.hitPolicy)
    }

    @Test
    fun `decisionTable with COLLECT hit policy and SUM aggregation`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable(hitPolicy = HitPolicy.COLLECT, aggregation = BuiltinAggregator.SUM) {}
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals(HitPolicy.COLLECT, dt.hitPolicy)
        assertEquals(BuiltinAggregator.SUM, dt.aggregation)
    }

    @Test
    fun `decisionTable converts to XML`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable(hitPolicy = HitPolicy.ANY) {}
            }
        }
        assertTrue(xmlOf(def).isNotEmpty())
    }

    // ─── 5.3: inputClause and outputClause ───────────────────────────────────

    @Test
    fun `inputClause is added to DecisionTable`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    inputClause("Risk Level", "riskLevel", typeRef = "string")
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        val ic = dt.inputs.single()
        assertEquals("Risk Level", ic.label)
        assertEquals("riskLevel", ic.inputExpression.text)
        assertEquals("string", ic.inputExpression.typeRef)
    }

    @Test
    fun `outputClause is added to DecisionTable`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    outputClause("Approval", "approved", typeRef = "boolean")
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        val oc = dt.outputs.single()
        assertEquals("Approval", oc.label)
        assertEquals("approved", oc.name)
        assertEquals("boolean", oc.typeRef)
    }

    // ─── 5.4: inputValues and outputValues ───────────────────────────────────

    @Test
    fun `inputClause with inputValues`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    inputClause("Risk", "risk") {
                        inputValues("\"low\",\"medium\",\"high\"")
                    }
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals("\"low\",\"medium\",\"high\"", dt.inputs.single().inputValues.text)
    }

    @Test
    fun `outputClause with outputValues`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    outputClause("Score", "score") {
                        outputValues("\"A\",\"B\",\"C\"")
                    }
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals("\"A\",\"B\",\"C\"", dt.outputs.single().outputValues.text)
    }

    // ─── 5.5: rule with inputEntry and outputEntry ────────────────────────────

    @Test
    fun `rule adds DecisionRule with inputEntry and outputEntry`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    inputClause("Risk", "risk")
                    outputClause("Action", "action")
                    rule {
                        inputEntry("\"high\"")
                        outputEntry("\"reject\"")
                        annotation("High risk auto-reject")
                    }
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        val rule = dt.rules.single()
        assertEquals("\"high\"", rule.inputEntries.single().inputEntry.text)
        assertEquals("\"reject\"", rule.outputEntries.single().outputEntry.text)
        assertEquals("High risk auto-reject", rule.description)
    }

    @Test
    fun `multiple rules are added in order`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    inputClause("Risk", "risk")
                    outputClause("Action", "action")
                    rule {
                        inputEntry("\"low\"")
                        outputEntry("\"approve\"")
                    }
                    rule {
                        inputEntry("\"high\"")
                        outputEntry("\"reject\"")
                    }
                }
            }
        }
        val dt = def.decisions.single().expression as DecisionTable
        assertEquals(2, dt.rules.size)
        assertEquals("\"low\"", dt.rules[0].inputEntries.single().inputEntry.text)
        assertEquals("\"high\"", dt.rules[1].inputEntries.single().inputEntry.text)
    }

    @Test
    fun `rule converts to XML`() {
        val def = dmnDefinition {
            decision("d1") {
                decisionTable {
                    inputClause("Input", "inp")
                    outputClause("Output", "out")
                    rule {
                        inputEntry("-")
                        outputEntry("\"yes\"")
                    }
                }
            }
        }
        assertTrue(xmlOf(def).isNotEmpty())
    }

    // ─── 5.6: decisionService ─────────────────────────────────────────────────

    @Test
    fun `decisionService is added to DmnDefinition`() {
        val def = dmnDefinition {
            decision("d1", "Decision 1") {}
            decisionService("svc1", "My Service") {
                outputDecision("d1")
                encapsulatedDecision("d1")
            }
        }
        val svc = def.decisionServices.single() as DecisionService
        assertEquals("svc1", svc.id)
        assertEquals("d1", svc.outputDecisions.single().href)
        assertEquals("d1", svc.encapsulatedDecisions.single().href)
    }

    @Test
    fun `full decision table model converts to XML`() {
        val def = dmnDefinition(name = "Loan Approval") {
            decision("loanDecision", "Loan Decision") {
                decisionTable(hitPolicy = HitPolicy.FIRST) {
                    inputClause("Amount", "amount", typeRef = "integer")
                    inputClause("Risk", "risk", typeRef = "string") {
                        inputValues("\"low\",\"medium\",\"high\"")
                    }
                    outputClause("Approved", "approved", typeRef = "boolean")
                    rule {
                        inputEntry("< 1000")
                        inputEntry("\"low\"")
                        outputEntry("true")
                        annotation("Small low-risk loan")
                    }
                    rule {
                        inputEntry(">= 1000")
                        inputEntry("\"high\"")
                        outputEntry("false")
                        annotation("Large high-risk loan")
                    }
                }
            }
        }
        val xml = xmlOf(def)
        assertTrue(xml.isNotEmpty())
    }
}
