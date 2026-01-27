package com.example.saveit

import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.saveit.repository.SubscriptionRepository

class SubscriptionDetailActivity : AppCompatActivity() {

    companion object {
        // 다른 화면에서 putExtra로 넘길 때 이 키를 써줘야 함
        const val EXTRA_SUB_ID = "extra_sub_id"
        const val EXTRA_USER_ID = "extra_user_id" // 선택(없어도 됨)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val subId = intent.getLongExtra(EXTRA_SUB_ID, -1L)
        if (subId <= 0L) {
            Toast.makeText(this, "구독 ID를 전달받지 못했습니다.", Toast.LENGTH_SHORT).show()
            Log.e("SubscriptionDetail", "EXTRA_SUB_ID is invalid: $subId")
            finish()
            return
        }

        val repo = SubscriptionRepository(this)
        // (선택) 로그인 붙이기 전 임시 대응: 넘겨주면 repo currentUserId를 맞춰줌
        intent.getStringExtra(EXTRA_USER_ID)?.let { repo.currentUserId = it }

        val entity = repo.getById(subId)
        if (entity == null) {
            Toast.makeText(this, "데이터를 불러오지 못했습니다.", Toast.LENGTH_SHORT).show()
            Log.e("SubscriptionDetail", "No subscription found for id=$subId")
            finish()
            return
        }

        // ---- 간단 상세 UI(코드로 생성) ----
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val tvBack = TextView(this).apply {
            text = "← 닫기"
            textSize = 14f
            setPadding(0, 0, 0, 24)
            setOnClickListener { finish() }
        }
        root.addView(tvBack)

        val title = TextView(this).apply {
            text = "구독 상세"
            textSize = 20f
            setPadding(0, 0, 0, 24)
        }
        root.addView(title)

        fun addRow(label: String, value: String?) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 0, 18)
            }

            val tvLabel = TextView(this).apply {
                text = label
                textSize = 13f
            }
            val tvValue = TextView(this).apply {
                text = value ?: "-"
                textSize = 16f
                setPadding(0, 6, 0, 0)
            }

            row.addView(tvLabel)
            row.addView(tvValue)
            root.addView(row)
        }

        addRow("ID", entity.subscriptionId.toString())
        addRow("사용자", entity.userId)
        addRow("서비스", entity.serviceName)
        addRow("카테고리", entity.category)
        addRow("플랜", entity.planName)
        addRow("가격", entity.standalonePrice.toString())
        addRow("결제일", entity.billingDay.toString())
        addRow("시작일", entity.startDate)
        addRow("메모", entity.memo)

        val scroll = ScrollView(this).apply {
            addView(root)
        }

        // 가운데 정렬 같은 건 필요 없고, 일단 "보이게"가 목표
        setContentView(scroll)
    }
}
