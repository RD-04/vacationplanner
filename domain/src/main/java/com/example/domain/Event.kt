package com.example.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID


abstract class Event(
    val id: UUID,
    val name: String,
    val description: String,
    val location: String,
    val cost: Double,
    val isBooked: Boolean = false,
    val eventSource: String
) {
    init {
        require(name.isNotBlank()) { "Event name cannot be blank" }
        require(description.isNotBlank()) { "Event description cannot be blank" }
        require(location.isNotBlank()) { "Event location cannot be blank" }
        require(cost >= 0) { "Event cost cannot be negative" }
        require(cost <= 999999.99) { "Event cost cannot exceed 999,999.99" }
        require(eventSource in listOf("confirmed", "suggestion", "AI-suggested")) { 
            "Event source must be one of: confirmed, suggestion, AI-suggested" 
        }
    }
    
    /**
     * Get formatted date range string - to be implemented by subclasses
     */
    abstract fun getFormattedDateRange(): String
}



/**
 * Accommodation event subclass - one night only
 */
data class Accommodation(
    val eventId: UUID,
    val eventName: String,
    val eventDescription: String,
    val eventLocation: String,
    val eventCost: Double,
    val eventIsBooked: Boolean = false,
    val eventSource: String,
    val checkInDate: LocalDate,
    val checkOutDate: LocalDate,
    val checkInTime: String = "15:00",
    val checkOutTime: String = "11:00"
) : Event(
    id = eventId,
    name = eventName,
    description = eventDescription,
    location = eventLocation,
    cost = eventCost,
    isBooked = eventIsBooked,
    eventSource = eventSource
) {
    init {
        require(checkInDate.isBefore(checkOutDate)) { "Check-in date must be before check-out date" }
        require(java.time.temporal.ChronoUnit.DAYS.between(checkInDate, checkOutDate) == 1L) { 
            "Accommodation must be for exactly one night" 
        }
        require(checkInDate.isAfter(LocalDate.of(1900, 1, 1))) { 
            "Check-in date must be after January 1, 1900" 
        }
        require(checkOutDate.isBefore(LocalDate.of(2100, 12, 31))) { 
            "Check-out date must be before December 31, 2100" 
        }
    }
    
    override fun getFormattedDateRange(): String {
        val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
        return "${checkInDate.format(formatter)} - ${checkOutDate.format(formatter)}"
    }
}

/**
 * Transport event subclass
 */
data class Transport(
    val eventId: UUID,
    val eventName: String,
    val eventDescription: String,
    val eventLocation: String,
    val eventCost: Double,
    val eventIsBooked: Boolean = false,
    val eventSource: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val transportType: String, // Flight, Train, Bus, Car, etc.
    val departureLocation: String,
    val arrivalLocation: String
) : Event(
    id = eventId,
    name = eventName,
    description = eventDescription,
    location = eventLocation,
    cost = eventCost,
    isBooked = eventIsBooked,
    eventSource = eventSource
) {
    init {
        require(startDateTime.isBefore(endDateTime)) { "Start date must be before end date" }
        require(startDateTime.isAfter(LocalDateTime.of(1900, 1, 1, 0, 0))) { 
            "Start date must be after January 1, 1900" 
        }
        require(endDateTime.isBefore(LocalDateTime.of(2100, 12, 31, 23, 59))) { 
            "End date must be before December 31, 2100" 
        }
        require(transportType.isNotBlank()) { "Transport type cannot be blank" }
        require(departureLocation.isNotBlank()) { "Departure location cannot be blank" }
        require(arrivalLocation.isNotBlank()) { "Arrival location cannot be blank" }
    }
    
    /**
     * Get the duration of the transport in hours
     */
    fun getDurationInHours(): Long {
        return java.time.Duration.between(startDateTime, endDateTime).toHours()
    }
    
    override fun getFormattedDateRange(): String {
        val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
        return "${startDateTime.format(formatter)} - ${endDateTime.format(formatter)}"
    }
}

/**
 * Activity event subclass
 */
data class Activity(
    val eventId: UUID,
    val eventName: String,
    val eventDescription: String,
    val eventLocation: String,
    val eventCost: Double,
    val eventIsBooked: Boolean = false,
    val eventSource: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val activityType: String, // Sightseeing, Adventure, Cultural, etc.
    val difficultyLevel: String? = null, // Easy, Medium, Hard
    val maxParticipants: Int? = null,
    val requiresBooking: Boolean = true,
    val equipmentNeeded: List<String> = emptyList()
) : Event(
    id = eventId,
    name = eventName,
    description = eventDescription,
    location = eventLocation,
    cost = eventCost,
    isBooked = eventIsBooked,
    eventSource = eventSource
) {
    init {
        require(startDateTime.isBefore(endDateTime)) { "Start date must be before end date" }
        require(startDateTime.isAfter(LocalDateTime.of(1900, 1, 1, 0, 0))) { 
            "Start date must be after January 1, 1900" 
        }
        require(endDateTime.isBefore(LocalDateTime.of(2100, 12, 31, 23, 59))) { 
            "End date must be before December 31, 2100" 
        }
        require(activityType.isNotBlank()) { "Activity type cannot be blank" }
        difficultyLevel?.let { 
            require(it in listOf("Easy", "Medium", "Hard")) { 
                "Difficulty level must be Easy, Medium, or Hard" 
            }
        }
        maxParticipants?.let { 
            require(it > 0) { "Max participants must be positive" }
        }
    }
    
    /**
     * Get the duration of the activity in hours
     */
    fun getDurationInHours(): Long {
        return java.time.Duration.between(startDateTime, endDateTime).toHours()
    }
    
    override fun getFormattedDateRange(): String {
        val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
        return "${startDateTime.format(formatter)} - ${endDateTime.format(formatter)}"
    }
}

/**
 * Food event subclass
 */
data class Food(
    val eventId: UUID,
    val eventName: String,
    val eventDescription: String,
    val eventLocation: String,
    val eventCost: Double,
    val eventIsBooked: Boolean = false,
    val eventSource: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val mealType: String // Breakfast, Lunch, Dinner, Snack
) : Event(
    id = eventId,
    name = eventName,
    description = eventDescription,
    location = eventLocation,
    cost = eventCost,
    isBooked = eventIsBooked,
    eventSource = eventSource
) {
    init {
        require(startDateTime.isBefore(endDateTime)) { "Start date must be before end date" }
        require(startDateTime.isAfter(LocalDateTime.of(1900, 1, 1, 0, 0))) { 
            "Start date must be after January 1, 1900" 
        }
        require(endDateTime.isBefore(LocalDateTime.of(2100, 12, 31, 23, 59))) { 
            "End date must be before December 31, 2100" 
        }
        require(mealType in listOf("Breakfast", "Lunch", "Dinner", "Snack")) {
            "Meal type must be Breakfast, Lunch, Dinner, or Snack" 
        }
    }
    
    /**
     * Get the duration of the meal in hours
     */
    fun getDurationInHours(): Long {
        return java.time.Duration.between(startDateTime, endDateTime).toHours()
    }
    
    override fun getFormattedDateRange(): String {
        val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
        return "${startDateTime.format(formatter)} - ${endDateTime.format(formatter)}"
    }
}