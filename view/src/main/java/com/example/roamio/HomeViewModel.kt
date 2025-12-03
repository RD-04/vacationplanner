package com.example.roamio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Model
import com.example.domain.Subscriber
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import java.util.UUID
import kotlin.Pair
import kotlin.String
import kotlin.collections.List
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class HomeViewModel (val model: Model) : Subscriber() {

    var name by mutableStateOf(model.user.name)
    var trips by mutableStateOf(model.listUserTrips())

    fun getUserId(): UUID {
        return model.user.id
    }

    suspend fun createTrip() {
        model.createTrip()
    }

    fun getUserTrips(): MutableList<Trip> {
        trips = model.listUserTrips()
        return trips
    }

    override fun update() {
        trips = model.listUserTrips()
        name = model.user.name
    }
}