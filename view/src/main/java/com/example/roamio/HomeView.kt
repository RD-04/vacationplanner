package com.example.roamio

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.DBInterface
import com.example.domain.Model
import com.example.domain.Trip
import com.example.domain.TripProperties
import com.example.model.MockRepository
import com.example.roamio.ui.theme.RoamioTheme
import kotlinx.coroutines.launch
import java.util.UUID


class HomeView (val model: Model) : Screen {

    private val viewModel = HomeViewModel(model)

    init {
        model.attach(viewModel)
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()

        val italiana = FontFamily(Font(R.font.italiana))
        var trips by remember { mutableStateOf<List<Trip>>(emptyList()) }

        LaunchedEffect(key1 = Unit) {
            trips = viewModel.getUserTrips().toList()
        }

        RoamioTheme {
            Column(modifier = Modifier
                .padding(horizontal = 16.dp)
                .statusBarsPadding()) {
                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Welcome " + viewModel.name, style = TextStyle(
                        fontSize = 24.sp,
                        fontFamily = italiana,
                        fontWeight = FontWeight.Normal,
                    ),
                    )

                    IconButton(onClick = { navigator.push(UserSettingsView(model)) }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Logo()
                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Headers(title = "Trips")
                    Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { /*TODO*/ }) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = "View all trips"
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = {
                            scope.launch {
                                val newTrip = model.createTrip()
                                trips = viewModel.getUserTrips().toList()
                                // Open settings immediately so user can edit details
                                navigator.push(TripSettingsView(model, newTrip))
                            }
                        }) {
                            Text("Create Trip")
                            Spacer(modifier = Modifier.size(8.dp))
                            Icon(Icons.Default.Add, contentDescription = "Create")
                        }
                }
                Spacer(modifier = Modifier.height(16.dp))
                fun onEditClicked(trip: Trip) {
                    navigator.push(TripSettingsView(model, trip))
                }

                TripList(
                    trips = trips,
                    onTripClick = { trip -> navigator.push(TripView(model, trip)) },
                    onEditTrip = { trip -> onEditClicked(trip) },
                    onDeleteTrip = { trip ->
                        scope.launch {
                                model.deleteTrip(trip.id)
                                trips = viewModel.getUserTrips().toList()
                        }
                    },
                    model = model,
                )
                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Button(onClick = {
                        model.logout()
                        model.detach(viewModel)
                        navigator.push(LoginView(model))
                    }) {
                        Icon(
                            Icons.Default.KeyboardArrowLeft,
                            contentDescription = "Logout"
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Logout")
                    }
                }
            }
        }
    }
}

@Composable
fun Logo() {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF7E4)
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.banner),
                contentDescription = "roam.io logo",
                modifier = Modifier.size(200.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}


@Composable
fun TripList(
    trips: List<Trip>,
    onTripClick: (Trip) -> Unit,
    onEditTrip: (Trip) -> Unit,
    onDeleteTrip: (Trip) -> Unit,
    model: Model,
) {
    // In a real app, the image would come from the trip data.
    // Here we just cycle through available drawables for demonstration.
    val images = listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground, R.drawable.banner)
    LazyRow {
        itemsIndexed(trips) { index, trip ->
            val imageRes = images[index % images.size]
            TripCard(
                trip = trip,
                imageResId = imageRes,
                onClick = { onTripClick(trip) },
                onEdit = { onEditTrip(trip) },
                onDelete = { onDeleteTrip(trip) },
                model = model
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripCard(
    trip: Trip,
    imageResId: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    model: Model
) {
    var showMenu by remember { mutableStateOf(false) }
    val totalCost = trip.getEventIds().sumOf { eventId ->
        model.getEvent(eventId)?.cost ?: 0.0
    }

    Card(
        modifier = Modifier
            .padding(end = 16.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box {
            Column {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = "Image for trip from ${trip.tripProperties.origin} to ${trip.tripProperties.destination}",
                    modifier = Modifier
                        .height(150.dp)
                        .fillMaxWidth(),
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "${trip.tripProperties.origin} →")
                    Text(text = trip.tripProperties.destination)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = String.format("$%.2f", totalCost), color = Color.Gray)
                }
            }
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                IconButton(
                    onClick = { showMenu = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options"
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            showMenu = false
                            onEdit()
                        })
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = {
                            showMenu = false
                            onDelete()
                        })
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomePreview() {
    val scope = rememberCoroutineScope()
    val mock = DBInterface(MockRepository())
    val model = Model(mock)
    LaunchedEffect(key1 = Unit) {
        model.login("admin", "1234")
    }

    val trips = mutableListOf(
        Trip(
            primaryUserId = UUID.randomUUID(),
            tripProperties = TripProperties(price = 346.69, origin = "Toronto, CA", destination = "Waterloo, CA")
        ),
        Trip(
            primaryUserId = UUID.randomUUID(),
            tripProperties = TripProperties(price = 314.15, origin = "Waterloo, CA", destination = "Vancouver, CA")
        ),
        Trip(
            primaryUserId = UUID.randomUUID(),
            tripProperties = TripProperties(price = 420.0, origin = "Halifax, CA", destination = "Kyoto")
        )
    )
    val italiana = FontFamily(Font(R.font.italiana))

    RoamioTheme {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "Welcome Jeffrey Avery", style = TextStyle(
                    fontSize = 24.sp,
                    fontFamily = italiana,
                    fontWeight = FontWeight.Normal,
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            Logo()
            Spacer(modifier = Modifier.height(40.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Headers(title = "Trips")
                IconButton(onClick = { /*TODO*/ }) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = "View all trips"
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { }) {
                    Text("Create Trip")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            TripList(trips = trips, onTripClick = { }, onEditTrip = { }, onDeleteTrip = {}, model = model)
        }
    }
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
