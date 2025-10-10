import com.example.domain.AIAssistant
import com.example.domain.Trip
import com.example.domain.Event
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.Ignore

class AIAssistantTest {
    private val GOOD_OPENAPI_KEY: String = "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"
    private val BAD_OPENAPI_KEY: String = "pleaseOpenAIGiveMeAccess"
    @Test
    fun testBadAPIKey() {

        assertFailsWith<Exception> {
            val aiAssistant = AIAssistant(BAD_OPENAPI_KEY)
        }
    }

    @Test
    @Ignore("temporarily disabled due to lack of credits")
    fun testGoodAPIKey() {
        val aiAssistant = AIAssistant(GOOD_OPENAPI_KEY)
    }

    @Test
    @Ignore(value = "temporarily disabled due to lack of credits")
    // depends on having a functional API key
    fun testEventRecommend() {
        val aiAssistant = AIAssistant(openAIKey = GOOD_OPENAPI_KEY)
        val testTrip = Trip("New Trip", UUID.randomUUID())
        val recommendedEvent: Array<String> = aiAssistant.recommendEvent(testTrip)
    }

    // TODO: create mocks of LLM I/O to test edge cases
}
