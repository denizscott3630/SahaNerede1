package com.example.sahanerede

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import com.google.firebase.auth.FirebaseAuth

@Composable
fun HomeScreen(
    onLogout: () -> Unit,
    onProfileClick: () -> Unit,
    onStoreClick: () -> Unit,
    onMyOrdersClick: () -> Unit,
    onPitchesClick: () -> Unit,
    onMyReservationsClick: () -> Unit
) {
    Column {
        Text("SahaNerede Ana Sayfa")
        Button(onClick = { onPitchesClick() }) {
            Text("Halı Saha Rezervasyonu")
        }
        Button(onClick = { onMyReservationsClick() }) {
            Text("Rezervasyonlarım")
        }
        Button(onClick = { onStoreClick() }) {
            Text("Spor Mağazası")
        }
        Button(onClick = { onMyOrdersClick() }) {
            Text("Siparişlerim")
        }
        Button(
            onClick = {
                onProfileClick()
            }
        ) {
            Text("Profilim")
        }
        Button(
            onClick = {
                FirebaseAuth.getInstance().signOut()
                onLogout()
            }
        ) {
            Text("Çıkış Yap")
        }
    }
}