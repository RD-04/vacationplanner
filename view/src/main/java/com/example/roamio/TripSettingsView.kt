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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    @Composable
    fun SettingsPage() {
        var tripTitle by remember { mutableStateOf(viewModel.name) }
        val navigator = LocalNavigator.currentOrThrow

        Column(modifier = Modifier.padding(16.dp)) {
            Title(
                title = tripTitle,
                onValueChange = { tripTitle = it }
            )
            Spacer(modifier = Modifier.height(32.dp))
            Members(viewModel.members)
            Spacer(modifier = Modifier.height(32.dp))
            TripDates()
            Spacer(modifier = Modifier.height(32.dp))
            SaveButton {
                model.updateTripName(trip.id, tripTitle)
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
    fun Members(users: List<UUID>) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Trip Members", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { /* TODO: Add member action */ }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Member")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            users.forEachIndexed { index, userId ->
                val name = if (index == 0) model.user.name else "User $userId"
                MemberItem(name = name)
                Spacer(modifier = Modifier.height(16.dp))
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

    @Composable
    fun TripDates() {
        val formatter = DateTimeFormatter.ofPattern("MMM dd")
        val dateText = "${trip.startDate.format(formatter)} - ${trip.endDate.format(formatter)}"
        Column {
            Text(text = "Trip Dates", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = dateText, style = MaterialTheme.typography.bodyLarge)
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
}
