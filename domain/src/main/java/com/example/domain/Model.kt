package com.example.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Model class to manage a collection of events
 * Uses a map to store events by their ID for efficient lookup
 */
class Model {
    private val events: MutableMap<UUID, Event> = mutableMapOf()
    private val trips: MutableMap<Int, Trip> = mutableMapOf()

    /**
     * Add an event to the model with comprehensive validation
     * @param eventId The ID for the new event
     * @param tripId The ID of the trip to add the event to
     * @param type The type of event ("accommodation", "transport", "activity", "food")
     * @param eventSource The source of the event ("confirmed", "suggestion", "AI-suggested")
     * @param name Event name
     * @param description Event description
     * @param location Event location
     * @param cost Event cost
     * @param isBooked Whether the event is booked
     * @param additionalParams Additional parameters specific to event type
     * @throws IllegalArgumentException if validation fails
     */
    fun addEvent(
        eventId: UUID,
        tripId: Int,
        type: String,
        eventSource: String,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean = false,
        additionalParams: Map<String, Any> = emptyMap()
    ) {
        // Validate trip ID exists
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        
        // Validate event ID is not taken
        if (events.containsKey(eventId)) {
            throw IllegalArgumentException("Event with ID $eventId already exists")
        }
        
        // Validate event source
        require(eventSource in listOf("confirmed", "suggestion", "AI-suggested")) {
            "Event source must be one of: confirmed, suggestion, AI-suggested"
        }
        
        // Create event based on type
        val event = when (type.lowercase()) {
            "accommodation" -> createAccommodationEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "transport" -> createTransportEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "activity" -> createActivityEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "food" -> createFoodEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            else -> throw IllegalArgumentException("Invalid event type: $type. Must be one of: accommodation, transport, activity, food")
        }
        
        // Check for conflicts with existing events in the trip
        validateEventConflicts(event, tripId)
        
        // Add event to model
        events[eventId] = event
        
        // Add event to trip
        trip.addEvent(eventId)
    }
    
    private fun createAccommodationEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Accommodation {
        val checkInDate = params["checkInDate"] as? LocalDate 
            ?: throw IllegalArgumentException("checkInDate is required for accommodation")
        val checkOutDate = params["checkOutDate"] as? LocalDate 
            ?: throw IllegalArgumentException("checkOutDate is required for accommodation")
        val checkInTime = params["checkInTime"] as? String ?: "15:00"
        val checkOutTime = params["checkOutTime"] as? String ?: "11:00"
        
        return Accommodation(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            checkInTime = checkInTime,
            checkOutTime = checkOutTime
        )
    }
    
    private fun createTransportEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Transport {
        val startDateTime = params["startDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("startDateTime is required for transport")
        val endDateTime = params["endDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("endDateTime is required for transport")
        val transportType = params["transportType"] as? String 
            ?: throw IllegalArgumentException("transportType is required for transport")
        val departureLocation = params["departureLocation"] as? String 
            ?: throw IllegalArgumentException("departureLocation is required for transport")
        val arrivalLocation = params["arrivalLocation"] as? String 
            ?: throw IllegalArgumentException("arrivalLocation is required for transport")
        
        return Transport(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            transportType = transportType,
            departureLocation = departureLocation,
            arrivalLocation = arrivalLocation
        )
    }
    
    private fun createActivityEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Activity {
        val startDateTime = params["startDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("startDateTime is required for activity")
        val endDateTime = params["endDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("endDateTime is required for activity")
        val activityType = params["activityType"] as? String 
            ?: throw IllegalArgumentException("activityType is required for activity")
        val difficultyLevel = params["difficultyLevel"] as? String
        val maxParticipants = params["maxParticipants"] as? Int
        val requiresBooking = params["requiresBooking"] as? Boolean ?: true
        val equipmentNeeded = params["equipmentNeeded"] as? List<String> ?: emptyList()
        
        return Activity(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            activityType = activityType,
            difficultyLevel = difficultyLevel,
            maxParticipants = maxParticipants,
            requiresBooking = requiresBooking,
            equipmentNeeded = equipmentNeeded
        )
    }
    
    private fun createFoodEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Food {
        val startDateTime = params["startDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("startDateTime is required for food")
        val endDateTime = params["endDateTime"] as? LocalDateTime 
            ?: throw IllegalArgumentException("endDateTime is required for food")
        val mealType = params["mealType"] as? String 
            ?: throw IllegalArgumentException("mealType is required for food")
        
        return Food(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            mealType = mealType
        )
    }
    
    private fun validateEventConflicts(event: Event, tripId: Int) {
        val tripEvents = getEventsForTrip(tripId)
        
        when (event) {
            is Accommodation -> {
                // Check for accommodation conflicts (only one per night)
                val conflictingAccommodation = tripEvents.filterIsInstance<Accommodation>()
                    .any { existing ->
                        existing.checkInDate == event.checkInDate || 
                        existing.checkOutDate == event.checkOutDate ||
                        (existing.checkInDate.isBefore(event.checkOutDate) && existing.checkOutDate.isAfter(event.checkInDate))
                    }
                
                if (conflictingAccommodation) {
                    throw IllegalArgumentException("Accommodation conflict: Only one accommodation per night allowed")
                }
            }
            
            is Transport, is Activity, is Food -> {
                // Check for time conflicts with other timed events
                val conflictingTimedEvent = tripEvents.filter { it is Transport || it is Activity || it is Food }
                    .any { existing ->
                        val existingStart = when (existing) {
                            is Transport -> existing.startDateTime
                            is Activity -> existing.startDateTime
                            is Food -> existing.startDateTime
                            else -> return@any false
                        }
                        val existingEnd = when (existing) {
                            is Transport -> existing.endDateTime
                            is Activity -> existing.endDateTime
                            is Food -> existing.endDateTime
                            else -> return@any false
                        }
                        val eventStart = when (event) {
                            is Transport -> event.startDateTime
                            is Activity -> event.startDateTime
                            is Food -> event.startDateTime
                            else -> return@any false
                        }
                        val eventEnd = when (event) {
                            is Transport -> event.endDateTime
                            is Activity -> event.endDateTime
                            is Food -> event.endDateTime
                            else -> return@any false
                        }
                        val overlap = (eventStart.isBefore(existingEnd) && eventEnd.isAfter(existingStart))
                        overlap
                    }
                
                if (conflictingTimedEvent) {
                    throw IllegalArgumentException("Time conflict: Another event is scheduled at the same time")
                }
            }
        }
    }
    
    private fun getEventsForTrip(tripId: Int): List<Event> {
        val trip = trips[tripId] ?: return emptyList()
        return trip.events.mapNotNull { eventUuid ->
            events[eventUuid]
        }
    }
    
    
}