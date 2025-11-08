package com.example.roamio

import android.widget.Toast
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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


import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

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
                    getAiSuggestionButton()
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
    fun getAiSuggestionButton() {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()

        IconButton(onClick = {
            coroutineScope.launch {
                val success = viewModel.getAiSuggestion() // suspend function
                if (!success) {
                    Toast.makeText(context, "AI is feeling sleepy rn...", Toast.LENGTH_SHORT).show()
                }
            }
        }) {
            Icon(Robot, contentDescription = "Get an AI-recommendation for an event for the day")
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
