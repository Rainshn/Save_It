package com.example.saveit.repository

import android.content.ContentValues
import android.content.Context
import com.example.saveit.DBHelper_User
import com.example.saveit.UpcomingItem
import com.example.saveit.model.SubscriptionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SubscriptionRepository(context: Context) {

    private val dbHelper = DBHelper_User(context)

    /** 로그인 붙이기 전 임시 userId */
    var currentUserId: String = "demo"

    // 테이블/컬럼 상수
    private val T = "t_user_subscription"
    private val C_ID = "subscription_id"
    private val C_USER = "user_id"
    private val C_SERVICE = "service_name"
    private val C_CATEGORY = "category"
    private val C_PLAN = "plan_name"
    private val C_PRICE = "standalone_price"
    private val C_BILLING_DAY = "billing_day"
    private val C_START_DATE = "start_date"
    private val C_MEMO = "memo"

    // 날짜 포맷 (DB에 저장되는 형태)
    private val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // -----------------------------
    // CREATE (등록)
    // -----------------------------
    fun insertUserSubscription(
        serviceName: String,
        category: String?,
        planName: String?,
        standalonePrice: Int,
        billingDay: Int,
        startDate: String?,
        memo: String?
    ): Long {
        val db = dbHelper.writableDatabase

        val cv = ContentValues().apply {
            put(C_USER, currentUserId)
            put(C_SERVICE, serviceName)
            put(C_CATEGORY, category)
            put(C_PLAN, planName)
            put(C_PRICE, standalonePrice)
            put(C_BILLING_DAY, billingDay)
            put(C_START_DATE, startDate)
            put(C_MEMO, memo)
        }

        return db.insert(T, null, cv)
    }

    // -----------------------------
    // READ - 단건(상세)
    // -----------------------------
    fun getUserSubscriptionDetail(subscriptionId: Long): SubscriptionEntity? {
        val db = dbHelper.readableDatabase

        val sql = """
            SELECT $C_ID, $C_USER, $C_SERVICE, $C_CATEGORY, $C_PLAN, $C_PRICE, $C_START_DATE, $C_BILLING_DAY, $C_MEMO
            FROM $T
            WHERE $C_ID=? AND $C_USER=?
            LIMIT 1
        """.trimIndent()

        val c = db.rawQuery(sql, arrayOf(subscriptionId.toString(), currentUserId))
        c.use { cursor ->
            if (!cursor.moveToFirst()) return null

            return SubscriptionEntity(
                subscriptionId = cursor.getLong(0),
                userId = cursor.getString(1),
                serviceName = cursor.getString(2),
                category = cursor.getString(3),
                planName = cursor.getString(4),
                standalonePrice = cursor.getInt(5),
                startDate = cursor.getString(6),
                billingDay = cursor.getInt(7),
                memo = cursor.getString(8)
            )
        }
    }

    // (구버전 코드 호환) SubscriptionAddActivity에서 repo.getById(...)를 쓰고 있다면 이걸로 OK
    fun getById(subscriptionId: Long): SubscriptionEntity? = getUserSubscriptionDetail(subscriptionId)

    // -----------------------------
    // UPDATE - 전체 수정(등록화면에서 수정 저장)
    // -----------------------------
    fun updateUserSubscription(
        subscriptionId: Long,
        serviceName: String,
        category: String?,
        planName: String?,
        standalonePrice: Int,
        billingDay: Int,
        startDate: String?,
        memo: String?
    ): Int {
        val db = dbHelper.writableDatabase

        val cv = ContentValues().apply {
            put(C_SERVICE, serviceName)
            put(C_CATEGORY, category)
            put(C_PLAN, planName)
            put(C_PRICE, standalonePrice)
            put(C_BILLING_DAY, billingDay)
            put(C_START_DATE, startDate)
            put(C_MEMO, memo)
            // updated_at은 테이블에서 DEFAULT지만, update할 때도 최신으로 바꾸고 싶으면 아래 추가
            put("updated_at", "datetime('now')")
        }

        return db.update(
            T,
            cv,
            "$C_ID=? AND $C_USER=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    // -----------------------------
    // UPDATE - 메모만 수정(상세 팝업에서 저장하기 버튼)
    // -----------------------------
    fun updateUserSubscriptionMemo(subscriptionId: Long, memo: String?): Int {
        val db = dbHelper.writableDatabase

        val cv = ContentValues().apply {
            put(C_MEMO, memo)
            put("updated_at", "datetime('now')")
        }

        return db.update(
            T,
            cv,
            "$C_ID=? AND $C_USER=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    // -----------------------------
    // DELETE - 사용자 구독 삭제
    // -----------------------------
    fun deleteUserSubscription(subscriptionId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            T,
            "$C_ID=? AND $C_USER=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    // -----------------------------
    // 홈 리스트용: 이번 N일 이내 결제 예정
    // - billing_day 기준으로 D-day 계산
    // -----------------------------
    fun getUpcomingWithin(days: Int): List<UpcomingItem> {
        val db = dbHelper.readableDatabase

        val sql = """
            SELECT $C_ID, $C_SERVICE, $C_PRICE, $C_BILLING_DAY
            FROM $T
            WHERE $C_USER=?
            ORDER BY $C_BILLING_DAY ASC
        """.trimIndent()

        val result = mutableListOf<UpcomingItem>()

        val c = db.rawQuery(sql, arrayOf(currentUserId))
        c.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val service = cursor.getString(1)
                val price = cursor.getInt(2)
                val billingDay = cursor.getInt(3)

                val d = calcDDay(billingDay)
                if (d in 0..days) {
                    result.add(
                        UpcomingItem(
                            subscriptionId = id,
                            dday = "D-$d",
                            serviceName = service,
                            price = price
                        )
                    )
                }
            }
        }

        return result
    }

    // -----------------------------
    // D-day 계산: "이번/다음 결제일"까지 남은 일수
    // - billingDay가 오늘 날짜보다 작으면 다음 달로 넘김
    // -----------------------------
    private fun calcDDay(billingDay: Int): Int {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance()

        val maxDayThisMonth = target.getActualMaximum(Calendar.DAY_OF_MONTH)
        val safeDay = billingDay.coerceIn(1, maxDayThisMonth)

        target.set(Calendar.DAY_OF_MONTH, safeDay)

        // 이미 지났으면 다음달로
        if (target.before(stripTime(today))) {
            target.add(Calendar.MONTH, 1)
            val maxDayNextMonth = target.getActualMaximum(Calendar.DAY_OF_MONTH)
            target.set(Calendar.DAY_OF_MONTH, billingDay.coerceIn(1, maxDayNextMonth))
        }

        val diffMs = stripTime(target).timeInMillis - stripTime(today).timeInMillis
        return (diffMs / (24 * 60 * 60 * 1000)).toInt()
    }

    private fun stripTime(cal: Calendar): Calendar {
        val c = cal.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c
    }

    // -----------------------------
    // (선택) startDate 문자열 만들기 helper
    // -----------------------------
    fun formatDate(date: Date): String = df.format(date)
}
