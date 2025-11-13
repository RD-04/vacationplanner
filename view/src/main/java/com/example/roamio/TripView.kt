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
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.Accommodation
import com.example.domain.Activity
import com.example.domain.Event
import com.example.domain.Food
import com.example.domain.Model
import com.example.domain.Transport
import com.example.domain.Trip
import com.example.roamio.ui.theme.RoamioTheme
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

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
                        EventDetailsSheet(event = it, viewModel = viewModel) {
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
                    text = "${trip.startDate.format(DateTimeFormatter.ofPattern("MMM dd"))} - ${trip.endDate.format(DateTimeFormatter.ofPattern("MMM dd"))} • ${trip.users.size} guest(s)",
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
        val backgroundColor = when (event) {
            is Food -> Color(0xFFFFFACD) // Light Yellow
            is Activity -> Color(0xFFE6E6FA) // Lavender
            is Accommodation -> Color(0xFF90EE90) // Light Green
            is Transport -> Color(0xFFADD8E6) // Light Blue
            else -> Color.White
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable { onEventClicked(event) },
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = backgroundColor),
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
    fun EventDetailsSheet(event: Event, viewModel: TripViewModel, onDismiss: () -> Unit) {
        val imageRes = when (event) {
            is Food -> R.drawable.banner // Replace with a food image
            is Transport -> R.drawable.banner // Replace with a transport image
            is Accommodation -> R.drawable.banner // Replace with an accommodation image
            is Activity -> R.drawable.banner // Replace with an activity image
            else -> R.drawable.banner // Default image
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Image(
                painter = painterResource(id = imageRes),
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
            Button(
                onClick = {
                    viewModel.deleteEvent(event.id)
                    onDismiss()
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Delete")
            }
        }
    }

    @Composable
    fun AddEventModal(onDismiss: () -> Unit, viewModel: TripViewModel) {
        var eventType by remember { mutableStateOf("Activity") }
        var eventName by remember { mutableStateOf("") }
        var eventLocation by remember { mutableStateOf("") }
        var eventCost by remember { mutableStateOf("") }
        val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
        var startTimeString by remember { mutableStateOf(LocalTime.now().format(timeFormatter)) }
        var endTimeString by remember { mutableStateOf(LocalTime.now().plusHours(1).format(timeFormatter)) }
        var description by remember { mutableStateOf("") }
        var isStartTimeError by remember { mutableStateOf(false) }
        var isEndTimeError by remember { mutableStateOf(false) }
        var mealType by remember { mutableStateOf("Breakfast") } // New state for meal type

        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Add New Event") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                ) {
                    var expanded by remember { mutableStateOf(false) }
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
                                    "Dropdown",
                                    Modifier.clickable { expanded = !expanded })
                            }
                        )
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Activity") },
                                onClick = {
                                    eventType = "Activity"
                                    expanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Food") },
                                onClick = {
                                    eventType = "Food"
                                    expanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Transport") },
                                onClick = {
                                    eventType = "Transport"
                                    expanded = false
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    if (eventType == "Food") {
                        var mealTypeExpanded by remember { mutableStateOf(false) }
                        val mealTypes = listOf("Breakfast", "Lunch", "Dinner", "Snack")
                        Box {
                            OutlinedTextField(
                                value = mealType,
                                onValueChange = {},
                                label = { Text("Meal Type") },
                                modifier = Modifier.fillMaxWidth(),
                                readOnly = true,
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        "Dropdown",
                                        Modifier.clickable { mealTypeExpanded = !mealTypeExpanded })
                                }
                            )
                            DropdownMenu(
                                expanded = mealTypeExpanded,
                                onDismissRequest = { mealTypeExpanded = false }
                            ) {
                                mealTypes.forEach { selection ->
                                    DropdownMenuItem(
                                        text = { Text(selection) },
                                        onClick = {
                                            mealType = selection
                                            mealTypeExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("Event Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = eventLocation,
                        onValueChange = { eventLocation = it },
                        label = { Text("Location") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = eventCost,
                        onValueChange = { eventCost = it },
                        label = { Text("Cost") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    TimeFields(
                        startTime = startTimeString,
                        endTime = endTimeString,
                        onStartTimeChange = { startTimeString = it },
                        onEndTimeChange = { endTimeString = it },
                        isStartTimeError = isStartTimeError,
                        isEndTimeError = isEndTimeError
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val startTime = try {
                        LocalTime.parse(startTimeString, timeFormatter)
                    } catch (e: DateTimeParseException) {
                        null
                    }
                    val endTime = try {
                        LocalTime.parse(endTimeString, timeFormatter)
                    } catch (e: DateTimeParseException) {
                        null
                    }

                    isStartTimeError = startTime == null
                    isEndTimeError = endTime == null

                    if (startTime != null && endTime != null) {
                        val additionalParams = mutableMapOf<String, Any>(
                            "startDateTime" to LocalDateTime.of(viewModel.displayDate, startTime),
                            "endDateTime" to LocalDateTime.of(viewModel.displayDate, endTime)
                        )
                        when (eventType) {
                            "Activity" -> additionalParams["activityType"] = "tour"
                            "Food" -> additionalParams["mealType"] = mealType // Use the state variable
                            "Transport" -> {
                                additionalParams["transportType"] = "train"
                                additionalParams["departureLocation"] = "Station A"
                                additionalParams["arrivalLocation"] = "Station B"
                            }
                        }
                        viewModel.addEvent(
                            type = eventType,
                            name = eventName,
                            location = eventLocation,
                            cost = eventCost.toDoubleOrNull() ?: 0.0,
                            description = description,
                            additionalParams = additionalParams
                        )
                        onDismiss()
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(onTap = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                })
            }
        )
    }

    @Composable
    fun TimeFields(
        startTime: String,
        endTime: String,
        onStartTimeChange: (String) -> Unit,
        onEndTimeChange: (String) -> Unit,
        isStartTimeError: Boolean,
        isEndTimeError: Boolean
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Start Time")
                OutlinedTextField(
                    value = startTime,
                    onValueChange = onStartTimeChange,
                    label = { Text("HH:mm") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = isStartTimeError,
                    supportingText = {
                        if (isStartTimeError) {
                            Text(
                                text = "Invalid format",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("End Time")
                OutlinedTextField(
                    value = endTime,
                    onValueChange = onEndTimeChange,
                    label = { Text("HH:mm") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = isEndTimeError,
                    supportingText = {
                        if (isEndTimeError) {
                            Text(
                                text = "Invalid format",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
        }
    }
}
