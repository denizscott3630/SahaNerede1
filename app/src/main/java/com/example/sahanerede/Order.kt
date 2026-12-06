package com.example.sahanerede

data class Order(
    val id: String = "",
    val userId: String = "",
    val items: Map<String, OrderItem> = emptyMap(),
    val totalPrice: Double = 0.0,
    val status: String = "pending",
    val createdAt: Long = 0L
)