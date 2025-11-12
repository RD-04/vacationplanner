package com.example.roamio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import java.time.LocalDate
import java.time.LocalDateTime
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
                AddEventModal(
                    onDismiss = { showAddEventModal = false },
                    viewModel = viewModel
                )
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
    fun AddEventModal(onDismiss: () -> Unit, viewModel: TripViewModel) {
        var eventType by remember { mutableStateOf("Activity") }
        var eventName by remember { mutableStateOf("") }
        var eventDescription by remember { mutableStateOf("") }
        var eventLocation by remember { mutableStateOf("") }
        var eventCost by remember { mutableStateOf("") }
        var startTime by remember { mutableStateOf("") }
        var endTime by remember { mutableStateOf("") }
        var activityType by remember { mutableStateOf("") }
        var checkInDate by remember { mutableStateOf("") }
        var checkOutDate by remember { mutableStateOf("") }
        var transportType by remember { mutableStateOf("") }
        var departureLocation by remember { mutableStateOf("") }
        var arrivalLocation by remember { mutableStateOf("") }
        var mealType by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }
        val eventTypes = listOf("Activity", "Accommodation", "Transport", "Food")

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Add Event") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Box {
                        OutlinedTextField(
                            value = eventType,
                            onValueChange = { },
                            label = { Text("Event Type") },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            trailingIcon = {
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = "Dropdown",
                                    Modifier.clickable { expanded = !expanded }
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            eventTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type) },
                                    onClick = {
                                        eventType = type
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("Event Name") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventDescription,
                        onValueChange = { eventDescription = it },
                        label = { Text("Description") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventLocation,
                        onValueChange = { eventLocation = it },
                        label = { Text("Location") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventCost,
                        onValueChange = { eventCost = it },
                        label = { Text("Cost") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    when (eventType) {
                        "Activity" -> {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = activityType,
                                onValueChange = { activityType = it },
                                label = { Text("Activity Type") }
                            )
                        }
                        "Accommodation" -> {
                            OutlinedTextField(
                                value = checkInDate,
                                onValueChange = { checkInDate = it },
                                label = { Text("Check-in Date (yyyy-MM-dd)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = checkOutDate,
                                onValueChange = { checkOutDate = it },
                                label = { Text("Check-out Date (yyyy-MM-dd)") }
                            )
                        }
                        "Transport" -> {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = transportType,
                                onValueChange = { transportType = it },
                                label = { Text("Transport Type") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = departureLocation,
                                onValueChange = { departureLocation = it },
                                label = { Text("Departure Location") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = arrivalLocation,
                                onValueChange = { arrivalLocation = it },
                                label = { Text("Arrival Location") }
                            )
                        }
                        "Food" -> {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End Time (yyyy-MM-dd HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = mealType,
                                onValueChange = { mealType = it },
                                label = { Text("Meal Type") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cost = eventCost.toDoubleOrNull() ?: 0.0
                    val additionalParams = mutableMapOf<String, Any>()
                    when (eventType) {
                        "Activity" -> {
                            additionalParams["startDateTime"] = LocalDateTime.parse(startTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["endDateTime"] = LocalDateTime.parse(endTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["activityType"] = activityType
                        }
                        "Accommodation" -> {
                            additionalParams["checkInDate"] = LocalDate.parse(checkInDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            additionalParams["checkOutDate"] = LocalDate.parse(checkOutDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        }
                        "Transport" -> {
                            additionalParams["startDateTime"] = LocalDateTime.parse(startTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["endDateTime"] = LocalDateTime.parse(endTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["transportType"] = transportType
                            additionalParams["departureLocation"] = departureLocation
                            additionalParams["arrivalLocation"] = arrivalLocation
                        }
                        "Food" -> {
                            additionalParams["startDateTime"] = LocalDateTime.parse(startTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["endDateTime"] = LocalDateTime.parse(endTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            additionalParams["mealType"] = mealType
                        }
                    }
                    viewModel.addEvent(
                        type = eventType,
                        name = eventName,
                        description = eventDescription,
                        location = eventLocation,
                        cost = cost,
                        additionalParams = additionalParams
                    )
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