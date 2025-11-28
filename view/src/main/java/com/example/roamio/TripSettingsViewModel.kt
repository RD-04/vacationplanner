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
import com.example.domain.TripPropertyBudget
import com.example.domain.TripPropertyIntensity
import com.example.roamio.ui.theme.RoamioTheme
import java.util.UUID

class TripSettingsViewModel (val model: Model, val trip: Trip) : Subscriber() {
    val tripId: UUID = trip.id
    var name by mutableStateOf(trip.name)
    var memberIDs = mutableStateListOf<UUID>().apply {
        addAll(trip.getUserIds())
    }

    var origin by mutableStateOf(trip.tripProperties.origin)
    var destination by mutableStateOf(trip.tripProperties.destination)

    var startDate by mutableStateOf(trip.startDate)
    var endDate by mutableStateOf(trip.endDate)

    var budget by mutableStateOf(trip.tripProperties.budget)
    var intensity by mutableStateOf(trip.tripProperties.intensity)

    fun updateBudgetLocal(newBudget: TripPropertyBudget) {
        budget = newBudget
        try {
            val t = model.trips[tripId]
            if (t != null) {
                t.tripProperties.budget = newBudget
                model.notifySubscribers()
            }
        } catch (e: Exception) {
        }
    }

    suspend fun getMembers(): List< Pair<UUID, String>> {
        var members = mutableStateListOf<Pair<UUID, String>>()
        for (id in memberIDs) {
            val user = model.getUserByID(id)
            if (user != null) {
                members.add(Pair(user.id,user.name))
            }
        }
        return members
    }


    fun updateIntensityLocal(newIntensity: TripPropertyIntensity) {
        intensity = newIntensity
        try {
            val t = model.trips[tripId]
            if (t != null) {
                t.tripProperties.intensity = newIntensity
                model.notifySubscribers()
            }
        } catch (e: Exception) {
        }
    }

    // make longer from end as temp solution. todo: extend arbitrary date modification
    fun increaseTripLength() {
        model.increaseTripLength(tripId)
    }

    override fun update() {
        val trip = model.getTrip(tripId)

        name = trip?.name ?: name
        // update existing snapshot list to trigger Compose recomposition
        memberIDs.clear()
        memberIDs.addAll(trip?.getUserIds() ?: emptyList())

        origin = trip?.tripProperties?.origin ?: origin
        destination = trip?.tripProperties?.destination ?: destination

        startDate = trip?.startDate ?: startDate
        endDate = trip?.endDate ?: endDate

        budget = trip?.tripProperties?.budget ?: budget
        intensity = trip?.tripProperties?.intensity ?: intensity
    }
}



