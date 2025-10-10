package com.example.domain

import com.sun.java.accessibility.util.EventID
import java.util.UUID

class Trip (var name :String = "Default Trip", val primaryUserId: UUID){

    var users: MutableList<UUID> = mutableListOf(primaryUserId)
    var events: MutableList<UUID>  = mutableListOf()
    var id: UUID = UUID.randomUUID()
    fun getTripName() : String {
        return this.name
    }

    fun updateTripName(newName: String): String {
        this.name = newName
        return this.name
    }

    fun addUserToTrip(userId: UUID): Boolean {
        if (this.users.contains(userId)) {
            return false
        } else {
            this.users.add(userId)
            return true
        }
    }

    fun removeUserFromTrip(userId: UUID): Boolean {
        if (this.users.contains(userId)) {
            this.users.remove(userId)
            return true
        } else {
            return false
        }
    }

    fun getUserIds(): MutableList<UUID> {
        return this.users
    }

    fun addEventToTrip(eventId: UUID): Boolean {
        if (this.events.contains(eventId)) {
            return false
        } else {
            this.events.add(eventId)
            return true
        }
    }

    fun removeEventFromTrip(eventId: UUID): Boolean {
        if (this.events.contains(eventId)) {
            this.events.remove(eventId)
            return true
        } else {
            return false
        }
    }

    fun getEventIds(): MutableList<UUID> {
        return this.events
    }
}