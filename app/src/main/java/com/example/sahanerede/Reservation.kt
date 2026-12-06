package com.example.sahanerede

data class Reservation(
    val id: String = "",
    val userId: String = "",
    val pitchId: String = "",
    val pitchName: String = "",
    val date: String = "",
    val time: String = "",
    val playerCount: Int = 0,
    val totalPrice: Double = 0.0,
    val createdAt: Long = 0L
)