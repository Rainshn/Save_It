package com.example.saveit

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.saveit.repository.SubscriptionRepository

class MainActivity : AppCompatActivity() {

    private val TAG = "DB_TEST"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Toast.makeText(this, "DB_TEST: onCreate", Toast.LENGTH_SHORT).show()

        // ✅ + 버튼 클릭 → 구독 등록 화면으로 이동
        findViewById<ImageButton>(R.id.btnAdd).setOnClickListener {
            Toast.makeText(this, "+ clicked", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, SubscriptionAddActivity::class.java))
        }

        // ✅ DB/Repository 빠른 테스트 (필요할 때만 켜기)
        // testSubscriptionRepository()
    }

    private fun testSubscriptionRepository() {
        try {
            val repo = SubscriptionRepository(this)
            val userId = "test_user"

            val insertedId = repo.insertSubscription(
                userId = userId,
                serviceName = "Netflix",
                category = "OTT",
                standalonePrice = 15000,
                billingDay = 25,
                startDate = null,
                memo = "테스트 메모",
                status = "ACTIVE"
            )
            Log.d(TAG, "insertedId=$insertedId")

            val list = repo.getSubscriptionsByUserId(userId)
            Log.d(TAG, "list size=${list.size}")

            val one = repo.getSubscriptionById(insertedId)
            Log.d(TAG, "getById: $one")

            Toast.makeText(this, "DB OK: insertedId=$insertedId", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Log.e(TAG, "DB FAIL", e)
            Toast.makeText(this, "DB FAIL: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
