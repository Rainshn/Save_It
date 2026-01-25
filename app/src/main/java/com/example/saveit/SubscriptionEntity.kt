package com.example.saveit

data class UserSubscriptionEntity(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val standalonePrice: Int,
    val billingDay: Int
)
