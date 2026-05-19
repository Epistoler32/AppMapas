package com.example.taller3

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.taller3.auth.User
import com.example.taller3.navigation.Screens
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

@Composable
fun UserList(navController: NavHostController) {
    val users = remember { mutableStateListOf<User>() }
    LaunchedEffect(Unit) {
        FirebaseDatabase.getInstance().getReference("usuarios").addValueEventListener(
            object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    users.clear()
                    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                    snapshot.children.forEach { child ->
                        val user = child.getValue(User::class.java)
                        if (user != null && user.available && child.key != currentUid) {
                            users.add(user)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            }
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(users) { user ->
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(user.photoUrl),
                            contentDescription = null,
                            modifier = Modifier.size(70.dp),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(
                            modifier = Modifier.width(10.dp)
                        )
                        Column {
                            Text(user.nombre)
                            Text(user.apellido)
                        }
                    }
                    Button(
                        onClick = { navController.navigate("${Screens.Map.name}/${user.email}") }
                    ) {
                        Text("Ver")
                    }
                }
            }
        }
    }
}