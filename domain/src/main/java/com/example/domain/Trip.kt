package com.example.domain

class Trip (val name :String = "Default Trip", val primaryUser: User){

    var users: MutableList<User> = mutableListOf(primaryUser)

    fun getTripName() : String {
        return name
    }
}