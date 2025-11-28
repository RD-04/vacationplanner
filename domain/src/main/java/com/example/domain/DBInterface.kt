package com.example.domain

import java.util.UUID

class DBInterface(private val repository: Repository) {

    suspend fun signUpUser(username: String, email: String, password: String): User? {
        val user = User(username, email)
        return repository.signUpUser(username, email, password)
    }

    suspend fun signInUser(email: String, password: String): User? {
        val user = repository.getUserByEmail(email)
        return repository.signInUser(email, password)
    }

    suspend fun getUserByEmail(email: String): User? {
        return repository.getUserByEmail(email)
    }

    suspend fun getAllTrips() : MutableList<Trip>{
        return repository.getAllTrips()
    }

    suspend fun getAllEvents() : MutableList<Event> {
        return repository.getAllEvents()
    }

    // User operations
    suspend fun getUserById(userId: UUID): User? {
        return repository.getUserById(userId)
    }

    suspend fun saveUser(user: User): Boolean {
        return repository.saveUser(user)
    }

    suspend fun updateUser(user: User): Boolean {
        return repository.updateUser(user)
    }

    suspend fun deleteUser(userId: UUID): Boolean {
        return repository.deleteUser(userId)
    }

    // Trip operations
    suspend fun getTripById(tripId: UUID): Trip? {
        return repository.getTripById(tripId)
    }

    suspend fun getTripsByUserId(userId: UUID): MutableList<Trip> {
        return repository.getTripsByUserId(userId)
    }

    suspend fun saveTrip(trip: Trip): Boolean {
        return repository.saveTrip(trip)
    }

    suspend fun updateTrip(trip: Trip): Boolean {
        return repository.updateTrip(trip)
    }

    suspend fun deleteTrip(tripId: UUID): Boolean {
        return repository.deleteTrip(tripId)
    }

    suspend fun addUserToTrip(tripId: UUID, userEmail: String): Boolean {
        return repository.addUserToTrip(tripId, userEmail)
    }

    suspend fun removeUserFromTrip(tripId: UUID, userID: UUID): Boolean {
        return repository.removeUserToTrip(tripId, userID)
    }

    // Event operations
    suspend fun getEventById(eventId: UUID): Event? {
        return repository.getEventById(eventId)
    }

    suspend fun getEventsByTripId(tripId: UUID): List<Event> {
        return repository.getEventsByTripId(tripId)
    }

    suspend fun saveEvent(event: Event, tripId: UUID): Boolean {
        return repository.saveEvent(event, tripId)
    }

    suspend fun updateEvent(event: Event): Boolean {
        return repository.updateEvent(event)
    }

    suspend fun deleteEvent(eventId: UUID): Boolean {
        return repository.deleteEvent(eventId)
    }

    // Connection management
    suspend fun initialize(): Boolean {
        return repository.initialize()
    }

    suspend fun close() {
        repository.close()
    }

    // Realtime subscriptions
    suspend fun subscribeToRealtimeUpdates(listener: RealtimeListener) {
        repository.subscribeToRealtimeUpdates(listener)
    }

    suspend fun unsubscribeFromRealtimeUpdates() {
        repository.unsubscribeFromRealtimeUpdates()
    }
}