package com.flowable.dsl.cmmn

import org.flowable.cmmn.converter.CmmnXmlConverter
import org.flowable.cmmn.model.CaseTask
import org.flowable.cmmn.model.DecisionTask
import org.flowable.cmmn.model.GenericEventListener
import org.flowable.cmmn.model.HumanTask
import org.flowable.cmmn.model.ImplementationType
import org.flowable.cmmn.model.Milestone
import org.flowable.cmmn.model.ProcessTask
import org.flowable.cmmn.model.ServiceTask
import org.flowable.cmmn.model.Stage
import org.flowable.cmmn.model.TimerEventListener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CmmnDslTest {

    // ─── Iteration 1: existing tests ──────────────────────────────────────────

    @Test
    fun `cmmnModel sets default target namespace`() {
        val model = cmmnModel {}
        assertEquals("http://flowable.org/cmmn", model.targetNamespace)
    }

    @Test
    fun `cmmnModel accepts custom target namespace`() {
        val model = cmmnModel(targetNamespace = "http://example.com") {}
        assertEquals("http://example.com", model.targetNamespace)
    }

    @Test
    fun `case adds a Case with camelCase id`() {
        val model = cmmnModel { case(name = "Hello Case") {} }
        val c = model.cases.single()
        assertEquals("helloCase", c.id)
        assertEquals("Hello Case", c.name)
    }

    @Test
    fun `planModel sets Stage as plan model`() {
        val model = cmmnModel {
            case(name = "Hello Case") {
                planModel(name = "Plan Model") {}
            }
        }
        val stage = model.cases.single().planModel
        assertEquals("planModel", stage.id)
        assertEquals("Plan Model", stage.name)
        assertTrue(stage.isPlanModel)
    }

    @Test
    fun `javaServiceTask adds ServiceTask definition and PlanItem`() {
        val model = cmmnModel {
            case(name = "Hello Case") {
                planModel(name = "Plan Model") {
                    javaServiceTask(name = "Hello Task", delegateExpression = "\${helloDelegate}")
                }
            }
        }
        val stage = model.cases.single().planModel
        val task = stage.planItemDefinitions.single() as ServiceTask
        assertEquals("helloTask", task.id)
        assertEquals("Hello Task", task.name)
        assertEquals(ServiceTask.JAVA_TASK, task.type)
        assertEquals(ImplementationType.IMPLEMENTATION_TYPE_DELEGATEEXPRESSION, task.implementationType)
        assertEquals("\${helloDelegate}", task.implementation)

        val planItem = stage.planItems.single()
        assertEquals("planItem_helloTask", planItem.id)
        assertEquals("helloTask", planItem.definitionRef)
    }

    @Test
    fun `model converts to non-empty XML`() {
        val model = cmmnModel {
            case(name = "Hello Case") {
                planModel(name = "Plan Model") {
                    javaServiceTask(name = "Hello Task", delegateExpression = "\${helloDelegate}")
                }
            }
        }
        val xml = String(CmmnXmlConverter().convertToXML(model))
        assertTrue(xml.contains("<case "))
        assertTrue(xml.contains("Hello Case"))
    }

    // ─── Iteration 3.1: humanTask ─────────────────────────────────────────────

    @Test
    fun `humanTask adds HumanTask definition and PlanItem`() {
        val model = cmmnModel {
            case("My Case") {
                planModel("Plan") {
                    humanTask(name = "Review", assignee = "john")
                }
            }
        }
        val stage = model.cases.single().planModel
        val task = stage.planItemDefinitions.single() as HumanTask
        assertEquals("review", task.id)
        assertEquals("Review", task.name)
        assertEquals("john", task.assignee)

        val planItem = stage.planItems.single()
        assertEquals("planItem_review", planItem.id)
        assertEquals("review", planItem.definitionRef)
    }

    @Test
    fun `humanTask supports candidate users and groups`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    humanTask(
                        "Approve",
                        candidateUsers = listOf("alice", "bob"),
                        candidateGroups = listOf("managers")
                    )
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as HumanTask
        assertEquals(listOf("alice", "bob"), task.candidateUsers)
        assertEquals(listOf("managers"), task.candidateGroups)
    }

    @Test
    fun `humanTask model converts to XML`() {
        val model = cmmnModel {
            case("Case") { planModel("Plan") { humanTask("Review", assignee = "john") } }
        }
        val xml = String(CmmnXmlConverter().convertToXML(model))
        assertTrue(xml.isNotEmpty())
    }

    // ─── Iteration 3.2: milestone ─────────────────────────────────────────────

    @Test
    fun `milestone adds Milestone definition and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    milestone("Goal Reached")
                }
            }
        }
        val stage = model.cases.single().planModel
        val ms = stage.planItemDefinitions.single() as Milestone
        assertEquals("goalReached", ms.id)
        assertEquals("Goal Reached", ms.name)

        val planItem = stage.planItems.single()
        assertEquals("planItem_goalReached", planItem.id)
        assertEquals("goalReached", planItem.definitionRef)
    }

    @Test
    fun `milestone model converts to XML`() {
        val model = cmmnModel {
            case("Case") { planModel("Plan") { milestone("Done") } }
        }
        assertTrue(String(CmmnXmlConverter().convertToXML(model)).isNotEmpty())
    }

    // ─── Iteration 3.3: nested stage ──────────────────────────────────────────

    @Test
    fun `nested stage is not a plan model`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Root") {
                    stage("Sub Stage") {
                        milestone("Inner Goal")
                    }
                }
            }
        }
        val root = model.cases.single().planModel
        val nestedStageDef = root.planItemDefinitions.single() as Stage
        assertEquals("subStage", nestedStageDef.id)
        assertTrue(!nestedStageDef.isPlanModel)
        assertEquals(1, nestedStageDef.planItemDefinitions.size)

        val nestedPlanItem = root.planItems.single()
        assertEquals("planItem_subStage", nestedPlanItem.id)
    }

    @Test
    fun `nested stage model converts to XML`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Root") {
                    stage("Sub Stage") { milestone("Goal") }
                }
            }
        }
        assertTrue(String(CmmnXmlConverter().convertToXML(model)).isNotEmpty())
    }

    // ─── Iteration 3.4: processTask, caseTask, decisionTask ───────────────────

    @Test
    fun `processTask adds ProcessTask definition and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    processTask("Launch Process", processRef = "myProcess")
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as ProcessTask
        assertEquals("launchProcess", task.id)
        assertEquals("myProcess", task.processRef)
    }

    @Test
    fun `caseTask adds CaseTask definition and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    caseTask("Start Sub Case", caseRef = "subCase")
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as CaseTask
        assertEquals("startSubCase", task.id)
        assertEquals("subCase", task.caseRef)
    }

    @Test
    fun `decisionTask adds DecisionTask definition and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    decisionTask("Evaluate", decisionRef = "myDecision")
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as DecisionTask
        assertEquals("evaluate", task.id)
        assertEquals("myDecision", task.decisionRef)
    }

    @Test
    fun `processTask with IO parameters`() {
        lateinit var pt: org.flowable.cmmn.model.PlanItem
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    pt = processTask("Run", processRef = "proc") {
                        inParameter("inputVar", "processInput")
                        outParameter("processResult", "outputVar")
                    }
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as ProcessTask
        assertEquals("inputVar", task.inParameters.single().source)
        assertEquals("processResult", task.outParameters.single().source)
    }

    // ─── Iteration 3.5: event listeners ──────────────────────────────────────

    @Test
    fun `timerEventListener adds TimerEventListener and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    timerEventListener("Daily Timer", timerExpression = "R/PT24H")
                }
            }
        }
        val listener = model.cases.single().planModel.planItemDefinitions.single() as TimerEventListener
        assertEquals("dailyTimer", listener.id)
        assertEquals("R/PT24H", listener.timerExpression)
    }

    @Test
    fun `genericEventListener adds GenericEventListener and PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    genericEventListener("Signal Received", eventType = "mySignal")
                }
            }
        }
        val listener = model.cases.single().planModel.planItemDefinitions.single() as GenericEventListener
        assertEquals("signalReceived", listener.id)
        assertEquals("mySignal", listener.eventType)
    }

    // ─── Iteration 3.6: entry / exit criteria ─────────────────────────────────

    @Test
    fun `entryCriterion is added to PlanItem with sentry onPart`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    val task1 = humanTask("Task One")
                    val task2 = humanTask("Task Two")
                    task2.entryCriterion("After Task One") {
                        onPart(sourceRef = task1.id, standardEvent = "complete")
                    }
                }
            }
        }
        val stage = model.cases.single().planModel
        val task2PlanItem = stage.planItems.find { it.id == "planItem_taskTwo" }!!
        assertEquals(1, task2PlanItem.entryCriteria.size)
        val criterion = task2PlanItem.entryCriteria.single()
        assertTrue(criterion.isEntryCriterion)
        val onPart = criterion.sentry.onParts.single()
        assertEquals("planItem_taskOne", onPart.sourceRef)
        assertEquals("complete", onPart.standardEvent)
    }

    @Test
    fun `exitCriterion is added to PlanItem with ifPart condition`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    val task = humanTask("My Task")
                    task.exitCriterion("Abort On Condition") {
                        ifPart("\${someVar == true}")
                    }
                }
            }
        }
        val planItem = model.cases.single().planModel.planItems.single()
        assertEquals(1, planItem.exitCriteria.size)
        val criterion = planItem.exitCriteria.single()
        assertTrue(criterion.isExitCriterion)
        assertEquals("\${someVar == true}", criterion.sentry.sentryIfPart.condition)
    }

    // ─── Iteration 3.7: completion rules ──────────────────────────────────────

    @Test
    fun `requiredRule sets RequiredRule on PlanItem itemControl`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    humanTask("Task").requiredRule()
                }
            }
        }
        val planItem = model.cases.single().planModel.planItems.single()
        assertNotNull(planItem.itemControl?.requiredRule)
    }

    @Test
    fun `requiredRule with condition`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    humanTask("Task").requiredRule(condition = "\${urgent}")
                }
            }
        }
        val planItem = model.cases.single().planModel.planItems.single()
        assertEquals("\${urgent}", planItem.itemControl?.requiredRule?.condition)
    }

    @Test
    fun `manualActivationRule sets ManualActivationRule on PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    humanTask("Task").manualActivationRule()
                }
            }
        }
        val planItem = model.cases.single().planModel.planItems.single()
        assertNotNull(planItem.itemControl?.manualActivationRule)
    }

    @Test
    fun `repetitionRule sets RepetitionRule on PlanItem`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    humanTask("Task").repetitionRule(condition = "\${repeat}")
                }
            }
        }
        val planItem = model.cases.single().planModel.planItems.single()
        assertNotNull(planItem.itemControl?.repetitionRule)
        assertEquals("\${repeat}", planItem.itemControl?.repetitionRule?.condition)
    }

    // ─── Iteration 3.8: IO parameters on child tasks ──────────────────────────

    @Test
    fun `caseTask with inParameter and outParameter`() {
        val model = cmmnModel {
            case("Case") {
                planModel("Plan") {
                    caseTask("Run Sub Case", caseRef = "sub") {
                        inParameter("parentVar", "childVar")
                        outParameter("childResult", "parentResult")
                    }
                }
            }
        }
        val task = model.cases.single().planModel.planItemDefinitions.single() as CaseTask
        assertEquals("parentVar", task.inParameters.single().source)
        assertEquals("childVar", task.inParameters.single().target)
        assertEquals("childResult", task.outParameters.single().source)
        assertEquals("parentResult", task.outParameters.single().target)
    }
}
