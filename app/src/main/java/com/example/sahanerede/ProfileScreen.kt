package com.example.sahanerede

import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.google.firebase.auth.EmailAuthProvider
import android.util.Patterns

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var newEmail by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }

    val uid = auth.currentUser?.uid
    LaunchedEffect(uid) {
        if (uid != null) {
            database.getReference("users")
                .child(uid)
                .get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot.exists()) {
                        fullName = snapshot.child("fullName")
                            .getValue(String::class.java) ?: ""

                        email = snapshot.child("email")
                            .getValue(String::class.java) ?: ""
                        val authEmail = auth.currentUser?.email

                        if (authEmail != null && authEmail != email &&
                            auth.currentUser?.isEmailVerified == true) {

                            database.getReference("users")
                                .child(uid)
                                .child("email")
                                .setValue(authEmail)
                                .addOnSuccessListener {
                                    email = authEmail
                                    message = "E-posta adresi güncellendi."
                                }
                                .addOnFailureListener {
                                    message = "E-posta eşitlenemedi."
                                }
                        }
                    } else {
                        message = "Profil bulunamadı."
                    }
                }
                .addOnFailureListener {
                    message = "Profil bilgileri alınamadı."
                }
        } else {
            message = "Açık oturum bulunamadı."
        }
    }
    Column {
        TextButton(
            onClick = {
                onBack()
            }
        ) {
            Text("← Geri Dön")
        }
        Text("Profilim")
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Ad Soyad") },
            singleLine = true
        )
        Text("E-posta: $email")
        Button(
            onClick = {
                if (fullName.isBlank()) {
                    message = "Ad soyad boş bırakılamaz."
                } else if (uid != null) {

                    val updates = mapOf(
                        "fullName" to fullName.trim()
                    )

                    database.getReference("users")
                        .child(uid)
                        .updateChildren(updates)
                        .addOnSuccessListener {
                            message = "Profil güncellendi."
                        }
                        .addOnFailureListener {
                            message = "Güncelleme başarısız: ${it.message}"
                        }
                }
            }
        ) {
            Text("Değişiklikleri Kaydet")

        }
        OutlinedTextField(
            value = newEmail,
            onValueChange = { newEmail = it },
            label = { Text("Yeni E-posta") },
            singleLine = true
        )

        OutlinedTextField(
            value = currentPassword,
            onValueChange = { currentPassword = it },
            label = { Text("Mevcut Şifre") },
            singleLine = true,

            visualTransformation = PasswordVisualTransformation()
        )
        Button(
            onClick = {
                val user = auth.currentUser
                val oldEmail = user?.email

                if (newEmail.isBlank() || currentPassword.isBlank()) {
                    message = "Lütfen tüm alanları doldurun."
                } else if (!Patterns.EMAIL_ADDRESS.matcher(newEmail.trim()).matches()) {
                    message = "Geçersiz e-posta adresi."
                } else if (user != null && oldEmail != null) {
                    val targetEmail = newEmail.trim()
                    val credential = EmailAuthProvider.getCredential(
                        oldEmail,
                        currentPassword
                    )

                    user.reauthenticate(credential)
                        .addOnSuccessListener {

                            auth.setLanguageCode("tr")
                            currentPassword = ""

                            user.verifyBeforeUpdateEmail(targetEmail)
                                .addOnSuccessListener {
                                    message = "Yeni e-posta adresinize doğrulama bağlantısı gönderildi."
                                    newEmail = ""
                                }
                                .addOnFailureListener {
                                    message = "Doğrulama bağlantısı gönderilemedi."
                                }
                        }
                        .addOnFailureListener {
                            message = "Kimlik doğrulama başarısız."
                        }
                } else {
                    message = "Oturum bulunamadı."
                }
            }
        ) {
            Text("E-postayı Değiştir")
        }
        Button(
            onClick = {
                val userEmail = auth.currentUser?.email

                if (userEmail != null) {
                    auth.setLanguageCode("tr")

                    auth.sendPasswordResetEmail(userEmail)
                        .addOnSuccessListener {
                            message = "Şifre sıfırlama bağlantısı gönderildi."
                        }
                        .addOnFailureListener {
                            message = "Şifre sıfırlama işlemi başarısız."
                        }
                } else {
                    message = "E-posta adresi bulunamadı."
                }
            }
        ) {
            Text("Şifremi Sıfırla")
        }
        Button(
            onClick = {
                showDialog = true
            }
        ) {
            Text("Hesabımı Pasifleştir")
        }
        if (showDialog) {
            AlertDialog(
                onDismissRequest = {
                    showDialog = false
                },
                title = {
                    Text("Hesabı Pasifleştir")
                },
                text = {
                    Text("Hesabınızı pasifleştirmek istediğinizden emin misiniz?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDialog = false

                            if (uid != null) {
                                database.getReference("users")
                                    .child(uid)
                                    .child("isActive")
                                    .setValue(false)
                                    .addOnSuccessListener {
                                        auth.signOut()
                                        onLogout()
                                    }
                                    .addOnFailureListener {
                                        message = "İşlem başarısız."
                                    }
                            }
                        }
                    )

                    {
                        Text("Pasifleştir")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showDialog = false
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