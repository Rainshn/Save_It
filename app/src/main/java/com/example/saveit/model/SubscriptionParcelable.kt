package com.example.saveit.model

import android.os.Parcel
import android.os.Parcelable

data class SubscriptionParcelable(
    val subscriptionId: Long,
    val userId: String,
    val serviceName: String,
    val category: String?,
    val planName: String?,          // ✅ 추가
    val standalonePrice: Int,
    val billingDay: Int,
    val startDate: String?,
    val memo: String?,
    val status: String              // ✅ status 유지
) : Parcelable {

    fun toDomain(): Subscription {
        return Subscription(
            subscriptionId = subscriptionId,
            userId = userId,
            serviceName = serviceName,
            category = category,
            planName = planName,                    // ✅ 추가
            standalonePrice = standalonePrice,
            billingDay = billingDay,
            startDate = startDate,
            memo = memo,
            status = status                         // ✅ 이 줄이 이제 에러 안 남
        )
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeLong(subscriptionId)
        dest.writeString(userId)
        dest.writeString(serviceName)
        dest.writeString(category)
        dest.writeString(planName)
        dest.writeInt(standalonePrice)
        dest.writeInt(billingDay)
        dest.writeString(startDate)
        dest.writeString(memo)
        dest.writeString(status)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<SubscriptionParcelable> {

        fun fromDomain(s: Subscription): SubscriptionParcelable {
            return SubscriptionParcelable(
                subscriptionId = s.subscriptionId,
                userId = s.userId,
                serviceName = s.serviceName,
                category = s.category,
                planName = s.planName,               // ✅ 추가
                standalonePrice = s.standalonePrice,
                billingDay = s.billingDay,
                startDate = s.startDate,
                memo = s.memo,
                status = s.status
            )
        }

        override fun createFromParcel(parcel: Parcel): SubscriptionParcelable {
            return SubscriptionParcelable(
                subscriptionId = parcel.readLong(),
                userId = parcel.readString() ?: "",
                serviceName = parcel.readString() ?: "",
                category = parcel.readString(),
                planName = parcel.readString(),
                standalonePrice = parcel.readInt(),
                billingDay = parcel.readInt(),
                startDate = parcel.readString(),
                memo = parcel.readString(),
                status = parcel.readString() ?: "ACTIVE"
            )
        }

        override fun newArray(size: Int): Array<SubscriptionParcelable?> = arrayOfNulls(size)
    }
}
