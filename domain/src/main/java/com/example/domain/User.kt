package com.example.domain

import java.util.UUID

// TODO: should populate proper fields from db
class User(username: String, email: String) {
    var trips: MutableList<Trip> = mutableListOf()
    var id: UUID = UUID.randomUUID()
    var name = "Default User"
    var email: String = "Default Email"

    var loggedIn: Boolean = true

    init {
        name = username
        this.email = email
    }

    constructor(user_id: UUID, username: String, email: String): this(username, email) {
        this.id = user_id
    }

    private fun verifyStatus() {
        if (!this.loggedIn) {
            throw Exception("User not logged in")
        }
    }

    fun sayHello(): String {
        verifyStatus()
        return "Hello default user!"
    }

    fun createTrip(tripName: String = "Default Trip") {
        verifyStatus()
        this.trips.add(Trip(tripName, this.id))
    }

    fun logout() {
        verifyStatus()
        this.loggedIn = false
    }

    fun addTrip(trip: Trip) {
        trips.add(trip)
    }

    fun removeTrip(trip: Trip) {
        trips.removeAll { it.id == trip.id }
    }

    fun listTrips() : MutableList<Trip> {
        verifyStatus()
        return this.trips
    }
}