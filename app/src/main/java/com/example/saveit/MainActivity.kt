package com.example.saveit

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentResultListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.saveit.repository.SubscriptionRepository

class MainActivity : AppCompatActivity() {

    private lateinit var repo: SubscriptionRepository
    private lateinit var adapter: SubscriptionUpcomingAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // ✅ Repository
        repo = SubscriptionRepository(this).apply {
            currentUserId = "demo"
        }

        // ✅ + 버튼 → 구독 등록 화면
        findViewById<ImageButton>(R.id.btnAdd).setOnClickListener {
            startActivity(Intent(this, SubscriptionAddActivity::class.java))
        }

        // ✅ RecyclerView
        val rv = findViewById<RecyclerView>(R.id.rvUpcoming)
        rv.layoutManager = LinearLayoutManager(this)

        adapter = SubscriptionUpcomingAdapter { subscriptionId: Long ->
            SubscriptionDetailDialogFragment
                .newInstance(subscriptionId)
                .show(supportFragmentManager, "sub_detail")
        }
        rv.adapter = adapter

        // ✅ 팝업에서 저장/삭제/수정 후 닫힐 때 홈 리스트 새로고침
        supportFragmentManager.setFragmentResultListener(
            SubscriptionDetailDialogFragment.RESULT_KEY,
            this,
            FragmentResultListener { _, _ ->
                loadFromDb()
            }
        )

        loadFromDb()
    }

    override fun onResume() {
        super.onResume()
        loadFromDb()
    }

    private fun loadFromDb() {
        val list = repo.getUpcomingWithin(7) // 이번 주 결제예정
        // adapter.submitList가 MutableList를 받는 형태면 여기서 해결됨
        adapter.submitList(list.toMutableList())
    }
}
