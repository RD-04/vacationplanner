package com.example.domain

import java.util.UUID

// TODO: should populate proper fields from db
class User(user_id: UUID, username: String, email: String) {
    var trips: MutableList<Trip> = mutableListOf()
    lateinit var id: UUID
    var name = "Default User"
    var email: String = "Default Email"

    var loggedIn: Boolean = true

    init {
        id = user_id
        name = username
        this.email = email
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
        trips.remove(trip)
    }

    fun listTrips() : MutableList<Trip> {
        verifyStatus()
        return this.trips
    }
}