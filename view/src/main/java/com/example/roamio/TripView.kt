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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Trip
import com.example.domain.Model
import com.example.roamio.ui.theme.RoamioTheme
import java.util.UUID

class TripView (val model: Model, trip: Trip): Screen {

    val viewModel = TripViewModel(model, trip)

    @Composable
    override fun Content() {

        val navigator = LocalNavigator.currentOrThrow

        RoamioTheme {
            Spacer(modifier = Modifier.height(16.dp))
            Column {
                    IconButton(onClick = { navigator.pop() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                Headers(viewModel.trip.name)
                Row {
                    tripSettingsButton(navigator)
                    backDayButton()
                    forwardDayButton()
                }
                displayDay(navigator)
            }
        }

        DisposableEffect(viewModel) {
            model.attach(viewModel)
            onDispose {
                model.detach(viewModel)
            }
        }
    }

    @Composable
    fun displayDay(navigator: Navigator) {
        Column (
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Headers(title = "Day Events for: " + viewModel.displayDate.toString())
            Spacer(modifier = Modifier.height(16.dp))
            viewModel.dayEvents.forEach {
                val onClickTrip = {
                    // todo: once Events page implemented, put that here
                    //navigator.push()
                }

                EventButton(name = it.name, onClickTrip)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    @Composable
    fun backDayButton() {
        IconButton(onClick = { viewModel.displayBackDay() }) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
        }
    }

    @Composable
    fun forwardDayButton() {
        IconButton(onClick = { viewModel.displayNextDay() }) {
            Icon(Icons.Default.ArrowForward, contentDescription = "Forward")
        }
    }

    @Composable
    fun tripSettingsButton(navigator: Navigator) {
        val onButtonClick = {
            navigator.push(TripSettingsView(model, viewModel.trip))
        }

        IconButton(
            onClick = onButtonClick,
            modifier = Modifier
        ) {
            Icon(
                imageVector = Icons.Default.Settings, // Material Design settings icon
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.primary // optional color
            )
        }
    }

    @Composable
    fun EventButton(name: String, onClick: () -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_background), // Replace with actual image
                contentDescription = "Profile picture of $name",
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
            )

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Black
                )
            ) {
                Text(text = name, fontSize = 18.sp)
            }
        }
    }
}
