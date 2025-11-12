package com.example.roamio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Model
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import java.time.format.DateTimeFormatter

class TripView(private val model: Model, private val trip: Trip) : Screen {

    private val viewModel = TripViewModel(model, trip)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        var showAddEventModal by remember { mutableStateOf(false) }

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
                    viewModel = viewModel,
                    onAddEventClicked = { showAddEventModal = true }
                )
            }

            if (showAddEventModal) {
                AddEventModal(onDismiss = { showAddEventModal = false })
            }
        }
    }

    @Composable
    fun TripScreen(
        modifier: Modifier = Modifier,
        viewModel: TripViewModel,
        onAddEventClicked: () -> Unit
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF0F0F0))
                .padding(16.dp)
        ) {
            TripHeader(trip = viewModel.trip, onAddEventClicked = onAddEventClicked)
            Spacer(modifier = Modifier.height(16.dp))
            DateNavigator(viewModel)
            Spacer(modifier = Modifier.height(16.dp))
            Timeline()
        }
    }

    @Composable
    fun TripHeader(trip: Trip, onAddEventClicked: () -> Unit) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAddEventClicked) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Event"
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
    fun Timeline() {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(24) { hour ->
                HourTimeline(hour = hour)
            }
        }
    }

    @Composable
    fun HourTimeline(hour: Int) {
        Row(modifier = Modifier.height(80.dp)) {
            Text(
                text = String.format("%02d:00", hour),
                modifier = Modifier.width(70.dp).padding(end = 10.dp),
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.End,
            )
            Divider(
                color = Color.LightGray,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
            )
            // Where events will go
            Box(modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)) {
                // Events for this hour would be placed here
            }
        }
    }

    @Composable
    fun AddEventModal(onDismiss: () -> Unit) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Add Event") },
            text = {
                Column {
                    Text("Event details will go here.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    // TODO: Handle event creation
                    onDismiss()
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        )
    }
}
