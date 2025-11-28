package com.example.model

import kotlinx.serialization.Serializable

// User DTO
@Serializable
data class UserDTO(
    val user_id: String,
    val name: String,
    val email: String
)

data class TripUpdateDTO (
    val trip: TripDTO,
    val user_trips: List<UserTripDTO>
)

// Trip DTO
@Serializable
data class TripDTO(
    val trip_id: String,
    val price: Double,
    val name: String,
    val start_date: String, // ISO date string
    val end_date: String, // ISO date string
    val origin: String,
    val destination: String
)

// UserTrip junction DTO (composite primary key)
@Serializable
data class UserTripDTO(
    val user_id: String,
    val trip_id: String,
    val role: String? = "member"
)

// Event base DTO
@Serializable
data class EventDTO(
    val event_id: String,
    val name: String,
    val description: String,
    val location: String,
    val cost: Double,
    val is_booked: Boolean,
    val source: String,
    val event_type: String,
    val trip_id: String
)

// AccommodationEvent DTO (event_id is primary key, no dates stored here)
@Serializable
data class AccommodationEventDTO(
    val event_id: String,
    val check_in_time: String,
    val check_out_time: String,
    val check_in_date: String,
    val check_out_date: String
)

// TransportEvent DTO (event_id is primary key)
@Serializable
data class TransportEventDTO(
    val event_id: String,
    val start_date_time: String, // ISO datetime string
    val end_date_time: String, // ISO datetime string
    val transport_type: String,
    val departure_location: String,
    val arrival_location: String
)

// ActivityEvent DTO (event_id is primary key)
@Serializable
data class ActivityEventDTO(
    val event_id: String,
    val start_date_time: String, // ISO datetime string
    val end_date_time: String, // ISO datetime string
    val activity_type: String,
    val requires_booking: Boolean
)

// ActivityParticipant DTO (composite primary key)
@Serializable
data class ActivityParticipantDTO(
    val activity_id: String,
    val user_id: String
)

// FoodEvent DTO (event_id is primary key)
@Serializable
data class FoodEventDTO(
    val event_id: String,
    val start_date_time: String, // ISO datetime string
    val end_date_time: String, // ISO datetime string
    val meal_type: String
)
