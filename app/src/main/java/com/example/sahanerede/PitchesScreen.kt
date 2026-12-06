package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.database.FirebaseDatabase
import java.util.Locale

@Composable
fun PitchesScreen(
    onBack: () -> Unit,
    onPitchClick: (Pitch) -> Unit
) {
    var pitches by remember {
        mutableStateOf<List<Pitch>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var message by remember {
        mutableStateOf("")
    }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    // Firebase'den halı sahaları getir
    LaunchedEffect(Unit) {
        database.getReference("pitches")
            .get()
            .addOnSuccessListener { snapshot ->

                pitches = snapshot.children.mapNotNull {
                    it.getValue(Pitch::class.java)
                }.filter {
                    it.active
                }

                isLoading = false
            }
            .addOnFailureListener {
                message = "Halı sahalar yüklenemedi."
                isLoading = false
            }
    }

    // Ana arayüz
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Geri Dön")
        }

        Text(
            "Halı Sahalar",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text("Maç yapacağınız sahayı keşfedin.")

        if (isLoading) {
            CircularProgressIndicator()
        } else if (pitches.isEmpty() && message.isEmpty()) {
            Text("Rezervasyona açık saha bulunamadı.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(pitches, key = { it.id }) { pitch ->

                    PitchCard(
                        pitch = pitch,
                        onClick = {
                            onPitchClick(pitch)
                        }
                    )
                }
            }
        }

        Text(message)
    }
}

// Halı saha kartının tasarımı
@Composable
fun PitchCard(
    pitch: Pitch,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        PitchPhoto(
            pitch = pitch,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        )

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                pitch.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(pitch.location)

            Text(
                pitch.description,
                style = MaterialTheme.typography.bodyMedium
            )

            Text("Kapasite: ${pitch.capacity} kişi")

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        String.format(
                            Locale("tr", "TR"),
                            "%,.2f TL",
                            pitch.hourlyPrice
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Saatlik ücret",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(onClick = onClick) {
                    Text("İncele")
                }
            }
        }
    }
}