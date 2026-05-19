package com.example.taller3.auth

data class User(
    val nombre: String="",
    val apellido: String="",
    val email:String="",
    val identificacion:String="",
    val latitud: Double=0.0,
    val photoUrl:String="",
    val longitud:Double=0.0,
    val fcmToken: String = "",
    val available: Boolean=false
)