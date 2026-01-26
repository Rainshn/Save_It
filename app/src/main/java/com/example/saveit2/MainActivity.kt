package com.example.saveit2

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: SubscriptionAdapter
    private lateinit var totalText: TextView

    private val subscriptionList = mutableListOf<Subscription>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val addButton = findViewById<ImageButton>(R.id.addButton)
        totalText = findViewById(R.id.totalText)

        adapter = SubscriptionAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        refreshUI()

        addButton.setOnClickListener { showAddDialog() }
    }

    private fun refreshUI() {
        adapter.setItems(subscriptionList.toMutableList())
        val sum = subscriptionList.sumOf { it.price }
        totalText.text = "%,d원".format(sum)
    }

    private fun addSubscription(name: String, price: Int, billingDay: Int) {
        val subscription = Subscription(name, price, billingDay)
        subscriptionList.add(subscription)
        refreshUI()
    }

    private fun showAddDialog() {
        val view = layoutInflater.inflate(R.layout.add_subscription_dialog, null)

        val nameInput = view.findViewById<EditText>(R.id.nameInput)
        val priceInput = view.findViewById<EditText>(R.id.priceInput)
        val billingDayInput = view.findViewById<EditText>(R.id.billingDayInput)

        // 기본값: 오늘 날짜
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        billingDayInput.setText(today.toString())

        AlertDialog.Builder(this)
            .setTitle("구독 추가")
            .setView(view)
            .setPositiveButton("등록") { _, _ ->
                val name = nameInput.text.toString().trim()
                val price = priceInput.text.toString().trim().toIntOrNull()
                val billingDay = billingDayInput.text.toString().trim().toIntOrNull()

                if (name.isNotEmpty() && price != null && billingDay != null && billingDay in 1..31) {
                    addSubscription(name, price, billingDay)
                } else {
                    Toast.makeText(this, "입력을 확인하세요", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }
}




