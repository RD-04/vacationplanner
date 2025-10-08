import com.example.domain.AIAssistant
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.Ignore

class AIAssistantTest {
    private val GOOD_OPENAPI_KEY: String = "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"

    @Test
    fun testBadAPIKey() {
        val badApiKey: String = "pleaseOpenAIGiveMeAccess"

        assertFailsWith<Exception> {
            val aiAssistant = AIAssistant(badApiKey)
        }
    }

    @Test
    @Ignore("temporarily disabled due to lack of credits")
    fun testGoodAPIKey() {
        val aiAssistant = AIAssistant(GOOD_OPENAPI_KEY)
    }
}
