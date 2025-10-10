package com.example.domain

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.util.UUID

class ModelTest {

	@Test
	fun createTrip_withDefaultName_and_deleteTrip_behaviour() {
		val model = Model()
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
	fun updateTripName_success_and_throwsForMissingTrip() {
		val model = Model()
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
}
