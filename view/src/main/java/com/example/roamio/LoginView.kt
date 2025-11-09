package com.example.roamio

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.User // todo: this should be removed; all access to data should be via model abstraction
import com.example.domain.Model
import com.example.roamio.ui.theme.RoamioTheme
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow

class LoginView(val model: Model): Screen {
    val viewModel = LoginViewModel(model)

    @Composable
    override fun Content() {
        RoamioTheme {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.White
            ) { innerPadding ->
                LoginScreen(modifier = Modifier.padding(innerPadding))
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
    fun LoginScreen(modifier: Modifier = Modifier) {

        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Roam.io",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(bottom = 64.dp)
            )

            LoginField(value = viewModel.username, onValueChange = { viewModel.username = it }, placeholder = "Username")
            Spacer(modifier = Modifier.height(16.dp))
            LoginField(value = viewModel.password, onValueChange = { viewModel.password = it }, placeholder = "Password", isPassword = true)
            Spacer(modifier = Modifier.height(32.dp))
            LoginButton(onClick = {
                if (viewModel.login()) {
                    navigator.push(HomeView(model))
                } else {
                    Toast.makeText(context, "Invalid Username or Password", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    @Composable
    fun LoginField(value: String, onValueChange: (String) -> Unit, placeholder: String, isPassword: Boolean = false) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            textStyle = TextStyle(fontSize = 18.sp, color = Color.Black),
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.padding(vertical = 12.dp)) {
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
    fun LoginButton(onClick: () -> Unit) {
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
            Text(text = "Login", fontSize = 18.sp)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    val login = LoginView(Model());
    RoamioTheme {
        login.LoginScreen()
    }
}
