package com.example.sahanerede

data class Pitch(
    val id: String = "",
    val name: String = "",
    val location: String = "",
    val description: String = "",
    val hourlyPrice: Double = 0.0,
    val capacity: Int = 14,
    val imageUrl: String = "",
    val active: Boolean = true
)