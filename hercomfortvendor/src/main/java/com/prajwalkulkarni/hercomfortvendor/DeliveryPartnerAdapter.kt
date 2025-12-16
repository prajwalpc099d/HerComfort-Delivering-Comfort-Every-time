package com.prajwalkulkarni.hercomfortvendor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class DeliveryPartnerAdapter(
    private val onPartnerClick: (DeliveryPartner) -> Unit
) : ListAdapter<DeliveryPartner, DeliveryPartnerAdapter.DeliveryPartnerViewHolder>(DeliveryPartnerDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeliveryPartnerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_delivery_partner, parent, false)
        return DeliveryPartnerViewHolder(view)
    }

    override fun onBindViewHolder(holder: DeliveryPartnerViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DeliveryPartnerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val partnerName: TextView = itemView.findViewById(R.id.partnerName)
        private val partnerPhone: TextView = itemView.findViewById(R.id.partnerPhone)
        private val vehicleInfo: TextView = itemView.findViewById(R.id.vehicleInfo)
        private val ratingText: TextView = itemView.findViewById(R.id.ratingText)
        private val totalDeliveries: TextView = itemView.findViewById(R.id.totalDeliveries)
        private val assignButton: Button = itemView.findViewById(R.id.assignButton)

        fun bind(partner: DeliveryPartner) {
            partnerName.text = partner.name
            partnerPhone.text = partner.phone
            vehicleInfo.text = "${partner.vehicleType} (${partner.vehicleNumber})"
            ratingText.text = "★ ${partner.rating}"
            totalDeliveries.text = "${partner.totalDeliveries} deliveries"

            assignButton.setOnClickListener {
                onPartnerClick(partner)
            }
        }
    }

    private class DeliveryPartnerDiffCallback : DiffUtil.ItemCallback<DeliveryPartner>() {
        override fun areItemsTheSame(oldItem: DeliveryPartner, newItem: DeliveryPartner): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DeliveryPartner, newItem: DeliveryPartner): Boolean {
            return oldItem == newItem
        }
    }
} 