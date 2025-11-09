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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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



class UserSettingsView (val model: Model): Screen {

    val viewModel = UserSettingsViewModel(model)

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        RoamioTheme {
            Spacer(modifier = Modifier.height(16.dp))
            PageTitle()
            Column {
                Spacer(modifier = Modifier.height(96.dp))
                Row {
                    textFieldButton(viewModel.name, onValueChange = { viewModel.name = it }, placeholder = "Name")
                }
                textFieldConfirmButton(onClick = {viewModel.updateName()})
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
    fun PageTitle() {
        val navigator = LocalNavigator.currentOrThrow

        Column {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navigator.pop() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "User Settings",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(48.dp)) // Spacer for centering
            }
        }
    }

    @Composable
    fun textFieldButton(value: String, onValueChange: (String) -> Unit, placeholder: String) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 18.sp, color = Color.Black),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(0.8f),
            decorationBox = { innerTextField ->
                Box() {
                    if (value.isEmpty()) {
                        Text(text = placeholder, color = Color.Gray, fontSize = 18.sp)
                    }
                    innerTextField()
                }
            }
        )
        Divider(color = Color.Gray, thickness = 1.dp)
    }

    @Composable
    fun textFieldConfirmButton(onClick: () -> Unit) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black,
                contentColor = Color.White
            )
        ) {
            Text(text = "Confirm", fontSize = 18.sp)
        }
    }
}



