package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import java.util.Locale

@Composable
fun ProductDetailScreen(
    product: Product,
    onBack: () -> Unit,
    onAddToCart: (Product) -> Unit,
    cartQuantity: Int
) {
    var message by remember { mutableStateOf("") }

    var exchangeRates by remember {
        mutableStateOf<Map<String, ExchangeRate>>(emptyMap())
    }

    var isRatesLoading by remember {
        mutableStateOf(true)
    }

    var ratesMessage by remember {
        mutableStateOf("")
    }

    val canAddToCart = product.active &&
            product.stock > 0 &&
            cartQuantity < product.stock

    LaunchedEffect(Unit) {
        try {
            exchangeRates = ExchangeRateApi.getRates()

            if (!exchangeRates.containsKey("USD") ||
                !exchangeRates.containsKey("EUR")
            ) {
                ratesMessage = "Bazı kur bilgileri alınamadı."
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ratesMessage = "Döviz kurları alınamadı."
        } finally {
            isRatesLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Geri Dön")
        }

        Card(
            shape = RoundedCornerShape(16.dp)
        ) {
            ProductImage(
                imageData = product.imageUrl,
                productName = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }

        Text(
            product.category,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            product.name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            String.format(
                Locale("tr", "TR"),
                "%,.2f TL",
                product.price
            ),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            if (product.active && product.stock > 0)
                "Stokta ${product.stock} adet"
            else
                "Satışa kapalı",
            color = if (product.active && product.stock > 0)
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.error
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Ürün Açıklaması",
                    fontWeight = FontWeight.Bold
                )

                Text(product.description)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Döviz Karşılığı",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (isRatesLoading) {
                    CircularProgressIndicator()
                } else {
                    exchangeRates.values.forEach { exchangeRate ->

                        Text(
                            String.format(
                                Locale("tr", "TR"),
                                "%.2f %s",
                                product.price * exchangeRate.rate,
                                exchangeRate.currency
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            "Kur tarihi: ${exchangeRate.date}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        "Kaynak: Frankfurter",
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (ratesMessage.isNotEmpty()) {
                        Text(ratesMessage)
                    }
                }
            }
        }

        Text("Sepetteki miktar: $cartQuantity")

        Button(
            onClick = {
                onAddToCart(product)
                message = "Ürün sepete eklendi."
            },
            enabled = canAddToCart,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Sepete Ekle")
        }

        Text(
            message,
            color = MaterialTheme.colorScheme.primary
        )
    }
}