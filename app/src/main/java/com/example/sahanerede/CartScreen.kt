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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue

@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    onBack: () -> Unit,
    onIncrease: (CartItem) -> Unit,
    onDecrease: (CartItem) -> Unit,
    onRemove: (CartItem) -> Unit,
    onOrderSuccess: () -> Unit
) {
    val totalPrice = cartItems.sumOf {
        it.product.price * it.quantity
    }

    var message by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }

    var checkedItems by remember {
        mutableStateOf<List<CartItem>?>(null)
    }

    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }

    LaunchedEffect(cartItems) {
        checkedItems = null

        if (cartItems.isNotEmpty()) {
            message = ""
        }
    }

    // Güncel ürün ve stok kontrolü
    fun checkProducts() {
        isChecking = true
        message = ""
        checkedItems = null

        database.getReference("products")
            .get()
            .addOnSuccessListener { snapshot ->

                val updatedItems = mutableListOf<CartItem>()

                for (item in cartItems) {

                    val currentProduct = snapshot
                        .child(item.product.id)
                        .getValue(Product::class.java)

                    if (currentProduct == null) {
                        message = "${item.product.name} artık mevcut değil."
                        isChecking = false
                        return@addOnSuccessListener
                    }

                    if (!currentProduct.active) {
                        message = "${currentProduct.name} satışa kapalı."
                        isChecking = false
                        return@addOnSuccessListener
                    }

                    if (currentProduct.stock < item.quantity) {
                        message = "${currentProduct.name} için yeterli stok yok."
                        isChecking = false
                        return@addOnSuccessListener
                    }

                    updatedItems.add(
                        CartItem(
                            product = currentProduct,
                            quantity = item.quantity
                        )
                    )
                }

                checkedItems = updatedItems.toList()
                isChecking = false
            }
            .addOnFailureListener {
                message = "Ürünler kontrol edilemedi."
                isChecking = false
            }
    }

    // Siparişi Firebase'e kaydetme
    fun createOrder(items: List<CartItem>) {

        if (isChecking) return

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val reference = database.getReference("orders").push()
        val orderId = reference.key

        if (uid == null || orderId == null) {
            message = "Sipariş oluşturulamadı."
            checkedItems = null
            return
        }

        isChecking = true
        message = ""

        val orderItems = items.associate { item ->
            item.product.id to OrderItem(
                productId = item.product.id,
                productName = item.product.name,
                unitPrice = item.product.price,
                quantity = item.quantity
            )
        }

        val orderData = mapOf(
            "id" to orderId,
            "userId" to uid,
            "items" to orderItems,
            "totalPrice" to items.sumOf {
                it.product.price * it.quantity
            },
            "status" to "pending",
            "createdAt" to ServerValue.TIMESTAMP
        )

        reference.setValue(orderData)
            .addOnSuccessListener {
                isChecking = false
                checkedItems = null
                onOrderSuccess()
                message = "Siparişiniz başarıyla oluşturuldu."
            }
            .addOnFailureListener {
                isChecking = false
                checkedItems = null
                message = "Sipariş oluşturulamadı: ${it.message}"
            }
    }

    // Sepet arayüzü
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        TextButton(
            onClick = onBack,
            enabled = !isChecking
        ) {
            Text("← Geri Dön")
        }

        Text(
            "Sepetim",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text("${cartItems.sumOf { it.quantity }} adet ürün")

        if (cartItems.isEmpty()) {
            Text("Sepetiniz şu anda boş.")
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cartItems, key = { it.product.id }) { item ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProductImage(
                                imageData = item.product.imageUrl,
                                productName = item.product.name,
                                modifier = Modifier.size(85.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    item.product.name,
                                    fontWeight = FontWeight.Bold
                                )

                                Text("Birim fiyat: ${item.product.price} TL")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            OutlinedButton(
                                onClick = { onDecrease(item) },
                                enabled = item.quantity > 1 &&
                                        !isChecking
                            ) {
                                Text("-")
                            }

                            Text("${item.quantity}")

                            OutlinedButton(
                                onClick = { onIncrease(item) },
                                enabled = item.product.active &&
                                        item.quantity < item.product.stock &&
                                        !isChecking
                            ) {
                                Text("+")
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Text(
                                "${item.product.price * item.quantity} TL",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = { onRemove(item) },
                            enabled = !isChecking
                        ) {
                            Text(
                                "Sepetten Kaldır",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    "Sipariş Özeti",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Toplam tutar")

                    Text(
                        "$totalPrice TL",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { checkProducts() },
                    enabled = cartItems.isNotEmpty() && !isChecking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isChecking)
                            "İşlem Yapılıyor..."
                        else
                            "Sipariş Ver"
                    )
                }
            }
        }

        Text(message)

        // Sipariş onay penceresi
        checkedItems?.let { items ->

            val updatedTotal = items.sumOf {
                it.product.price * it.quantity
            }

            AlertDialog(
                onDismissRequest = {
                    if (!isChecking) {
                        checkedItems = null
                    }
                },
                title = {
                    Text("Siparişi Onayla")
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Toplam ürün: ${items.sumOf { it.quantity }}")

                        Text("Güncel toplam: $updatedTotal TL")

                        Text("Siparişiniz admin onayına gönderilecektir.")
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { createOrder(items) },
                        enabled = !isChecking
                    ) {
                        Text(
                            if (isChecking)
                                "Kaydediliyor..."
                            else
                                "Onayla"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            checkedItems = null
                            message = ""
                        },
                        enabled = !isChecking
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
    }
}