package com.example.saveit

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.saveit.model.SubscriptionEntity
import com.example.saveit.repository.SubscriptionRepository
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.util.Calendar
import kotlin.math.min

class SubscriptionDetailDialogFragment : BottomSheetDialogFragment() {

    companion object {
        const val RESULT_KEY = "sub_detail_changed"
        private const val ARG_SUB_ID = "arg_sub_id"

        private const val CANCEL_MAX = 10
        private const val ACTIVE_MIN = 16

        fun newInstance(subscriptionId: Long): SubscriptionDetailDialogFragment {
            return SubscriptionDetailDialogFragment().apply {
                arguments = Bundle().apply { putLong(ARG_SUB_ID, subscriptionId) }
            }
        }
    }

    private lateinit var repo: SubscriptionRepository
    private var subId: Long = -1L
    private var sub: SubscriptionEntity? = null
    private var editMode = false

    // Views
    private lateinit var tvBack: TextView
    private lateinit var tvService: TextView
    private lateinit var tvPlan: TextView
    private lateinit var tvCategory: TextView

    private lateinit var tvPrice: TextView
    private lateinit var tvNextPayDate: TextView
    private lateinit var tvDday: TextView

    private lateinit var btnActive: MaterialButton
    private lateinit var btnUnused: MaterialButton
    private lateinit var btnCancel: MaterialButton

    private lateinit var etMemo: TextInputEditText

    private lateinit var btnEdit: MaterialButton
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        subId = arguments?.getLong(ARG_SUB_ID, -1L) ?: -1L
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.dialog_subscription_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repo = SubscriptionRepository(requireContext())
        repo.currentUserId = "demo"

        bind(view)
        tvBack.setOnClickListener { dismiss() }

        load()

        btnEdit.setOnClickListener {
            editMode = true
            renderEditMode()
        }

        btnSave.setOnClickListener {
            val memo = etMemo.text?.toString()?.trim()
            val s = sub ?: return@setOnClickListener

            repo.updateUserSubscriptionMemo(s.subscriptionId, memo)

            // 홈 새로고침 트리거
            parentFragmentManager.setFragmentResult(
                RESULT_KEY,
                Bundle().apply { putBoolean("changed", true) }
            )
            dismiss()
        }

        btnDelete.setOnClickListener {
            val s = sub ?: return@setOnClickListener
            repo.deleteUserSubscription(s.subscriptionId)

            parentFragmentManager.setFragmentResult(
                RESULT_KEY,
                Bundle().apply { putBoolean("changed", true) }
            )
            dismiss()
        }
    }

    private fun bind(v: View) {
        tvBack = v.findViewById(R.id.tvBack)

        tvService = v.findViewById(R.id.tvServiceName)
        tvPlan = v.findViewById(R.id.tvPlan)
        tvCategory = v.findViewById(R.id.tvCategory)

        tvPrice = v.findViewById(R.id.tvPrice)
        tvNextPayDate = v.findViewById(R.id.tvNextPayDate)
        tvDday = v.findViewById(R.id.tvDday)

        btnActive = v.findViewById(R.id.btnStatusActive)
        btnUnused = v.findViewById(R.id.btnStatusUnused)
        btnCancel = v.findViewById(R.id.btnStatusCancel)

        etMemo = v.findViewById(R.id.etMemo)

        btnEdit = v.findViewById(R.id.btnEdit)
        btnSave = v.findViewById(R.id.btnSave)
        btnDelete = v.findViewById(R.id.btnDelete)
    }

    private fun load() {
        sub = repo.getUserSubscriptionDetail(subId)

        val s = sub
        if (s == null) {
            tvService.text = "데이터를 찾을 수 없어요."
            btnEdit.isEnabled = false
            btnSave.isEnabled = false
            btnDelete.isEnabled = false
            return
        }

        tvService.text = s.serviceName
        tvPlan.text = s.planName?.ifBlank { "-" } ?: "-"
        tvCategory.text = s.category?.ifBlank { "-" } ?: "-"

        tvPrice.text = String.format("%,d원", s.standalonePrice)

        val (nextDateText, ddayText) = calcNextPayText(s.billingDay)
        tvNextPayDate.text = nextDateText
        tvDday.text = ddayText

        // ✅ 구독 상태 버튼 활성화(색 강조) - 사용횟수는 일단 0으로 두고, 나중에 AppOps 붙이면 됨
        val usageCount = 0 // TODO: AppOpsManager/UsageStats로 계산해서 넣기
        renderStatus(usageCount)

        etMemo.setText(s.memo ?: "")
        editMode = false
        renderEditMode()
    }

    private fun renderEditMode() {
        // 기본은 읽기모드: 메모 편집 불가
        etMemo.isEnabled = editMode
        btnSave.isEnabled = editMode
    }

    private fun renderStatus(usageCount: Int) {
        // 기준:
        // 미사용: 0
        // 해지 예정: 1~10 (또는 11~15도 여기로)
        // 활성: 16 이상
        val state = when {
            usageCount == 0 -> "UNUSED"
            usageCount >= ACTIVE_MIN -> "ACTIVE"
            else -> "CANCEL"
        }

        // 버튼은 지금 "표시용" (사용자가 눌러 바꾸는 기능은 나중에)
        btnActive.isEnabled = false
        btnUnused.isEnabled = false
        btnCancel.isEnabled = false

        // 선택된 것만 enabled처럼 보이게
        btnActive.isChecked = state == "ACTIVE"
        btnUnused.isChecked = state == "UNUSED"
        btnCancel.isChecked = state == "CANCEL"
    }

    private fun calcNextPayText(billingDay: Int): Pair<String, String> {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, min(billingDay, maxDay))
        }

        if (target.before(today)) {
            target.add(Calendar.MONTH, 1)
            val maxDay = target.getActualMaximum(Calendar.DAY_OF_MONTH)
            target.set(Calendar.DAY_OF_MONTH, min(billingDay, maxDay))
        }

        val diffMs = target.timeInMillis - today.timeInMillis
        val dday = (diffMs / (24L * 60L * 60L * 1000L)).toInt()

        val y = target.get(Calendar.YEAR)
        val m = target.get(Calendar.MONTH) + 1
        val d = target.get(Calendar.DAY_OF_MONTH)

        val dateText = "${y}년 ${m}월 ${d}일"
        val ddayText = "D-$dday"
        return dateText to ddayText
    }
}
