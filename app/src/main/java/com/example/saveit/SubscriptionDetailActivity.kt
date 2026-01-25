package com.example.saveit

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

class SubscriptionDetailActivity : AppCompatActivity() {

    enum class SubStatus { ACTIVE, UNUSED, CANCEL_PLANNED }

    private lateinit var btnActive: Button
    private lateinit var btnUnused: Button
    private lateinit var btnCancelPlanned: Button
    private lateinit var tvStatusDesc: TextView

    private lateinit var etMemo: TextInputEditText

    private var currentStatus: SubStatus = SubStatus.ACTIVE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_detail)

        // 뒤로
        findViewById<TextView>(R.id.btnBack).setOnClickListener { finish() }

        // 상태 버튼
        btnActive = findViewById(R.id.btnActive)
        btnUnused = findViewById(R.id.btnUnused)
        btnCancelPlanned = findViewById(R.id.btnCancelPlanned)
        tvStatusDesc = findViewById(R.id.tvStatusDesc)

        etMemo = findViewById(R.id.etMemo)

        btnActive.setOnClickListener { setStatus(SubStatus.ACTIVE) }
        btnUnused.setOnClickListener { setStatus(SubStatus.UNUSED) }
        btnCancelPlanned.setOnClickListener { setStatus(SubStatus.CANCEL_PLANNED) }

        // 하단 버튼
        findViewById<MaterialButton>(R.id.btnEdit).setOnClickListener {
            // 예: 편집 모드 전환 (여기서는 메모만 포커스)
            etMemo.requestFocus()
            Snackbar.make(findViewById(R.id.root), "수정 모드", Snackbar.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            val memo = etMemo.text?.toString().orEmpty()
            // TODO: DB(Room) 저장 or ViewModel로 전달
            Snackbar.make(findViewById(R.id.root), "저장 완료 (상태=$currentStatus)", Snackbar.LENGTH_SHORT).show()
        }

        // 초기 상태 세팅
        setStatus(SubStatus.ACTIVE)
    }

    private fun setStatus(status: SubStatus) {
        currentStatus = status

        // 버튼 UI 초기화(비활성)
        setSegmentInactive(btnActive)
        setSegmentInactive(btnUnused)
        setSegmentInactive(btnCancelPlanned)

        // 선택 상태만 활성(주황 배경/흰 글씨)
        when (status) {
            SubStatus.ACTIVE -> {
                setSegmentActive(btnActive)
                tvStatusDesc.text = "구독을 정상적으로 사용 중입니다."
            }
            SubStatus.UNUSED -> {
                setSegmentActive(btnUnused)
                tvStatusDesc.text = "현재 구독을 사용하지 않고 있습니다."
            }
            SubStatus.CANCEL_PLANNED -> {
                setSegmentActive(btnCancelPlanned)
                tvStatusDesc.text = "해지 예정입니다. 다음 결제 전에 해지 여부를 확인하세요."
            }
        }
    }

    private fun setSegmentActive(btn: Button) {
        btn.backgroundTintList = getColorStateList(R.color.orange)
        btn.setTextColor(getColor(R.color.white))
    }

    private fun setSegmentInactive(btn: Button) {
        btn.backgroundTintList = getColorStateList(R.color.white)
        btn.setTextColor(getColor(R.color.text_secondary))
    }
}
