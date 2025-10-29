import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals
import org.junit.jupiter.api.assertThrows

import java.time.LocalDate

import com.example.domain.Trip
import org.junit.jupiter.api.Assertions
import java.util.UUID

internal class TripTest {
    @Test
    fun `constructor sets given name and primary user`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"
        val trip = Trip(name, primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        assertEquals(name, trip.getTripName())
        // primary user should be present in users list
        assertTrue(trip.getUserIds().contains(primary))
    }

    @Test
    fun `default name when none provided`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        assertEquals("Default Trip", trip.getTripName())
    }

    @Test
    fun `updateTripName changes and returns new name`() {
        val primary = UUID.randomUUID()
        val trip = Trip("old", primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        val returned = trip.updateTripName("new name")

        assertEquals("new name", returned)
        assertEquals("new name", trip.getTripName())
    }

    @Test
    fun `add and remove users behave correctly`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now())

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
    fun `add and remove events (by day) behave correctly`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        val ev1 = UUID.randomUUID()
        val ev2 = UUID.randomUUID()

        // add new event
        assertTrue(trip.addEventToTrip(ev1, LocalDate.now()))
        assertTrue(trip.getEventIdsByDay(LocalDate.now()).contains(ev1))

        // adding duplicate returns false
        assertFalse(trip.addEventToTrip(ev1, LocalDate.now()))

        // remove existing event
        assertTrue(trip.removeEventFromTrip(ev1, LocalDate.now()))
        assertFalse(trip.getEventIdsByDay(LocalDate.now()).contains(ev1))

        // remove non-existing returns false
        assertFalse(trip.removeEventFromTrip(ev2, LocalDate.now()))
    }

    @Test
    fun `different instances have unique ids`() {
        val t1 = Trip(primaryUserId = UUID.randomUUID(), startDate = LocalDate.now(), endDate = LocalDate.now())
        val t2 = Trip(primaryUserId = UUID.randomUUID(), startDate = LocalDate.now(), endDate = LocalDate.now())

        // ids should not be equal
        assertNotEquals(t1.id, t2.id)
    }

    @Test
    fun `clear trip should result in default state`() {
        val primary = UUID.randomUUID()
        val t1 = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now().plusDays(2))

        val ev1 = UUID.randomUUID()
        assertTrue(t1.addEventToTrip(ev1, LocalDate.now()))

        assertTrue(t1.clearTrip())
        assertEquals(LocalDate.now(), t1.startDate)
        assertEquals(LocalDate.now(), t1.endDate)

        assertEquals(1, t1.dayPlans.size)
        assertEquals(0, t1.dayPlans[LocalDate.now()]!!.events.size)
    }

    @Test
    fun `contains event`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now().plusDays(2))

        val ev1 = UUID.randomUUID()
        val ev2 = UUID.randomUUID()
        val ev3 = UUID.randomUUID()

        // add new event
        assertTrue(trip.addEventToTrip(ev1, LocalDate.now()))
        assertTrue(trip.addEventToTrip(ev2, LocalDate.now().plusDays(1)))
        assertTrue(trip.addEventToTrip(ev3, LocalDate.now().plusDays(2)))

        assertTrue(trip.getEventIds().contains(ev1))
        assertTrue(trip.getEventIds().contains(ev2))
        assertTrue(trip.getEventIds().contains(ev3))
    }

    @Test
    fun `invalid dates`() {
        val primary = UUID.randomUUID()
        Assertions.assertThrows(IllegalArgumentException::class.java) {
            val trip = Trip(
                primaryUserId = primary,
                startDate = LocalDate.now(),
                endDate = LocalDate.now().minusDays(2)
            )
        }
    }

    @Test
    fun `updating dates`() {
        val primary = UUID.randomUUID()
        val trip = Trip(primaryUserId = primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        val ev1 = UUID.randomUUID()
        val ev2 = UUID.randomUUID()
        val ev3 = UUID.randomUUID()

        // initial trip is 1 day long
        assertTrue(trip.addEventToTrip(ev1, LocalDate.now()))
        assertTrue(trip.getEventIds().contains(ev1))

        // end trip dates 1 day back and 1 day forward
        trip.updateDates(LocalDate.now().minusDays(1), LocalDate.now().plusDays(1))
        assertTrue(trip.addEventToTrip(ev2, LocalDate.now().minusDays(1)))
        assertTrue(trip.addEventToTrip(ev3, LocalDate.now().plusDays(1)))
        assertTrue(trip.getEventIds().contains(ev1))
        assertTrue(trip.getEventIds().contains(ev2))
        assertTrue(trip.getEventIds().contains(ev3))

        // return trip dates to the original
        trip.updateDates(LocalDate.now(), LocalDate.now())
        assertTrue(trip.getEventIds().contains(ev1))
        assertFalse(trip.getEventIds().contains(ev2))
        assertFalse(trip.getEventIds().contains(ev3))
    }
}
