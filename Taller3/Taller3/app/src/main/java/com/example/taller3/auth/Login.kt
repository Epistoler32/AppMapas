package com.example.taller3.auth

import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.taller3.navigation.Screens
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging

@Composable
fun Login(
    navController: NavHostController,
    model: LoginViewModel = viewModel(),
    pendingTrackedEmail: String? = null
) {

    val auth = FirebaseAuth.getInstance()

    val user by model.loginState.collectAsState()

    val context = LocalContext.current

    LaunchedEffect(Unit) {

        val currentUser = auth.currentUser

        if (currentUser != null) {
            val destination = if (pendingTrackedEmail != null)
                "${Screens.Map.name}/$pendingTrackedEmail"
            else
                Screens.Map.name

            navController.navigate(destination) {
                popUpTo(Screens.login.name) { inclusive = true }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Bienvenido de nuevo",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(

            value = user.email,

            onValueChange = {
                model.updateEmail(it)
            },

            label = {
                Text("Correo")
            },

            modifier = Modifier.fillMaxWidth(),

            isError = user.emailError.isNotEmpty(),

            supportingText = {

                if (user.emailError.isNotEmpty()) {

                    Text(user.emailError)
                }
            }
        )

        OutlinedTextField(

            value = user.password,

            onValueChange = {
                model.updatePassword(it)
            },

            label = {
                Text("Contrasena")
            },

            modifier = Modifier.fillMaxWidth(),

            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),

            visualTransformation =
                PasswordVisualTransformation(),

            isError = user.passwordError.isNotEmpty(),

            supportingText = {

                if (user.passwordError.isNotEmpty()) {

                    Text(user.passwordError)
                }
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),

            onClick = {

                if (
                    validateForm(
                        model,
                        user.email,
                        user.password
                    )
                ) {

                    auth.signInWithEmailAndPassword(
                        user.email,
                        user.password
                    ).addOnCompleteListener { task ->

                        if (task.isSuccessful) {

                            val firebaseUser =
                                FirebaseAuth
                                    .getInstance()
                                    .currentUser

                            val uid = firebaseUser?.uid

                            FirebaseMessaging.getInstance()
                                .token
                                .addOnSuccessListener { token ->

                                    val db =
                                        FirebaseDatabase
                                            .getInstance()

                                    db.getReference(
                                        "usuarios/$uid/fcmToken"
                                    ).setValue(token)
                                }

                            val prefs =
                                context.getSharedPreferences(
                                    "auth",
                                    0
                                )

                            prefs.edit()
                                .putString(
                                    "email",
                                    user.email
                                )
                                .putString(
                                    "password",
                                    user.password
                                )
                                .apply()


                            val destination = if (pendingTrackedEmail != null)
                                "${Screens.Map.name}/$pendingTrackedEmail"
                            else
                                Screens.Map.name

                            navController.navigate(destination) {
                                popUpTo(Screens.login.name) { inclusive = true }
                            }

                        } else {

                            Toast.makeText(
                                context,
                                "Error al iniciar sesion: ${task.exception?.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        ) {

            Text("Iniciar sesion")
        }

        Button(

            onClick = {

                navController.navigate(
                    Screens.register.name
                )
            },

            modifier = Modifier.fillMaxWidth()

        ) {
            Text("Crear cuenta")
        }

            }
        }
    }
}

fun validateForm(
    model: LoginViewModel,
    email: String,
    password: String
): Boolean {

    if (email.isEmpty()) {

        model.updateEmailError(
            "El correo esta vacio"
        )

        return false

    } else {

        model.updateEmailError("")
    }

    if (!validEmailAddress(email)) {

        model.updateEmailError(
            "Correo no valido"
        )

        return false

    } else {

        model.updateEmailError("")
    }

    if (password.isEmpty()) {

        model.updatePassError(
            "La contrasena esta vacia"
        )

        return false

    } else {

        model.updatePassError("")
    }

    if (password.length < 6) {

        model.updatePassError(
            "La contrasena es demasiado corta"
        )

        return false

    } else {

        model.updatePassError("")
    }

    return true
}

fun validEmailAddress(email: String): Boolean {

    val regex =
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"

    return email.matches(
        regex.toRegex()
    )
}