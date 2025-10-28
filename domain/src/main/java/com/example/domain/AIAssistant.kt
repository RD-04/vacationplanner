package com.example.domain
import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.agents.core.tools.reflect.tools
import ai.koog.agents.features.eventHandler.feature.handleEvents
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import ai.koog.prompt.llm.LLModel
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class AiSuggestion(
    val eventId: UUID,
    val tripId: UUID,
    val type: String,
    val eventSource: String,
    val name: String,
    val description: String,
    val location: String,
    val cost: Double,
    val isBooked: Boolean = false,
    val date: LocalDate,
    val additionalParams: Map<String, Any> = emptyMap()
)

class AIAssistant (val client: LLMClient){
   private val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano

    private val executor = SingleLLMPromptExecutor(llmClient = client)

    private val aiTools = AiTools()

    private val toolRegistry = ToolRegistry{
        tools(aiTools)
    }

    private val agent = AIAgent(
        executor = executor,
        systemPrompt = "Your job is to recommend a single Event",
        llmModel = model,
        toolRegistry = toolRegistry
    ) {
        handleEvents {
            onBeforeLLMCall { ctx ->
                println("Request to LLM:")
                println("    # Messages:")
                ctx.prompt.messages.forEach { println("    - $it")}
                println("    # Tools:")
                ctx.tools.forEach {println("    - $it")}
            }
            onAfterLLMCall { ctx ->
                println("Response from LLM:")
                ctx.responses.forEach { println("    - $it") }
            }
        }
    }

    companion object {
        // should be run before passing LLMClient to AIAssistant constructor
       suspend fun verifyOpenAIKey(openAIKey: String): Boolean {
           val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano
           val client = OpenAILLMClient(apiKey = openAIKey)

           val prompt = prompt("test") {
               user("Hi")
           }

           try {
               val response = client.execute(prompt, model)
           } catch (e : Exception) {
               println(e.message)
               return false;
           }

           return true;
       }
    }

    // model is responsible for adding the event
   fun recommendEvent(tripProperties: TripProperties,  dayPlan: DayPlan, date: LocalDate, tripId: UUID): AiSuggestion{
        // TODO: extend functionality beyond Activity Events (allow LLM to pick any tool that creates SubEvents)
        if (aiTools.suggestedActivities.isNotEmpty()) {
            throw Exception("Found AI-suggested event that has not been processed")
        }

        // TODO: context should be built based upon other trips in the day
        val prompt = "Recommend one Activity and create it"
        val result = runBlocking { agent.run(prompt) }
        print(result) // temp for debugging

        if (aiTools.suggestedActivities.isEmpty()) {
            throw Exception("LLM call did not populate a new Event")
        }

        val suggestedActivity = aiTools.suggestedActivities.removeAt(0)

        aiTools.suggestedActivities.clear()

        return convertActivity(suggestedActivity, date, tripId)
   }

    // needed to transform Activity into AiSuggestion that can be used by Model
    private fun convertActivity(activity: Activity, activityDate: LocalDate, tripId: UUID): AiSuggestion {
        return AiSuggestion(
            eventId = UUID.randomUUID(),
            tripId = tripId,
            type = "activity",
            eventSource = "AI-suggested",
            name = activity.eventName,
            description = activity.eventDescription,
            location = activity.location,
            date = activityDate,
            cost = activity.cost,
            additionalParams = mapOf(
                "startDateTime" to activity.startDateTime,
                "endDateTime" to activity.endDateTime,
                "activityType" to activity.activityType,
                "requiresBooking" to true,
                "participants" to activity.participants
                )
            )
    }
}

// TODO: add LLMDescription annotation for entire class
class AiTools : ToolSet {
    val suggestedActivities = mutableListOf<Activity>()

    @Tool("CreateActivity")
    // TODO: add LLMDescription annotations
    fun createActivity(
        eventName: String,
        eventDescription: String,
        eventLocation: String,
        eventCost: Double,
        startDateTimeIso: String,
        endDateTimeIso: String,
        activityType: String
    ): String {

        val suggestion = Activity(
            UUID.randomUUID(),
            eventName,
            eventDescription,
            eventLocation,
            eventCost,
            false,
            LocalDateTime.parse(startDateTimeIso),
            LocalDateTime.parse(endDateTimeIso),
            activityType,
            true,
            emptyList(),
            "AI-suggested"
        )

        suggestedActivities.add(suggestion)

        // TODO: make return string to LLM be based upon constructed activity
        return "Success"
    }
}



