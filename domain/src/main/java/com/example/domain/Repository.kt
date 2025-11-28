package com.example.domain

import java.util.UUID

interface Repository {
    // User operations
    suspend fun signUpUser(username: String, email: String, password: String): User?

    suspend fun signInUser(email: String, password: String): User?

    suspend fun getUserByEmail(email: String): User?

    suspend fun getAllTrips() : MutableList<Trip>

    suspend fun getAllEvents() : MutableList<Event>

    suspend fun getUserById(userId: UUID): User?
    suspend fun saveUser(user: User): Boolean
    suspend fun updateUser(user: User): Boolean
    suspend fun deleteUser(userId: UUID): Boolean

    // Trip operations
    suspend fun getTripById(tripId: UUID): Trip?
    suspend fun getTripsByUserId(userId: UUID): MutableList<Trip>
    suspend fun saveTrip(trip: Trip): Boolean
    suspend fun updateTrip(trip: Trip): Boolean
    suspend fun deleteTrip(tripId: UUID): Boolean
    suspend fun addUserToTrip(tripId: UUID, userEmail: String): Boolean
    suspend fun removeUserToTrip(tripId: UUID, userId: UUID): Boolean
    // Event operations
    suspend fun getEventById(eventId: UUID): Event?
    suspend fun getEventsByTripId(tripId: UUID): List<Event>
    suspend fun saveEvent(event: Event, tripId: UUID): Boolean
    suspend fun updateEvent(event: Event): Boolean
    suspend fun deleteEvent(eventId: UUID): Boolean

    // Connection management
    suspend fun initialize(): Boolean
    suspend fun close()

    // Realtime subscriptions
    /**
     * Subscribe to realtime updates for all tables.
     * @param listener The listener to receive update callbacks
     */
    suspend fun subscribeToRealtimeUpdates(listener: RealtimeListener)

    /**
     * Unsubscribe from all realtime updates.
     */
    suspend fun unsubscribeFromRealtimeUpdates()
}