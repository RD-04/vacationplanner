package com.example.domain
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.llm.LLModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class AIAssistant (val client: LLMClient){
   private val model: LLModel = OpenAIModels.CostOptimized.GPT4_1Nano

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

    // model is responsible for adding the event?
   fun recommendEvent(tripProperties: TripProperties,  dayPlan: DayPlan, date: LocalDate): AiSuggestion{
        // TODO: extend functionality beyond Activity Events

       // TODO: make a createActivity() tool (here) that does not accept eventId as a field (we implement logic to generate the UUID)
        // TODO: should eventually wrap into format that can be easily fed into addEvent

       // TODO: use LLM to construct object

       // TODO activity object created should be based on a callable tool
       return SubEventConversionTools.convertActivity(Activity(
           eventId = UUID.randomUUID(),
           eventName = "Museum Tour",
           eventDescription = "Guided tour",
           eventLocation = "Museum",
           eventCost = 20.0,
           eventIsBooked = false,
           startDateTime = LocalDateTime.now(),
           endDateTime = LocalDateTime.now(),
           activityType = "Sightseeing",
           requiresBooking = true,
           eventSource = "AI-suggested"
            ),
            activityDate = date
       )
   }
}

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

object SubEventConversionTools {
    // TODO: actually implement logic to convert from activity to AiSuggestion
    fun convertActivity(activity: Activity, activityDate: LocalDate): AiSuggestion {
        return AiSuggestion(eventId = UUID.randomUUID(),
            tripId = UUID.randomUUID(),
            type = "accommodation",
            eventSource = "confirmed",
            name = "Test",
            description = "Test",
            location = "Test",
            date = activityDate,
            cost = 100.0)
    }
}

