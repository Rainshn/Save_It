package com.example.saveit

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip

class SubscriptionUpcomingAdapter(
    private val onItemClick: (Long) -> Unit
) : ListAdapter<UpcomingItem, SubscriptionUpcomingAdapter.VH>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<UpcomingItem>() {
            override fun areItemsTheSame(oldItem: UpcomingItem, newItem: UpcomingItem) =
                oldItem.subscriptionId == newItem.subscriptionId

            override fun areContentsTheSame(oldItem: UpcomingItem, newItem: UpcomingItem) =
                oldItem == newItem
        }
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardItem = itemView.findViewById<MaterialCardView>(R.id.cardItem)
        private val chipDday = itemView.findViewById<Chip>(R.id.chipDday)
        private val tvService = itemView.findViewById<TextView>(R.id.tvService)
        private val tvPrice = itemView.findViewById<TextView>(R.id.tvPrice)

        fun bind(item: UpcomingItem) {
            chipDday.text = item.dday
            tvService.text = item.serviceName
            tvPrice.text = String.format("%,d", item.price)

            cardItem.setOnClickListener {
                onItemClick(item.subscriptionId)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_upcoming_subscription, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }
}
