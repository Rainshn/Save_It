package com.example.saveit

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.saveit.repository.SubscriptionRepository
import java.util.Calendar

class SubscriptionAddActivity : AppCompatActivity() {

    private lateinit var repo: SubscriptionRepository

    private var selectedBillingDay: Int? = null
    private var selectedStartDateText: String? = null // yyyy-MM-dd (옵션)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_add)

        val tvBack = findViewById<TextView>(R.id.tvBack)
        val etServiceName = findViewById<EditText>(R.id.etServiceName)
        val etCategory = findViewById<EditText>(R.id.etCategory)
        val etPrice = findViewById<EditText>(R.id.etPrice)
        val tvBillingDate = findViewById<TextView>(R.id.tvBillingDate)
        val etMemo = findViewById<EditText>(R.id.etMemo)
        val btnRegister = findViewById<ImageButton>(R.id.btnRegister)

        etServiceName.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val name = etServiceName.text.toString().trim()
                if (name.isNotEmpty()) {
                    val p = repo.getStandalonePriceByServiceName(name)
                    if (p != null) etPrice.setText(p.toString())
                    else Toast.makeText(this, "DB에 없는 서비스예요. 가격을 직접 입력해 주세요.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        tvBack.setOnClickListener { finish() }

        // ✅ 결제일 달력 선택
        tvBillingDate.setOnClickListener {
            showDatePicker { year, month, day ->
                selectedBillingDay = day
                selectedStartDateText = String.format("%04d-%02d-%02d", year, month + 1, day)
                tvBillingDate.text = "${year}년 ${month + 1}월 ${day}일"
            }
        }

        // ✅ 이미지 버튼 클릭 → DB 저장
        btnRegister.setOnClickListener {
            val serviceName = etServiceName.text.toString().trim()
            val category = etCategory.text.toString().trim().ifEmpty { null }
            val priceText = etPrice.text.toString().trim()
            val memo = etMemo.text.toString().trim().ifEmpty { null }

            if (serviceName.isEmpty()) {
                toast("서비스명을 입력해줘")
                return@setOnClickListener
            }
            val price = priceText.toIntOrNull()
            if (price == null) {
                toast("가격은 숫자로 입력해줘")
                return@setOnClickListener
            }
            val billingDay = selectedBillingDay
            if (billingDay == null) {
                toast("결제일을 선택해줘")
                return@setOnClickListener
            }

            // ✅ 로그인 붙기 전이라 임시 user_id
            val userId = "test_user"

            val repo = SubscriptionRepository(this)
            val newId = repo.insertSubscription(
                userId = userId,
                serviceName = serviceName,
                category = category,
                standalonePrice = price,
                billingDay = billingDay,
                startDate = selectedStartDateText,
                memo = memo,
                status = "ACTIVE"
            )

            if (newId > 0) {
                toast("등록 완료!")
                setResult(RESULT_OK)
                finish()
            } else {
                toast("등록 실패")
            }
        }
    }

    private fun showDatePicker(onPicked: (year: Int, month: Int, day: Int) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d -> onPicked(y, m, d) },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }




}
