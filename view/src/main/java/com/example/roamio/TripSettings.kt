package com.example.roamio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
//import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.roamio.ui.theme.RoamioTheme

class TripSettings : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoamioTheme {
                PageTitle()
                Column (modifier = Modifier.padding(16.dp).offset(y=50.dp)) {
                    Title(
                        title = "Title"
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Members()
                }
            }
        }
    }
}

@Composable
fun PageTitle() {
    Text(
        text = "Trip Settings",
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun Title(title: String) {
    val text = remember { mutableStateOf(title) }

    BasicTextField(
        value = text.value,
        onValueChange = { text.value = it },
        modifier = Modifier.fillMaxWidth(),
        textStyle = TextStyle(
            fontSize = 40.sp,
            color = Color.Gray
        ),
    )
}

@Composable
fun Headers(title: String) {
    Text (
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun Members() {
    val names = listOf("Helena Hills", "Jerome Williams", "Kevin Holland")

    Column (modifier = Modifier.offset(y = 15.dp)) {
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
        names.forEach {
            MemberItem(name = it)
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


@Preview(showBackground = true)
@Composable
fun GreetingPreview2() {
    RoamioTheme {
        Column (modifier = Modifier.padding(16.dp).offset(y=20.dp)) {
            PageTitle()
            Column (modifier = Modifier.offset(y=30.dp)) {
                Title(
                    title = "Title"
                )
                Spacer(modifier = Modifier.height(16.dp))
                Members()
            }
        }
    }
}
