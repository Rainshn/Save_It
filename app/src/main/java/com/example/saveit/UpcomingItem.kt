package com.example.saveit

data class UpcomingItem(
    val subscriptionId: Long,
    val dday: String,
    val serviceName: String,
    val price: Int
)
