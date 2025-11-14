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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
//import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.Trip
import com.example.domain.Model
import com.example.roamio.ui.theme.RoamioTheme
import java.util.UUID



class TripSettingsView (val model: Model, trip: Trip): Screen {

    val viewModel = TripSettingsViewModel(model, trip)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        RoamioTheme {
            Spacer(modifier = Modifier.height(16.dp))
            Column (modifier = Modifier.padding(16.dp)) {
                PageTitle()
                SettingsPage()
            }
        }
    }

    @Composable
    fun SettingsPage() {
        Column (modifier = Modifier.padding(16.dp)) {
            Spacer(modifier = Modifier.height(64.dp))
            Title(
                title = viewModel.name,
                onValueChange = { viewModel.name = it }
            )
            Spacer(modifier = Modifier.height(64.dp))
            Members(viewModel.members)
            Spacer(modifier = Modifier.height(64.dp))
            TripDates()
            IncreaseTripLengthButton()
        }
    }

    @Composable
    fun TripDates() {
        val dates = generateSequence(viewModel.startDate) { current ->
            val next = current.plusDays(1)
            if (next.isAfter(viewModel.endDate)) null else next
        }

        Headers(title = "Trip Dates")

        dates.forEach { date ->
            Text(text = date.toString())
        }
    }

    @Composable
    fun IncreaseTripLengthButton() {
        val onButtonClick = {
            viewModel.increaseTripLength()
        }

        IconButton(
            onClick = onButtonClick,
            modifier = Modifier
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Increase length of trip",
                tint = MaterialTheme.colorScheme.primary // optional color
            )
        }
    }

    @Composable
    fun PageTitle() {
        val navigator = LocalNavigator.currentOrThrow

        Column {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    model.detach(viewModel)
                    navigator.pop() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Trip Settings",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(48.dp)) // Spacer for centering
            }
        }
    }

    @Composable
    fun Title(title: String, onValueChange: (String) -> Unit ) {
        BasicTextField(
            value = title,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                fontSize = 40.sp,
                color = Color.Gray
            ),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.padding(vertical = 12.dp)) {
                    if (title.isEmpty()) {
                        Text(text = "Title", color = Color.Gray, fontSize = 40.sp)
                    }
                    innerTextField()
                }
            }
        )
    }

    @Composable
    fun Members(users: List<UUID>) {
//    val names = listOf("Helena Hills", "Jerome Williams", "Kevin Holland", "Cindy Maybell")

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Headers(title = "Trip Members")
//            Spacer(modifier = Modifier.weight(1f))
//            IconButton(onClick = { /* TODO: Add member action */ }) {
//                Icon(Icons.Default.PersonAdd, contentDescription = "Add Member", modifier = Modifier.size(32.dp))
//            }
            }
            Spacer(modifier = Modifier.height(16.dp))
            users.forEach {
                MemberItem(name = it.toString())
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
                    .size(32.dp)
                    .clip(CircleShape)
            )
            Text(text = name, modifier = Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/*
@Preview(showBackground = true)
@Composable
fun TripSettingsPreview() {
    RoamioTheme {
        Spacer(modifier = Modifier.height(16.dp))
//        PageTitle()
//        val trip = Trip()
//        SettingsPage()
    }
}
 */

