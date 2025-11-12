package com.example.roamio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Activity
import com.example.domain.Event
import com.example.domain.Food
import com.example.domain.Model
import com.example.domain.Transport
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class TripView(private val model: Model, private val trip: Trip) : Screen {

    private val viewModel = TripViewModel(model, trip)

    init {
        model.attach(viewModel)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        var showAddEventModal by remember { mutableStateOf(false) }
        val sheetState = rememberModalBottomSheetState()
        val scope = rememberCoroutineScope()
        var showBottomSheet by remember { mutableStateOf(false) }
        var selectedEvent by remember { mutableStateOf<Event?>(null) }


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
                    onAddEventClicked = { showAddEventModal = true },
                    onEventClicked = {
                        selectedEvent = it
                        showBottomSheet = true
                    }
                )
            }

            if (showAddEventModal) {
                AddEventModal(
                    onDismiss = { showAddEventModal = false },
                    viewModel = viewModel
                )
            }

            if (showBottomSheet) {
                ModalBottomSheet(
                    onDismissRequest = {
                        showBottomSheet = false
                    },
                    sheetState = sheetState
                ) {
                    selectedEvent?.let {
                        EventDetailsSheet(event = it) { 
                            scope.launch {
                                sheetState.hide()
                            }.invokeOnCompletion {
                                if (!sheetState.isVisible) {
                                    showBottomSheet = false
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun TripScreen(
        modifier: Modifier = Modifier,
        viewModel: TripViewModel,
        onAddEventClicked: () -> Unit,
        onEventClicked: (Event) -> Unit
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
            Timeline(viewModel, onEventClicked)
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
    fun Timeline(viewModel: TripViewModel, onEventClicked: (Event) -> Unit) {
        val eventsByHour = viewModel.dayEvents.groupBy {
            when (it) {
                is Activity -> it.startDateTime.hour
                is Transport -> it.startDateTime.hour
                is Food -> it.startDateTime.hour
                else -> -1 // Group others in a way they won't be displayed in the 0-23 hour timeline
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(24) { hour ->
                HourTimeline(hour = hour, events = eventsByHour[hour] ?: emptyList(), onEventClicked)
            }
        }
    }

    @Composable
    fun HourTimeline(hour: Int, events: List<Event>, onEventClicked: (Event) -> Unit) {
        Row(modifier = Modifier.defaultMinSize(minHeight = 80.dp)) {
            Text(
                text = String.format("%02d:00", hour),
                modifier = Modifier
                    .width(70.dp)
                    .padding(end = 10.dp, top = 4.dp),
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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, bottom = 16.dp)
            ) {
                events.forEach { event ->
                    EventItem(event, onEventClicked)
                }
            }
        }
    }

    @Composable
    fun EventItem(event: Event, onEventClicked: (Event) -> Unit) {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        val timeText = when (event) {
            is Activity -> "${event.startDateTime.format(formatter)} - ${event.endDateTime.format(formatter)}"
            is Transport -> "${event.startDateTime.format(formatter)} - ${event.endDateTime.format(formatter)}"
            is Food -> "${event.startDateTime.format(formatter)} - ${event.endDateTime.format(formatter)}"
            else -> ""
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable { onEventClicked(event) },
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = event.name, fontWeight = FontWeight.Bold)
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                Text(text = event.location, fontSize = 12.sp, color = Color.Gray)
            }
        }
    }

    @Composable
    fun EventDetailsSheet(event: Event, onDismiss: () -> Unit) {
        Column(modifier = Modifier.padding(16.dp)) {
            Image(
                painter = painterResource(id = R.drawable.banner),
                contentDescription = "Event Image",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = event.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = event.location, fontSize = 16.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.MonetizationOn,
                    contentDescription = "Cost",
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "$${event.cost}", fontSize = 16.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Close")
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
        var checkInDate by remember { mutableStateOf("") }
        var checkOutDate by remember { mutableStateOf("") }
        var checkInTime by remember { mutableStateOf("") }
        var checkOutTime by remember { mutableStateOf("") }
        var transportType by remember { mutableStateOf("") }
        var departureLocation by remember { mutableStateOf("") }
        var arrivalLocation by remember { mutableStateOf("") }
        var mealType by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }
        val eventTypes = listOf("Activity", "Accommodation", "Transport", "Food")

        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current

        AlertDialog(
            onDismissRequest = {
                focusManager.clearFocus(force = true)
                keyboard?.hide()
                onDismiss()
            },
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                })
            },
            title = { Text("Add Event") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding() // keep content above the keyboard
                ) {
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
                                        focusManager.clearFocus()
                                        keyboard?.hide()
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
                        "Activity", "Transport", "Food" -> {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start Time (HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End Time (HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (eventType == "Transport") {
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
                            } else if (eventType == "Food") {
                                OutlinedTextField(
                                    value = mealType,
                                    onValueChange = { mealType = it },
                                    label = { Text("Meal Type") }
                                )
                            }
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
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = checkInTime,
                                onValueChange = { checkInTime = it },
                                label = { Text("Check-in Time (HH:mm)") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = checkOutTime,
                                onValueChange = { checkOutTime = it },
                                label = { Text("Check-out Time (HH:mm)") }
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
                            additionalParams["startDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(startTime))
                            additionalParams["endDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(endTime))
                            additionalParams["activityType"] = "General"
                        }
                        "Accommodation" -> {
                            additionalParams["checkInDate"] = LocalDate.parse(checkInDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            additionalParams["checkOutDate"] = LocalDate.parse(checkOutDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            if (checkInTime.isNotBlank()) additionalParams["checkInTime"] = checkInTime
                            if (checkOutTime.isNotBlank()) additionalParams["checkOutTime"] = checkOutTime
                        }
                        "Transport" -> {
                            additionalParams["startDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(startTime))
                            additionalParams["endDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(endTime))
                            additionalParams["transportType"] = transportType
                            additionalParams["departureLocation"] = departureLocation
                            additionalParams["arrivalLocation"] = arrivalLocation
                        }
                        "Food" -> {
                            additionalParams["startDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(startTime))
                            additionalParams["endDateTime"] = LocalDateTime.of(viewModel.displayDate, LocalTime.parse(endTime))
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
                    // hide keyboard on confirm too
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onDismiss()
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onDismiss()
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}
