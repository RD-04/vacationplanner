package com.example.domain

import java.util.UUID
import java.time.LocalDate
import javax.print.attribute.standard.Destination
import kotlin.sequences.generateSequence

enum class TripPropertyIntensity {
    LOW,
    MEDIUM,
    HIGH
}

enum class TripPropertyBudget {
    CHEAP,
    MODERATE,
    EXPENSIVE
}

// TODO: Reconcile Sharang and Rushil changes to this data class
data class TripProperties (
    var price: Double = 0.0,
    var origin: String = "Toronto, CA",
    var destination: String = "Waterloo, CA",
    var intensity: TripPropertyIntensity = TripPropertyIntensity.MEDIUM,
    var budget: TripPropertyBudget = TripPropertyBudget.MODERATE,
    ){
}

class DayPlan (val date: LocalDate){
    var events: MutableList<UUID> = mutableListOf();

    fun addEvent(eventId: UUID): Boolean {
        if (this.events.contains(eventId)) {
            return false
        } else {
            this.events.add(eventId)
            return true
        }
    }

    fun removeEvent(eventId: UUID): Boolean {
        if (this.events.contains(eventId)) {
            events.remove(eventId)
            return true
        } else {
            return false
        }
    }
};

class Trip (
    var name :String = "Default Trip",
    val primaryUserId: UUID,
    startDate: LocalDate = LocalDate.now(),
    endDate : LocalDate = LocalDate.now(),
    var tripProperties: TripProperties = TripProperties()){

    init {
        require(startDate.isBefore(endDate) || startDate.isEqual(endDate))
    }

    var startDate: LocalDate = startDate
        private set

    var endDate: LocalDate = endDate
        private set

    var users: MutableList<UUID> = mutableListOf(primaryUserId)

    // stores the events per day
    val dayPlans: MutableMap<LocalDate, DayPlan> = generateSequence(startDate) { date ->
            val next = date.plusDays(1)
            if (!next.isAfter(endDate)) next else null
        }.associateWith { date -> DayPlan(date) }.toMutableMap()

    var id: UUID = UUID.randomUUID()

    fun updateTripBudget(budget: TripPropertyBudget) {
        tripProperties.budget = budget;
    }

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

    fun addEventToTrip(eventId: UUID, date: LocalDate): Boolean {
        if (!dayPlans.containsKey(date)) {
            return false
        } else {
            return dayPlans[date]!!.addEvent(eventId)
        }
    }

    fun removeEventFromTrip(eventId: UUID, date: LocalDate): Boolean {
        if (dayPlans.containsKey(date)) {
            return dayPlans[date]!!.removeEvent(eventId)
        } else {
            return false
        }
    }

    fun removeEventFromAllDays(eventId: UUID) {
        dayPlans.values.forEach { dayPlan ->
            dayPlan.removeEvent(eventId)
        }
    }

    fun getEventIds(): MutableList<UUID> {
        return dayPlans.values.flatMap { it.events }.toMutableList()
    }

    fun getEventIdsByDay(date: LocalDate): MutableList<UUID> {
        return dayPlans[date]?.events ?: mutableListOf()
    }

    fun containsEvent(eventId: UUID): Boolean {
        val allEvents = getEventIds()
        return allEvents.contains(eventId)
    }

    // NOTE: model is responsible for deleting Event globally
    // Trip only changes what Events are associated with it
    fun updateDates(newStart: LocalDate, newEnd: LocalDate) : Boolean {
        require(!newEnd.isBefore(newStart)) { "End date cannot be before start date" }
        startDate = newStart
        endDate = newEnd

        // add new dates that weren't there before
        generateSequence(startDate) { d ->
            val next = d.plusDays(1)
            if (!next.isAfter(endDate)) next else null
        }.forEach { date ->
            dayPlans.getOrPut(date) { DayPlan(date) }
        }

        // delete dates that no longer exist in map
        val dateSet: Set<LocalDate> = generateSequence(startDate) { date ->
            val next = date.plusDays(1)
            if (!next.isAfter(endDate)) next else null
        }.toSet()

        val iterator = dayPlans.entries.iterator()
        while (iterator.hasNext()) {
            val (date, dayPlan) = iterator.next()

            if (date !in dateSet) {
                for (event in dayPlan.events.toList()) {
                    if (!removeEventFromTrip(event, date)) return false
                }

                // Remove the entry if the date is not in the set
                iterator.remove()
            }
        }

        return true
    }

    fun clearTrip() : Boolean {
        val iterator = dayPlans.entries.iterator()
        while (iterator.hasNext()) {
            val (date, dayPlan) = iterator.next()

            for (event in dayPlan.events.toList()) {
                if (!removeEventFromTrip(event, date)) return false
            }

            // Remove the entry if the date is not in the set
            iterator.remove()
        }

        updateDates(LocalDate.now(), LocalDate.now())
        return true
    }
}