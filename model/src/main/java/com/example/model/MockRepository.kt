package com.example.model

import com.example.domain.Event
import com.example.domain.Repository
import com.example.domain.Trip
import com.example.domain.User
import java.util.UUID

/**
 * Mock repository implementation for testing and development.
 * Stores data in-memory using mutable maps.
 */
class MockRepository : Repository {


    private val users: MutableMap<UUID, User> = mutableMapOf()
    private val trips: MutableMap<UUID, Trip> = mutableMapOf()
    private val events: MutableMap<UUID, Event> = mutableMapOf()
    private val userTrips: MutableMap<UUID, MutableList<UUID>> = mutableMapOf()
    private val tripEvents: MutableMap<UUID, MutableList<UUID>> = mutableMapOf()
    private val usersByUsername: MutableMap<String, UUID> = mutableMapOf()
    
    private var isInitialized = false
    
    override suspend fun initialize(): Boolean {
        isInitialized = true
        return true
    }

    override suspend fun getUserByEmail(email: String): User? {
        TODO("Not yet implemented")
    }

    override suspend fun signUpUser(email: String, password: String): User? {
        TODO("Not yet implemented")
    }

    override suspend fun signInUser(email: String, password: String): User? {
        TODO("Not yet implemented")
    }
    
    override suspend fun close() {
        users.clear()
        trips.clear()
        events.clear()
        userTrips.clear()
        tripEvents.clear()
        usersByUsername.clear()
        isInitialized = false
    }
    
    // User operations
    override suspend fun getUserById(userId: UUID): User? {
        requireInitialized()
        return users[userId]
    }
    
    override suspend fun saveUser(user: User): Boolean {
        requireInitialized()
        users[user.id] = user
        // Note: In a real implementation, we'd need to extract username from User
        // For now, this is a placeholder - you may need to adjust based on User class structure
        return true
    }
    
    override suspend fun updateUser(user: User): Boolean {
        requireInitialized()
        if (users.containsKey(user.id)) {
            users[user.id] = user
            return true
        }
        return false
    }
    
    override suspend fun deleteUser(userId: UUID): Boolean {
        requireInitialized()
        val user = users.remove(userId) ?: return false
        
        // Remove user from username mapping
        usersByUsername.entries.removeIf { it.value == userId }
        
        // Remove user's trips
        userTrips.remove(userId)?.forEach { tripId ->
            trips.remove(tripId)
            // Remove events associated with deleted trips
            tripEvents.remove(tripId)?.forEach { eventId ->
                events.remove(eventId)
            }
            tripEvents.remove(tripId)
        }
        userTrips.remove(userId)
        
        return true
    }
    
    // Trip operations
    override suspend fun getTripById(tripId: UUID): Trip? {
        requireInitialized()
        return trips[tripId]
    }
    
    override suspend fun getTripsByUserId(userId: UUID): MutableList<Trip> {
        requireInitialized()
        val tripIds = userTrips[userId] ?: return mutableListOf()
        return tripIds.mapNotNull { trips[it] } as MutableList<Trip>
    }
    
    override suspend fun saveTrip(trip: Trip): Boolean {
        requireInitialized()
        trips[trip.id] = trip
        
        // Associate trip with primary user
        val userId = trip.primaryUserId
        if (!userTrips.containsKey(userId)) {
            userTrips[userId] = mutableListOf()
        }
        userTrips[userId]?.add(trip.id)
        
        // Associate trip with all users in the trip
        trip.users.forEach { userId ->
            if (!userTrips.containsKey(userId)) {
                userTrips[userId] = mutableListOf()
            }
            if (!userTrips[userId]!!.contains(trip.id)) {
                userTrips[userId]?.add(trip.id)
            }
        }
        
        // Initialize trip events list
        if (!tripEvents.containsKey(trip.id)) {
            tripEvents[trip.id] = mutableListOf()
        }
        
        return true
    }
    
    override suspend fun updateTrip(trip: Trip): Boolean {
        requireInitialized()
        if (trips.containsKey(trip.id)) {
            trips[trip.id] = trip
            
            // Update user associations
            trip.users.forEach { userId ->
                if (!userTrips.containsKey(userId)) {
                    userTrips[userId] = mutableListOf()
                }
                if (!userTrips[userId]!!.contains(trip.id)) {
                    userTrips[userId]?.add(trip.id)
                }
            }
            
            return true
        }
        return false
    }
    
    override suspend fun deleteTrip(tripId: UUID): Boolean {
        requireInitialized()
        val trip = trips.remove(tripId) ?: return false
        
        // Remove trip from all user associations
        userTrips.values.forEach { tripList ->
            tripList.remove(tripId)
        }
        
        // Remove events associated with this trip
        tripEvents.remove(tripId)?.forEach { eventId ->
            events.remove(eventId)
        }
        tripEvents.remove(tripId)
        
        return true
    }
    
    // Event operations
    override suspend fun getEventById(eventId: UUID): Event? {
        requireInitialized()
        return events[eventId]
    }
    
    override suspend fun getEventsByTripId(tripId: UUID): List<Event> {
        requireInitialized()
        val eventIds = tripEvents[tripId] ?: return emptyList()
        return eventIds.mapNotNull { events[it] }
    }
    
    override suspend fun saveEvent(event: Event, tripId: UUID): Boolean {
        requireInitialized()
        events[event.id] = event
        // Note: Event-trip association is now via event.trip_id in the schema
        return true
    }
    
    override suspend fun updateEvent(event: Event): Boolean {
        requireInitialized()
        if (events.containsKey(event.id)) {
            events[event.id] = event
            return true
        }
        return false
    }
    
    override suspend fun deleteEvent(eventId: UUID): Boolean {
        requireInitialized()
        val event = events.remove(eventId) ?: return false
        
        // Remove event from all trip associations
        tripEvents.values.forEach { eventList ->
            eventList.remove(eventId)
        }
        
        return true
    }
    
    /**
     * Helper method to associate an event with a trip.
     * This should be called when an event is added to a trip's day plan.
     */
    suspend fun associateEventWithTrip(tripId: UUID, eventId: UUID) {
        requireInitialized()
        if (!tripEvents.containsKey(tripId)) {
            tripEvents[tripId] = mutableListOf()
        }
        if (!tripEvents[tripId]!!.contains(eventId)) {
            tripEvents[tripId]?.add(eventId)
        }
    }
    
    /**
     * Helper method to disassociate an event from a trip.
     * This should be called when an event is removed from a trip's day plan.
     */
    suspend fun disassociateEventFromTrip(tripId: UUID, eventId: UUID) {
        requireInitialized()
        tripEvents[tripId]?.remove(eventId)
    }
    
    private fun requireInitialized() {
        if (!isInitialized) {
            throw IllegalStateException("Mock repository not initialized. Call initialize() first.")
        }
    }
    
    /**
     * Clear all data (useful for testing).
     */
    fun clearAll() {
        users.clear()
        trips.clear()
        events.clear()
        userTrips.clear()
        tripEvents.clear()
        usersByUsername.clear()
    }
}

