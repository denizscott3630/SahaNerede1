package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.util.Locale

@Composable
fun MyReservationsScreen(onBack: () -> Unit) {

    var reservations by remember {
        mutableStateOf<List<Reservation>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var message by remember {
        mutableStateOf("")
    }

    val uid = FirebaseAuth.getInstance().currentUser?.uid

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    // Kullanıcının rezervasyonlarını çek
    LaunchedEffect(uid) {

        if (uid == null) {
            message = "Oturum bulunamadı."
            isLoading = false
            return@LaunchedEffect
        }

        database.getReference("userReservations")
            .child(uid)
            .get()
            .addOnSuccessListener { snapshot ->

                reservations = snapshot.children.mapNotNull {
                    it.getValue(Reservation::class.java)
                }.sortedByDescending {
                    it.createdAt
                }

                isLoading = false
            }
            .addOnFailureListener {
                message = "Rezervasyonlar yüklenemedi."
                isLoading = false
            }
    }

    // Arayüz
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Geri Dön")
        }

        Text(
            "Rezervasyonlarım",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text("Maç programını takip et.")

        if (isLoading) {
            CircularProgressIndicator()
        } else if (
            reservations.isEmpty() && message.isEmpty()
        ) {
            Text("Henüz rezervasyonunuz bulunmuyor.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(reservations, key = { it.id }) { reservation ->

                    ReservationCard(
                        reservation = reservation
                    )
                }
            }
        }

        Text(message)
    }
}

@Composable
fun ReservationCard(reservation: Reservation) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                reservation.pitchName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Rezervasyon Onaylandı",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tarih")
                Text(reservation.date)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Saat")
                Text(reservation.time)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Oyuncu sayısı")
                Text("${reservation.playerCount} kişi")
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Toplam ücret")
                Text("${reservation.totalPrice} TL")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kişi başı ücret")

                Text(
                    String.format(
                        Locale("tr", "TR"),
                        "%.2f TL",
                        reservation.totalPrice /
                                reservation.playerCount.coerceAtLeast(1)
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}