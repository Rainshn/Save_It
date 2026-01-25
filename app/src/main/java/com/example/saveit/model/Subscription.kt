package com.example.saveit.model

data class Subscription(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String?,
    val standalonePrice: Int,
    val billingDay: Int,
    val startDate: String?,
    val memo: String?,
    val status: String // "ACTIVE" / "UNUSED" / "CANCEL_PLANNED"
)


enum class SubStatus { ACTIVE, UNUSED, CANCEL_PLANNED }
