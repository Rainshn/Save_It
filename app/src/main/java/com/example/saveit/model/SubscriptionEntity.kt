package com.example.saveit.model

data class SubscriptionEntity(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String?,
    val planName: String?,
    val standalonePrice: Int,
    val startDate: String?,
    val billingDay: Int,
    val memo: String?
)
