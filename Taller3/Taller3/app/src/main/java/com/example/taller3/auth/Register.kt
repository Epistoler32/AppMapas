package com.example.taller3.auth

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.taller3.auth.User
import com.example.taller3.navigation.Screens
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging

@Composable
fun Register(navController: NavHostController, model: RegisterViewModel = viewModel()
) {
    val state by model.registerState.collectAsState()
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextField(
            value = state.nombre,
            onValueChange = { model.updateName(it) },
            label = { Text("First Name") },
            modifier = Modifier.fillMaxWidth(),
            isError = state.nombreError.isNotEmpty(),
            supportingText = {
                if (state.nombreError.isNotEmpty()) {
                    Text(state.nombreError)
                }
            }
        )
        TextField(
            value = state.apellido,
            onValueChange = { model.updateLastName(it) },
            label = { Text("Last Name") },
            modifier = Modifier.fillMaxWidth(),
            isError = state.apellidoError.isNotEmpty(),
            supportingText = {
                if (state.apellidoError.isNotEmpty()) {
                    Text(state.apellidoError)
                }
            }
        )
        TextField(
            value = state.email,
            onValueChange = { model.updateEmail(it) },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            isError = state.emailError.isNotEmpty(),
            supportingText = {
                if (state.emailError.isNotEmpty()) {
                    Text(state.emailError)
                }
            }
        )
        TextField(
            value = state.password,
            onValueChange = { model.updatePassword(it)},
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            visualTransformation = PasswordVisualTransformation(),
            isError = state.passwordError.isNotEmpty(),
            supportingText = {
                if (state.passwordError.isNotEmpty()) {
                    Text(state.passwordError)
                }
            }
        )
        TextField(
            value = state.identificacion,
            onValueChange = { model.updateIdentificacion(it) },
            label = { Text("Identification Number") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            onClick = {
                if (validateRegisterForm(model, state)) {
                    val auth = FirebaseAuth.getInstance()
                    auth.createUserWithEmailAndPassword(
                        state.email,
                        state.password
                    ).addOnCompleteListener { task ->
                        if (task.isSuccessful) {

                            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->

                                val user = auth.currentUser
                                val database = FirebaseDatabase.getInstance()
                                val myRef = database.getReference("usuarios/${user?.uid}")

                                val myUser = User(
                                    nombre = state.nombre,
                                    apellido = state.apellido,
                                    email = state.email,
                                    identificacion = state.identificacion,
                                    latitud = 0.0,
                                    longitud = 0.0,
                                    photoUrl = "",
                                    fcmToken = token
                                )

                                myRef.setValue(myUser).addOnCompleteListener {
                                    val profileUpdates = UserProfileChangeRequest.Builder()
                                        .setDisplayName("${state.nombre} ${state.apellido}")
                                        .build()

                                    user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                                        navController.navigate(Screens.login.name) {
                                            popUpTo(Screens.register.name) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                myRef.setValue(myUser).addOnCompleteListener {
                                    val profileUpdates = UserProfileChangeRequest.Builder().setDisplayName("${state.nombre} ${state.apellido}").build()
                                    user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                                        navController.navigate(Screens.login.name) {
                                            popUpTo(Screens.register.name){
                                                inclusive=true
                                            }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                        } else {
                            Toast.makeText(
                                context,
                                "Error: ${task.exception?.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        ) {
            Text("Register")
        }
    }
}
fun validateRegisterForm(model: RegisterViewModel, state: RegisterState): Boolean {
    var isValid = true
    if (state.nombre.isEmpty()) {
        model.updateNameError("Name is empty"); isValid = false } else { model.updateNameError("") }
    if (state.apellido.isEmpty()) {
        model.updateLastError("Last name is empty"); isValid = false } else { model.updateLastError("") }
    if (!validEmailAddress(state.email)) {
        model.updateEmailError("Not a valid address"); isValid = false } else { model.updateEmailError("") }
    if (state.password.length < 6) {
        model.updatePassError("Password must be 6+ chars"); isValid = false } else { model.updatePassError("") }
    return isValid
}