package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.database.FirebaseDatabase
import java.text.DateFormat
import java.util.Date
import com.google.firebase.database.ServerValue
import kotlin.math.abs

@Composable
fun AdminOrdersScreen(onBack: () -> Unit) {

    var orders by remember {
        mutableStateOf<List<Order>>(emptyList())
    }
    var users by remember {
        mutableStateOf<Map<String, UserProfile>>(emptyMap())
    }

    var message by remember { mutableStateOf("") }
    var rejectingOrder by remember {
        mutableStateOf<Order?>(null)
    }

    var isRejecting by remember { mutableStateOf(false) }
    var approvingOrder by remember {
        mutableStateOf<Order?>(null)
    }

    var isApproving by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }
    fun approveOrder(order: Order) {

        if (isApproving || isRejecting) return

        val calculatedTotal = order.items.values.sumOf {
            it.unitPrice * it.quantity
        }

        if (order.items.isEmpty() ||
            !calculatedTotal.isFinite() ||
            !order.totalPrice.isFinite() ||
            abs(calculatedTotal - order.totalPrice) > 0.005
        ) {
            message = "Sipariş toplamı geçersiz."
            approvingOrder = null
            return
        }

        isApproving = true
        message = ""

        database.getReference("products")
            .get()
            .addOnSuccessListener { snapshot ->

                val updates = mutableMapOf<String, Any>()

                for (item in order.items.values) {

                    val product = snapshot
                        .child(item.productId)
                        .getValue(Product::class.java)

                    if (product == null ||
                        !product.active ||
                        item.quantity <= 0 ||
                        product.stock < item.quantity
                    ) {
                        message = "${item.productName} için satış veya stok sorunu var."
                        isApproving = false
                        approvingOrder = null
                        return@addOnSuccessListener
                    }

                    val newStock = product.stock - item.quantity

                    updates["products/${item.productId}/stock"] =
                        ServerValue.increment(-item.quantity.toLong())

                    if (newStock == 0) {
                        updates["products/${item.productId}/active"] = false
                    }
                }

                updates["orders/${order.id}/status"] = "approved"

                database.reference
                    .updateChildren(updates)
                    .addOnSuccessListener {

                        orders = orders.map {
                            if (it.id == order.id) {
                                it.copy(status = "approved")
                            } else {
                                it
                            }
                        }

                        isApproving = false
                        approvingOrder = null
                        message = "Sipariş onaylandı ve stok güncellendi."
                    }
                    .addOnFailureListener {
                        isApproving = false
                        approvingOrder = null
                        message = "Sipariş onaylanamadı: ${it.message}"
                    }
            }
            .addOnFailureListener {
                isApproving = false
                approvingOrder = null
                message = "Ürün bilgileri alınamadı."
            }
    }
    LaunchedEffect(Unit) {
        database.getReference("users")
            .get()
            .addOnSuccessListener { snapshot ->

                users = snapshot.children.mapNotNull { child ->

                    val uid = child.key ?: return@mapNotNull null

                    uid to UserProfile(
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
                }.toMap()
            }
            .addOnFailureListener {
                message = "Kullanıcı bilgileri alınamadı."
            }
        database.getReference("orders")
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
                message = "Siparişler alınamadı."
                isLoading = false
            }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = { onBack() }) {
            Text("← Geri Dön")
        }

        Text(
            "Sipariş Yönetimi",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Toplam sipariş: ${orders.size}")

        Text(
            "Onay bekleyen: ${orders.count { it.status == "pending" }}"
        )

        if (isLoading) {
            CircularProgressIndicator()
        } else if (orders.isEmpty() && message.isEmpty()) {
            Text("Henüz sipariş bulunmuyor.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(orders, key = { it.id }) { order ->

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Sipariş No: ${order.id.takeLast(8)}")

                        val customer = users[order.userId]

                        Text(
                            "Müşteri: ${customer?.fullName ?: "Bilinmiyor"}"
                        )

                        Text(
                            "E-posta: ${customer?.email ?: "Bilgi bulunamadı"}"
                        )

                        Text(
                            DateFormat.getDateTimeInstance()
                                .format(Date(order.createdAt))
                        )

                        Text(
                            text = when (order.status) {
                                "pending" -> "Onay Bekliyor"
                                "approved" -> "Onaylandı"
                                "rejected" -> "Reddedildi"
                                else -> "Bilinmeyen Durum"
                            },
                            color = when (order.status) {
                                "approved" -> MaterialTheme.colorScheme.primary
                                "rejected" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.tertiary
                            }
                        )

                        order.items.values.forEach { item ->
                            Text(
                                "${item.productName} x${item.quantity}"
                            )

                            Text("Birim fiyat: ${item.unitPrice} TL")
                        }

                        Text("Toplam: ${order.totalPrice} TL")
                        if (order.status == "pending") {

                            Button(
                                enabled = !isApproving && !isRejecting,
                                onClick = {
                                    approvingOrder = order
                                    message = ""
                                }
                            ) {
                                Text("Siparişi Onayla")
                            }

                            TextButton(
                                enabled = !isRejecting && !isApproving,
                                onClick = {
                                    rejectingOrder = order
                                    message = ""
                                }
                            ) {
                                Text(
                                    "Siparişi Reddet",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    HorizontalDivider()
                }
            }
        }
        rejectingOrder?.let { order ->
            AlertDialog(
                onDismissRequest = {
                    if (!isRejecting) {
                        rejectingOrder = null
                    }
                },
                title = {
                    Text("Siparişi Reddet")
                },
                text = {
                    Text("Bu siparişi reddetmek istediğinizden emin misiniz?")
                },
                confirmButton = {
                    TextButton(
                        enabled = !isRejecting,
                        onClick = {
                            isRejecting = true

                            database.getReference("orders")
                                .child(order.id)
                                .child("status")
                                .setValue("rejected")
                                .addOnSuccessListener {

                                    orders = orders.map {
                                        if (it.id == order.id) {
                                            it.copy(status = "rejected")
                                        } else {
                                            it
                                        }
                                    }

                                    isRejecting = false
                                    rejectingOrder = null
                                    message = "Sipariş reddedildi."
                                }
                                .addOnFailureListener {
                                    isRejecting = false
                                    rejectingOrder = null
                                    message = "Sipariş reddedilemedi: ${it.message}"
                                }
                        }
                    ) {
                        Text("Reddet")
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isRejecting,
                        onClick = {
                            rejectingOrder = null
                        }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
        approvingOrder?.let { order ->

            AlertDialog(
                onDismissRequest = {
                    if (!isApproving) {
                        approvingOrder = null
                    }
                },
                title = {
                    Text("Siparişi Onayla")
                },
                text = {
                    Text(
                        "Sipariş onaylanacak ve ürünler stoktan düşülecektir. Emin misiniz?"
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !isApproving,
                        onClick = {
                            approveOrder(order)
                        }
                    ) {
                        Text(
                            if (isApproving)
                                "Onaylanıyor..."
                            else
                                "Onayla"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isApproving,
                        onClick = {
                            approvingOrder = null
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