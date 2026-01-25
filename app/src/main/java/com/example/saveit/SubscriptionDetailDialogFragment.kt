package com.example.saveit

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class SubscriptionDetailDialogFragment : DialogFragment() {

    companion object {
        private const val ARG_ID = "subscription_id"

        fun newInstance(subscriptionId: Long) =
            SubscriptionDetailDialogFragment().apply {
                arguments = Bundle().apply { putLong(ARG_ID, subscriptionId) }
            }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val id = arguments?.getLong(ARG_ID, -1L) ?: -1L
        val repo = SubscriptionRepository(requireContext()).apply { currentUserId = "demo" }

        val s = repo.getById(id)
        if (s == null) {
            Toast.makeText(requireContext(), "구독을 찾을 수 없음", Toast.LENGTH_SHORT).show()
            return AlertDialog.Builder(requireContext())
                .setTitle("오류")
                .setMessage("구독을 찾을 수 없습니다.")
                .setPositiveButton("확인", null)
                .create()
        }

        val msg = """
서비스명: ${s.serviceName}
카테고리: ${s.category ?: "-"}
플랜: ${s.planName ?: "-"}
가격: ${String.format("%,d", s.price)}원
결제일: 매월 ${s.billingDay}일
첫 결제일: ${s.startDate ?: "-"}
메모: ${s.memo ?: "-"}
        """.trimIndent()

        return AlertDialog.Builder(requireContext())
            .setTitle("구독 상세")
            .setMessage(msg)
            .setNegativeButton("닫기", null)
            .setNeutralButton("삭제") { _, _ ->
                repo.delete(s.subscriptionId)
                Toast.makeText(requireContext(), "삭제 완료", Toast.LENGTH_SHORT).show()
                activity?.recreate()
            }
            .setPositiveButton("수정") { _, _ ->
                startActivity(
                    Intent(requireContext(), SubscriptionAddActivity::class.java).apply {
                        putExtra(SubscriptionAddActivity.EXTRA_SUB_ID, s.subscriptionId)
                    }
                )
            }
            .create()
    }
}
