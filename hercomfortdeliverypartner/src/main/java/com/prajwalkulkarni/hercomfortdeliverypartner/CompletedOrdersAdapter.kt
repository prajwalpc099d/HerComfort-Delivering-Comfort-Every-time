package com.prajwalkulkarni.hercomfortdeliverypartner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CompletedOrdersAdapter : RecyclerView.Adapter<CompletedOrdersAdapter.ViewHolder>() {

    private val orders = mutableListOf<CompletedOrder>()

    fun updateOrders(newOrders: List<CompletedOrder>) {
        orders.clear()
        orders.addAll(newOrders)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_completed_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        holder.bind(order)
    }

    override fun getItemCount(): Int = orders.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvOrderNumber: TextView = itemView.findViewById(R.id.tvOrderNumber)
        private val tvPickupAddress: TextView = itemView.findViewById(R.id.tvPickupAddress)
        private val tvDeliveryAddress: TextView = itemView.findViewById(R.id.tvDeliveryAddress)
        private val tvDeliveryFee: TextView = itemView.findViewById(R.id.tvDeliveryFee)
        private val tvDeliveryDate: TextView = itemView.findViewById(R.id.tvDeliveryDate)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)

        fun bind(order: CompletedOrder) {
            tvOrderNumber.text = "Order #${order.id}"
            tvPickupAddress.text = order.pickupAddress
            tvDeliveryAddress.text = order.deliveryAddress
            tvDeliveryFee.text = "₹${order.deliveryFee}"
            tvDeliveryDate.text = order.deliveryDate
            tvStatus.text = order.status
        }
    }

    data class CompletedOrder(
        val id: String,
        val pickupAddress: String,
        val deliveryAddress: String,
        val deliveryFee: Double,
        val deliveryDate: String,
        val status: String
    )
} 