package com.example.domain

class Trip (var name :String = "Default Trip", val primaryUserId: String){

    var users: MutableList<String> = mutableListOf(primaryUserId)

    fun getTripName() : String {
        return this.name
    }

    fun updateTripName(newName: String): String {
        this.name = newName
        return this.name
    }

    fun addUser(userId: String): Boolean {
        if (this.users.contains(userId)) {
            return false
        } else {
            this.users.add(userId)
            return true
        }
    }

    fun removeUser(userId: String): Boolean {
        if (this.users.contains(userId)) {
            this.users.remove(userId)
            return true
        } else {
            return false
        }
    }
}