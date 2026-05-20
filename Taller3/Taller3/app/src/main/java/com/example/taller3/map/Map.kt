package com.example.taller3.map

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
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
import androidx.lifecycle.viewmodel.compose.viewModel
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
fun Map(navController: NavHostController, trackedEmail: String? = null, model: MapViewModel = viewModel()) {
    val state by model.state.collectAsState()
    val context = LocalContext.current
    val locations = remember { mutableStateListOf<LocationsModel>() }
    val cameraPositionState = rememberCameraPositionState()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var firstUpdate by remember { mutableStateOf(true) }
    var trackingFirstUpdate by remember { mutableStateOf(true) }
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0
        val latDistance = Math.toRadians(lat2 - lat1)
        val lonDistance = Math.toRadians(lon2 - lon1)
        val a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2) + (Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2))
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        val result = earthRadius * c
        return Math.round(result * 100.0) / 100.0
    }
    fun updateUserLocation(location: Location) {
        val userLatLng = LatLng(
            location.latitude,
            location.longitude
        )
        model.updateCurrentLocation(userLatLng)
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            FirebaseDatabase.getInstance().getReference("usuarios/$uid/latitud").setValue(location.latitude)
            FirebaseDatabase.getInstance().getReference("usuarios/$uid/longitud").setValue(location.longitude)
        }

        if (firstUpdate && trackedEmail == null) {
            cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(
                    userLatLng,
                    15f
                )
            )
            firstUpdate = false
        }
    }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) { isGranted ->
            model.updatePermission(isGranted)
            Toast.makeText(
                context,
                if (isGranted)
                    "Ubicación permitida"
                else
                    "Permiso de ubicación denegado",
                Toast.LENGTH_SHORT
            ).show()
        }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) { isGranted ->
            Toast.makeText(
                context,
                if (isGranted)
                    "Notificaciones permitidas"
                else
                    "Permiso de notificaciones denegado",
                Toast.LENGTH_SHORT
            ).show()
        }
    LaunchedEffect(Unit) {
        val granted =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        model.updatePermission(granted)
        if (!granted) {
            locationPermissionLauncher.launch(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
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

    LaunchedEffect(state.permissionGranted) {
        if (state.permissionGranted) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    if (location != null) {
                        updateUserLocation(location)
                    }
                }
            val locationRequest =
                LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    5000L
                ).setMinUpdateDistanceMeters(30f).build()
            val locationCallback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        val location = result.lastLocation ?: return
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

    LaunchedEffect(Unit) {
        FirebaseDatabase.getInstance().getReference("locations").get().addOnSuccessListener { snapshot ->
            snapshot.children.forEach { child ->
                val location = child.getValue(LocationsModel::class.java)
                if (location != null) {
                    locations.add(location)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            FirebaseDatabase.getInstance().getReference("usuarios/$uid/available").get().addOnSuccessListener { snapshot ->
                val available = snapshot.value as? Boolean ?: false
                model.updateAvailability(available)
            }
        }
    }
    LaunchedEffect(trackedEmail) {
        if (trackedEmail != null) {
            FirebaseDatabase.getInstance().getReference("usuarios").addValueEventListener(
                object : ValueEventListener {
                    override fun onDataChange(
                        snapshot: DataSnapshot
                        ) {
                            snapshot.children.forEach { child ->
                                val user = child.getValue(User::class.java)
                                if (user != null && user.email == trackedEmail) {
                                    val latLng = LatLng(
                                        user.latitud,
                                        user.longitud
                                    )
                                    model.updateTrackedUserLocation(latLng)
                                    model.updateTrackedUserName(user.nombre)
                                    if (trackingFirstUpdate) {
                                        cameraPositionState.move(
                                            CameraUpdateFactory.newLatLngZoom(
                                                latLng,
                                                15f
                                            )
                                        )
                                        trackingFirstUpdate = false
                                    } else {
                                        cameraPositionState.move(
                                            CameraUpdateFactory.newLatLng(
                                                latLng
                                            )
                                        )
                                    }
                                    if (state.currentLocation != null) {
                                        val distance = calculateDistance(
                                            state.currentLocation!!.latitude,
                                            state.currentLocation!!.longitude,
                                            user.latitud,
                                            user.longitud
                                        )
                                        model.updateDistanceText("Distancia: $distance km")
                                    }
                                }
                            }
                        }
                    override fun onCancelled(error: DatabaseError) {}
                }
            )
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mapa") },
                actions = {
                    Button(
                        onClick = { navController.navigate(Screens.userlist.name) }
                    ) { Text("Usuarios") }
                    FilledIconButton(
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (state.available) Color(0xFF4CAF50) else Color(0xFFF44336)),
                        onClick = {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid != null) {
                                val newValue = !state.available
                                FirebaseDatabase.getInstance().getReference("usuarios/$uid/available").setValue(newValue).addOnSuccessListener {
                                    model.updateAvailability(newValue)
                                        Toast.makeText(
                                            context,
                                            if (newValue)
                                                "Estás disponible"
                                            else
                                                "Estás desactivado",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        }
                    ) {
                        Icon(imageVector = if (state.available) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = if (state.available) "Disponible" else "Desactivado",
                            tint = Color.White
                        )
                    }
                    Button(
                        onClick = {
                            val user = FirebaseAuth.getInstance().currentUser
                            if (user != null) {
                                FirebaseDatabase.getInstance().getReference("usuarios/${user.uid}/available").setValue(false).addOnSuccessListener {
                                    FirebaseAuth.getInstance().signOut()
                                    navController.navigate(Screens.login.name) {
                                        popUpTo(Screens.Map.name) {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Blue)
                    ) {
                        Text("Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Cyan)
            )
        }
    ) { paddingValues ->
        Box {
            GoogleMap(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = state.permissionGranted)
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
                state.trackedUserLocation?.let {
                    Marker(
                        state =
                            MarkerState(
                                position = it
                            ),
                        title = state.trackedUserName,
                        snippet = state.distanceText
                    )
                }
            }
        }
    }
}