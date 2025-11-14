package com.example.domain

import com.example.model.MockRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.Ignore

class ModelTest {

    private lateinit var mockRepository: MockRepository
    private lateinit var dbInterface: DBInterface
    private lateinit var model: Model
    
    @BeforeEach
    fun setup() = runTest {
        mockRepository = MockRepository()
        dbInterface = DBInterface(mockRepository)
        dbInterface.initialize()
        model = Model(dbInterface)
        
        // Initialize a user for the model (required for createTrip default parameter)
        val userId = UUID.randomUUID()
        val user = User(userId, "Test User", "test@example.com")
        dbInterface.saveUser(user)
        model.user = user
    }

	@Test
	fun createTrip_withDefaultName_and_deleteTrip_behaviour() = runTest {
		val userId = UUID.randomUUID()

		// createTrip using default name (named param for primaryUserId)
		val trip = model.createTrip(primaryUserId = userId)
		assertNotNull(trip)
		assertNotNull(trip.id)

		// delete existing trip should return true
		assertTrue(model.deleteTrip(trip.id))

		// deleting again should return false
		assertFalse(model.deleteTrip(trip.id))
	}

	@Test
	fun updateTripName_success_and_throwsForMissingTrip() = runTest {
		val userId = UUID.randomUUID()

		// create a trip with explicit name
		val trip = model.createTrip(name = "Old Trip Name", primaryUserId = userId)

		// update name should return the new name
		val updated = model.updateTripName(trip.id, "New Trip Name")
		assertEquals("New Trip Name", updated)

		// updating a non-existent trip should throw
		assertThrows(IllegalArgumentException::class.java) {
			model.updateTripName(UUID.randomUUID(), "Doesn't Matter")
		}
	}

	@Test
    fun addEvent_shouldSuccessfullyAddAccommodationEvent() = runTest {
        val userId = UUID.randomUUID()
        val trip = model.createTrip("Test Trip", userId)
        val tripId = trip.id
        val eventId = UUID.randomUUID()
        val checkInDate = LocalDate.now().plusDays(1)
        val checkOutDate = checkInDate.plusDays(1)

        model.addEvent(
            eventId = eventId,
            tripId = tripId,
            type = "accommodation",
            eventSource = "confirmed",
            name = "Hotel Test",
            description = "Test hotel",
            location = "Test City",
            cost = 150.0,
            date= LocalDate.now(),
            additionalParams = mapOf(
                "checkInDate" to checkInDate,
                "checkOutDate" to checkOutDate
            )
        )

        val event = model.events[eventId]
        assertNotNull(event)
        assertTrue(event is Accommodation)
        assertEquals("Hotel Test", event?.name)
        assertEquals("confirmed", event?.source)
    }

    @Test
    fun addEvent_shouldThrowExceptionForNonExistentTrip() = runTest {
        val eventId = UUID.randomUUID()
        val nonExistentTripId = UUID.randomUUID()

        assertThrows<IllegalArgumentException> {
            model.addEvent(
                eventId = eventId,
                tripId = nonExistentTripId,
                type = "accommodation",
                eventSource = "confirmed",
                name = "Test",
                description = "Test",
                location = "Test",
                date = LocalDate.now(),
                cost = 100.0
            )
        }
    }

    @Test
    fun addEvent_shouldDetectTimeConflictsForTimedEvents() = runTest {
        val userId = UUID.randomUUID()
        val trip = model.createTrip("Test Trip", userId)
        val tripId = trip.id
        val eventId1 = UUID.randomUUID()
        val eventId2 = UUID.randomUUID()
        val startDateTime = LocalDate.now().plusDays(1).atTime(10, 0)
        val endDateTime = startDateTime.plusHours(2)

        model.addEvent(
            eventId = eventId1,
            tripId = tripId,
            type = "transport",
            eventSource = "confirmed",
            name = "Flight 1",
            description = "First flight",
            location = "Airport",
            date = LocalDate.now(),
            cost = 300.0,
            additionalParams = mapOf(
                "startDateTime" to startDateTime,
                "endDateTime" to endDateTime,
                "transportType" to "Flight",
                "departureLocation" to "NYC",
                "arrivalLocation" to "Paris"
            )
        )

        assertThrows<IllegalArgumentException> {
            model.addEvent(
                eventId = eventId2,
                tripId = tripId,
                type = "transport",
                eventSource = "confirmed",
                name = "Flight 2",
                description = "Second flight",
                location = "Airport",
                cost = 400.0,
                date = LocalDate.now(),
                additionalParams = mapOf(
                    "startDateTime" to startDateTime.plusHours(1),
                    "endDateTime" to endDateTime.plusHours(1),
                    "transportType" to "Flight",
                    "departureLocation" to "NYC",
                    "arrivalLocation" to "London"
                )
            )
        }
    }

    @Test
    fun addEvent_shouldDetectAccommodationConflictsForSameNight() = runTest {
        val userId = UUID.randomUUID()
        val trip = model.createTrip("Test Trip", userId)
        val tripId = trip.id
        val eventId1 = UUID.randomUUID()
        val eventId2 = UUID.randomUUID()
        val checkInDate = LocalDate.now().plusDays(1)

        model.addEvent(
            eventId = eventId1,
            tripId = tripId,
            type = "accommodation",
            eventSource = "confirmed",
            name = "Hotel 1",
            description = "First hotel",
            location = "City 1",
            cost = 150.0,
            date = LocalDate.now(),
            additionalParams = mapOf(
                "checkInDate" to checkInDate,
                "checkOutDate" to checkInDate.plusDays(1)
            )
        )

        assertThrows<IllegalArgumentException> {
            model.addEvent(
                eventId = eventId2,
                tripId = tripId,
                type = "accommodation",
                eventSource = "confirmed",
                name = "Hotel 2",
                description = "Second hotel",
                location = "City 2",
                cost = 200.0,
                date = LocalDate.now(),
                additionalParams = mapOf(
                    "checkInDate" to checkInDate,
                    "checkOutDate" to checkInDate.plusDays(1)
                )
            )
        }
    }

    @Test
    fun deleteEvent_shouldSuccessfullyDeleteExistingEvent() = runTest {
        val userId = UUID.randomUUID()
        val trip = model.createTrip("Test Trip", userId)
        val tripId = trip.id
        val eventId = UUID.randomUUID()
        val checkInDate = LocalDate.now().plusDays(1)

        model.addEvent(
            eventId = eventId,
            tripId = tripId,
            type = "accommodation",
            eventSource = "confirmed",
            name = "Test Hotel",
            description = "Test hotel",
            location = "Test City",
            cost = 150.0,
            date = LocalDate.now(),
            additionalParams = mapOf(
                "checkInDate" to checkInDate,
                "checkOutDate" to checkInDate.plusDays(1)
            )
        )

        assertNotNull(model.events[eventId])
        assertTrue(model.trips[tripId]?.containsEvent(eventId) == true)

        model.deleteEvent(tripId, eventId, LocalDate.now())

        assertNull(model.events[eventId])
        assertFalse(tripId in (model.trips[tripId]?.getEventIds() ?: emptyList()))
    }

    @Test
    fun modifyEvent_shouldSuccessfullyModifyAccommodationEvent() = runTest {
        val userId = UUID.randomUUID()
        val trip = model.createTrip("Test Trip", userId)
        val tripId = trip.id
        val eventId = UUID.randomUUID()
        val originalCheckInDate = LocalDate.now().plusDays(1)
        val newCheckInDate = LocalDate.now().plusDays(2)

        model.addEvent(
            eventId = eventId,
            tripId = tripId,
            type = "accommodation",
            eventSource = "confirmed",
            name = "Original Hotel",
            description = "Original description",
            location = "Original City",
            cost = 150.0,
            date = LocalDate.now(),
            additionalParams = mapOf(
                "checkInDate" to originalCheckInDate,
                "checkOutDate" to originalCheckInDate.plusDays(1)
            )
        )

        model.modifyEvent(
            tripId = tripId,
            eventId = eventId,
            eventSource = "suggestion",
            name = "Modified Hotel",
            description = "Modified description",
            location = "Modified City",
            cost = 200.0,
            isBooked = true,
            additionalParams = mapOf(
                "checkInDate" to newCheckInDate,
                "checkOutDate" to newCheckInDate.plusDays(1)
            )
        )

        val event = model.events[eventId] as Accommodation
        assertEquals("Modified Hotel", event.name)
        assertEquals("Modified description", event.description)
        assertEquals("Modified City", event.location)
        assertEquals(200.0, event.cost)
        assertTrue(event.isBooked)
        assertEquals("suggestion", event.source)
        assertEquals(newCheckInDate, event.checkInDate)
    }

    // INTEGRATION TESTS:
    @Test
    fun addEvent_AISuggested() = runTest {
        assumeTrue(model.isAiEnabled)

        val userId = UUID.randomUUID()

        val tripProperties = TripProperties(destination = "Paris, France")
        val trip = model.createTrip("Test Trip", userId, tripProperties = tripProperties)
        val tripId = trip.id
        val date = LocalDate.now()

        val startDateTime = LocalDate.now().plusDays(1).atTime(10, 0)
        val endDateTime = startDateTime.plusHours(2)
        val flightEventId = UUID.randomUUID()
        model.addEvent(
            eventId = flightEventId,
            tripId = tripId,
            type = "transport",
            eventSource = "confirmed",
            name = "Flight 1",
            description = "First flight",
            location = "Airport",
            date = date,
            cost = 300.0,
            additionalParams = mapOf(
                "startDateTime" to startDateTime,
                "endDateTime" to endDateTime,
                "transportType" to "Flight",
                "departureLocation" to "NYC",
                "arrivalLocation" to "Paris"
            )
        )
        val eventIds = trip.getEventIds()
        assertTrue(eventIds.size == 1)

        assertTrue(model.suggestAIEvent(tripId, date))

        // new activity suggested by ai should have been added
        val eventIds2 = trip.getEventIds()
        assertTrue(eventIds2.size == 2)
    }

    // relies on User logic TODO: Mock this

//    @Test
//    fun loginUserSuccess() {
//        // val model = Model()
//        assertTrue(model.login("admin", password = "1234"))
//    }
//
//    // relies on User logic
//    @Test
//    fun loginUserFail() {
//        // val model = Model()
//        assertFalse(model.login("jeff", password = "avery"))
//    }
}