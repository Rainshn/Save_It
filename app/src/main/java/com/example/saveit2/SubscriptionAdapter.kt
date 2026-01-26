package com.example.saveit2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar
import kotlin.math.min

class SubscriptionAdapter(
    private val items: MutableList<Subscription> = mutableListOf()
) : RecyclerView.Adapter<SubscriptionAdapter.VH>() {

    // ✅ 마감 임박순(남은 일수 오름차순) 정렬해서 넣기
    fun setItems(newItems: List<Subscription>) {
        items.clear()

        val sorted = newItems.sortedBy { sub ->
            // billingDay 이상값이면 맨 뒤로 보내기
            if (sub.billingDay !in 1..31) Int.MAX_VALUE else calcDiffDays(sub.billingDay)
        }

        items.addAll(sorted)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_subscription, parent, false)
        return VH(v, ::calcDiffDays)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    // ✅ Adapter에서 diffDays 계산 (정렬에도 쓰고, ViewHolder에도 주입)
    private fun calcDiffDays(billingDay: Int): Int {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val next = Calendar.getInstance().apply {
            timeInMillis = today.timeInMillis
            val maxThisMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, min(billingDay, maxThisMonth))
        }

        if (next.timeInMillis < today.timeInMillis) {
            next.add(Calendar.MONTH, 1)
            val maxNextMonth = next.getActualMaximum(Calendar.DAY_OF_MONTH)
            next.set(Calendar.DAY_OF_MONTH, min(billingDay, maxNextMonth))
        }

        return ((next.timeInMillis - today.timeInMillis) / 86_400_000L).toInt()
    }

    class VH(
        itemView: View,
        private val diffDaysCalc: (Int) -> Int
    ) : RecyclerView.ViewHolder(itemView) {

        private val chipDday: TextView = itemView.findViewById(R.id.chipDday)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)

        fun bind(item: Subscription) {
            tvName.text = item.name
            tvPrice.text = "%,d원".format(item.price)

            // billingDay 이상값 방지
            if (item.billingDay !in 1..31) {
                chipDday.text = "ERR"
                applyDdayStyle(Int.MAX_VALUE)
                return
            }

            val diffDays = diffDaysCalc(item.billingDay)
            chipDday.text = "D-$diffDays"
            applyDdayStyle(diffDays)
        }

        // ✅ diffDays에 따라 색 변경
        private fun applyDdayStyle(diffDays: Int) {
            when {
                diffDays <= 0 -> { // 오늘 결제(또는 지남)
                    chipDday.setBackgroundResource(R.drawable.bg_dday_red)
                    chipDday.setTextColor(0xFFEB5757.toInt())
                }
                diffDays <= 3 -> { // 1~3일 남음
                    chipDday.setBackgroundResource(R.drawable.bg_dday_orange)
                    chipDday.setTextColor(0xFFF2994A.toInt())
                }
                else -> { // 4일 이상 남음
                    chipDday.setBackgroundResource(R.drawable.bg_dday_gray)
                    chipDday.setTextColor(0xFF828282.toInt())
                }
            }
        }
    }
}


