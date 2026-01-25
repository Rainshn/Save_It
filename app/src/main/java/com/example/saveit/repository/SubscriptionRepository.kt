package com.example.saveit.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import com.example.saveit.DBHelper_User
import com.example.saveit.model.Subscription
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SubscriptionRepository(private val context: Context) {

    private val dbHelper = DBHelper_User(context)

    /**
     * 구독 등록(Create)
     * @return 생성된 subscription_id (실패 시 -1)
     */
    fun insertSubscription(
        userId: String,
        serviceName: String,
        category: String?,
        standalonePrice: Int,
        billingDay: Int,
        startDate: String?,   // "yyyy-MM-dd" (없으면 오늘로 저장)
        memo: String?,
        status: String = "ACTIVE"
    ): Long {
        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("user_id", userId)
            put("service_name", serviceName)
            put("category", category)
            put("standalone_price", standalonePrice)
            put("billing_day", billingDay)
            put("start_date", startDate ?: todayString())
            put("memo", memo)
            put("status", status)
            // created_at, updated_at은 DB default가 들어감
        }

        return db.insert("t_user_subscription", null, values)
    }

    /**
     * 구독 1개 조회(Read by id)
     */
    fun getSubscriptionById(subscriptionId: Long): Subscription? {
        val db = dbHelper.readableDatabase

        val cursor = db.query(
            "t_user_subscription",
            null,
            "subscription_id = ?",
            arrayOf(subscriptionId.toString()),
            null,
            null,
            null
        )

        cursor.use {
            if (it.moveToFirst()) return cursorToSubscription(it)
        }
        return null
    }

    /**
     * 유저의 구독 목록 조회(Read list)
     */
    fun getSubscriptionsByUserId(userId: String): List<Subscription> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<Subscription>()

        val cursor = db.query(
            "t_user_subscription",
            null,
            "user_id = ?",
            arrayOf(userId),
            null,
            null,
            "created_at DESC"
        )

        cursor.use {
            while (it.moveToNext()) {
                result.add(cursorToSubscription(it))
            }
        }
        return result
    }

    /**
     * 구독 수정(Update)
     * updated_at도 갱신
     */
    fun updateSubscription(
        subscriptionId: Long,
        serviceName: String,
        category: String?,
        standalonePrice: Int,
        billingDay: Int,
        startDate: String?,
        memo: String?,
        status: String
    ): Int {
        val db = dbHelper.writableDatabase

        val values = ContentValues().apply {
            put("service_name", serviceName)
            put("category", category)
            put("standalone_price", standalonePrice)
            put("billing_day", billingDay)
            put("start_date", startDate)
            put("memo", memo)
            put("status", status)
            put("updated_at", nowString()) // ✅ updated_at 갱신
        }

        return db.update(
            "t_user_subscription",
            values,
            "subscription_id = ?",
            arrayOf(subscriptionId.toString())
        )
    }

    /**
     * 구독 삭제(Delete)
     */
    fun deleteSubscription(subscriptionId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            "t_user_subscription",
            "subscription_id = ?",
            arrayOf(subscriptionId.toString())
        )
    }

    /**
     * 홈 "이번 주 결제 예정"용
     * 오늘 ~ 6일 후까지의 "다음 결제일"이 걸리는 구독만 반환 (정렬: 가까운 결제일 먼저)
     *
     * 간단 구현:
     * - 각 구독에 대해 "다음 결제일"을 계산해서 필터링
     * - DB에서 전부 읽고 Kotlin에서 걸러도 데이터가 적으면 충분히 빠름
     */
    fun getUpcomingThisWeek(userId: String): List<UpcomingItem> {
        val subs = getSubscriptionsByUserId(userId)
        val today = startOfDayMillis(Calendar.getInstance())
        val end = today + 6L * 24 * 60 * 60 * 1000 // 6일 후(포함 개념)

        val items = subs.mapNotNull { s ->
            val nextPay = calcNextBillingDateMillis(s.billingDay)
            if (nextPay in today..end) {
                val dDay = ((nextPay - today) / (24 * 60 * 60 * 1000)).toInt()
                UpcomingItem(
                    subscriptionId = s.subscriptionId,
                    serviceName = s.serviceName,
                    standalonePrice = s.standalonePrice,
                    nextPayMillis = nextPay,
                    dDay = dDay
                )
            } else null
        }.sortedBy { it.nextPayMillis }

        return items
    }

    // --- 홈 카드 표시용 최소 데이터 ---
    data class UpcomingItem(
        val subscriptionId: Long,
        val serviceName: String,
        val standalonePrice: Int,
        val nextPayMillis: Long,
        val dDay: Int
    )

    // ----- 내부 유틸 -----

    private fun cursorToSubscription(c: Cursor): Subscription {
        return Subscription(
            subscriptionId = c.getLong(c.getColumnIndexOrThrow("subscription_id")),
            userId = c.getString(c.getColumnIndexOrThrow("user_id")),
            serviceName = c.getString(c.getColumnIndexOrThrow("service_name")),
            category = c.getStringOrNull("category"),
            standalonePrice = c.getInt(c.getColumnIndexOrThrow("standalone_price")),
            billingDay = c.getInt(c.getColumnIndexOrThrow("billing_day")),
            startDate = c.getStringOrNull("start_date"),
            memo = c.getStringOrNull("memo"),
            status = c.getStringOrNull("status") ?: "ACTIVE"
        )
    }

    private fun Cursor.getStringOrNull(columnName: String): String? {
        val idx = getColumnIndex(columnName)
        if (idx == -1) return null
        return if (isNull(idx)) null else getString(idx)
    }

    private fun todayString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)
        return sdf.format(Calendar.getInstance().time)
    }

    private fun nowString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.KOREA)
        return sdf.format(Calendar.getInstance().time)
    }

    private fun startOfDayMillis(cal: Calendar): Long {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * 다음 결제일(밀리초) 계산
     * 규칙: 이번 달 billing_day가 아직 안 지났으면 이번 달, 지났으면 다음 달의 billing_day
     * (말일 처리: 해당 월의 최대 일자를 넘으면 그 월의 마지막 날로 보정)
     */
    private fun calcNextBillingDateMillis(billingDay: Int): Long {
        val cal = Calendar.getInstance()
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)

        // 이번 달 후보 날짜
        val thisMonthMax = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val thisMonthDay = billingDay.coerceAtMost(thisMonthMax)

        val target = Calendar.getInstance()
        target.set(Calendar.HOUR_OF_DAY, 0)
        target.set(Calendar.MINUTE, 0)
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)

        if (todayDay <= thisMonthDay) {
            target.set(Calendar.DAY_OF_MONTH, thisMonthDay)
        } else {
            target.add(Calendar.MONTH, 1)
            val nextMax = target.getActualMaximum(Calendar.DAY_OF_MONTH)
            val nextDay = billingDay.coerceAtMost(nextMax)
            target.set(Calendar.DAY_OF_MONTH, nextDay)
        }
        return target.timeInMillis
    }

    fun getStandalonePriceByServiceName(serviceName: String): Int? {
        val db = dbHelper.readableDatabase
        var price: Int? = null

        val cursor = db.rawQuery(
            "SELECT standalone_price FROM t_subscription WHERE service_name = ? LIMIT 1",
            arrayOf(serviceName.trim())
        )

        cursor.use {
            if (it.moveToFirst()) {
                price = it.getInt(it.getColumnIndexOrThrow("standalone_price"))
            }
        }

        return price
    }



}
