package com.example.domain

class Trip (val name :String = "Default Trip", val primaryUserId: String){

    var users: MutableList<String> = mutableListOf(primaryUserId)

    fun getTripName() : String {
        return name
    }
}