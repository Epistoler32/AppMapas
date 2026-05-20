package com.example.taller3.auth

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.taller3.navigation.Screens
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage

@Composable
fun Register(navController: NavHostController, model: RegisterViewModel = viewModel()) {
    val state by model.registerState.collectAsState()
    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        model.updatePhotoUri(uri)
    }
    val galleryPermissionLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            imagePickerLauncher.launch("image/*")
        } else {
            Toast.makeText(context, "Permiso denegado", Toast.LENGTH_SHORT).show()
        }
    }
    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Crea tu cuenta",
                    style = MaterialTheme.typography.headlineSmall
                )
                state.photoUri?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    )
                }
                Button(
                    onClick = {
                        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_IMAGES
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            imagePickerLauncher.launch("image/*")
                        } else {
                            galleryPermissionLauncher.launch(permission)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seleccionar foto")
                }
                OutlinedTextField(
                    value = state.nombre,
                    onValueChange = { model.updateName(it) },
                    label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = state.nombreError.isNotEmpty(),
                    supportingText = { if (state.nombreError.isNotEmpty()) {
                            Text(state.nombreError)
                        }
                    }
                )
                OutlinedTextField(
                    value = state.apellido,
                    onValueChange = { model.updateLastName(it) },
                    label = { Text("Apellido") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = state.apellidoError.isNotEmpty(),
                    supportingText = { if (state.apellidoError.isNotEmpty()) {
                        Text(state.apellidoError)
                    }
                    }
                )
                OutlinedTextField(
                    value = state.email,
                    onValueChange = { model.updateEmail(it) },
                    label = { Text("Correo") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = state.emailError.isNotEmpty(),
                    supportingText = { if (state.emailError.isNotEmpty()) {
                            Text(state.emailError)
                        }
                    }
                )

                OutlinedTextField(
                    value = state.password,
                    onValueChange = { model.updatePassword(it) },
                    label = { Text("Contrasena") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                    isError = state.passwordError.isNotEmpty(),
                    supportingText = { if (state.passwordError.isNotEmpty()) {
                        Text(state.passwordError)
                    }
                    }
                )

                OutlinedTextField(
                    value = state.identificacion,
                    onValueChange = { model.updateIdentificacion(it) },
                    label = { Text("Identificacion") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (validateRegisterForm(model, state)) {
                            registerUser(
                                state = state,
                                context = context,
                                navController = navController
                            )
                        }
                    }
                ) {
                    Text("Registrarse")
                }
            }
        }
    }
}

fun registerUser(state: RegisterState, context: android.content.Context, navController: NavHostController) {
    val auth = FirebaseAuth.getInstance()
    auth.createUserWithEmailAndPassword(
        state.email,
        state.password
    ).addOnCompleteListener { task ->
        if (task.isSuccessful) {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                val user = auth.currentUser
                if (state.photoUri != null) {
                    uploadProfileImage(
                        uri = state.photoUri,
                        uid = user?.uid ?: "",
                        state = state,
                        token = token,
                        navController = navController,
                        user = user
                    )
                } else {
                    saveUserInDatabase(
                        state = state,
                        imageUrl = "",
                        token = token,
                        navController = navController,
                        user = user
                    )
                }
            }
        } else {
            Toast.makeText(context, task.exception?.message, Toast.LENGTH_LONG).show()
        }
    }
}

fun uploadProfileImage(uri: Uri, uid: String, state: RegisterState, token: String, navController: NavHostController, user: FirebaseUser?) {
    val storageRef = FirebaseStorage.getInstance().reference.child("profile_images/$uid.jpg")
    storageRef.putFile(uri).continueWithTask {
            storageRef.downloadUrl
    }.addOnSuccessListener { downloadUrl ->
        saveUserInDatabase(
            state = state,
            imageUrl = downloadUrl.toString(),
            token = token,
            navController = navController,
            user = user
        )
    }
}

fun saveUserInDatabase(state: RegisterState, imageUrl: String, token: String, navController: NavHostController, user: com.google.firebase.auth.FirebaseUser?) {
    val database = FirebaseDatabase.getInstance()
    val myRef = database.getReference("usuarios/${user?.uid}")
    val myUser = User(
        nombre = state.nombre,
        apellido = state.apellido,
        email = state.email,
        identificacion = state.identificacion,
        latitud = 0.0,
        longitud = 0.0,
        photoUrl = imageUrl,
        fcmToken = token
    )
    myRef.setValue(myUser)
    val profileUpdates = UserProfileChangeRequest.Builder().setDisplayName("${state.nombre} ${state.apellido}").build()
    user?.updateProfile(profileUpdates)
    navController.navigate(Screens.login.name) {
        popUpTo(Screens.register.name) {
            inclusive = true
        }
        launchSingleTop = true
    }
}
fun validateRegisterForm(model: RegisterViewModel, state: RegisterState): Boolean {
    var isValid = true
    if (state.nombre.isEmpty()) {
        model.updateNameError("El nombre esta vacio"); isValid = false } else { model.updateNameError("") }
    if (state.apellido.isEmpty()) {
        model.updateLastError("El apellido esta vacio"); isValid = false } else { model.updateLastError("") }
    if (!validEmailAddress(state.email)) {
        model.updateEmailError("Correo no valido"); isValid = false } else { model.updateEmailError("") }
    if (state.password.length < 6) {
        model.updatePassError("La contrasena debe tener 6 o mas caracteres"); isValid = false } else { model.updatePassError("") }
    return isValid
}