package com.example.domain

import java.util.UUID

// TODO: should populate proper fields from db
class User(username : String = "username", password : String = "password") {
    val trips: MutableList<Trip> = mutableListOf()
    val id: UUID = UUID.randomUUID()

    var loggedIn: Boolean = false

    init {
        if (username == "admin" && password == "1234") {
            // TODO: remove hard-coded default trip add
            this.loggedIn = true
            createTrip()
            createTrip("Trip to MC")
            createTrip("Trip to M3")
            createTrip("Trip to DC")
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

    fun listTrips() : List<Pair<String, Trip>> {
        verifyStatus()
        val tripNames: MutableList<Pair<String, Trip>> = mutableListOf()

        for (trip in this.trips) {
            tripNames.add(Pair(trip.getTripName(), trip))
        }

        return tripNames.toList()
    }
}