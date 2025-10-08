import com.example.domain.AIAssistant
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class AIAssistantTest {
    @Test
    fun testBadAPIKey() {
        val apiKey: String = "pleaseOpenAIGiveMeAccess"

        assertFailsWith<Exception> {
            val aiAssistant = AIAssistant(apiKey)
        }
    }
}
