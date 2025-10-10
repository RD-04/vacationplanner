package com.example.domain

class User {
    val trips: MutableList<Trip> = mutableListOf()

    fun sayHello(): String {
        return "Hello default user!"
    }

    fun createTrip(tripName: String = "Default Trip") {
        trips.add(Trip(tripName, this))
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

        for (trip in trips) {
            tripNames.add(trip.getTripName())
        }

        return tripNames.toList()
    }
}