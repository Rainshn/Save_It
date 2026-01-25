package com.example.saveit.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class SubscriptionParcelable(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String? = null,
    val standalonePrice: Int,
    val billingDay: Int,
    val startDate: String? = null,
    val memo: String? = null,
    val status: String = "ACTIVE"
) : Parcelable {

    fun toDomain(): Subscription {
        return Subscription(
            subscriptionId = subscriptionId,
            userId = userId,
            serviceName = serviceName,
            category = category,
            standalonePrice = standalonePrice,
            billingDay = billingDay,
            startDate = startDate,
            memo = memo,
            status = status
        )
    }

    companion object {
        fun fromDomain(s: Subscription): SubscriptionParcelable {
            return SubscriptionParcelable(
                subscriptionId = s.subscriptionId,
                userId = s.userId,
                serviceName = s.serviceName,
                category = s.category,
                standalonePrice = s.standalonePrice,
                billingDay = s.billingDay,
                startDate = s.startDate,
                memo = s.memo,
                status = s.status
            )
        }
    }
}
