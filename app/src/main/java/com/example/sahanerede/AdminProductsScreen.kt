package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.database.FirebaseDatabase
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


@Composable
fun AdminProductsScreen(onBack: () -> Unit) {
    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
    }

    var message by remember { mutableStateOf("") }
    var selectedProduct by remember {
        mutableStateOf<Product?>(null)
    }
    var editingProduct by remember {
        mutableStateOf<Product?>(null)
    }

    var editName by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var editStock by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("") }
    val context = LocalContext.current

    var editImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var editImageData by remember {
        mutableStateOf<String?>(null)
    }
    val editImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            editImageData = null
            editImageUri = uri
        }
    }
    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }
    LaunchedEffect(editImageUri, editingProduct?.id) {
        val uri = editImageUri

        if (uri != null && editingProduct != null) {
            editImageData = withContext(Dispatchers.IO) {
                runCatching {
                    val options = BitmapFactory.Options()
                    options.inJustDecodeBounds = true

                    context.contentResolver
                        .openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(
                                it, null, options
                            )
                        }

                    require(options.outWidth > 0 && options.outHeight > 0)

                    var sampleSize = 1

                    while (
                        maxOf(options.outWidth, options.outHeight) /
                        sampleSize > 800
                    ) {
                        sampleSize *= 2
                    }

                    options.inJustDecodeBounds = false
                    options.inSampleSize = sampleSize

                    val bitmap = context.contentResolver
                        .openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(
                                it, null, options
                            )
                        }

                    requireNotNull(bitmap)

                    val output = ByteArrayOutputStream()

                    check(
                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            65,
                            output
                        )
                    )

                    Base64.encodeToString(
                        output.toByteArray(),
                        Base64.NO_WRAP
                    )
                }.getOrNull()
            }

            message = if (editImageData != null) {
                ""
            } else {
                "Fotoğraf okunamadı. Tekrar seçiniz."
            }

            editImageUri = null
        }
    }

    LaunchedEffect(Unit) {
        database.getReference("products")
            .get()
            .addOnSuccessListener { snapshot ->

                products = snapshot.children.mapNotNull {
                    it.getValue(Product::class.java)
                }
            }
            .addOnFailureListener {
                message = "Ürünler alınamadı."
            }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        TextButton(onClick = { onBack() }) {
            Text("← Geri Dön")
        }
        Text("Ürün Yönetimi")

        Text("Toplam ürün: ${products.size}")

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products) { product ->

                Column {
                    ProductImage(
                        imageData = product.imageUrl,
                        productName = product.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                    Text(product.name)
                    Text("Fiyat: ${product.price} TL")
                    Text("Stok: ${product.stock}")
                    Text(
                        text = when {
                            product.stock <= 0 -> "Stok Tükendi"
                            product.active -> "Satışta"
                            else -> "Satışa Kapalı"
                        },
                        color = if (product.active && product.stock > 0)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Satışa Açık")

                        Switch(
                            checked = product.active && product.stock > 0,
                            enabled = product.stock > 0,
                            onCheckedChange = { newStatus ->

                                database.getReference("products")
                                    .child(product.id)
                                    .child("active")
                                    .setValue(newStatus)
                                    .addOnSuccessListener {
                                        products = products.map {
                                            if (it.id == product.id) {
                                                it.copy(active = newStatus)
                                            } else {
                                                it
                                            }
                                        }

                                        message = "Satış durumu güncellendi."
                                    }
                                    .addOnFailureListener {
                                        message = "Satış durumu güncellenemedi."
                                    }
                            }
                        )
                    }
                    TextButton(
                        onClick = {
                            message = ""
                            editingProduct = product

                            editName = product.name
                            editDescription = product.description
                            editPrice = product.price.toString()
                            editStock = product.stock.toString()
                            editCategory = product.category
                            editImageUri = null
                            editImageData = product.imageUrl
                        }
                    ) {
                        Text("Ürünü Düzenle")
                    }

                    TextButton(
                        onClick = {
                            selectedProduct = product
                        }
                    ) {
                        Text(
                            "Ürünü Sil",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                HorizontalDivider()
            }
        }
        selectedProduct?.let { product ->
            AlertDialog(
                onDismissRequest = {
                    selectedProduct = null
                },
                title = {
                    Text("Ürünü Sil")
                },
                text = {
                    Text("${product.name} silinsin mi?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            selectedProduct = null

                            database.getReference("products")
                                .child(product.id)
                                .removeValue()
                                .addOnSuccessListener {
                                    products = products.filter {
                                        it.id != product.id
                                    }
                                    message = "Ürün silindi."
                                }
                                .addOnFailureListener {
                                    message = "Ürün silinemedi."
                                }
                        }
                    ) {
                        Text("Sil")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            selectedProduct = null
                        }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
        editingProduct?.let { product ->
            AlertDialog(
                onDismissRequest = {
                    editingProduct = null
                },
                title = {
                    Text("Ürünü Düzenle")
                },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 350.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Ürün Adı") }
                        )

                        OutlinedTextField(
                            value = editDescription,
                            onValueChange = { editDescription = it },
                            label = { Text("Açıklama") }
                        )

                        OutlinedTextField(
                            value = editCategory,
                            onValueChange = { editCategory = it },
                            label = { Text("Kategori") }
                        )

                        OutlinedTextField(
                            value = editPrice,
                            onValueChange = { editPrice = it },
                            label = { Text("Fiyat") }
                        )

                        OutlinedTextField(
                            value = editStock,
                            onValueChange = { editStock = it },
                            label = { Text("Stok") }
                        )
                        Button(
                            enabled = editImageUri == null,
                            onClick = {
                                editImagePicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        ) {
                            Text("Fotoğraf Değiştir")
                        }
                        TextButton(
                            enabled = editImageUri == null &&
                                    !editImageData.isNullOrEmpty(),
                            onClick = {
                                editImageData = ""
                                message = ""
                            }
                        ) {
                            Text(
                                "Fotoğrafı Sil",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            when {
                                editImageUri != null -> "Fotoğraf hazırlanıyor..."
                                editImageData == null -> "Fotoğraf okunamadı."
                                editImageData.isNullOrBlank() -> "Fotoğraf bulunmuyor."
                                else -> "Fotoğraf hazır."
                            }
                        )
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val priceValue = editPrice.trim()
                                .replace(',', '.').toDoubleOrNull()

                            val stockValue = editStock.trim().toIntOrNull()
                            val imageData = editImageData

                            when {
                                editName.isBlank() ||
                                        editDescription.isBlank() ||
                                        editCategory.isBlank() -> {
                                    message = "Alanları boş bırakmayınız."
                                }

                                priceValue == null ||
                                        !priceValue.isFinite() ||
                                        priceValue <= 0 -> {
                                    message = "Geçerli bir fiyat giriniz."
                                }

                                stockValue == null || stockValue < 0 -> {
                                    message = "Geçerli bir stok miktarı giriniz."
                                }
                                imageData == null -> {
                                    message = "Fotoğraf henüz hazır değil veya okunamadı."
                                }
                                else -> {
                                    val newActive = product.active && stockValue > 0

                                    val updates = mapOf(
                                        "name" to editName.trim(),
                                        "description" to editDescription.trim(),
                                        "category" to editCategory.trim(),
                                        "price" to priceValue,
                                        "stock" to stockValue,
                                        "active" to newActive,
                                        "imageUrl" to imageData
                                    )

                                    database.getReference("products")
                                        .child(product.id)
                                        .updateChildren(updates)
                                        .addOnSuccessListener {
                                            products = products.map {
                                                if (it.id == product.id) {
                                                    it.copy(
                                                        name = updates["name"] as String,
                                                        description = updates["description"] as String,
                                                        category = updates["category"] as String,
                                                        price = priceValue,
                                                        stock = stockValue,
                                                        active = newActive,
                                                        imageUrl = imageData
                                                    )
                                                } else {
                                                    it
                                                }
                                            }

                                            editingProduct = null
                                            message = "Ürün güncellendi."
                                        }
                                        .addOnFailureListener {
                                            message = "Ürün güncellenemedi."
                                        }
                                }
                            }
                        }
                    ) {
                        Text("Kaydet")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { editingProduct = null }
                    ) {
                        Text("Vazgeç")
                    }
                }
            )
        }
        Text(message)
    }
}