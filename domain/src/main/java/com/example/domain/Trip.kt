package com.example.domain

class Trip (val name :String = "Default Trip", val primaryUser: User){

    fun getTripName() : String {
        return name
    }
}