package com.example.saveit.model

data class Subscription(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String?,
    val planName: String?,
    val standalonePrice: Int,
    val billingDay: Int,
    val startDate: String?,
    val memo: String?,
    val status: String
)
