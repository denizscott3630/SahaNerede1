package com.example.sahanerede

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "user",
    val isActive: Boolean = true
)