package com.example.saveit

import android.app.DatePickerDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

class SubscriptionAddActivity : AppCompatActivity() {

    companion object { const val EXTRA_SUB_ID = "subscription_id" }

    private lateinit var repo: SubscriptionRepository
    private var editId: Long = -1L

    private val iso = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)

    private var selectedStartIso: String? = null
    private var selectedBillingDay: Int? = null

    // 카테고리 자동입력 제어
    private var categoryManuallyEdited = false
    private var isAutoSettingCategory = false

    // ✅ 가격 자동입력 제어
    private var priceManuallyEdited = false
    private var isAutoSettingPrice = false

    // 디바운스
    private val handler = Handler(Looper.getMainLooper())
    private var pendingServiceRunnable: Runnable? = null
    private var pendingPlanRunnable: Runnable? = null
    private var pendingPriceRunnable: Runnable? = null

    private lateinit var serviceAdapter: ArrayAdapter<String>
    private lateinit var planAdapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_add)

        repo = SubscriptionRepository(this).apply { currentUserId = "demo" }
        editId = intent.getLongExtra(EXTRA_SUB_ID, -1L)

        val tvBack = findViewById<TextView>(R.id.tvBack)

        val etService = findViewById<MaterialAutoCompleteTextView>(R.id.etService)
        val etCategory = findViewById<TextInputEditText>(R.id.etCategory)
        val etPlan = findViewById<MaterialAutoCompleteTextView>(R.id.etPlan)

        val etPrice = findViewById<TextInputEditText>(R.id.etPrice)
        val etStartDate = findViewById<TextInputEditText>(R.id.etStartDate)
        val tvAutoBillingDate = findViewById<TextView>(R.id.tvAutoBillingDate)

        val etMemo = findViewById<TextInputEditText>(R.id.etMemo)
        val btnSave = findViewById<MaterialButton>(R.id.btnSave)

        tvBack.setOnClickListener { finish() }

        // ✅ 서비스 추천
        serviceAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())
        etService.setAdapter(serviceAdapter)

        // ✅ 플랜 추천
        planAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, mutableListOf())
        etPlan.setAdapter(planAdapter)

        // 카테고리 직접 수정하면 자동 덮어쓰기 방지
        etCategory.doAfterTextChanged {
            if (!isAutoSettingCategory && etCategory.hasFocus()) categoryManuallyEdited = true
        }

        // ✅ 가격 직접 수정하면 자동 덮어쓰기 방지
        etPrice.doAfterTextChanged {
            if (!isAutoSettingPrice && etPrice.hasFocus()) priceManuallyEdited = true
        }

        // =========================
        // 1) 서비스 입력/선택 → 서비스 추천 + 카테고리 자동 + 플랜 추천 + 가격 자동
        // =========================

        etService.setOnItemClickListener { _, _, _, _ ->
            val service = etService.text?.toString().orEmpty()
            autoFillCategory(service, etCategory)

            refreshPlanSuggestions(etService, etPlan)
            autoFillPrice(etService, etPlan, etPrice)
        }

        etService.doAfterTextChanged { text ->
            val prefix = text?.toString().orEmpty()

            pendingServiceRunnable?.let { handler.removeCallbacks(it) }
            val r = Runnable {
                val suggestions = repo.getServiceSuggestions(prefix)
                serviceAdapter.clear()
                serviceAdapter.addAll(suggestions)
                serviceAdapter.notifyDataSetChanged()
                if (suggestions.isNotEmpty() && etService.hasFocus()) etService.showDropDown()

                autoFillCategory(prefix, etCategory)

                refreshPlanSuggestions(etService, etPlan)
                autoFillPrice(etService, etPlan, etPrice)
            }
            pendingServiceRunnable = r
            handler.postDelayed(r, 250)
        }

        // =========================
        // 2) 플랜 입력/선택 → 플랜 추천 + 가격 자동
        // =========================

        etPlan.setOnItemClickListener { _, _, _, _ ->
            autoFillPrice(etService, etPlan, etPrice)
        }

        etPlan.doAfterTextChanged {
            pendingPlanRunnable?.let { handler.removeCallbacks(it) }
            val r = Runnable {
                refreshPlanSuggestions(etService, etPlan)
                autoFillPrice(etService, etPlan, etPrice)
            }
            pendingPlanRunnable = r
            handler.postDelayed(r, 200)
        }

        // =========================
        // 3) 시작일 달력 + 결제일 자동(+1개월)
        // =========================
        etStartDate.setOnClickListener {
            showDatePicker { picked ->
                applyStartDatePicked(picked, etStartDate, tvAutoBillingDate)
            }
        }

        // =========================
        // 4) 수정 모드 로드
        // =========================
        if (editId != -1L) {
            repo.getById(editId)?.let { s ->
                etService.setText(s.serviceName, false)
                etCategory.setText(s.category ?: "")
                etPlan.setText(s.planName ?: "", false)
                etPrice.setText(s.price.toString())
                etMemo.setText(s.memo ?: "")

                if (!s.category.isNullOrBlank()) categoryManuallyEdited = true
                // 수정 화면은 기존 가격을 유지(자동 덮어쓰기 방지)
                priceManuallyEdited = true

                if (!s.startDate.isNullOrBlank()) {
                    parseIsoToCal(s.startDate!!)?.let { cal ->
                        applyStartDatePicked(cal, etStartDate, tvAutoBillingDate)
                    }
                }

                refreshPlanSuggestions(etService, etPlan)
            }
        }

        // =========================
        // 5) 저장
        // =========================
        btnSave.setOnClickListener {
            val service = etService.text?.toString()?.trim().orEmpty()
            val category = etCategory.text?.toString()?.trim()
            val plan = etPlan.text?.toString()?.trim()
            val price = etPrice.text?.toString()?.trim()?.toIntOrNull()
            val memo = etMemo.text?.toString()?.trim()

            if (service.isBlank()) { toast("서비스명을 입력해줘"); return@setOnClickListener }
            if (price == null || price <= 0) { toast("가격을 올바르게 입력해줘"); return@setOnClickListener }
            if (selectedStartIso.isNullOrBlank() || selectedBillingDay == null) { toast("시작일을 선택해줘"); return@setOnClickListener }

            val startIso = selectedStartIso!!
            val billingDay = selectedBillingDay!!

            if (editId == -1L) {
                repo.insert(service, category, plan, price, billingDay, startIso, memo)
                toast("등록 완료!")
            } else {
                repo.update(editId, service, category, plan, price, billingDay, startIso, memo)
                toast("수정 완료!")
            }
            finish()
        }
    }

    private fun refreshPlanSuggestions(
        etService: MaterialAutoCompleteTextView,
        etPlan: MaterialAutoCompleteTextView
    ) {
        val service = etService.text?.toString().orEmpty().trim()
        if (service.isBlank()) {
            planAdapter.clear()
            planAdapter.notifyDataSetChanged()
            return
        }

        val planPrefix = etPlan.text?.toString().orEmpty()
        val plans = repo.getPlanSuggestions(service, planPrefix)

        planAdapter.clear()
        planAdapter.addAll(plans)
        planAdapter.notifyDataSetChanged()

        if (plans.isNotEmpty() && etPlan.hasFocus()) etPlan.showDropDown()
    }

    // ✅ 서비스+플랜 → 가격 자동입력
    private fun autoFillPrice(
        etService: MaterialAutoCompleteTextView,
        etPlan: MaterialAutoCompleteTextView,
        etPrice: TextInputEditText
    ) {
        if (priceManuallyEdited && !etPrice.text.isNullOrBlank()) return

        val service = etService.text?.toString().orEmpty().trim()
        val plan = etPlan.text?.toString().orEmpty().trim()
        if (service.isBlank() || plan.isBlank()) return

        pendingPriceRunnable?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            val price = repo.findPriceForServicePlan(service, plan) ?: return@Runnable
            isAutoSettingPrice = true
            etPrice.setText(price.toString())
            isAutoSettingPrice = false
            priceManuallyEdited = false
        }
        pendingPriceRunnable = r
        handler.postDelayed(r, 120)
    }

    private fun autoFillCategory(serviceNameRaw: String, etCategory: TextInputEditText) {
        val serviceName = serviceNameRaw.trim()
        if (serviceName.isBlank()) return
        if (categoryManuallyEdited && !etCategory.text.isNullOrBlank()) return

        val cat = repo.findCategoryForService(serviceName) ?: return

        isAutoSettingCategory = true
        etCategory.setText(cat)
        isAutoSettingCategory = false
        categoryManuallyEdited = false
    }

    private fun showDatePicker(onPicked: (Calendar) -> Unit) {
        val cal = Calendar.getInstance()
        val existing = selectedStartIso
        if (!existing.isNullOrBlank()) parseIsoToCal(existing)?.let { cal.timeInMillis = it.timeInMillis }

        DatePickerDialog(
            this,
            { _, y, m, d ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, m)
                    set(Calendar.DAY_OF_MONTH, d)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onPicked(picked)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun applyStartDatePicked(
        start: Calendar,
        etStartDate: TextInputEditText,
        tvAutoBillingDate: TextView
    ) {
        etStartDate.setText(formatKorean(start))
        selectedStartIso = iso.format(start.time)
        selectedBillingDay = start.get(Calendar.DAY_OF_MONTH)

        val next = addOneMonthSameDay(start)
        tvAutoBillingDate.text = "결제일(자동): ${formatKorean(next)}"
    }

    private fun addOneMonthSameDay(start: Calendar): Calendar {
        val day = start.get(Calendar.DAY_OF_MONTH)
        val res = (start.clone() as Calendar)

        res.set(Calendar.DAY_OF_MONTH, 1)
        res.add(Calendar.MONTH, 1)
        val max = res.getActualMaximum(Calendar.DAY_OF_MONTH)
        res.set(Calendar.DAY_OF_MONTH, min(day, max))

        res.set(Calendar.HOUR_OF_DAY, 0)
        res.set(Calendar.MINUTE, 0)
        res.set(Calendar.SECOND, 0)
        res.set(Calendar.MILLISECOND, 0)
        return res
    }

    private fun parseIsoToCal(text: String): Calendar? {
        return runCatching {
            val d = iso.parse(text.trim()) ?: return null
            Calendar.getInstance().apply {
                time = d
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }.getOrNull()
    }

    private fun formatKorean(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "${y}년 ${m}월 ${d}일"
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
