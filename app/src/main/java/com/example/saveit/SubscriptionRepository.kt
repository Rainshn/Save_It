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

    // 제출용: 로그인 전 임시 user_id
    var currentUserId: String = "demo"

    data class SubscriptionEntity(
        val subscriptionId: Long,
        val serviceName: String,
        val category: String?,
        val planName: String?,
        val price: Int,
        val billingDay: Int,
        val startDate: String?,   // ✅ 추가
        val memo: String?
    )

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)

    /** C 등록 */
    fun insert(
        serviceName: String,
        category: String?,
        planName: String?,
        price: Int,
        billingDay: Int,
        startDate: String?,   // ✅ 추가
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
            put("start_date", startDate)   // ✅ 저장
            put("memo", memo)
            put("status", "ACTIVE")
        }
        return db.insert("t_user_subscription", null, cv)
    }

    /** R 단건 조회 */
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
                "start_date",   // ✅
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

    /** R 전체 조회 */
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
                "start_date",  // ✅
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

    /** U 수정 */
    fun update(
        subscriptionId: Long,
        serviceName: String,
        category: String?,
        planName: String?,
        price: Int,
        billingDay: Int,
        startDate: String?,   // ✅
        memo: String?
    ): Int {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("service_name", serviceName)
            put("category", category)
            put("plan_name", planName)
            put("standalone_price", price)
            put("billing_day", billingDay)
            put("start_date", startDate) // ✅
            put("memo", memo)
            put("updated_at", sdf.format(System.currentTimeMillis()))
        }
        return db.update(
            "t_user_subscription",
            cv,
            "subscription_id=? AND user_id=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    /** D 삭제 */
    fun delete(subscriptionId: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            "t_user_subscription",
            "subscription_id=? AND user_id=?",
            arrayOf(subscriptionId.toString(), currentUserId)
        )
    }

    /** Main용: N일 이내 결제예정 (✅ start_date 우선 사용) */
    fun getUpcomingWithin(days: Int = 7): List<UpcomingItem> {
        val today = startOfDay(Calendar.getInstance())
        val subs = getAll()

        val list = mutableListOf<Pair<Int, UpcomingItem>>()
        for (s in subs) {
            val nextPay = if (!s.startDate.isNullOrBlank()) {
                val first = parseDateFlexible(s.startDate)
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

    // ------------------------
    // Date utilities
    // ------------------------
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

    /** ✅ 첫 결제일(start_date)을 기준으로 “오늘 이후 첫 결제일” 계산 (월 단위 반복, 말일 보정) */
    private fun nextPayFromStartDate(firstPay: Calendar, today: Calendar): Calendar {
        val f = startOfDay(firstPay)
        val t = startOfDay(today)

        // 첫 결제일이 아직 안 지났으면 그게 다음 결제일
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

    /** ✅ start_date가 없을 때: billing_day로 다음 결제일 계산 (말일 보정) */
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

    /** ✅ "yyyy-MM-dd" 또는 "yyyy년 M월 d일" 둘 다 파싱 */
    private fun parseDateFlexible(text: String): Calendar? {
        val s = text.trim()
        // 1) yyyy-MM-dd
        runCatching {
            val d = sdf.parse(s) ?: return@runCatching
            return Calendar.getInstance().apply { time = d }
        }

        // 2) yyyy년 M월 d일
        val regex = Regex("""(\d{4})\s*년\s*(\d{1,2})\s*월\s*(\d{1,2})\s*일""")
        val m = regex.find(s) ?: return null
        val (y, mo, d) = m.destructured
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y.toInt())
            set(Calendar.MONTH, mo.toInt() - 1)
            set(Calendar.DAY_OF_MONTH, d.toInt())
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    /** ✅ 등록 화면에서 start_date 자동 생성할 때 사용: yyyy-MM-dd로 반환 */
    fun buildStartDateFromBillingDay(billingDay: Int): String {
        val today = startOfDay(Calendar.getInstance())
        val nextPay = calcNextPayByBillingDay(today, billingDay)
        return sdf.format(nextPay.time)
    }
}
