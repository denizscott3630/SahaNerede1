package com.example.sahanerede

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.google.firebase.database.FirebaseDatabase
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.util.Base64
import java.io.ByteArrayOutputStream

@Composable
fun AddProductScreen(onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedImageUri by remember {
        mutableStateOf<Uri?>(null)
    }
    val context = LocalContext.current

    var selectedBitmap by remember {
        mutableStateOf<Bitmap?>(null)
    }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && uri != selectedImageUri) {
            selectedBitmap = null
            selectedImageUri = uri
        }
    }
    LaunchedEffect(selectedImageUri) {
        selectedBitmap = null

        selectedImageUri?.let { uri ->
            selectedBitmap = withContext(Dispatchers.IO) {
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

                    context.contentResolver
                        .openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(
                                it, null, options
                            )
                        }
                }.getOrNull()
            }

            if (selectedBitmap == null) {
                message = "Fotoğraf okunamadı."
            }
        }
    }
    val database = remember {
        FirebaseDatabase.getInstance(
            "https://sahanerede-d6a56-default-rtdb.europe-west1.firebasedatabase.app"
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = { onBack() }) {
            Text("← Geri Dön")
        }

        Text("Yeni Ürün Ekle")

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Ürün Adı") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Ürün Açıklaması") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Kategori") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(

            value = price,
            onValueChange = { price = it },
            label = { Text("Fiyat (TL)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            )


        )

        OutlinedTextField(
            value = stock,
            onValueChange = { stock = it },
            label = { Text("Stok Miktarı") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            )
        )
        Button(
            onClick = {
                imagePicker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }
        ) {
            Text("Fotoğraf Seç")
        }

        selectedBitmap?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Ürün fotoğrafı",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentScale = ContentScale.Fit
            )
        }
        Button(
            onClick = {
                val priceValue = price.trim().replace(',', '.').toDoubleOrNull()
                val stockValue = stock.trim().toIntOrNull()

                when {
                    name.isBlank() || description.isBlank() ||
                            category.isBlank() ->
                        message = "Lütfen tüm alanları doldurun."

                    priceValue == null || !priceValue.isFinite() || priceValue <= 0 ->
                        message = "Geçerli bir fiyat girin."

                    stockValue == null || stockValue < 0 ->
                        message = "Geçerli bir stok miktarı girin."
                    selectedImageUri != null && selectedBitmap == null -> {
                        message = "Fotoğraf henüz hazır değil veya okunamadı."
                    }
                    else -> {
                        val imageData = selectedBitmap?.let { bitmap ->
                            val outputStream = ByteArrayOutputStream()

                            bitmap.compress(
                                Bitmap.CompressFormat.JPEG,
                                65,
                                outputStream
                            )

                            Base64.encodeToString(
                                outputStream.toByteArray(),
                                Base64.NO_WRAP
                            )
                        } ?: ""
                        val reference = database.getReference("products").push()
                        val productId = reference.key

                        if (productId != null) {
                            val product = Product(
                                id = productId,
                                name = name.trim(),
                                description = description.trim(),
                                price = priceValue,
                                stock = stockValue,
                                category = category.trim(),
                                imageUrl = imageData,
                                active = stockValue > 0
                            )

                            reference.setValue(product)
                                .addOnSuccessListener {
                                    message = "Ürün başarıyla eklendi."
                                }
                                .addOnFailureListener {
                                    message = "Ürün eklenemedi: ${it.message}"
                                }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ürünü Kaydet")
        }

        Text(message)
    }
}