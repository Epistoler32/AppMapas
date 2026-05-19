package com.example.taller3.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.taller3.UserList
import com.example.taller3.auth.Login
import com.example.taller3.auth.Register
import com.example.taller3.map.Map

enum class Screens{
    login, register, Map, userlist
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun Navigation(){
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screens.login.name){
        composable(route = Screens.login.name){
            Login(navController)
        }
        composable(route = Screens.register.name){
            Register(navController)
        }
        composable(route = Screens.Map.name
        ){
            Map(navController)
        }
        composable(route = "${Screens.Map.name}/{email}") { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email")
            Map(navController = navController, trackedEmail = email)
        }
        composable(route = Screens.userlist.name){
            UserList(navController)
        }
    }
}