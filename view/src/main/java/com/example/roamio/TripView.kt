package com.example.roamio

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Model
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class TripView(private val model: Model, private val trip: Trip) : Screen {

    private val viewModel = TripViewModel(model, trip)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        RoamioTheme {
            Scaffold(
                topBar = {
                    IconButton(onClick = {
                        model.detach(viewModel)
                        navigator.pop()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            ) { innerPadding ->
                TripScreen(
                    modifier = Modifier.padding(innerPadding),
                    viewModel = viewModel
                )
            }
        }
    }

    @Composable
    fun TripScreen(
        modifier: Modifier = Modifier,
        viewModel: TripViewModel
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF0F0F0))
                .padding(16.dp)
        ) {
            TripHeader(viewModel.trip)
            Spacer(modifier = Modifier.height(16.dp))
            DateNavigator(viewModel)
            Spacer(modifier = Modifier.height(16.dp))
            DayEvents(viewModel)
        }
    }

    @Composable
    fun TripHeader(trip: Trip) {
        val navigator = LocalNavigator.currentOrThrow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = trip.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${trip.startDate.format(DateTimeFormatter.ofPattern("MMM dd"))} - ${trip.endDate.format(DateTimeFormatter.ofPattern("MMM dd"))} • 1 room • 2 guests",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
            IconButton(onClick = { navigator.push(TripSettingsView(model, trip)) }) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings"
                )
            }
        }
    }

    @Composable
    fun DateNavigator(viewModel: TripViewModel) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.displayBackDay() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day")
            }
            Text(
                text = viewModel.displayDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { viewModel.displayNextDay() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day")
            }
        }
    }

    @Composable
    fun DayEvents(viewModel: TripViewModel) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(viewModel.dayEvents) { event ->
                EventCard(event.name, "AI Suggestion", Color.Red)
            }
        }
    }

    @Composable
    fun EventCard(eventName: String, eventType: String, color: Color) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .background(color)
                    .padding(start = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = eventName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = eventType,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}
