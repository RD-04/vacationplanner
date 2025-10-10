package com.example.roamio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.Paragraph
import androidx.compose.ui.tooling.preview.Preview
import com.example.roamio.ui.theme.RoamioTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement

import com.example.domain.User

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoamioTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Column(modifier = Modifier.padding(16.dp)) {
        // TODO: move object instantiation to MVVM architecture

        val user = User("admin", "1234")

        print(user.loggedIn)

        // TODO: un-hardcode login logic
        Text(user.sayHello(), modifier = modifier)

        if (user.loggedIn) {
            Text("Logged in!", modifier = modifier)
        } else {
            Text("Failed to log in!", modifier = modifier)
            return@Column
        }

        Column(modifier = Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("Displaying Trips:", modifier = modifier)
            val userTrips = user.listTrips()
            user.listTrips().forEach { trip ->
                Text(trip)
            }
        }

        user.logout()
        if (!user.loggedIn) {
            Text("Logged Out!", modifier = modifier)
        } else {
            Text("Failed to log out!", modifier = modifier)
            return@Column
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    RoamioTheme {
        Greeting("Android")
    }
}