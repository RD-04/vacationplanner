package com.example.domain

import java.util.UUID

class User {
    val trips: MutableList<Trip> = mutableListOf()
    val id: String = UUID.randomUUID().toString()

    fun sayHello(): String {
        return "Hello default user!"
    }

    fun createTrip(tripName: String = "Default Trip") {
        this.trips.add(Trip(tripName, this.id))
    }

    // TODO: make dynamic based on model logic
    fun login(username : String, password : String) : Boolean {
        if (username == "admin" && password == "1234") {
            // TODO: remove hard-coded default trip add
            createTrip()
            createTrip("Trip to MC")
            createTrip("Trip to M3")
            createTrip("Trip to DC")
            return true
        } else {
            return false
        }
    }

    fun listTrips() : List<String> {
        val tripNames: MutableList<String> = mutableListOf()

        for (trip in this.trips) {
            tripNames.add(trip.getTripName())
        }

        return tripNames.toList()
    }
}