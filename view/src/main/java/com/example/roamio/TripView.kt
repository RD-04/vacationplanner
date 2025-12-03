package com.example.roamio

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import java.time.LocalDate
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
        val listState = rememberLazyListState()
        val localScope = rememberCoroutineScope()

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF0F0F0))
                .padding(16.dp)
        ) {
            TripHeader(
                trip = viewModel.trip,
                onAddEventClicked = onAddEventClicked,
                onSuggestionAdded = { hour ->
                    // scroll to hour (0-23)
                    // launch a coroutine since animateScrollToItem is suspending
                    localScope.launch {
                        listState.animateScrollToItem(hour)
                    }
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            DateNavigator(viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            // Accommodation banner: shows accommodation events for the day and 'hangs' below the date
            val accommodations = viewModel.dayEvents.filterIsInstance<Accommodation>()
            if (accommodations.isNotEmpty()) {
                // make the whole banner area clickable to edit
                var showEditAccommodation by remember { mutableStateOf(false) }
                var selectedAccommodation by remember { mutableStateOf<Accommodation?>(null) }

                Column(modifier = Modifier.fillMaxWidth()) {
                    accommodations.forEach { acc ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable {
                                    selectedAccommodation = acc
                                    showEditAccommodation = true
                                },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2F1))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                // Show only: "Accommodation - {Location}"
                                Text(text = "Accommodation - ${acc.eventLocation}", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))

                                // If this display date is the check-in day, show the check-in time
                                if (viewModel.displayDate == acc.checkInDate) {
                                    Text(text = "Check-in: ${acc.checkInTime}")
                                }

                                // If this display date is the check-out day, show the check-out time
                                if (viewModel.displayDate == acc.checkOutDate) {
                                    Text(text = "Check-out: ${acc.checkOutTime}")
                                }
                            }
                        }
                    }
                }

                if (showEditAccommodation && selectedAccommodation != null) {
                    EditAccommodationModal(
                        accommodation = selectedAccommodation!!,
                        onDismiss = { showEditAccommodation = false; selectedAccommodation = null },
                        viewModel = viewModel
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                Timeline(viewModel, onEventClicked, listState)
            }
        }
    }

    @Composable
    fun TripHeader(trip: Trip, onAddEventClicked: () -> Unit, onSuggestionAdded: (Int) -> Unit) {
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
                getAiSuggestionButton(onSuggestionAdded = onSuggestionAdded)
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
    fun Timeline(viewModel: TripViewModel, onEventClicked: (Event) -> Unit, listState: LazyListState) {
        val eventsByHour = viewModel.dayEvents.groupBy {
            when (it) {
                is Activity -> it.startDateTime.hour
                is Transport -> it.startDateTime.hour
                is Food -> it.startDateTime.hour
                else -> -1 // Group others in a way they won't be displayed in the 0-23 hour timeline
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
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
            is Food -> R.drawable.food // Replace with a food image
            is Transport -> R.drawable.taxi // Replace with a transport image
            is Accommodation -> R.drawable.bed // Replace with an accommodation image
            is Activity -> R.drawable.activity // Replace with an activity image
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
        var startTimeString by remember { mutableStateOf(LocalDateTime.now().format(timeFormatter)) }
        var endTimeString by remember { mutableStateOf(LocalDateTime.now().plusHours(1).format(timeFormatter)) }
        var description by remember { mutableStateOf("") }
        var isStartTimeError by remember { mutableStateOf(false) }
        var isEndTimeError by remember { mutableStateOf(false) }
        var mealType by remember { mutableStateOf("Breakfast") } // New state for meal type

        // Accommodation inputs (DD/MM/YYYY)
        var checkInDateStr by remember { mutableStateOf("") }
        var checkOutDateStr by remember { mutableStateOf("") }
        var isCheckInError by remember { mutableStateOf(false) }
        var isCheckOutError by remember { mutableStateOf(false) }
        val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current

        val scope = rememberCoroutineScope()
        val context = LocalContext.current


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
                            DropdownMenuItem(
                                text = { Text("Accommodation") },
                                onClick = {
                                    eventType = "Accommodation"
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

                    if (eventType == "Accommodation") {
                        OutlinedTextField(
                            value = checkInDateStr,
                            onValueChange = { checkInDateStr = it },
                            label = { Text("Check-in (DD/MM/YYYY)") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = isCheckInError
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = checkOutDateStr,
                            onValueChange = { checkOutDateStr = it },
                            label = { Text("Check-out (DD/MM/YYYY)") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = isCheckOutError
                        )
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
                        // Normalize potentially blank text fields so domain validation doesn't crash
                        val safeName = eventName.ifBlank { "N/A" }
                        val safeLocation = eventLocation.ifBlank { "N/A" }
                        val safeDescription = description.ifBlank { "N/A" }

                        if (eventType == "Accommodation") {
                            // parse dates
                            val checkIn = try {
                                LocalDate.parse(checkInDateStr, dateFormatter)
                            } catch (e: DateTimeParseException) {
                                null
                            }
                            val checkOut = try {
                                LocalDate.parse(checkOutDateStr, dateFormatter)
                            } catch (e: DateTimeParseException) {
                                null
                            }

                            isCheckInError = checkIn == null
                            isCheckOutError = checkOut == null

                            if (checkIn != null && checkOut != null) {
                                // Validate within trip dates
                                val tripStart = viewModel.trip.startDate
                                val tripEnd = viewModel.trip.endDate
                                if (checkIn.isBefore(tripStart) || checkOut.isAfter(tripEnd) || checkOut.isBefore(checkIn)) {
                                    // mark errors
                                    isCheckInError = checkIn.isBefore(tripStart) || checkOut.isBefore(checkIn)
                                    isCheckOutError = checkOut.isAfter(tripEnd) || checkOut.isBefore(checkIn)
                                } else {
                                    val additionalParams = mutableMapOf<String, Any>(
                                        "checkInDate" to checkIn,
                                        "checkOutDate" to checkOut,
                                        "checkInTime" to "15:00",
                                        "checkOutTime" to "11:00"
                                    )
                                    scope.launch {
                                        try {
                                            viewModel.addEvent(
                                                type = eventType,
                                                name = safeName,
                                                location = safeLocation,
                                                cost = eventCost.toDoubleOrNull() ?: 0.0,
                                                description = safeDescription,
                                                additionalParams = additionalParams
                                            )
                                            onDismiss()
                                        } catch (e: IllegalArgumentException) {
                                            Toast.makeText(
                                                context,
                                                e.message ?: "Unable to add event due to a conflict.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        } else {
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
                                    "startDateTime" to LocalDateTime.of(
                                        viewModel.displayDate,
                                        startTime
                                    ),
                                    "endDateTime" to LocalDateTime.of(
                                        viewModel.displayDate,
                                        endTime
                                    )
                                )
                                when (eventType) {
                                    "Activity" -> additionalParams["activityType"] = "tour"
                                    "Food" -> additionalParams["mealType"] =
                                        mealType // Use the state variable
                                    "Transport" -> {
                                        additionalParams["transportType"] = "train"
                                        additionalParams["departureLocation"] = "Station A"
                                        additionalParams["arrivalLocation"] = "Station B"
                                    }
                                }
                                scope.launch {
                                    try {
                                        viewModel.addEvent(
                                            type = eventType,
                                            name = safeName,
                                            location = safeLocation,
                                            cost = eventCost.toDoubleOrNull() ?: 0.0,
                                            description = safeDescription,
                                            additionalParams = additionalParams
                                        )

                                        onDismiss()
                                    } catch (e: IllegalArgumentException) {
                                        Toast.makeText(
                                            context,
                                            e.message ?: "Unable to add event due to a conflict.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }

                            }
                        }
                    }
                ) {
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
    fun EditAccommodationModal(accommodation: Accommodation, onDismiss: () -> Unit, viewModel: TripViewModel) {
        // Pre-fill fields from the accommodation
        var eventName by remember { mutableStateOf(accommodation.eventName) }
        var eventLocation by remember { mutableStateOf(accommodation.eventLocation) }
        var eventCost by remember { mutableStateOf(accommodation.eventCost.toString()) }
        var description by remember { mutableStateOf(accommodation.eventDescription) }

        val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        var checkInDateStr by remember { mutableStateOf(accommodation.checkInDate.format(dateFormatter)) }
        var checkOutDateStr by remember { mutableStateOf(accommodation.checkOutDate.format(dateFormatter)) }
        var checkInTime by remember { mutableStateOf(accommodation.checkInTime) }
        var checkOutTime by remember { mutableStateOf(accommodation.checkOutTime) }

        var isCheckInError by remember { mutableStateOf(false) }
        var isCheckOutError by remember { mutableStateOf(false) }
        val context = LocalContext.current

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Edit Accommodation") },
            text = {
                Column {
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventLocation,
                        onValueChange = { eventLocation = it },
                        label = { Text("Location") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = checkInDateStr,
                        onValueChange = { checkInDateStr = it },
                        label = { Text("Check-in (DD/MM/YYYY)") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = isCheckInError
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = checkOutDateStr,
                        onValueChange = { checkOutDateStr = it },
                        label = { Text("Check-out (DD/MM/YYYY)") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = isCheckOutError
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = checkInTime,
                        onValueChange = { checkInTime = it },
                        label = { Text("Check-in time (HH:mm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = checkOutTime,
                        onValueChange = { checkOutTime = it },
                        label = { Text("Check-out time (HH:mm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventCost,
                        onValueChange = { eventCost = it },
                        label = { Text("Cost") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val checkIn = try {
                        LocalDate.parse(checkInDateStr, dateFormatter)
                    } catch (e: DateTimeParseException) {
                        null
                    }
                    val checkOut = try {
                        LocalDate.parse(checkOutDateStr, dateFormatter)
                    } catch (e: DateTimeParseException) {
                        null
                    }

                    isCheckInError = checkIn == null
                    isCheckOutError = checkOut == null

                    if (checkIn != null && checkOut != null) {
                        // Validate within trip dates
                        val tripStart = viewModel.trip.startDate
                        val tripEnd = viewModel.trip.endDate
                        if (checkIn.isBefore(tripStart) || checkOut.isAfter(tripEnd) || checkOut.isBefore(checkIn)) {
                            isCheckInError = checkIn.isBefore(tripStart) || checkOut.isBefore(checkIn)
                            isCheckOutError = checkOut.isAfter(tripEnd) || checkOut.isBefore(checkIn)
                        } else {
                            val safeName = eventName.ifBlank { "N/A" }
                            val safeLocation = eventLocation.ifBlank { "N/A" }
                            val safeDescription = description.ifBlank { "N/A" }

                            val additionalParams = mutableMapOf<String, Any>(
                                "checkInDate" to checkIn,
                                "checkOutDate" to checkOut,
                                "checkInTime" to checkInTime,
                                "checkOutTime" to checkOutTime
                            )

                            // call viewModel.modifyEvent, catching conflicts
                            try {
                                viewModel.modifyEvent(
                                    eventId = accommodation.id,
                                    name = safeName,
                                    description = safeDescription,
                                    location = safeLocation,
                                    cost = eventCost.toDoubleOrNull() ?: 0.0,
                                    additionalParams = additionalParams
                                )

                                onDismiss()
                            } catch (e: IllegalArgumentException) {
                                Toast.makeText(
                                    context,
                                    e.message ?: "Unable to save changes due to a conflict.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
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

    @Composable
    fun getAiSuggestionButton(onSuggestionAdded: (Int) -> Unit) {
        val context = LocalContext.current
        val appContext = context.applicationContext
        val coroutineScope = rememberCoroutineScope()

        IconButton(onClick = {
            if (viewModel.isAiEnabled()) {
                Toast.makeText(appContext, "AI is thinking...", Toast.LENGTH_SHORT).show()

                coroutineScope.launch {
                    val beforeIds = viewModel.dayEvents.map { it.id }
                    val success = viewModel.getAiSuggestion() // suspend function

                    if (success) {
                        // Try to find the newly added event (one whose id wasn't present before)
                        val newEvent = viewModel.dayEvents.firstOrNull { it.id !in beforeIds }
                        if (newEvent != null) {
                            // Determine hour if available
                            val hour = when (newEvent) {
                                is Activity -> newEvent.startDateTime.hour
                                is Transport -> newEvent.startDateTime.hour
                                is Food -> newEvent.startDateTime.hour
                                else -> null
                            }

                            if (hour != null) {
                                onSuggestionAdded(hour)
                            }
                        }

                        Toast.makeText(appContext, "AI suggestion added!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(appContext, "AI failed... :(", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(appContext, "AI is disabled... Check API keys", Toast.LENGTH_SHORT).show()
            }

        }) {
            Icon(Robot, contentDescription = "Get an AI-recommendation for an event for the day")
        }
    }
}

val Robot: ImageVector
    get() {
        if (_Robot != null) return _Robot!!

        _Robot = ImageVector.Builder(
            name = "Robot",
            defaultWidth = 16.dp,
            defaultHeight = 16.dp,
            viewportWidth = 16f,
            viewportHeight = 16f
        ).apply {
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(6f, 12.5f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0.5f, -0.5f)
                horizontalLineToRelative(3f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, 0f, 1f)
                horizontalLineToRelative(-3f)
                arcToRelative(0.5f, 0.5f, 0f, false, true, -0.5f, -0.5f)
                moveTo(3f, 8.062f)
                curveTo(3f, 6.76f, 4.235f, 5.765f, 5.53f, 5.886f)
                arcToRelative(26.6f, 26.6f, 0f, false, false, 4.94f, 0f)
                curveTo(11.765f, 5.765f, 13f, 6.76f, 13f, 8.062f)
                verticalLineToRelative(1.157f)
                arcToRelative(0.93f, 0.93f, 0f, false, true, -0.765f, 0.935f)
                curveToRelative(-0.845f, 0.147f, -2.34f, 0.346f, -4.235f, 0.346f)
                reflectiveCurveToRelative(-3.39f, -0.2f, -4.235f, -0.346f)
                arcTo(0.93f, 0.93f, 0f, false, true, 3f, 9.219f)
                close()
                moveToRelative(4.542f, -0.827f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, -0.217f, 0.068f)
                lineToRelative(-0.92f, 0.9f)
                arcToRelative(25f, 25f, 0f, false, true, -1.871f, -0.183f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, -0.068f, 0.495f)
                curveToRelative(0.55f, 0.076f, 1.232f, 0.149f, 2.02f, 0.193f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, 0.189f, -0.071f)
                lineToRelative(0.754f, -0.736f)
                lineToRelative(0.847f, 1.71f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, 0.404f, 0.062f)
                lineToRelative(0.932f, -0.97f)
                arcToRelative(25f, 25f, 0f, false, false, 1.922f, -0.188f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, -0.068f, -0.495f)
                curveToRelative(-0.538f, 0.074f, -1.207f, 0.145f, -1.98f, 0.189f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, -0.166f, 0.076f)
                lineToRelative(-0.754f, 0.785f)
                lineToRelative(-0.842f, -1.7f)
                arcToRelative(0.25f, 0.25f, 0f, false, false, -0.182f, -0.135f)
            }
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(8.5f, 1.866f)
                arcToRelative(1f, 1f, 0f, true, false, -1f, 0f)
                verticalLineTo(3f)
                horizontalLineToRelative(-2f)
                arcTo(4.5f, 4.5f, 0f, false, false, 1f, 7.5f)
                verticalLineTo(8f)
                arcToRelative(1f, 1f, 0f, false, false, -1f, 1f)
                verticalLineToRelative(2f)
                arcToRelative(1f, 1f, 0f, false, false, 1f, 1f)
                verticalLineToRelative(1f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineToRelative(10f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineToRelative(-1f)
                arcToRelative(1f, 1f, 0f, false, false, 1f, -1f)
                verticalLineTo(9f)
                arcToRelative(1f, 1f, 0f, false, false, -1f, -1f)
                verticalLineToRelative(-0.5f)
                arcTo(4.5f, 4.5f, 0f, false, false, 10.5f, 3f)
                horizontalLineToRelative(-2f)
                close()
                moveTo(14f, 7.5f)
                verticalLineTo(13f)
                arcToRelative(1f, 1f, 0f, false, true, -1f, 1f)
                horizontalLineTo(3f)
                arcToRelative(1f, 1f, 0f, false, true, -1f, -1f)
                verticalLineTo(7.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 5.5f, 4f)
                horizontalLineToRelative(5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 14f, 7.5f)
            }
        }.build()

        return _Robot!!
    }

private var _Robot: ImageVector? = null

