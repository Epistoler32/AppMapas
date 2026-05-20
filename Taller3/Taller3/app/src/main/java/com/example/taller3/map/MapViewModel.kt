package com.example.taller3.map

import com.google.android.gms.maps.model.LatLng
import android.location.Location
import androidx.lifecycle.ViewModel
import com.example.taller3.auth.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.*

data class MapState(

    val currentLocation: LatLng? = null,
    val trackedUserLocation: LatLng? = null,
    val trackedUserName: String = "",
    val distanceText: String = "",
    val available: Boolean = false,
    val permissionGranted: Boolean = false
)

class MapViewModel : ViewModel() {
    private val _state = MutableStateFlow(MapState())
    val state = _state.asStateFlow()
    fun updatePermission(granted: Boolean) {
        _state.update { it.copy(permissionGranted = granted) }
    }

    fun updateCurrentLocation(location: LatLng) {
        _state.update { it.copy(currentLocation = location)
        }
    }

    fun updateAvailability(available: Boolean) {
        _state.update { it.copy(available = available) }
    }
    fun updateTrackedUserLocation(location: LatLng) {
        _state.update { it.copy(trackedUserLocation = location) }
    }
    fun updateTrackedUserName(name: String) {
        _state.update {
            it.copy(trackedUserName = name)
        }
    }
    fun updateDistanceText(text: String) {
        _state.update { it.copy(distanceText = text) }
    }
}