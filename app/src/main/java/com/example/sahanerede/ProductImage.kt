package com.example.sahanerede

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.*
import androidx.compose.foundation.Image
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

@Composable
fun ProductImage(
    imageData: String,
    productName: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(imageData) {
        if (imageData.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(
                    imageData,
                    Base64.DEFAULT
                )

                BitmapFactory.decodeByteArray(
                    bytes, 0, bytes.size
                )
            }.getOrNull()
        } else {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = productName,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Text("Fotoğraf bulunmuyor.")
    }
}