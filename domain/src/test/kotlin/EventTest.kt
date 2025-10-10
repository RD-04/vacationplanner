package com.example.domain

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class EventTest {

	@Test
	fun accommodation_validFormatting_and_invalidDuration() {
		val id = UUID.randomUUID()
		val checkIn = LocalDate.of(2025, 1, 1)
		val checkOut = LocalDate.of(2025, 1, 2) // exactly one night
		val acc = Accommodation(
			eventId = id,
			eventName = "Hotel Stay",
			eventDescription = "Overnight stay",
			eventLocation = "City",
			eventCost = 120.0,
			eventIsBooked = false,
			checkInDate = checkIn,
			checkOutDate = checkOut,
			eventSource = "confirmed"
		)

		val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
		val expected = "${checkIn.format(formatter)} - ${checkOut.format(formatter)}"
		assertEquals(expected, acc.getFormattedDateRange())

		// invalid: not exactly one night
		val badCheckOut = LocalDate.of(2025, 1, 3)
		assertThrows(IllegalArgumentException::class.java) {
			Accommodation(
				eventId = UUID.randomUUID(),
				eventName = "Bad Stay",
				eventDescription = "Too long",
				eventLocation = "City",
				eventCost = 50.0,
				eventIsBooked = false,
				checkInDate = checkIn,
				checkOutDate = badCheckOut,
				eventSource = "confirmed"
			)
		}
	}

	@Test
	fun transport_duration_and_formatting_and_invalidDates() {
		val id = UUID.randomUUID()
		val start = LocalDateTime.of(2025, 5, 1, 10, 0)
		val end = LocalDateTime.of(2025, 5, 1, 15, 30)
		val transport = Transport(
			eventId = id,
			eventName = "Train Trip",
			eventDescription = "Intercity",
			eventLocation = "Station",
			eventCost = 45.0,
			eventIsBooked = true,
			startDateTime = start,
			endDateTime = end,
			transportType = "Train",
			departureLocation = "A",
			arrivalLocation = "B",
			eventSource = "suggestion"
		)

		assertEquals(5L, transport.getDurationInHours())

		val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
		val expected = "${start.format(formatter)} - ${end.format(formatter)}"
		assertEquals(expected, transport.getFormattedDateRange())

		// invalid: start after end
		assertThrows(IllegalArgumentException::class.java) {
			Transport(
				eventId = UUID.randomUUID(),
				eventName = "Bad Trip",
				eventDescription = "Bad",
				eventLocation = "Nowhere",
				eventCost = 1.0,
				eventIsBooked = false,
				startDateTime = end,
				endDateTime = start,
				transportType = "Car",
				departureLocation = "A",
				arrivalLocation = "B",
				eventSource = "confirmed"
			)
		}
	}

	@Test
	fun activity_duration_and_formatting() {
		val id = UUID.randomUUID()
		val start = LocalDateTime.of(2025, 6, 10, 9, 0)
		val end = LocalDateTime.of(2025, 6, 10, 12, 0)
		val activity = Activity(
			eventId = id,
			eventName = "Museum Tour",
			eventDescription = "Guided tour",
			eventLocation = "Museum",
			eventCost = 20.0,
			eventIsBooked = false,
			startDateTime = start,
			endDateTime = end,
			activityType = "Sightseeing",
			requiresBooking = true,
			eventSource = "AI-suggested"
		)

		assertEquals(3L, activity.getDurationInHours())

		val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
		val expected = "${start.format(formatter)} - ${end.format(formatter)}"
		assertEquals(expected, activity.getFormattedDateRange())
	}

	@Test
	fun food_duration_and_mealType_validation() {
		val id = UUID.randomUUID()
		val start = LocalDateTime.of(2025, 7, 20, 18, 0)
		val end = LocalDateTime.of(2025, 7, 20, 19, 30)
		val meal = Food(
			eventId = id,
			eventName = "Dinner",
			eventDescription = "Group dinner",
			eventLocation = "Restaurant",
			eventCost = 60.0,
			eventIsBooked = true,
			startDateTime = start,
			endDateTime = end,
			mealType = "Dinner",
			eventSource = "suggestion"
		)

		assertEquals(1L, meal.getDurationInHours()) // Duration in hours (1.5 -> 1)
		val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
		val expected = "${start.format(formatter)} - ${end.format(formatter)}"
		assertEquals(expected, meal.getFormattedDateRange())

		// invalid meal type
		assertThrows(IllegalArgumentException::class.java) {
			Food(
				eventId = UUID.randomUUID(),
				eventName = "Weird Meal",
				eventDescription = "Bad meal type",
				eventLocation = "Nowhere",
				eventCost = 0.0,
				eventIsBooked = false,
				startDateTime = start,
				endDateTime = end,
				mealType = "Brunch",
				eventSource = "confirmed"
			)
		}
	}

	@Test
	fun event_invalidSource_throws() {
		assertThrows(IllegalArgumentException::class.java) {
			Accommodation(
				eventId = UUID.randomUUID(),
				eventName = "X",
				eventDescription = "X",
				eventLocation = "X",
				eventCost = 10.0,
				eventIsBooked = false,
				checkInDate = LocalDate.of(2025, 8, 1),
				checkOutDate = LocalDate.of(2025, 8, 2),
				eventSource = "unknown-source"
			)
		}
	}
}