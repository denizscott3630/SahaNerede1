package com.example.sahanerede

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

@Composable
fun PitchPhoto(
    pitch: Pitch,
    modifier: Modifier = Modifier
) {
    val image = when (pitch.id) {
        "pitch001" -> R.drawable.arena
        "pitch002" -> R.drawable.sampiyon
        else -> return
    }

    Image(
        painter = painterResource(id = image),
        contentDescription = "${pitch.name} örnek fotoğrafı",
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}