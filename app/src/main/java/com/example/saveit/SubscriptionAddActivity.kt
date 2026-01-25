package com.example.saveit

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.textfield.TextInputEditText
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

class SubscriptionAddActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SUB_ID = "subscription_id"
    }

    private lateinit var repo: SubscriptionRepository
    private var editId: Long = -1L

    // DB 저장용(ISO)
    private val iso = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA)

    private var selectedStartIso: String? = null
    private var selectedBillingDay: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_add)

        repo = SubscriptionRepository(this).apply { currentUserId = "demo" }
        editId = intent.getLongExtra(EXTRA_SUB_ID, -1L)

        val tvBack = findViewById<TextView>(R.id.tvBack)

        val etService = findViewById<TextInputEditText>(R.id.etService)
        val etCategory = findViewById<TextInputEditText>(R.id.etCategory)
        val etPlan = findViewById<TextInputEditText>(R.id.etPlan)

        val etPrice = findViewById<TextInputEditText>(R.id.etPrice)
        val etStartDate = findViewById<TextInputEditText>(R.id.etStartDate)
        val tvAutoBillingDate = findViewById<TextView>(R.id.tvAutoBillingDate)

        val etMemo = findViewById<TextInputEditText>(R.id.etMemo)
        val btnSave = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSave)

        tvBack.setOnClickListener { finish() }

        // ✅ 시작일 클릭 → 달력
        etStartDate.setOnClickListener {
            showDatePicker { picked ->
                applyStartDatePicked(picked, etStartDate, tvAutoBillingDate)
            }
        }

        // ✅ 수정 모드: DB에서 불러와서 채우기
        if (editId != -1L) {
            repo.getById(editId)?.let { s ->
                etService.setText(s.serviceName)
                etCategory.setText(s.category ?: "")
                etPlan.setText(s.planName ?: "")
                etPrice.setText(s.price.toString())
                etMemo.setText(s.memo ?: "")

                if (!s.startDate.isNullOrBlank()) {
                    val cal = parseIsoToCal(s.startDate!!)
                    if (cal != null) {
                        applyStartDatePicked(cal, etStartDate, tvAutoBillingDate)
                    }
                }
            }
        }

        // ✅ 저장
        btnSave.setOnClickListener {
            val service = etService.text?.toString()?.trim().orEmpty()
            val category = etCategory.text?.toString()?.trim()
            val plan = etPlan.text?.toString()?.trim()
            val price = etPrice.text?.toString()?.trim()?.toIntOrNull()
            val memo = etMemo.text?.toString()?.trim()

            if (service.isBlank()) {
                toast("서비스명을 입력해줘")
                return@setOnClickListener
            }
            if (price == null || price <= 0) {
                toast("가격을 올바르게 입력해줘")
                return@setOnClickListener
            }
            if (selectedStartIso.isNullOrBlank() || selectedBillingDay == null) {
                toast("시작일을 선택해줘")
                return@setOnClickListener
            }

            val startIso = selectedStartIso!!
            val billingDay = selectedBillingDay!! // 시작일의 day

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

    private fun showDatePicker(onPicked: (Calendar) -> Unit) {
        val cal = Calendar.getInstance()

        // 이미 선택한 값이 있으면 그 날짜로 달력 열기
        val existing = selectedStartIso
        if (!existing.isNullOrBlank()) {
            parseIsoToCal(existing)?.let { cal.timeInMillis = it.timeInMillis }
        }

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
        // 화면 표시(한국어)
        etStartDate.setText(formatKorean(start))

        // DB 저장 값
        selectedStartIso = iso.format(start.time)
        selectedBillingDay = start.get(Calendar.DAY_OF_MONTH)

        // 결제일(자동) = 시작일 + 1개월(같은 일자, 없으면 말일)
        val next = addOneMonthSameDay(start)
        tvAutoBillingDate.text = "결제일(자동): ${formatKorean(next)}"
    }

    private fun addOneMonthSameDay(start: Calendar): Calendar {
        val day = start.get(Calendar.DAY_OF_MONTH)
        val res = (start.clone() as Calendar)

        // 1일로 맞추고 월 이동 후 말일 보정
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
