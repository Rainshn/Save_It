package com.example.saveit

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentResultListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.saveit.repository.SubscriptionRepository

class MainActivity : AppCompatActivity() {

    private lateinit var repo: SubscriptionRepository
    private lateinit var adapter: SubscriptionUpcomingAdapter
    private lateinit var totalText: TextView
    private lateinit var dbHelper: DBHelper_User

    private val addLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        loadFromDb()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val userId = SessionManager.getUserId(this)
        if (userId.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        dbHelper = DBHelper_User(this)
        totalText = findViewById(R.id.totalText)

        repo = SubscriptionRepository(this).apply {
            currentUserId = userId
        }

        findViewById<ImageButton>(R.id.btnAdd).setOnClickListener {
            addLauncher.launch(Intent(this, SubscriptionAddActivity::class.java))
        }

        val rv = findViewById<RecyclerView>(R.id.rvUpcoming)
        rv.layoutManager = LinearLayoutManager(this)

        adapter = SubscriptionUpcomingAdapter { subscriptionId: Long ->
            SubscriptionDetailDialogFragment
                .newInstance(subscriptionId)
                .show(supportFragmentManager, "sub_detail")
        }
        rv.adapter = adapter

        supportFragmentManager.setFragmentResultListener(
            SubscriptionDetailDialogFragment.RESULT_KEY,
            this,
            FragmentResultListener { _, _ -> loadFromDb() }
        )

        loadFromDb()
    }

    override fun onResume() {
        super.onResume()
        loadFromDb()
    }

    private fun loadFromDb() {
        val userId = SessionManager.getUserId(this) ?: return

        // ✅ 안전장치: 혹시 repo가 demo로 바뀌어도 매번 로그인 유저로 복구
        repo.currentUserId = userId

        // 이번 주 결제 예정
        val upcoming = repo.getUpcomingWithin(7)
        adapter.submitList(upcoming.toMutableList())

        // 이번 달 구독료(유저 구독 월합)
        val monthlyTotal = queryMonthlyTotal(userId)
        totalText.text = "%,d원".format(monthlyTotal)
    }

    private fun queryMonthlyTotal(userId: String): Int {
        val db = dbHelper.readableDatabase
        val sql = """
            SELECT COALESCE(SUM(standalone_price), 0)
            FROM t_user_subscription
            WHERE user_id = ?
              AND (status IS NULL OR status != 'CANCELLED')
        """.trimIndent()

        db.rawQuery(sql, arrayOf(userId)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }
}
