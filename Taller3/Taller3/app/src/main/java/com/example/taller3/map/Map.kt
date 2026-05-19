package com.example.taller3.map

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.Location.distanceBetween
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.example.taller3.auth.User
import com.example.taller3.navigation.Screens
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@RequiresApi(Build.VERSION_CODES.S)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Map(
    navController: NavHostController,
    trackedEmail: String? = null
) {

    val context = LocalContext.current

    val locations = remember {
        mutableStateListOf<LocationsModel>()
    }

    val cameraPositionState =
        rememberCameraPositionState()

    val fusedLocationClient =
        remember {
            LocationServices
                .getFusedLocationProviderClient(context)
        }

    var currentLocation by remember {
        mutableStateOf<LatLng?>(null)
    }

    var permissionGranted by remember {
        mutableStateOf(false)
    }

    var firstUpdate by remember {
        mutableStateOf(true)
    }

    var available by remember {
        mutableStateOf(false)
    }

    var trackedUserLocation by remember {
        mutableStateOf<LatLng?>(null)
    }

    var trackedUserName by remember {
        mutableStateOf("")
    }

    var distanceText by remember {
        mutableStateOf("")
    }

    fun updateUserLocation(location: Location) {

        val userLatLng = LatLng(
            location.latitude,
            location.longitude
        )

        currentLocation = userLatLng

        val uid =
            FirebaseAuth.getInstance()
                .currentUser?.uid

        if (uid != null) {

            FirebaseDatabase
                .getInstance()
                .getReference("usuarios/$uid/latitud")
                .setValue(location.latitude)

            FirebaseDatabase
                .getInstance()
                .getReference("usuarios/$uid/longitud")
                .setValue(location.longitude)
        }

        if (firstUpdate) {

            cameraPositionState.move(
                CameraUpdateFactory.newLatLngZoom(
                    userLatLng,
                    15f
                )
            )

            firstUpdate = false
        }
    }

    // PERMISO UBICACIÓN
    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission()
        ) { isGranted ->

            permissionGranted = isGranted

            Toast.makeText(
                context,
                if (isGranted)
                    "Ubicación permitida"
                else
                    "Permiso de ubicación denegado",
                Toast.LENGTH_SHORT
            ).show()
        }

    // PERMISO NOTIFICACIONES
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission()
        ) { isGranted ->

            Toast.makeText(
                context,
                if (isGranted)
                    "Notificaciones permitidas"
                else
                    "Permiso de notificaciones denegado",
                Toast.LENGTH_SHORT
            ).show()
        }

    // PEDIR PERMISOS AL ABRIR
    LaunchedEffect(Unit) {

        // UBICACIÓN
        permissionGranted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!permissionGranted) {

            locationPermissionLauncher.launch(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        // NOTIFICACIONES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val notificationPermissionGranted =
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!notificationPermissionGranted) {

                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    // ACTUALIZAR UBICACIÓN
    LaunchedEffect(permissionGranted) {

        if (permissionGranted) {

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->

                    if (location != null) {

                        updateUserLocation(location)
                    }
                }

            val locationRequest =
                LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    Long.MAX_VALUE
                )
                    .setMinUpdateDistanceMeters(30f)
                    .build()

            val locationCallback =
                object : LocationCallback() {

                    override fun onLocationResult(
                        result: LocationResult
                    ) {

                        val location =
                            result.lastLocation ?: return

                        updateUserLocation(location)
                    }
                }

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                context.mainLooper
            )
        }
    }

    // CARGAR LOCACIONES
    LaunchedEffect(Unit) {

        FirebaseDatabase
            .getInstance()
            .getReference("locations")
            .get()
            .addOnSuccessListener { snapshot ->

                snapshot.children.forEach { child ->

                    val location =
                        child.getValue(
                            LocationsModel::class.java
                        )

                    if (location != null) {

                        locations.add(location)
                    }
                }
            }
    }

    // DISPONIBILIDAD
    LaunchedEffect(Unit) {

        val uid =
            FirebaseAuth.getInstance()
                .currentUser?.uid

        if (uid != null) {

            FirebaseDatabase
                .getInstance()
                .getReference(
                    "usuarios/$uid/available"
                )
                .get()
                .addOnSuccessListener { snapshot ->

                    available =
                        snapshot.value as Boolean
                }
        }
    }

    // TRACKING
    LaunchedEffect(trackedEmail) {

        if (trackedEmail != null) {

            FirebaseDatabase
                .getInstance()
                .getReference("usuarios")
                .addValueEventListener(

                    object : ValueEventListener {

                        override fun onDataChange(
                            snapshot: DataSnapshot
                        ) {

                            snapshot.children.forEach { child ->

                                val user =
                                    child.getValue(
                                        User::class.java
                                    )

                                if (
                                    user != null &&
                                    user.email == trackedEmail
                                ) {

                                    val latLng = LatLng(
                                        user.latitud,
                                        user.longitud
                                    )

                                    trackedUserLocation = latLng

                                    trackedUserName =
                                        user.nombre

                                    cameraPositionState.move(
                                        CameraUpdateFactory
                                            .newLatLngZoom(
                                                latLng,
                                                15f
                                            )
                                    )

                                    if (currentLocation != null) {

                                        val result =
                                            FloatArray(1)

                                        distanceBetween(
                                            currentLocation!!.latitude,
                                            currentLocation!!.longitude,
                                            user.latitud,
                                            user.longitud,
                                            result
                                        )

                                        distanceText =
                                            "Distancia: ${
                                                result[0].toInt()
                                            } metros"
                                    }
                                }
                            }
                        }

                        override fun onCancelled(
                            error: DatabaseError
                        ) {
                        }
                    }
                )
        }
    }

    Scaffold(

        topBar = {

            TopAppBar(

                title = {
                    Text("Mapa")
                },

                actions = {

                    Button(

                        onClick = {

                            navController.navigate(
                                Screens.userlist.name
                            )
                        }

                    ) {

                        Text("Usuarios")
                    }

                    FilledIconButton(

                        colors =
                            IconButtonDefaults
                                .filledIconButtonColors(

                                    containerColor =
                                        if (available)
                                            Color(0xFF4CAF50)
                                        else
                                            Color(0xFFF44336)
                                ),

                        onClick = {

                            val uid =
                                FirebaseAuth.getInstance()
                                    .currentUser?.uid

                            if (uid != null) {

                                val newValue =
                                    !available

                                FirebaseDatabase
                                    .getInstance()
                                    .getReference(
                                        "usuarios/$uid/available"
                                    )
                                    .setValue(newValue)
                                    .addOnSuccessListener {

                                        available = newValue

                                        Toast.makeText(
                                            context,
                                            if (available)
                                                "Estás disponible"
                                            else
                                                "Estás desactivado",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        }

                    ) {

                        Icon(

                            imageVector =
                                if (available)
                                    Icons.Default.Check
                                else
                                    Icons.Default.Close,

                            contentDescription =
                                if (available)
                                    "Disponible"
                                else
                                    "Desactivado",

                            tint = Color.White
                        )
                    }

                    Button(

                        onClick = {

                            val user =
                                FirebaseAuth.getInstance()
                                    .currentUser

                            if (user != null) {

                                FirebaseDatabase
                                    .getInstance()
                                    .getReference(
                                        "usuarios/${user.uid}/available"
                                    )
                                    .setValue(false)
                                    .addOnSuccessListener {

                                        FirebaseAuth
                                            .getInstance()
                                            .signOut()

                                        navController.navigate(
                                            Screens.login.name
                                        ) {

                                            popUpTo(
                                                Screens.Map.name
                                            ) {
                                                inclusive = true
                                            }

                                            launchSingleTop = true
                                        }
                                    }
                            }
                        },

                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = Color.Blue
                            )
                    ) {

                        Text("Log out")
                    }
                },

                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Cyan
                    )
            )
        }

    ) { paddingValues ->

        Box {

            GoogleMap(

                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),

                cameraPositionState =
                    cameraPositionState,

                properties = MapProperties(
                    isMyLocationEnabled =
                        permissionGranted
                )

            ) {

                locations.forEach { location ->

                    Marker(

                        state = MarkerState(

                            position = LatLng(
                                location.latitude,
                                location.longitude
                            )
                        ),

                        title = location.name
                    )
                }

                trackedUserLocation?.let {

                    Marker(

                        state = MarkerState(
                            position = it
                        ),

                        title = trackedUserName,

                        snippet = distanceText
                    )
                }
            }
        }
    }
}