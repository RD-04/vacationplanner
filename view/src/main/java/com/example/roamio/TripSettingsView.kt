package com.example.roamio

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Checkbox
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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
import java.util.UUID
import java.time.ZoneId
import java.time.Instant
import java.time.ZoneOffset

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.example.domain.TripPropertyBudget
import com.example.domain.TripPropertyIntensity
import com.example.domain.User
import com.example.model.TripDTO
import com.example.model.TripUpdateDTO
import kotlinx.coroutines.launch
import kotlin.collections.List


class TripSettingsView(private val model: Model, private val trip: Trip) : Screen {

    private val viewModel = TripSettingsViewModel(model, trip)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        RoamioTheme {
            Column {
                PageTitle()
                SettingsPage()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun SettingsPage() {
        var tripTitle by remember { mutableStateOf(viewModel.name) }
        var tripOrigin by remember { mutableStateOf(viewModel.origin) }
        var tripDestination by remember { mutableStateOf(viewModel.destination) }
        var members by remember { mutableStateOf<List<Pair<UUID, String>>>(emptyList()) }

        val navigator = LocalNavigator.currentOrThrow
        // DatePicker works with epoch millis representing the selected date at UTC midnight.
        val startMillisInit = trip.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endMillisInit = trip.endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val startState = rememberDatePickerState(initialSelectedDateMillis = startMillisInit)
        val endState = rememberDatePickerState(initialSelectedDateMillis = endMillisInit)
        val scope = rememberCoroutineScope()

        LaunchedEffect(key1 = Unit) {
            members = viewModel.getMembers()
        }

        Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
            Title(
                title = tripTitle,
                onValueChange = { tripTitle = it }
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Trip origin/destination editable fields
            Text(text = "From", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = tripOrigin,
                onValueChange = { tripOrigin = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "To", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = tripDestination,
                onValueChange = { tripDestination = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(32.dp))
            Members(members,
                onMembersChanged = {
                    scope.launch {
                        members = viewModel.getMembers()
                    }
                }
            )
            Spacer(modifier = Modifier.height(32.dp))
            TripDates(startState = startState, endState = endState)
            Spacer(modifier = Modifier.height(32.dp))
            TripProperties()
            SaveButton {

                model.updateTripName(trip.id, tripTitle)

                // Persist origin/destination changes
                model.updateTripProperties(trip.id, tripOrigin, tripDestination, viewModel.budget, viewModel.intensity)

                // Persist selected dates (if any) back to model interpreting millis as UTC
                val startMillis = startState.selectedDateMillis ?: startMillisInit
                val endMillis = endState.selectedDateMillis ?: endMillisInit

                val newStart = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                val newEnd = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()

                model.updateTripDates(trip.id, newStart, newEnd)

                model.detach(viewModel)
                navigator.pop()
            }
        }

    }

    @Composable
    fun PageTitle() {
        val navigator = LocalNavigator.currentOrThrow

        Column {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    model.detach(viewModel)
                    navigator.pop()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Trip Settings",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(48.dp)) // To balance the back button
            }
        }
    }

    @Composable
    fun Title(title: String, onValueChange: (String) -> Unit) {
        BasicTextField(
            value = title,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                fontSize = 40.sp,
                color = Color.Gray
            ),
            decorationBox = { innerTextField ->
                if (title.isEmpty()) {
                    Text(text = "Title", color = Color.Gray, fontSize = 40.sp)
                }
                innerTextField()
            }
        )
    }

    @Composable
    fun Members(users: List<Pair<UUID, String>>, onMembersChanged: () -> Unit) {
        val scope = rememberCoroutineScope()

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Trip Members", style = MaterialTheme.typography.titleMedium)
                var showAdd by remember { mutableStateOf(false) }
                var email by remember { mutableStateOf("") }

                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Member")
                }

                if (showAdd) {
                    AlertDialog(
                        onDismissRequest = { showAdd = false },
                        confirmButton = {
                            TextButton(onClick = {
                                val emailCopy = email
                                showAdd = false

                                if (email.isNotBlank()) {
                                    scope.launch {
                                        model.addUserToTrip(trip.id, emailCopy)
                                        viewModel.update()
                                        viewModel.getMembers()
                                        onMembersChanged()
                                    }
                                }
                                email = ""
                            }) { Text("Add") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAdd = false }) { Text("Cancel") }
                        },
                        text = {
                            Column {
                                Text(text = "Add member by email")
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Email") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            var showRemoveId by remember { mutableStateOf<UUID?>(null) }

            users.forEachIndexed { index, pair ->
                val name = pair.second
                val userId = pair.first

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MemberItem(name = name)
                    if (index != 0) {
                        IconButton(onClick = { showRemoveId = userId }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove user")
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            val scope = rememberCoroutineScope()

            if (showRemoveId != null) {
                AlertDialog(
                    onDismissRequest = { showRemoveId = null },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch {
                                model.removeUserFromTrip(trip.id, showRemoveId!!)
                                showRemoveId = null
                                viewModel.update()
                                onMembersChanged()
                            }
                        }) { Text("Remove") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRemoveId = null }) { Text("Cancel") }
                    },
                    text = { Text("Remove this user from the trip?") }
                )
            }
        }
    }

    @Composable
    fun MemberItem(name: String) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_background), // Replace with actual image
                contentDescription = "Profile picture of $name",
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Text(
                text = name,
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun TripDates(startState: DatePickerState, endState: DatePickerState) {
        val utc = ZoneOffset.UTC
        val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")

        @Composable
        fun CompactDatePicker(label: String, state: DatePickerState) {
            var open by remember { mutableStateOf(false) }

            // display text for currently selected date
            val dateText = state.selectedDateMillis?.let { millis ->
                Instant.ofEpochMilli(millis).atZone(utc).toLocalDate().format(formatter)
            } ?: "Select date"

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = label, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = dateText, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    IconButton(
                        onClick = { open = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Open date picker",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (open) {
                    AlertDialog(
                        onDismissRequest = { open = false },
                        confirmButton = {
                            TextButton(onClick = { open = false }) {
                                Text("OK")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { open = false }) {
                                Text("Cancel")
                            }
                        },
                        text = {
                            DatePicker(state = state)
                        }
                    )
                }
            }
        }

        Column {
            Text(text = "Trip Dates", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            CompactDatePicker(label = "Start Date", state = startState)

            Spacer(modifier = Modifier.height(12.dp))

            CompactDatePicker(label = "End Date", state = endState)
        }
    }

    @Composable
    fun SaveButton(onSave: () -> Unit) {
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save")
        }
    }

    @Composable
    fun TripProperties() {
        @Composable
        fun Checkbox(
            label: String,
            checked: Boolean,
            onChecked: () -> Unit
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onChecked() }
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onChecked() }
                )
                Text(label)
            }
        }

        Column {
            Text(text = "Trip Properties", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "$",
                        checked = viewModel.budget == TripPropertyBudget.CHEAP,
                        onChecked = { viewModel.updateBudgetLocal(TripPropertyBudget.CHEAP) }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "$$",
                        checked = viewModel.budget == TripPropertyBudget.MODERATE,
                        onChecked = { viewModel.updateBudgetLocal(TripPropertyBudget.MODERATE) }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "$$$",
                        checked = viewModel.budget == TripPropertyBudget.EXPENSIVE,
                        onChecked = { viewModel.updateBudgetLocal(TripPropertyBudget.EXPENSIVE) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "Chill",
                        checked = viewModel.intensity == TripPropertyIntensity.LOW,
                        onChecked = { viewModel.updateIntensityLocal(TripPropertyIntensity.LOW) }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "Standard",
                        checked = viewModel.intensity == TripPropertyIntensity.MEDIUM,
                        onChecked = { viewModel.updateIntensityLocal(TripPropertyIntensity.MEDIUM) }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.weight(1f)  // equal width
                ) {
                    Checkbox(
                        label = "Intense",
                        checked = viewModel.intensity == TripPropertyIntensity.HIGH,
                        onChecked = { viewModel.updateIntensityLocal(TripPropertyIntensity.HIGH) }
                    )
                }
            }
        }
    }
}
