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
fun StoreScreen(
    onBack: () -> Unit,
    onProductClick: (Product) -> Unit,
    onCartClick: () -> Unit,
    cartCount: Int
) {

    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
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

    // Firebase'den ürünleri getir
    LaunchedEffect(Unit) {

        database.getReference("products")
            .get()
            .addOnSuccessListener { snapshot ->

                products = snapshot.children.mapNotNull {
                    it.getValue(Product::class.java)
                }

                isLoading = false
            }
            .addOnFailureListener {
                message = "Ürünler yüklenemedi."
                isLoading = false
            }
    }

    // Mağaza arayüzü
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Geri Dön")
            }

            OutlinedButton(onClick = onCartClick) {
                Text("Sepetim ($cartCount)")
            }
        }

        Text(
            "Spor Mağazası",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text("Maça ihtiyacın olan ekipmanlarla çık.")

        if (isLoading) {

            CircularProgressIndicator()

        } else if (products.isEmpty() && message.isEmpty()) {

            Text("Henüz ürün bulunmuyor.")

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(products, key = { it.id }) { product ->

                    StoreProductCard(
                        product = product,
                        onClick = {
                            onProductClick(product)
                        }
                    )
                }
            }
        }

        Text(message)
    }
}

// Ürün kartının tasarımı
@Composable
fun StoreProductCard(
    product: Product,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                ProductImage(
                    imageData = product.imageUrl,
                    productName = product.name,
                    modifier = Modifier.size(100.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    Text(
                        product.category,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        String.format(
                            Locale("tr", "TR"),
                            "%,.2f TL",
                            product.price
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (product.active && product.stock > 0)
                            "Stok: ${product.stock} adet"
                        else
                            "Satışa kapalı",

                        color = if (product.active && product.stock > 0)
                            MaterialTheme.colorScheme.onSurfaceVariant
                        else
                            MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ürünü İncele")
            }
        }
    }
}