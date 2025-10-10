import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals

import com.example.domain.Trip
import java.util.UUID

internal class TripTest {
    @Test
    fun `constructor sets given name and primary user`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"
        val trip = Trip(name, primary)

        assertEquals(name, trip.getTripName())
        // primary user should be present in users list
        assertTrue(trip.getUserIds().contains(primary))
    }

    @Test
    fun `default name when none provided`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary)

        assertEquals("Default Trip", trip.getTripName())
    }

    @Test
    fun `updateTripName changes and returns new name`() {
        val primary = UUID.randomUUID()
        val trip = Trip("old", primary)

        val returned = trip.updateTripName("new name")

        assertEquals("new name", returned)
        assertEquals("new name", trip.getTripName())
    }

    @Test
    fun `add and remove users behave correctly`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary)

        val user1 = UUID.randomUUID()
        val user2 = UUID.randomUUID()

        // add new users
        assertTrue(trip.addUserToTrip(user1))
        assertTrue(trip.getUserIds().contains(user1))

        // adding same user again returns false
        assertFalse(trip.addUserToTrip(user1))

        // remove existing user
        assertTrue(trip.removeUserFromTrip(user1))
        assertFalse(trip.getUserIds().contains(user1))

        // remove non-existing user returns false
        assertFalse(trip.removeUserFromTrip(user2))
    }

    @Test
    fun `add and remove events behave correctly`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary)

        val ev1 = UUID.randomUUID()
        val ev2 = UUID.randomUUID()

        // add new event
        assertTrue(trip.addEventToTrip(ev1))
        assertTrue(trip.getEventIds().contains(ev1))

        // adding duplicate returns false
        assertFalse(trip.addEventToTrip(ev1))

        // remove existing event
        assertTrue(trip.removeEventFromTrip(ev1))
        assertFalse(trip.getEventIds().contains(ev1))

        // remove non-existing returns false
        assertFalse(trip.removeEventFromTrip(ev2))
    }

    @Test
    fun `different instances have unique ids`() {
        val t1 = Trip(primaryUserId = UUID.randomUUID())
        val t2 = Trip(primaryUserId = UUID.randomUUID())

        // ids should not be equal
        assertNotEquals(t1.id, t2.id)
    }
}
