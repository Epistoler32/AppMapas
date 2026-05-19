package com.example.taller3.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.taller3.UserList
import com.example.taller3.auth.Login
import com.example.taller3.auth.Register
import com.example.taller3.map.Map
import com.google.firebase.auth.FirebaseAuth

enum class Screens{
    login, register, Map, userlist
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun Navigation(pendingTrackedEmail: String? = null) {
    val navController = rememberNavController()

    // React to a tracking request that arrives from a notification tap
    // (pendingTrackedEmail changes from null → email once Firebase resolves it).
    // Only navigate here if the user is already authenticated; otherwise Login
    // will handle the redirect after sign-in.
    LaunchedEffect(pendingTrackedEmail) {
        if (pendingTrackedEmail != null &&
            FirebaseAuth.getInstance().currentUser != null
        ) {
            navController.navigate("${Screens.Map.name}/$pendingTrackedEmail") {
                // Remove any existing Map/tracking instances from the back-stack
                // so the user doesn't end up with duplicates.
                popUpTo(Screens.Map.name) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = Screens.login.name) {
        composable(route = Screens.login.name) {
            Login(navController, pendingTrackedEmail = pendingTrackedEmail)
        }
        composable(route = Screens.register.name) {
            Register(navController)
        }
        composable(route = Screens.Map.name) {
            Map(navController)
        }
        composable(route = "${Screens.Map.name}/{email}") { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email")
            Map(navController = navController, trackedEmail = email)
        }
        composable(route = Screens.userlist.name) {
            UserList(navController)
        }
    }
}