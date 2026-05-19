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

    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),

        verticalArrangement = Arrangement.Center,

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        TextField(

            value = user.email,

            onValueChange = {
                model.updateEmail(it)
            },

            label = {
                Text("Email")
            },

            modifier = Modifier.fillMaxWidth(),

            isError = user.emailError.isNotEmpty(),

            supportingText = {

                if (user.emailError.isNotEmpty()) {

                    Text(user.emailError)
                }
            }
        )

        TextField(

            value = user.password,

            onValueChange = {
                model.updatePassword(it)
            },

            label = {
                Text("Password")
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

                            // If we arrived from a notification, open the tracking map.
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
                                "Login error: ${task.exception?.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        ) {

            Text("Login")
        }

        Button(

            onClick = {

                navController.navigate(
                    Screens.register.name
                )
            },

            modifier = Modifier.fillMaxWidth()

        ) {

            Text("Register")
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
            "Email is empty"
        )

        return false

    } else {

        model.updateEmailError("")
    }

    if (!validEmailAddress(email)) {

        model.updateEmailError(
            "Not a valid address"
        )

        return false

    } else {

        model.updateEmailError("")
    }

    if (password.isEmpty()) {

        model.updatePassError(
            "Password is empty"
        )

        return false

    } else {

        model.updatePassError("")
    }

    if (password.length < 6) {

        model.updatePassError(
            "Password is too short"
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