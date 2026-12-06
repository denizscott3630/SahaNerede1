package com.example.sahanerede

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.util.Patterns
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

@Composable
fun RegisterScreen(onLoginClick: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var surname by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val auth = remember { FirebaseAuth.getInstance() }
    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center

    )
    {

        Text("Hesap Oluştur")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Ad") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )

            OutlinedTextField(
                value = surname,
                onValueChange = { surname = it },
                label = { Text("Soyad") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-posta") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Şifre") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Şifre Tekrar") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                when {
                    name.isBlank() || surname.isBlank() ||
                            email.isBlank() || password.isBlank() ||
                            confirmPassword.isBlank() ->
                        message = "Lütfen tüm alanları doldurun."

                    !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                        message = "Geçerli bir e-posta adresi girin."

                    password.length < 6 ->
                        message = "Şifre en az 6 karakter olmalıdır."

                    password != confirmPassword ->
                        message = "Şifreler eşleşmiyor."

                    else -> {
                        message = "Kayıt yapılıyor..."
                        val userProfile = mapOf(
                            "fullName" to "${name.trim()} ${surname.trim()}",
                            "email" to email.trim(),
                            "role" to "user",
                            "isActive" to true
                        )

                        auth.createUserWithEmailAndPassword(email.trim(), password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {

                                    val uid = task.result?.user?.uid

                                    if (uid != null) {
                                        database.getReference("users")
                                            .child(uid)
                                            .setValue(userProfile)
                                            .addOnSuccessListener {
                                                message = "Kayıt başarılı."
                                            }
                                            .addOnFailureListener {
                                                message = "Profil kaydedilemedi: ${it.message}"
                                            }
                                    } else {
                                        message = "Kullanıcı kimliği alınamadı."
                                    }
                                } else {
                                    message = "Kayıt başarısız: ${task.exception?.message}"
                                }
                            }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("Kayıt Ol")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(message)
        TextButton(
            onClick = {
                onLoginClick()
            }
        ) {
            Text("Zaten hesabın var mı? Giriş yap")
        }

    }
}