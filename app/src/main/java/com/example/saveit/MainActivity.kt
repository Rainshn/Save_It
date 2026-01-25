package com.example.saveit

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var repo: SubscriptionRepository
    private lateinit var adapter: SubscriptionUpcomingAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = SubscriptionRepository(this).apply { currentUserId = "demo" }

        findViewById<ImageButton>(R.id.btnAdd).setOnClickListener {
            startActivity(Intent(this, SubscriptionAddActivity::class.java))
        }

        val rv = findViewById<RecyclerView>(R.id.rvUpcoming)
        rv.layoutManager = LinearLayoutManager(this)

        adapter = SubscriptionUpcomingAdapter { subscriptionId ->
            SubscriptionDetailDialogFragment.newInstance(subscriptionId)
                .show(supportFragmentManager, "sub_detail")
        }
        rv.adapter = adapter

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        adapter.submitList(repo.getUpcomingWithin(7))
    }
}
