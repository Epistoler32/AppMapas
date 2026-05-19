package com.example.taller3

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.taller3.navigation.Navigation
import com.example.taller3.ui.theme.Taller3Theme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

lateinit var database: FirebaseDatabase
lateinit var auth: FirebaseAuth

class MainActivity : ComponentActivity() {

    private var pendingTrackedEmail by mutableStateOf<String?>(null)
    @ExperimentalMaterial3Api
    @RequiresApi(Build.VERSION_CODES.S)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        enableEdgeToEdge()
        createNotificationChannel()

        // Check whether the activity was launched from a notification tap
        handleNotificationIntent(intent)

        setContent {
            Taller3Theme {
                Surface {
                    Navigation(pendingTrackedEmail = pendingTrackedEmail)
                }
            }
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }



    private fun handleNotificationIntent(intent: Intent?) {
        val uid = intent?.getStringExtra("uid") ?: return
        FirebaseDatabase.getInstance()
            .getReference("usuarios/$uid/email")
            .get()
            .addOnSuccessListener { snapshot ->
                val email = snapshot.getValue(String::class.java)
                if (!email.isNullOrBlank()) {
                    pendingTrackedEmail = email
                }
            }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                "notification_fcm",
                "Notificaciones FCM",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Canal para notificaciones FCM"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}