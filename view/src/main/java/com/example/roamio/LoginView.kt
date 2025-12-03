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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.Model
import com.example.roamio.ui.theme.RoamioTheme
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.example.domain.DBInterface
import com.example.model.MockRepository
import kotlinx.coroutines.launch

class LoginView(val model: Model): Screen {
    // It's better to create the ViewModel inside the Composable
    // so it can be recreated with the right context if needed.

    @Composable
    override fun Content() {
        // The ViewModel is created once and remembered across recompositions.
        val viewModel = remember { LoginViewModel(model) }

        RoamioTheme {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.White
            ) { innerPadding ->
                LoginScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
            }
        }
    }

    @Composable
    fun LoginScreen(viewModel: LoginViewModel, modifier: Modifier = Modifier) {

        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        var isLoading by remember { mutableStateOf(false) }

        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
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

            LoginField(value = viewModel.username, onValueChange = { viewModel.username = it }, placeholder = "Email")
            Spacer(modifier = Modifier.height(16.dp))
            LoginField(value = viewModel.password, onValueChange = { viewModel.password = it }, placeholder = "Password", isPassword = true)
            Spacer(modifier = Modifier.height(32.dp))
                LoginButton(onClick = {
                    // Launch a coroutine to call the suspend function
                    scope.launch {
                        isLoading = true
                        val success = viewModel.login()
                        if (success) {
                            // Navigate to the Home screen as soon as authentication succeeds
                            isLoading = false
                            navigator.push(HomeView(model))

                            // Perform heavier initialization (trips, events, etc.)
                            // in the background so the UI doesn't wait on it.
                            scope.launch {
                                model.initialize()
                            }
                        } else {
                            isLoading = false
                            Toast.makeText(context, "Invalid Username or Password", Toast.LENGTH_SHORT).show()
                        }
                    }
                }, enabled = !isLoading)
            Spacer(modifier = Modifier.height(16.dp))
                SignUpButton(onClick = {
                    navigator.push(SignUpView(model))
                }, enabled = !isLoading)
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x88000000))
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }
            }
        }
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
    fun LoginButton(onClick: () -> Unit, enabled: Boolean = true) {
        Button(
            onClick = onClick,
            enabled = enabled,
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

    @Composable
    fun SignUpButton(onClick: () -> Unit, enabled: Boolean = true) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black,
                contentColor = Color.White
            )
        ) {
            Text(text = "Sign Up", fontSize = 18.sp)
        }
    }


@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    // Use MockRepository for the preview so it doesn't need a real database
    val mockRepo = MockRepository()
    // We need to initialize the mock repo for the model to work
    LaunchedEffect(Unit) {
        mockRepo.initialize()
    }
    val model = Model(DBInterface(mockRepo))
    val loginView = LoginView(model)

    RoamioTheme {
        // You need a Navigator to preview a Screen
        Navigator(loginView)
    }
}
