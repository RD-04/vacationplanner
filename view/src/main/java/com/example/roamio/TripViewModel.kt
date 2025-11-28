package com.example.roamio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
//import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Model
import com.example.domain.Subscriber
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import java.util.UUID

class TripViewModel (val model: Model, tripInput: Trip) : Subscriber() {
    var trip by mutableStateOf(tripInput)

    var displayDate by mutableStateOf(trip.startDate)

    var dayEvents by mutableStateOf(model.getDayEvents(trip, displayDate))

    fun isAiEnabled(): Boolean {
        return model.isAiEnabled
    }
    suspend fun getAiSuggestion() : Boolean {
        return model.suggestAIEvent(trip.id, displayDate)
    }

    fun displayNextDay() {
        val tmp = displayDate.plusDays(1)
        if (trip.endDate.equals(tmp) || trip.endDate.isAfter(tmp)) {
            displayDate = tmp
            dayEvents = model.getDayEvents(trip, displayDate)
        }
    }

    fun displayBackDay() {
        val tmp = displayDate.minusDays(1)
        if (!tmp.isBefore(trip.startDate)) {
            displayDate = tmp
            dayEvents = model.getDayEvents(trip, displayDate)
        }
    }

    suspend fun addEvent(
        type: String,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean = false,
        additionalParams: Map<String, Any>
    ) {
        model.addEvent(
            eventId = UUID.randomUUID(),
            tripId = trip.id,
            type = type,
            eventSource = "confirmed",
            name = name,
            description = description,
            location = location,
            cost = cost,
            isBooked = isBooked,
            date = displayDate,
            additionalParams = additionalParams
        )
    }

    fun deleteEvent(eventId: UUID) {
        model.deleteEvent(trip.id, eventId, displayDate)
    }

    fun modifyEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean = false,
        additionalParams: Map<String, Any>
    ) {
        model.modifyEvent(
            trip.id,
            eventId,
            name,
            description,
            location,
            cost,
            isBooked,
            "confirmed",
            additionalParams
        )

        // If the modified event is an accommodation, ensure the trip's dayPlans reflect the new date range
        val modified = model.getEvent(eventId)
        if (modified is com.example.domain.Accommodation) {
            // remove references from all days
            val toRemove = trip.dayPlans.keys.toList()
            for (d in toRemove) {
                trip.removeEventFromTrip(eventId, d)
            }

            // attach to each day in the new range (inclusive)
            var d = modified.checkInDate
            while (!d.isAfter(modified.checkOutDate)) {
                trip.addEventToTrip(eventId, d)
                d = d.plusDays(1)
            }
        }

        // Notify subscribers so views update
        model.notifySubscribers()
    }

    override fun update() {
        trip = model.getTrip(trip.id) ?: trip
        dayEvents = model.getDayEvents(trip, displayDate)
        // todo: deal with edge case where display date is no longer valid after update
    }
}
