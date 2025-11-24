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

    // TODO: mock AIAgent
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

    // TODO: make suspend
    // model is responsible for adding the event
   fun recommendEvent(tripProperties: TripProperties,  existingDayEvents: List<Event>, date: LocalDate, tripId: UUID): AiSuggestion{
        // TODO: extend functionality beyond Activity Events (allow LLM to pick any tool that creates SubEvents)
        if (aiTools.suggestedActivities.isNotEmpty()) {
            throw Exception("Found AI-suggested event that has not been processed")
        }

        val prompt = StringBuilder("Recommend exactly 1 Activity by creating ONLY 1 activity with the relevant parameters\n")

        addTripPropertiesToPrompt(prompt, tripProperties)
        addDateToPrompt(prompt, date)
        addExistingEventsToPrompt(prompt, existingDayEvents)

        val result = runBlocking { agent.run(prompt.toString()) }
        print(result) // temp for debugging

        if (aiTools.suggestedActivities.isEmpty()) {
            throw Exception("LLM call did not populate a new Event")
        }

        val suggestedActivity = aiTools.suggestedActivities.removeAt(0)

        aiTools.suggestedActivities.clear()

        return convertActivity(suggestedActivity, date, tripId)
   }

    private fun addTripPropertiesToPrompt(prompt: StringBuilder, tripProperties: TripProperties) {
        prompt.appendLine("The recommendation needs to adhere to the following:")
        prompt.appendLine("The price must be: " + tripProperties.budget.name)
        prompt.appendLine("The location must be: " + tripProperties.destination)
        prompt.appendLine("The intensity of the Event must be: " + tripProperties.intensity.name)

        prompt.appendLine("Make it as specific as possible. For example, if the activity is Museum Tour, you should give the name of the museum")
        prompt.appendLine()
    }

    private fun addDateToPrompt(prompt: StringBuilder, date: LocalDate) {
        prompt.appendLine("Date of the recommendation must be: $date")
    }

    private fun addExistingEventsToPrompt(prompt: StringBuilder, existingEvents: List<Event>) {
        if (existingEvents.isNotEmpty()) {
            prompt.appendLine("The following Events are already part of the plan. Do not recommend the same Event or a conflicting time.")
        }

        for (event in existingEvents) {
            prompt.appendLine("{")
            addBaseEventInfoToPrompt(prompt, event)

            when (event) {
                is Activity -> {
                    addActivityInfoToPrompt(prompt, event)
                }
                is Transport -> {
                    addTransportInfoToPrompt(prompt, event)
                }
                is Food -> {
                    addFoodInfoToPrompt(prompt, event)
                }
                is Accommodation -> {
                    addAccommodationInfoToPrompt(prompt, event)
                }
                else -> {
                    throw Exception("Encountered an invalid Event type in the list of existing Events for the day")
                }
            }

            prompt.appendLine("}")
        }

        prompt.appendLine()
    }

    private fun addBaseEventInfoToPrompt(prompt: StringBuilder, event: Event) {
        prompt.appendLine("Name: " + event.name)
        prompt.appendLine("Location: " + event.location)
    }

    private fun addActivityInfoToPrompt(prompt: StringBuilder, activity: Activity) {
        prompt.appendLine("This Event is Activity")
        prompt.appendLine("Activity type: " + activity.activityType)
        prompt.appendLine("Start time: " + activity.startDateTime.toString())
        prompt.appendLine("End time: " + activity.endDateTime.toString())
    }

    private fun addTransportInfoToPrompt(prompt: StringBuilder, transport: Transport) {
        prompt.appendLine("This Event is Transport")
        prompt.appendLine("Start time: " + transport.startDateTime.toString())
        prompt.appendLine("End time: " + transport.endDateTime.toString())
        prompt.appendLine("Departure location: " + transport.departureLocation)
        prompt.appendLine("Arrival location: " + transport.arrivalLocation)
    }

    private fun addFoodInfoToPrompt(prompt: StringBuilder, food: Food) {
        prompt.appendLine("This Event is Food")
        prompt.appendLine("Food name: " + food.eventName)
        prompt.appendLine("Meal type: " + food.mealType)
        prompt.appendLine("Start time: " + food.startDateTime.toString())
        prompt.appendLine("End time: " + food.endDateTime.toString())
    }

    private fun addAccommodationInfoToPrompt(prompt: StringBuilder, accommodation: Accommodation) {
        prompt.appendLine("This Event is Accommodation")
        prompt.appendLine("Location: " + accommodation.eventLocation)
        prompt.appendLine("CheckInTime: " + accommodation.checkInTime)
        prompt.appendLine("CheckOutTime: " + accommodation.checkOutTime)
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
                "startDateTime" to activityDate.atTime(activity.startDateTime.toLocalTime()),
                "endDateTime" to activityDate.atTime(activity.endDateTime.toLocalTime()),
                "activityType" to activity.activityType,
                "requiresBooking" to true,
                "participants" to activity.participants
                )
            )
    }
}

@LLMDescription("Tools for Creating Events")
class AiTools : ToolSet {
    val suggestedActivities = mutableListOf<Activity>()

    @Tool
    @LLMDescription("Create an Activity with the relevant parameters")
    fun createActivity(
        @LLMDescription("Name of activity")
        eventName: String,

        @LLMDescription("Short/concise description of activity")
        eventDescription: String,

        @LLMDescription("Location of Activity")
        eventLocation: String,

        @LLMDescription("Cost of Activity in USD")
        eventCost: Double,

        @LLMDescription("Start time of activity in yyyy-MM-dd'T'HH:mm format")
        startDateTimeIso: String,

        @LLMDescription("End time of activity in yyyy-MM-dd'T'HH:mm format")
        endDateTimeIso: String,

        @LLMDescription("Type of activity")
        activityType: String
    ): String {
        try {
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

            return "Successfully created Activity"
        } catch (e: Exception) {
            return "Tool failed with the following exception: " + e.message
        }
    }
}
