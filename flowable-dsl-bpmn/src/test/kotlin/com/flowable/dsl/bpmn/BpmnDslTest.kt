package com.flowable.dsl.bpmn

import org.flowable.bpmn.converter.BpmnXMLConverter
import org.flowable.bpmn.model.BoundaryEvent
import org.flowable.bpmn.model.BusinessRuleTask
import org.flowable.bpmn.model.CallActivity
import org.flowable.bpmn.model.ComplexGateway
import org.flowable.bpmn.model.ConditionalEventDefinition
import org.flowable.bpmn.model.EndEvent
import org.flowable.bpmn.model.ErrorEventDefinition
import org.flowable.bpmn.model.EscalationEventDefinition
import org.flowable.bpmn.model.EventGateway
import org.flowable.bpmn.model.ExclusiveGateway
import org.flowable.bpmn.model.InclusiveGateway
import org.flowable.bpmn.model.IntermediateCatchEvent
import org.flowable.bpmn.model.ManualTask
import org.flowable.bpmn.model.MessageEventDefinition
import org.flowable.bpmn.model.ParallelGateway
import org.flowable.bpmn.model.ReceiveTask
import org.flowable.bpmn.model.ScriptTask
import org.flowable.bpmn.model.SendTask
import org.flowable.bpmn.model.SequenceFlow
import org.flowable.bpmn.model.ServiceTask
import org.flowable.bpmn.model.SignalEventDefinition
import org.flowable.bpmn.model.StartEvent
import org.flowable.bpmn.model.SubProcess
import org.flowable.bpmn.model.TerminateEventDefinition
import org.flowable.bpmn.model.ThrowEvent
import org.flowable.bpmn.model.TimerEventDefinition
import org.flowable.bpmn.model.Transaction
import org.flowable.bpmn.model.UserTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BpmnDslTest {

    private fun xmlOf(model: org.flowable.bpmn.model.BpmnModel) =
        String(BpmnXMLConverter().convertToXML(model))

    // ─── 4.1: bpmnModel and process ──────────────────────────────────────────

    @Test
    fun `bpmnModel sets default target namespace`() {
        val model = bpmnModel {}
        assertEquals("http://flowable.org/bpmn", model.targetNamespace)
    }

    @Test
    fun `bpmnModel accepts custom namespace`() {
        val model = bpmnModel(targetNamespace = "http://example.com") {}
        assertEquals("http://example.com", model.targetNamespace)
    }

    @Test
    fun `process adds Process to BpmnModel`() {
        val model = bpmnModel { process("myProcess", "My Process") {} }
        val p = model.processes.single()
        assertEquals("myProcess", p.id)
        assertEquals("My Process", p.name)
        assertTrue(p.isExecutable)
    }

    @Test
    fun `bpmnModel converts to non-empty XML`() {
        val model = bpmnModel { process("p1", "P1") {} }
        val xml = xmlOf(model)
        assertTrue(xml.isNotEmpty())
        assertTrue(xml.contains("p1"))
    }

    // ─── 4.2: startEvent and endEvent ────────────────────────────────────────

    @Test
    fun `startEvent adds StartEvent to process`() {
        val model = bpmnModel {
            process("p") {
                startEvent("start", "Start")
            }
        }
        val el = model.processes.single().getFlowElement("start") as StartEvent
        assertEquals("start", el.id)
        assertEquals("Start", el.name)
    }

    @Test
    fun `endEvent adds EndEvent to process`() {
        val model = bpmnModel {
            process("p") { endEvent("end", "End") }
        }
        val el = model.processes.single().getFlowElement("end") as EndEvent
        assertEquals("end", el.id)
    }

    @Test
    fun `start and end events convert to XML`() {
        val model = bpmnModel {
            process("p") {
                startEvent("start")
                endEvent("end")
            }
        }
        val xml = xmlOf(model)
        assertTrue(xml.contains("startEvent"))
        assertTrue(xml.contains("endEvent"))
    }

    // ─── 4.3: sequenceFlow ───────────────────────────────────────────────────

    @Test
    fun `sequenceFlow wires two elements`() {
        val model = bpmnModel {
            process("p") {
                startEvent("start")
                endEvent("end")
                sequenceFlow("start", "end")
            }
        }
        val flow = model.processes.single().getFlowElement("flow_start_to_end") as SequenceFlow
        assertEquals("start", flow.sourceRef)
        assertEquals("end", flow.targetRef)
    }

    @Test
    fun `sequenceFlow with condition`() {
        val model = bpmnModel {
            process("p") {
                startEvent("start")
                endEvent("end")
                sequenceFlow("start", "end", conditionExpression = "\${x > 0}")
            }
        }
        val flow = model.processes.single().getFlowElement("flow_start_to_end") as SequenceFlow
        assertEquals("\${x > 0}", flow.conditionExpression)
    }

    @Test
    fun `sequenceFlow converts to XML`() {
        val model = bpmnModel {
            process("p") {
                startEvent("start")
                endEvent("end")
                sequenceFlow("start", "end")
            }
        }
        assertTrue(xmlOf(model).contains("sequenceFlow"))
    }

    // ─── 4.4: userTask and serviceTask ───────────────────────────────────────

    @Test
    fun `userTask adds UserTask`() {
        val model = bpmnModel {
            process("p") {
                userTask("ut1", "Review", assignee = "john", candidateGroups = listOf("managers"))
            }
        }
        val ut = model.processes.single().getFlowElement("ut1") as UserTask
        assertEquals("john", ut.assignee)
        assertEquals(listOf("managers"), ut.candidateGroups)
    }

    @Test
    fun `serviceTask adds ServiceTask`() {
        val model = bpmnModel {
            process("p") {
                serviceTask("st1", "Send Email", implementation = "\${emailDelegate}")
            }
        }
        val st = model.processes.single().getFlowElement("st1") as ServiceTask
        assertEquals("\${emailDelegate}", st.implementation)
    }

    @Test
    fun `userTask and serviceTask convert to XML`() {
        val model = bpmnModel {
            process("p") {
                userTask("ut1", "Review")
                serviceTask("st1", "Call Service")
            }
        }
        val xml = xmlOf(model)
        assertTrue(xml.contains("userTask"))
        assertTrue(xml.contains("serviceTask"))
    }

    // ─── 4.5: scriptTask, receiveTask, sendTask, manualTask, businessRuleTask ─

    @Test
    fun `scriptTask sets scriptFormat and script`() {
        val model = bpmnModel {
            process("p") {
                scriptTask("sc1", "Run Script", scriptFormat = "javascript", script = "var x = 1;")
            }
        }
        val sc = model.processes.single().getFlowElement("sc1") as ScriptTask
        assertEquals("javascript", sc.scriptFormat)
        assertEquals("var x = 1;", sc.script)
    }

    @Test
    fun `receiveTask is added`() {
        val model = bpmnModel { process("p") { receiveTask("rt1", "Wait") } }
        assertNotNull(model.processes.single().getFlowElement("rt1") as ReceiveTask)
    }

    @Test
    fun `sendTask is added`() {
        val model = bpmnModel { process("p") { sendTask("st1", "Send") } }
        assertNotNull(model.processes.single().getFlowElement("st1") as SendTask)
    }

    @Test
    fun `manualTask is added`() {
        val model = bpmnModel { process("p") { manualTask("mt1", "Manual") } }
        assertNotNull(model.processes.single().getFlowElement("mt1") as ManualTask)
    }

    @Test
    fun `businessRuleTask is added`() {
        val model = bpmnModel { process("p") { businessRuleTask("brt1", "Rules") } }
        assertNotNull(model.processes.single().getFlowElement("brt1") as BusinessRuleTask)
    }

    // ─── 4.6: callActivity ───────────────────────────────────────────────────

    @Test
    fun `callActivity sets calledElement and IO params`() {
        val model = bpmnModel {
            process("p") {
                callActivity("ca1", "Call Sub", calledElement = "subProcess") {
                    inParameter("inputVar", "subInput")
                    outParameter("subOutput", "outputVar")
                }
            }
        }
        val ca = model.processes.single().getFlowElement("ca1") as CallActivity
        assertEquals("subProcess", ca.calledElement)
        assertEquals("inputVar", ca.inParameters.single().source)
        assertEquals("subOutput", ca.outParameters.single().source)
    }

    @Test
    fun `callActivity converts to XML`() {
        val model = bpmnModel {
            process("p") { callActivity("ca1", calledElement = "sub") }
        }
        assertTrue(xmlOf(model).contains("callActivity"))
    }

    // ─── 4.7: gateways ───────────────────────────────────────────────────────

    @Test
    fun `exclusiveGateway with defaultFlow`() {
        val model = bpmnModel {
            process("p") { exclusiveGateway("gw1", "Branch", defaultFlow = "flow1") }
        }
        val gw = model.processes.single().getFlowElement("gw1") as ExclusiveGateway
        assertEquals("flow1", gw.defaultFlow)
    }

    @Test
    fun `parallelGateway is added`() {
        val model = bpmnModel { process("p") { parallelGateway("pgw") } }
        assertNotNull(model.processes.single().getFlowElement("pgw") as ParallelGateway)
    }

    @Test
    fun `inclusiveGateway is added`() {
        val model = bpmnModel { process("p") { inclusiveGateway("igw") } }
        assertNotNull(model.processes.single().getFlowElement("igw") as InclusiveGateway)
    }

    @Test
    fun `eventBasedGateway is added`() {
        val model = bpmnModel { process("p") { eventBasedGateway("ebgw") } }
        assertNotNull(model.processes.single().getFlowElement("ebgw") as EventGateway)
    }

    @Test
    fun `complexGateway is added`() {
        val model = bpmnModel { process("p") { complexGateway("cgw") } }
        assertNotNull(model.processes.single().getFlowElement("cgw") as ComplexGateway)
    }

    @Test
    fun `gateways convert to XML`() {
        val model = bpmnModel {
            process("p") {
                exclusiveGateway("xgw")
                parallelGateway("pgw")
                inclusiveGateway("ingw")
            }
        }
        val xml = xmlOf(model)
        assertTrue(xml.contains("exclusiveGateway"))
        assertTrue(xml.contains("parallelGateway"))
        assertTrue(xml.contains("inclusiveGateway"))
    }

    // ─── 4.8: event definitions on start/end events ──────────────────────────

    @Test
    fun `startEvent with timerEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                startEvent("timerStart") {
                    timerEventDefinition { timeCycle("R/PT1H") }
                }
            }
        }
        val event = model.processes.single().getFlowElement("timerStart") as StartEvent
        val def = event.eventDefinitions.single() as TimerEventDefinition
        assertEquals("R/PT1H", def.timeCycle)
    }

    @Test
    fun `endEvent with errorEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                endEvent("errorEnd") { errorEventDefinition("ERR_001") }
            }
        }
        val event = model.processes.single().getFlowElement("errorEnd") as EndEvent
        val def = event.eventDefinitions.single() as ErrorEventDefinition
        assertEquals("ERR_001", def.errorCode)
    }

    @Test
    fun `startEvent with messageEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                startEvent("msgStart") { messageEventDefinition("myMessage") }
            }
        }
        val event = model.processes.single().getFlowElement("msgStart") as StartEvent
        val def = event.eventDefinitions.single() as MessageEventDefinition
        assertEquals("myMessage", def.messageRef)
    }

    @Test
    fun `endEvent with terminateEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                endEvent("termEnd") { terminateEventDefinition(terminateAll = true) }
            }
        }
        val event = model.processes.single().getFlowElement("termEnd") as EndEvent
        val def = event.eventDefinitions.single() as TerminateEventDefinition
        assertTrue(def.isTerminateAll)
    }

    @Test
    fun `endEvent with escalationEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                endEvent("escEnd") { escalationEventDefinition("ESC_001") }
            }
        }
        val event = model.processes.single().getFlowElement("escEnd") as EndEvent
        val def = event.eventDefinitions.single() as EscalationEventDefinition
        assertEquals("ESC_001", def.escalationCode)
    }

    @Test
    fun `startEvent with signalEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                startEvent("sigStart") { signalEventDefinition("mySig") }
            }
        }
        val event = model.processes.single().getFlowElement("sigStart") as StartEvent
        val def = event.eventDefinitions.single() as SignalEventDefinition
        assertEquals("mySig", def.signalRef)
    }

    @Test
    fun `startEvent with conditionalEventDefinition`() {
        val model = bpmnModel {
            process("p") {
                startEvent("condStart") { conditionalEventDefinition("\${flag}") }
            }
        }
        val event = model.processes.single().getFlowElement("condStart") as StartEvent
        val def = event.eventDefinitions.single() as ConditionalEventDefinition
        assertEquals("\${flag}", def.conditionExpression)
    }

    // ─── 4.9: intermediate events ─────────────────────────────────────────────

    @Test
    fun `intermediateCatchEvent with timer`() {
        val model = bpmnModel {
            process("p") {
                intermediateCatchEvent("iceTimer") {
                    timerEventDefinition { timeDuration("PT5M") }
                }
            }
        }
        val event = model.processes.single().getFlowElement("iceTimer") as IntermediateCatchEvent
        val def = event.eventDefinitions.single() as TimerEventDefinition
        assertEquals("PT5M", def.timeDuration)
    }

    @Test
    fun `intermediateThrowEvent is added`() {
        val model = bpmnModel {
            process("p") { intermediateThrowEvent("ite1") }
        }
        assertNotNull(model.processes.single().getFlowElement("ite1") as ThrowEvent)
    }

    @Test
    fun `intermediate events convert to XML`() {
        val model = bpmnModel {
            process("p") {
                intermediateCatchEvent("ice1") { messageEventDefinition("msg") }
                intermediateThrowEvent("ite1") { signalEventDefinition("sig") }
            }
        }
        val xml = xmlOf(model)
        assertTrue(xml.contains("intermediateCatchEvent"))
        assertTrue(xml.contains("intermediateThrowEvent"))
    }

    // ─── 4.10: boundaryEvent ─────────────────────────────────────────────────

    @Test
    fun `boundaryEvent attaches to activity`() {
        val model = bpmnModel {
            process("p") {
                userTask("task1")
                boundaryEvent("be1", attachedToRefId = "task1") {
                    timerEventDefinition { timeDuration("PT1H") }
                }
            }
        }
        val be = model.processes.single().getFlowElement("be1") as BoundaryEvent
        assertEquals("task1", be.attachedToRefId)
        assertTrue(be.isCancelActivity)
        assertTrue(be.eventDefinitions.single() is TimerEventDefinition)
    }

    @Test
    fun `boundaryEvent converts to XML`() {
        val model = bpmnModel {
            process("p") {
                userTask("task1")
                boundaryEvent("be1", "task1") { errorEventDefinition("ERR") }
            }
        }
        assertTrue(xmlOf(model).contains("boundaryEvent"))
    }

    // ─── 4.11: subProcess and transaction ────────────────────────────────────

    @Test
    fun `subProcess contains nested flow elements`() {
        val model = bpmnModel {
            process("p") {
                subProcess("sub1", "Sub") {
                    startEvent("subStart")
                    endEvent("subEnd")
                    sequenceFlow("subStart", "subEnd")
                }
            }
        }
        val sp = model.processes.single().getFlowElement("sub1") as SubProcess
        assertNotNull(sp.getFlowElement("subStart") as StartEvent)
        assertNotNull(sp.getFlowElement("subEnd") as EndEvent)
    }

    @Test
    fun `transaction is added`() {
        val model = bpmnModel {
            process("p") {
                transaction("tx1", "My Transaction") {
                    startEvent("txStart")
                }
            }
        }
        val tx = model.processes.single().getFlowElement("tx1") as Transaction
        assertNotNull(tx.getFlowElement("txStart"))
    }

    @Test
    fun `subProcess converts to XML`() {
        val model = bpmnModel {
            process("p") { subProcess("sub1") { startEvent("s") } }
        }
        assertTrue(xmlOf(model).contains("subProcess"))
    }

    // ─── 4.12: pool, lane, textAnnotation, association ────────────────────────

    @Test
    fun `pool is added to BpmnModel`() {
        val model = bpmnModel {
            process("p") {}
            pool("pool1", "My Pool", processRef = "p")
        }
        val p = model.pools.single()
        assertEquals("pool1", p.id)
        assertEquals("p", p.processRef)
    }

    @Test
    fun `lane is added to process`() {
        val model = bpmnModel {
            process("p") {
                lane("lane1", "Sales Lane", flowReferences = listOf("task1"))
            }
        }
        val l = model.processes.single().lanes.single()
        assertEquals("lane1", l.id)
        assertEquals(listOf("task1"), l.flowReferences)
    }

    @Test
    fun `textAnnotation is added as artifact`() {
        val model = bpmnModel {
            process("p") {
                textAnnotation("ta1", "This is a note")
            }
        }
        val ta = model.processes.single().getArtifact("ta1") as org.flowable.bpmn.model.TextAnnotation
        assertEquals("This is a note", ta.text)
    }

    @Test
    fun `association is added as artifact`() {
        val model = bpmnModel {
            process("p") {
                userTask("task1")
                textAnnotation("ta1", "Note")
                association("assoc1", "task1", "ta1")
            }
        }
        val assoc = model.processes.single().getArtifact("assoc1") as org.flowable.bpmn.model.Association
        assertEquals("task1", assoc.sourceRef)
        assertEquals("ta1", assoc.targetRef)
    }

    // ─── 4.13: field extensions ───────────────────────────────────────────────

    @Test
    fun `serviceTask with fieldExtension`() {
        val model = bpmnModel {
            process("p") {
                serviceTask("st1") {
                    fieldExtension("myField", stringValue = "hello")
                    fieldExtension("myExpr", expression = "\${expr}")
                }
            }
        }
        val st = model.processes.single().getFlowElement("st1") as ServiceTask
        assertEquals(2, st.fieldExtensions.size)
        assertEquals("myField", st.fieldExtensions[0].fieldName)
        assertEquals("hello", st.fieldExtensions[0].stringValue)
        assertEquals("myExpr", st.fieldExtensions[1].fieldName)
        assertEquals("\${expr}", st.fieldExtensions[1].expression)
    }

    @Test
    fun `full process converts to XML`() {
        val model = bpmnModel {
            process("orderProcess", "Order Process") {
                startEvent("start")
                userTask("reviewTask", "Review Order", assignee = "manager")
                exclusiveGateway("decision")
                serviceTask("sendEmail", "Send Email", implementation = "\${emailService}")
                endEvent("end")
                sequenceFlow("start", "reviewTask")
                sequenceFlow("reviewTask", "decision")
                sequenceFlow("decision", "sendEmail", conditionExpression = "\${approved}")
                sequenceFlow("sendEmail", "end")
            }
        }
        val xml = xmlOf(model)
        assertTrue(xml.contains("orderProcess"))
        assertTrue(xml.contains("userTask"))
        assertTrue(xml.contains("exclusiveGateway"))
    }
}
