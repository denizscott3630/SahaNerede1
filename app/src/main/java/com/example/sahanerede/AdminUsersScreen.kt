package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.database.FirebaseDatabase

@Composable
fun AdminUsersScreen(onBack: () -> Unit) {

    var users by remember {
        mutableStateOf<List<UserProfile>>(emptyList())
    }

    var message by remember { mutableStateOf("") }
    var editingUser by remember {
        mutableStateOf<UserProfile?>(null)
    }

    var editFullName by remember { mutableStateOf("") }
    var deletingUser by remember {
        mutableStateOf<UserProfile?>(null)
    }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }
    LaunchedEffect(Unit) {
        database.getReference("users")
            .get()
            .addOnSuccessListener { snapshot ->

                users = snapshot.children.mapNotNull { child ->

                    val uid = child.key ?: return@mapNotNull null

                    UserProfile(
                        uid = uid,
                        fullName = child.child("fullName")
                            .getValue(String::class.java) ?: "",
                        email = child.child("email")
                            .getValue(String::class.java) ?: "",
                        role = child.child("role")
                            .getValue(String::class.java) ?: "user",
                        isActive = child.child("isActive")
                            .getValue(Boolean::class.java) ?: false
                    )
                }
            }
            .addOnFailureListener {
                message = "Kullanıcılar alınamadı."
            }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        TextButton(onClick = { onBack() }) {
            Text("← Geri Dön")
        }

        Text("Kullanıcı Yönetimi")

        Text("Toplam kullanıcı: ${users.size}")

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(users, key = { it.uid }) { user ->

                Column {
                    Text(user.fullName)
                    Text(user.email)
                    Text("Rol: ${user.role}")

                    Text(
                        text = if (user.isActive)
                            "Aktif Hesap"
                        else
                            "Dondurulmuş Hesap",

                        color = if (user.isActive)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    )
                    if (user.role == "user") {
                        TextButton(
                            onClick = {
                                message = ""
                                editingUser = user
                                editFullName = user.fullName
                            }
                        ) {
                            Text("Kullanıcıyı Düzenle")
                        }
                        TextButton(
                            onClick = {
                                val newStatus = !user.isActive

                                database.getReference("users")
                                    .child(user.uid)
                                    .child("isActive")
                                    .setValue(newStatus)
                                    .addOnSuccessListener {

                                        users = users.map {
                                            if (it.uid == user.uid) {
                                                it.copy(isActive = newStatus)
                                            } else {
                                                it
                                            }
                                        }

                                        message = if (newStatus)
                                            "Hesap aktifleştirildi."
                                        else
                                            "Hesap donduruldu."

                                    }

                                    .addOnFailureListener {
                                        message = "İşlem başarısız: ${it.message}"
                                    }

                            }
                        ) {
                            Text(
                                text = if (user.isActive)
                                    "Hesabı Dondur"
                                else
                                    "Hesabı Aktifleştir",

                                color = if (user.isActive)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = {
                                deletingUser = user
                            }
                        ) {
                            Text(
                                "Kullanıcıyı Sil",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                HorizontalDivider()
            }
        }
        editingUser?.let { user ->
            AlertDialog(
                onDismissRequest = {
                    editingUser = null
                },
                title = {
                    Text("Kullanıcıyı Düzenle")
                },
                text = {
                    Column {
                        Text(user.email)

                        OutlinedTextField(
                            value = editFullName,
                            onValueChange = { editFullName = it },
                            label = { Text("Ad Soyad") }
                        )

                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val newName = editFullName.trim()

                            if (newName.isBlank() || newName.length > 100) {
                                message = "Geçerli bir isim giriniz."
                            } else {
                                database.getReference("users")
                                    .child(user.uid)
                                    .child("fullName")
                                    .setValue(newName)
                                    .addOnSuccessListener {
                                        users = users.map {
                                            if (it.uid == user.uid) {
                                                it.copy(fullName = newName)
                                            } else {
                                                it
                                            }
                                        }

                                        editingUser = null
                                        message = "Kullanıcı güncellendi."
                                    }
                                    .addOnFailureListener {
                                        message = "Kullanıcı güncellenemedi."
                                    }
                            }
                        }
                    ) {
                        Text("Kaydet")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { editingUser = null }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
        deletingUser?.let { user ->
            AlertDialog(
                onDismissRequest = {
                    deletingUser = null
                },
                title = {
                    Text("Kullanıcıyı Sil")
                },
                text = {
                    Text(
                        "${user.fullName} adlı kullanıcı silinsin mi?"
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingUser = null

                            val updates = mapOf<String, Any?>(
                                "users/${user.uid}" to null,
                                "deletedUsers/${user.uid}" to true
                            )

                            database.reference
                                .updateChildren(updates)
                                .addOnSuccessListener {
                                    users = users.filter {
                                        it.uid != user.uid
                                    }

                                    message = "Kullanıcı profili silindi."
                                }
                                .addOnFailureListener {
                                    message = "Kullanıcı silinemedi."
                                }
                        }
                    ) {
                        Text(
                            "Sil",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            deletingUser = null
                        }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
        Text(message)
    }
}