package com.example.saveit

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.saveit.repository.SubscriptionRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SubscriptionAddActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SUB_ID = "extra_sub_id"
    }

    private lateinit var repo: SubscriptionRepository

    private lateinit var tvBack: TextView
    private lateinit var etService: MaterialAutoCompleteTextView
    private lateinit var etCategory: TextInputEditText
    private lateinit var etPlan: MaterialAutoCompleteTextView
    private lateinit var etPrice: TextInputEditText
    private lateinit var etStartDate: TextInputEditText
    private lateinit var tvBillingDay: TextView   // XML id는 etBillingDay지만 TextView임
    private lateinit var etMemo: TextInputEditText
    private lateinit var btnSave: MaterialButton

    private var editSubId: Long = -1L

    private val startCal: Calendar = Calendar.getInstance()
    private var computedBillingDay: Int = startCal.get(Calendar.DAY_OF_MONTH)

    // 자동 채움 중 재귀 방지용
    private var suppressWatchers = false

    private val dbDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDateFmt = SimpleDateFormat("yyyy년 M월 d일", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_add)

        repo = SubscriptionRepository(this).apply { currentUserId = "demo" }

        tvBack = findViewById(R.id.tvBack)
        etService = findViewById(R.id.etService)
        etCategory = findViewById(R.id.etCategory)
        etPlan = findViewById(R.id.etPlan)
        etPrice = findViewById(R.id.etPrice)
        etStartDate = findViewById(R.id.etStartDate)
        tvBillingDay = findViewById(R.id.etBillingDay)
        etMemo = findViewById(R.id.etMemo)
        btnSave = findViewById(R.id.btnSave)

        tvBack.setOnClickListener { finish() }

        // ✅ 시작일 기본값: 오늘
        setStartDateUi(startCal)

        // ✅ 서비스 자동완성 세팅
        setupServiceAutoComplete()

        // ✅ 시작일 클릭 → 달력
        etStartDate.setOnClickListener { openDatePicker() }

        // ✅ 수정 모드 기존값 채우기
        editSubId = intent.getLongExtra(EXTRA_SUB_ID, -1L)
        if (editSubId > 0) {
            val sub = repo.getById(editSubId)
            if (sub != null) {
                suppressWatchers = true
                etService.setText(sub.serviceName, false)

                // 서비스 기반으로 카테고리/플랜 후보 먼저 세팅
                fillCategoryIfPossible(sub.serviceName)
                setupPlanAutoComplete(sub.serviceName)

                etPlan.setText(sub.planName ?: "", false)
                etCategory.setText(sub.category ?: "")
                etPrice.setText(sub.standalonePrice.toString())
                etMemo.setText(sub.memo ?: "")

                // start_date가 있으면 그걸로 시작일/결제일 다시 계산
                if (!sub.startDate.isNullOrBlank()) {
                    val parsed = parseDbDateToCal(sub.startDate!!)
                    if (parsed != null) {
                        startCal.timeInMillis = parsed.timeInMillis
                        setStartDateUi(startCal)
                    }
                } else {
                    // start_date 없으면 오늘 기준 UI 유지
                    setStartDateUi(startCal)
                }

                suppressWatchers = false
            }
        }

        btnSave.setOnClickListener {
            val service = etService.text?.toString()?.trim().orEmpty()
            val category = etCategory.text?.toString()?.trim().orEmpty().ifBlank { null }
            val plan = etPlan.text?.toString()?.trim().orEmpty().ifBlank { null }
            val memo = etMemo.text?.toString()?.trim().orEmpty().ifBlank { null }

            val price = etPrice.text?.toString()?.trim()?.toIntOrNull()
            if (service.isBlank()) {
                Toast.makeText(this, "서비스명을 입력해줘", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (price == null || price <= 0) {
                Toast.makeText(this, "가격을 숫자로 입력해줘", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val startDateDb = dbDateFmt.format(startCal.time)
            val billingDay = computedBillingDay // startCal 기준으로 계산된 값

            if (editSubId > 0) {
                repo.updateUserSubscription(
                    subscriptionId = editSubId,
                    serviceName = service,
                    category = category,
                    planName = plan,
                    standalonePrice = price,
                    billingDay = billingDay,
                    startDate = startDateDb,
                    memo = memo
                )
                Toast.makeText(this, "수정 완료", Toast.LENGTH_SHORT).show()
            } else {
                repo.insertUserSubscription(
                    serviceName = service,
                    category = category,
                    planName = plan,
                    standalonePrice = price,
                    billingDay = billingDay,
                    startDate = startDateDb,
                    memo = memo
                )
                Toast.makeText(this, "저장 완료", Toast.LENGTH_SHORT).show()
            }

            finish()
        }
    }

    // ----------------------------
    // 시작일/결제일(자동) UI
    // ----------------------------
    private fun openDatePicker() {
        val y = startCal.get(Calendar.YEAR)
        val m = startCal.get(Calendar.MONTH)
        val d = startCal.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            startCal.set(Calendar.YEAR, year)
            startCal.set(Calendar.MONTH, month)
            startCal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            setStartDateUi(startCal)
        }, y, m, d).show()
    }

    private fun setStartDateUi(cal: Calendar) {
        etStartDate.setText(displayDateFmt.format(cal.time))
        renderBillingInfo(cal)
    }

    private fun renderBillingInfo(start: Calendar) {
        val due = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        computedBillingDay = due.get(Calendar.DAY_OF_MONTH)

        val dueText = displayDateFmt.format(due.time)
        tvBillingDay.text = "결제일(자동): 매월 ${computedBillingDay}일 (다음 결제일: $dueText)"
    }

    private fun parseDbDateToCal(dbDate: String): Calendar? {
        return try {
            val date = dbDateFmt.parse(dbDate) ?: return null
            Calendar.getInstance().apply { time = date }
        } catch (_: Exception) {
            null
        }
    }

    // ----------------------------
    // 자동완성/자동채움 (t_subscription 기반)
    // ----------------------------
    private fun setupServiceAutoComplete() {
        val services = queryDistinctServices()
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, services)
        etService.setAdapter(adapter)

        // 서비스 선택(클릭)
        etService.setOnItemClickListener { _, _, _, _ ->
            if (suppressWatchers) return@setOnItemClickListener
            val service = etService.text?.toString()?.trim().orEmpty()
            onServiceChanged(service)
        }

        // 서비스 직접 타이핑(추천이 아닌 경우도 반영)
        etService.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (suppressWatchers) return
                val service = s?.toString()?.trim().orEmpty()
                onServiceChanged(service)
            }
        })
    }

    private fun onServiceChanged(service: String) {
        // 서비스 바뀌면: 카테고리 자동 채움 + 플랜 후보 갱신 + 플랜/가격 초기화
        suppressWatchers = true
        fillCategoryIfPossible(service)
        setupPlanAutoComplete(service)
        etPlan.setText("", false)
        // 가격은 서비스+플랜 매칭될 때 자동 채움하므로 초기화
        etPrice.setText("")
        suppressWatchers = false
    }

    private fun setupPlanAutoComplete(service: String) {
        val plans = queryPlansByService(service)
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, plans)
        etPlan.setAdapter(adapter)

        etPlan.setOnItemClickListener { _, _, _, _ ->
            if (suppressWatchers) return@setOnItemClickListener
            val svc = etService.text?.toString()?.trim().orEmpty()
            val plan = etPlan.text?.toString()?.trim().orEmpty()
            fillPriceIfPossible(svc, plan)
        }

        etPlan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (suppressWatchers) return
                val svc = etService.text?.toString()?.trim().orEmpty()
                val plan = s?.toString()?.trim().orEmpty()
                fillPriceIfPossible(svc, plan)
            }
        })
    }

    private fun fillCategoryIfPossible(service: String) {
        val cat = queryCategoryByService(service)
        if (!cat.isNullOrBlank()) {
            etCategory.setText(cat)
        }
    }

    private fun fillPriceIfPossible(service: String, plan: String) {
        val price = queryPriceByServiceAndPlan(service, plan)
        if (price != null && price > 0) {
            etPrice.setText(price.toString())
        }
    }

    // ----------------------------
    // SQLite Query (DBHelper_User 직접 사용)
    // ----------------------------
    private fun queryDistinctServices(): List<String> {
        val db = DBHelper_User(this).readableDatabase
        val list = mutableListOf<String>()
        val sql = "SELECT DISTINCT service_name FROM t_subscription ORDER BY service_name"
        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                list.add(c.getString(0))
            }
        }
        return list
    }

    private fun queryPlansByService(service: String): List<String> {
        if (service.isBlank()) return emptyList()
        val db = DBHelper_User(this).readableDatabase
        val list = mutableListOf<String>()
        val sql = "SELECT plan_name FROM t_subscription WHERE service_name=? ORDER BY plan_name"
        db.rawQuery(sql, arrayOf(service)).use { c ->
            while (c.moveToNext()) {
                list.add(c.getString(0))
            }
        }
        return list
    }

    private fun queryCategoryByService(service: String): String? {
        if (service.isBlank()) return null
        val db = DBHelper_User(this).readableDatabase
        val sql = "SELECT category FROM t_subscription WHERE service_name=? LIMIT 1"
        db.rawQuery(sql, arrayOf(service)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private fun queryPriceByServiceAndPlan(service: String, plan: String): Int? {
        if (service.isBlank() || plan.isBlank()) return null
        val db = DBHelper_User(this).readableDatabase
        val sql = "SELECT standalone_price FROM t_subscription WHERE service_name=? AND plan_name=? LIMIT 1"
        db.rawQuery(sql, arrayOf(service, plan)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else null
        }
    }
}
