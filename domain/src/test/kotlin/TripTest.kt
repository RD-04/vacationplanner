import kotlin.test.Test
import kotlin.test.assertEquals

import com.example.domain.Trip

internal class TripTest {
    @Test
    fun testName() {
        val testName: String = "Test Name Of Trip: &@#*(!@#"
        val trip = Trip(testName)

        assertEquals(testName, trip.getTripName())
    }
}