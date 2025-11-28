package com.example.model

import com.example.domain.ChangeType
import com.example.domain.Event
import com.example.domain.RealtimeListener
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
    private val usersByEmail: MutableMap<String, UUID> = mutableMapOf()
    private val userPasswords: MutableMap<UUID, String> = mutableMapOf()
    
    private var isInitialized = false
    private var realtimeListener: RealtimeListener? = null
    
    override suspend fun initialize(): Boolean {
        isInitialized = true
        return true
    }

    override suspend fun getUserByEmail(email: String): User? {
        requireInitialized()
        val userId = usersByEmail[email] ?: return null
        return users[userId]
    }

    override suspend fun signUpUser(username: String, email: String, password: String): User? {
        requireInitialized()
        // Check if user already exists
        if (usersByEmail.containsKey(email)) {
            return null
        }
        
        // Create new user (email is passed as username to User constructor)
        val user = User(email, email) // Using email as both username and email
        val userId = user.id
        user.name = "User ${email.split("@")[0]}" // Dummy name from email
        users[userId] = user
        usersByEmail[email] = userId
        userPasswords[userId] = password
        user.loggedIn = true
        
        return user
    }

    override suspend fun signInUser(email: String, password: String): User? {
        requireInitialized()
        val userId = usersByEmail[email] ?: return null
        
        // Check password
        if (userPasswords[userId] != password) {
            return null
        }
        
        val user = users[userId] ?: return null
        user.loggedIn = true
        return user
    }

    override suspend fun getAllTrips() : MutableList<Trip>{
        TODO("Not done yet")
    }

    override suspend fun getAllEvents() : MutableList<Event> {
        TODO("Not done yet")
    }
    
    override suspend fun close() {
        users.clear()
        trips.clear()
        events.clear()
        userTrips.clear()
        tripEvents.clear()
        usersByEmail.clear()
        userPasswords.clear()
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
        // Track user by email if email is available
        if (user.email.isNotBlank() && user.email != "Default Email") {
            usersByEmail[user.email] = user.id
        }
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
        
        // Remove user from email mapping
        usersByEmail.entries.removeIf { it.value == userId }
        userPasswords.remove(userId)
        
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

    override suspend fun addUserToTrip(tripId: UUID, userEmail: String): Boolean {
        // TODO: Does this work? No tests for it if so

        return if (userTrips[tripId] != null) {
            userTrips[tripId]!!.add(UUID.randomUUID())
            true
        } else {
            false
        }

    }

    override suspend fun removeUserToTrip(tripId: UUID, userId: UUID): Boolean {
        // TODO: Does this work? No tests for it if so

        return if (userTrips[tripId] != null) {
            userTrips[tripId]!!.remove(UUID.randomUUID())
            true
        } else {
            false
        }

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
        // Associate event with trip
        if (!tripEvents.containsKey(tripId)) {
            tripEvents[tripId] = mutableListOf()
        }
        if (!tripEvents[tripId]!!.contains(event.id)) {
            tripEvents[tripId]?.add(event.id)
        }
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
        usersByEmail.clear()
        userPasswords.clear()
    }
    
    // Realtime subscriptions
    override suspend fun subscribeToRealtimeUpdates(listener: RealtimeListener) {
        requireInitialized()
        realtimeListener = listener
    }
    
    override suspend fun unsubscribeFromRealtimeUpdates() {
        realtimeListener = null
    }
    
    // Helper methods for testing - manually trigger realtime callbacks
    /**
     * Manually trigger a trip update callback for testing purposes.
     */
    fun triggerTripUpdate(trip: Trip, changeType: ChangeType) {
        realtimeListener?.onTripChanged(changeType, trip)
    }
    
    /**
     * Manually trigger an event update callback for testing purposes.
     */
    fun triggerEventUpdate(event: Event, changeType: ChangeType) {
        realtimeListener?.onEventChanged(changeType, event)
    }
    
    /**
     * Manually trigger a user update callback for testing purposes.
     */
    fun triggerUserUpdate(user: User, changeType: ChangeType) {
        realtimeListener?.onUserChanged(changeType, user)
    }
}

