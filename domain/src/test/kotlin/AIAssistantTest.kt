import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.prompt.dsl.ModerationResult
import ai.koog.prompt.dsl.Prompt
import com.example.domain.AIAssistant
import com.example.domain.Trip
import java.util.UUID
import kotlin.test.Test
import kotlin.test.Ignore
import kotlinx.coroutines.runBlocking
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message
import com.example.domain.AiSuggestion
import com.example.domain.TripProperties
import com.example.domain.DayPlan
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import kotlin.test.assertEquals

class MockLLMClient : LLMClient {
    override suspend fun execute(
        prompt: Prompt,
        model: LLModel,
        tools: List<ToolDescriptor>
    ): List<Message.Response> {
        TODO("Not yet implemented")
    }

    override fun executeStreaming(
        prompt: Prompt,
        model: LLModel
    ): Flow<String> {
        TODO("Not yet implemented")
    }

    override suspend fun moderate(
        prompt: Prompt,
        model: LLModel
    ): ModerationResult {
        TODO("Not yet implemented")
    }

}

class AIAssistantTest {
    private val GOOD_OPENAPI_KEY: String = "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"
    private val BAD_OPENAPI_KEY: String = "pleaseOpenAIGiveMeAccess"
    @Test
    fun testBadAPIKey() = runBlocking{
        assertFalse(AIAssistant.verifyOpenAIKey(BAD_OPENAPI_KEY))
    }

    @Test
    @Ignore("PLEASE DISABLE WHEN POSSIBLE; I DON'T WANT TO LOSE ALL MY MONEY :(")
    fun testGoodAPIKey() = runBlocking{
        assertTrue(AIAssistant.verifyOpenAIKey(GOOD_OPENAPI_KEY))
    }

    @Test
    @Ignore("PLEASE DISABLE WHEN POSSIBLE; I DON'T WANT TO LOSE ALL MY MONEY :(")
    fun testActivityRecommendSanity() {
        val aiAssistant = AIAssistant(OpenAILLMClient(apiKey = GOOD_OPENAPI_KEY))

        val tripProperties = TripProperties()
        val date = LocalDate.now()
        val dayPlan = DayPlan(date)
        val tripId = UUID.randomUUID()

        val recommended = aiAssistant.recommendEvent(tripProperties, dayPlan, date, tripId)

        print(recommended)

        assertEquals(expected = tripId, recommended.tripId,)
        assertEquals(expected = "AI-suggested", recommended.eventSource,)
        assertEquals(expected = date, actual = recommended.date)
    }

    // TODO: create mocks of LLM I/O to test edge cases
}

