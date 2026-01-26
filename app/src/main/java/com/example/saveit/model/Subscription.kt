package com.example.saveit.model

data class Subscription(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String?,
    val planName: String?,          // ✅ 추가
    val standalonePrice: Int,
    val billingDay: Int,
    val startDate: String?,
    val memo: String?,
    val status: String              // ✅ 추가 (ACTIVE 등)
)


//enum class SubStatus { ACTIVE, UNUSED, CANCEL_PLANNED }
