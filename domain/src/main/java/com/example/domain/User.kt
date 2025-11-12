package com.example.domain

import java.util.UUID

// TODO: should populate proper fields from db
class User(username : String = "username", password : String = "password") {
    val trips: MutableList<Trip> = mutableListOf()
    val id: UUID = UUID.randomUUID()
    var name = "Default User" // todo: populate from db

    var loggedIn: Boolean = false

    init {
        if (username == "admin" && password == "1234") {
            // TODO: remove hard-coded default trip add
            this.loggedIn = true
        }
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

    fun listTrips() : List<Trip> {
        verifyStatus()

        return trips.toList()
    }
}