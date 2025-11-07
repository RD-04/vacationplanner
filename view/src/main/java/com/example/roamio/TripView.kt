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
                Headers(viewModel.name)
                Row {
                    tripSettingsButton(navigator)
                }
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
    fun displayDay() {

    }

    @Composable
    fun backDayButton() {

    }

    @Composable
    fun forwardDayButton() {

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
}
