package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.DateFormat
import java.util.Date

@Composable
fun MyOrdersScreen(onBack: () -> Unit) {

    var orders by remember {
        mutableStateOf<List<Order>>(emptyList())
    }

    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    val uid = FirebaseAuth.getInstance().currentUser?.uid

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    // Kullanıcıya ait siparişleri çek
    LaunchedEffect(uid) {

        if (uid == null) {
            message = "Oturum bulunamadı."
            isLoading = false
            return@LaunchedEffect
        }

        database.getReference("orders")
            .orderByChild("userId")
            .equalTo(uid)
            .get()
            .addOnSuccessListener { snapshot ->

                orders = snapshot.children.mapNotNull {
                    it.getValue(Order::class.java)
                }.sortedByDescending {
                    it.createdAt
                }

                isLoading = false
            }
            .addOnFailureListener {
                message = "Siparişler yüklenemedi."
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
            "Siparişlerim",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text("Geçmiş siparişlerini takip et.")

        if (isLoading) {
            CircularProgressIndicator()
        } else if (orders.isEmpty() && message.isEmpty()) {
            Text("Henüz siparişiniz bulunmuyor.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(orders, key = { it.id }) { order ->

                    OrderCard(order = order)
                }
            }
        }

        Text(message)
    }
}

@Composable
fun OrderCard(order: Order) {

    val statusText = when (order.status) {
        "pending" -> "Onay Bekliyor"
        "approved" -> "Onaylandı"
        "rejected" -> "Reddedildi"
        else -> "Bilinmiyor"
    }

    val statusColor = when (order.status) {
        "pending" -> Color(0xFFE5C07B)
        "approved" -> MaterialTheme.colorScheme.primary
        "rejected" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "Sipariş #${order.id.takeLast(8)}",
                fontWeight = FontWeight.Bold
            )

            Text(
                DateFormat.getDateTimeInstance()
                    .format(Date(order.createdAt)),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider()

            order.items.values.forEach { item ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "${item.productName} x${item.quantity}",
                        modifier = Modifier.weight(1f)
                    )

                    Text("${item.unitPrice * item.quantity} TL")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Toplam tutar")

                Text(
                    "${order.totalPrice} TL",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}