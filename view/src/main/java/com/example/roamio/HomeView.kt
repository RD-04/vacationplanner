package com.example.roamio

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.Model
import com.example.roamio.ui.theme.RoamioTheme
import kotlin.collections.forEach
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.Font


class HomeView (val model: Model) : Screen {

    val viewModel = HomeViewModel(model)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        val onClickLogout = {
            model.logout()
            model.detach(viewModel)
            navigator.popUntilRoot()
        }

        val italiana = FontFamily(Font(R.font.italiana))

        RoamioTheme {
            Column (modifier = Modifier.padding(16.dp)) {
                Spacer(modifier = Modifier.height(24.dp))
                Row {
                    Text("Welcome " + viewModel.name, style = TextStyle(
                        fontSize = 24.sp,
                        fontFamily = italiana,
                        fontWeight = FontWeight.Normal,
                        ),
                        modifier = Modifier.padding(16.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    userSettingsButton(navigator)
                }

                CenteredImageHorizontal()

                TripList(navigator)
                LogoutButton(onClickLogout)
            }
        }
    }

    @Composable
    fun userSettingsButton(navigator: Navigator) {
        val onButtonClick = {
            navigator.push(UserSettingsView(model))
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
    fun TripList(navigator: Navigator) {
        Spacer(modifier = Modifier.height(40.dp))
        Row {
            Headers(title = "Trips")
            AddTripButton()
        }
        Column (
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            viewModel.trips.forEach {
                val onClickTrip = {
                    navigator.push(TripView(model, it))
                }

                TripButton(name = it.name, onClickTrip)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    @Composable
    fun TripButton(name: String, onClick: () -> Unit) {
        Row (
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

    @Composable
    fun TripListMock(onClick: () -> Unit) {
        val trips = mutableListOf<String>("Japan", "Italy", "Peru")

        Column (
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Headers(title = "Trips")
            Spacer(modifier = Modifier.height(16.dp))
            trips.forEach {
                TripButton(name = it, onClick)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    @Composable
    fun LogoutButton(onClick: () -> Unit) {

        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black,
                contentColor = Color.White
            )
        ) {
            Text(text = "Logout", fontSize = 18.sp)
        }
    }

    @Composable
    fun AddTripButton() {
        val onClick = {
            viewModel.createTrip()
        }

        IconButton(
            onClick = onClick,
            modifier = Modifier
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Create a default trip",
                tint = MaterialTheme.colorScheme.primary // optional color
            )
        }
    }

    @Composable
    fun CenteredImageHorizontal() {
        Box(
            modifier = Modifier
                .fillMaxWidth() // Fill the width only
                .padding(top = 16.dp), // Optional top padding
            contentAlignment = Alignment.TopCenter // Center horizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.banner),
                contentDescription = "Centered Square Image",
                modifier = Modifier.size(360.dp), // Fixed size for square
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview2() {
//    val model = Model()
//    model.login("admin", "1234")
//    val home = HomeView(model)
//
//    RoamioTheme {
//        Column {
//            home.TripListMock(onClick = {})
//            home.LogoutButton(onClick = {})
//        }
//    }
}

// global
@Composable
fun Headers(title: String) {
    Text (
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )
}

