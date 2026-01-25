package com.example.saveit

import android.content.ContentValues
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.min

class SubscriptionRepository(context: Context) {

    private val dbHelper = DBHelper_User(context.applicationContext)
    var currentUserId: String = "demo"

    data class SubscriptionEntity(
        val subscriptionId: Long,
        val serviceName: String,
        val category: String?,
        val planName: String?,
        val price: Int,
        val billingDay: Int,
        val startDate: String?,
        val memo: String?
    )

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)

    fun insert(
        serviceName: String,
        category: String?,
        planName: String?,
        price: Int,
        billingDay: Int,
        startDate: String?,
        memo: String?
    ): Long {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("user_id", currentUserId)
            put("service_name", serviceName)
            put("category", category)
            put("plan_name", planName)
            put("standalone_price", price)
            put("billing_day", billingDay)
            put("start_date", startDate)
            put("memo", memo)
            put("status", "ACTIVE")
        }
        return db.insert("t_user_subscription", null, cv)
    }

    fun getById(subscriptionId: Long): SubscriptionEntity? {
        val db = dbHelper.readableDatabase
        val c = db.query(
            "t_user_subscription",
            arrayOf(
                "subscription_id",
                "service_name",
                "category",
                "plan_name",
                "standalone_price",
                "billing_day",
                "start_date",
                "memo"
            ),
            "subscription_id=? AND user_id=?",
            arrayOf(subscriptionId.toString(), currentUserId),
            null, null, null
        )
        c.use {
            if (!it.moveToFirst()) return null
            return SubscriptionEntity(
                subscriptionId = it.getLong(0),
                serviceName = it.getString(1),
                category = it.getString(2),
                planName = it.getString(3),
                price = it.getInt(4),
                billingDay = it.getInt(5),
                startDate = it.getString(6),
                memo = it.getString(7)
            )
        }
    }

    fun getAll(): List<SubscriptionEntity> {
        val db = dbHelper.readableDatabase
        val c = db.query(
            "t_user_subscription",
            arrayOf(
                "subscription_id",
                "service_name",
                "category",
                "plan_name",
                "standalone_price",
                "billing_day",
                "start_date",
                "memo"
            ),
            "user_id=? AND status='ACTIVE'",
            arrayOf(currentUserId),
            null, null,
            "subscription_id DESC"
        )
        val res = mutableListOf<SubscriptionEntity>()
        c.use {
            while (it.moveToNext()) {
                res += SubscriptionEntity(
                    subscriptionId = it.getLong(0),
                    serviceName = it.getString(1),
                    category = it.getString(2),
                    planName = it.getString(3),
                    price = it.getInt(4),
                    billingDay = it.getInt(5),
                    startDate = it.getString(6),
                    memo = it.getString(7)
                )
            }
        }
        return res
    }

    fun update(
        subscriptionId: Long,
        serviceName: String,
        category: String?,
        planName: String?,
        price: Int,
        billingDay: Int,
        startDate: String?,
        memo: String?
    ): Int {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("service_name", serviceName)
            put("category", category)
            put("plan_name", planName)
            put("standalone_price", price)
            put("billing_day", billingDay)
            put("start_date", startDate)
            put("memo", memo)
            put("updated_at", "datetime('now')")
        }
        return db.update(
            "t_user_subscription",
            cv,
            "subscription_id=? AND user_id=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    fun delete(subscriptionId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            "t_user_subscription",
            "subscription_id=? AND user_id=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    fun getUpcomingWithin(days: Int = 7): List<UpcomingItem> {
        val today = startOfDay(Calendar.getInstance())
        val subs = getAll()

        val list = mutableListOf<Pair<Int, UpcomingItem>>()
        for (s in subs) {
            val nextPay = if (!s.startDate.isNullOrBlank()) {
                val first = parseIso(s.startDate)
                if (first != null) nextPayFromStartDate(first, today) else calcNextPayByBillingDay(today, s.billingDay)
            } else {
                calcNextPayByBillingDay(today, s.billingDay)
            }

            val diff = diffDays(today, nextPay)
            if (diff in 0 until days) {
                list += diff to UpcomingItem(
                    subscriptionId = s.subscriptionId,
                    dday = "D-$diff",
                    serviceName = s.serviceName,
                    price = s.price
                )
            }
        }
        return list.sortedBy { it.first }.map { it.second }
    }

    // ---------- date utils ----------
    private fun startOfDay(cal: Calendar): Calendar =
        (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun diffDays(fromStart: Calendar, toStart: Calendar): Int {
        val diffMs = toStart.timeInMillis - fromStart.timeInMillis
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    private fun nextPayFromStartDate(firstPay: Calendar, today: Calendar): Calendar {
        val f = startOfDay(firstPay)
        val t = startOfDay(today)
        if (!f.before(t)) return f

        val result = (f.clone() as Calendar)
        val anchorDay = f.get(Calendar.DAY_OF_MONTH)

        while (result.before(t)) {
            result.add(Calendar.MONTH, 1)
            val max = result.getActualMaximum(Calendar.DAY_OF_MONTH)
            result.set(Calendar.DAY_OF_MONTH, min(anchorDay, max))
        }
        return startOfDay(result)
    }

    private fun calcNextPayByBillingDay(todayStart: Calendar, billingDay: Int): Calendar {
        val result = (todayStart.clone() as Calendar)
        val maxDayThisMonth = result.getActualMaximum(Calendar.DAY_OF_MONTH)
        result.set(Calendar.DAY_OF_MONTH, min(billingDay, maxDayThisMonth))

        if (result.before(todayStart)) {
            result.add(Calendar.MONTH, 1)
            val maxDayNext = result.getActualMaximum(Calendar.DAY_OF_MONTH)
            result.set(Calendar.DAY_OF_MONTH, min(billingDay, maxDayNext))
        }
        return startOfDay(result)
    }

    private fun parseIso(text: String?): Calendar? {
        if (text.isNullOrBlank()) return null
        return runCatching {
            val d = sdf.parse(text.trim()) ?: return null
            Calendar.getInstance().apply { time = d }
        }.getOrNull()
    }

    // ---------- ✅ 추천/자동채움 ----------
    fun getServiceSuggestions(prefix: String, limit: Int = 20): List<String> {
        val p = prefix.trim()
        if (p.isBlank()) return emptyList()

        val db = dbHelper.readableDatabase
        val list = mutableListOf<String>()
        db.rawQuery(
            """
            SELECT DISTINCT service_name
            FROM t_subscription
            WHERE service_name LIKE ?
            ORDER BY service_name ASC
            LIMIT $limit
            """.trimIndent(),
            arrayOf("$p%")
        ).use { c ->
            while (c.moveToNext()) list += c.getString(0)
        }
        return list
    }

    fun getPlanSuggestions(serviceName: String, planPrefix: String, limit: Int = 20): List<String> {
        val s = serviceName.trim()
        if (s.isBlank()) return emptyList()

        val p = planPrefix.trim()
        val like = if (p.isBlank()) "%" else "$p%"

        val db = dbHelper.readableDatabase
        val list = mutableListOf<String>()
        db.rawQuery(
            """
            SELECT DISTINCT plan_name
            FROM t_subscription
            WHERE LOWER(service_name)=LOWER(?)
              AND plan_name IS NOT NULL
              AND plan_name LIKE ?
            ORDER BY plan_name ASC
            LIMIT $limit
            """.trimIndent(),
            arrayOf(s, like)
        ).use { c ->
            while (c.moveToNext()) list += c.getString(0)
        }
        return list
    }

    fun findCategoryForService(serviceName: String): String? {
        val name = serviceName.trim()
        if (name.isBlank()) return null

        val db = dbHelper.readableDatabase
        db.rawQuery(
            "SELECT category FROM t_subscription WHERE LOWER(service_name)=LOWER(?) AND category IS NOT NULL LIMIT 1",
            arrayOf(name)
        ).use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        db.rawQuery(
            "SELECT category FROM t_user_subscription WHERE LOWER(service_name)=LOWER(?) AND category IS NOT NULL LIMIT 1",
            arrayOf(name)
        ).use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    // ✅ 추가: 서비스+플랜 → 가격 조회
    fun findPriceForServicePlan(serviceName: String, planName: String): Int? {
        val s = serviceName.trim()
        val p = planName.trim()
        if (s.isBlank() || p.isBlank()) return null

        val db = dbHelper.readableDatabase
        db.rawQuery(
            """
            SELECT standalone_price
            FROM t_subscription
            WHERE LOWER(service_name)=LOWER(?)
              AND LOWER(plan_name)=LOWER(?)
              AND standalone_price IS NOT NULL
            LIMIT 1
            """.trimIndent(),
            arrayOf(s, p)
        ).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return null
    }
}
