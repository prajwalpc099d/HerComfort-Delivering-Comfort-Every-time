package com.prajwalkulkarni.hercomfortvendor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class OrderAdapter(
    private val onOrderClick: (Order) -> Unit,
    private val onStatusUpdate: (Order, String) -> Unit
) : ListAdapter<Order, OrderAdapter.OrderViewHolder>(OrderDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val orderNumber: TextView = itemView.findViewById(R.id.orderNumber)
        private val customerName: TextView = itemView.findViewById(R.id.customerName)
        private val orderDate: TextView = itemView.findViewById(R.id.orderDate)
        private val totalAmount: TextView = itemView.findViewById(R.id.totalAmount)
        private val statusText: TextView = itemView.findViewById(R.id.statusText)
        private val statusButton: Button = itemView.findViewById(R.id.statusButton)
        private val viewDetailsButton: Button = itemView.findViewById(R.id.viewDetailsButton)
        private val quickActionsLayout: View = itemView.findViewById(R.id.quickActionsLayout)
        private val callCustomerButton: Button = itemView.findViewById(R.id.callCustomerButton)
        private val assignDeliveryButton: Button = itemView.findViewById(R.id.assignDeliveryButton)
        private val cancelOrderButton: Button = itemView.findViewById(R.id.cancelOrderButton)

        fun bind(order: Order) {
            orderNumber.text = "Order #${order.orderNumber}"
            customerName.text = order.customerName
            orderDate.text = formatDate(order.createdAt)
            totalAmount.text = "₹${order.totalAmount}"
            
            // Set status
            statusText.text = order.status.capitalize()
            setStatusColor(order.status)
            
            // Set status button text and visibility based on current status
            updateStatusButton(order)
            
            // Show/hide quick actions based on status
            updateQuickActions(order)

            // Set click listeners
            itemView.setOnClickListener {
                onOrderClick(order)
            }

            viewDetailsButton.setOnClickListener {
                onOrderClick(order)
            }

            statusButton.setOnClickListener {
                updateOrderStatus(order)
            }
            
            // Quick action button listeners
            callCustomerButton.setOnClickListener {
                callCustomer(order)
            }
            
            assignDeliveryButton.setOnClickListener {
                assignDelivery(order)
            }
            
            cancelOrderButton.setOnClickListener {
                cancelOrder(order)
            }
        }
        
        private fun updateStatusButton(order: Order) {
            when (order.status.lowercase()) {
                "confirmed", "pending" -> {
                    statusButton.text = "Accept"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button)
                }
                "accepted" -> {
                    statusButton.text = "Start Processing"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button)
                }
                "processing" -> {
                    statusButton.text = "Mark Ready"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button)
                }
                "ready" -> {
                    statusButton.text = "Complete"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button)
                }
                "completed" -> {
                    statusButton.text = "Completed ✓"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button_green)
                    statusButton.isEnabled = false
                }
                "cancelled" -> {
                    statusButton.text = "Cancelled ✗"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button_red)
                    statusButton.isEnabled = false
                }
                else -> {
                    statusButton.text = "Update"
                    statusButton.visibility = View.VISIBLE
                    statusButton.setBackgroundResource(R.drawable.bg_rounded_button)
                }
            }
        }
        
        private fun updateQuickActions(order: Order) {
            // Show quick actions for orders that can be acted upon
            when (order.status.lowercase()) {
                "confirmed", "pending", "accepted", "processing", "ready" -> {
                    quickActionsLayout.visibility = View.VISIBLE
                }
                else -> {
                    quickActionsLayout.visibility = View.GONE
                }
            }
        }
        
        private fun setStatusColor(status: String) {
            val backgroundRes = when (status.lowercase()) {
                "confirmed", "pending" -> R.drawable.bg_status_pending
                "accepted" -> R.drawable.bg_status_accepted
                "processing" -> R.drawable.bg_status_processing
                "ready" -> R.drawable.bg_status_accepted
                "completed" -> R.drawable.bg_status_completed
                "cancelled" -> R.drawable.bg_rounded_button_red
                else -> R.drawable.bg_status_pending
            }
            statusText.setBackgroundResource(backgroundRes)
            statusText.setTextColor(itemView.context.getColor(R.color.white))
        }
        
        private fun updateOrderStatus(order: Order) {
            val newStatus = when (order.status.lowercase()) {
                "confirmed", "pending" -> "accepted"
                "accepted" -> "processing"
                "processing" -> "ready"
                "ready" -> "completed"
                else -> order.status
            }
            
            // Show confirmation dialog for important status changes
            if (order.status.lowercase() in listOf("confirmed", "pending") && newStatus == "accepted") {
                showAcceptConfirmationDialog(order, newStatus)
            } else if (newStatus == "completed") {
                showCompleteConfirmationDialog(order, newStatus)
            } else {
                onStatusUpdate(order, newStatus)
            }
        }
        
        private fun showAcceptConfirmationDialog(order: Order, newStatus: String) {
            androidx.appcompat.app.AlertDialog.Builder(itemView.context)
                .setTitle("Accept Order")
                .setMessage("Are you sure you want to accept Order #${order.orderNumber}?\n\nCustomer: ${order.customerName}\nAmount: ₹${order.totalAmount}")
                .setPositiveButton("Accept Order") { _, _ ->
                    onStatusUpdate(order, newStatus)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        
        private fun showCompleteConfirmationDialog(order: Order, newStatus: String) {
            androidx.appcompat.app.AlertDialog.Builder(itemView.context)
                .setTitle("Complete Order")
                .setMessage("Are you sure you want to mark Order #${order.orderNumber} as completed?\n\nThis action cannot be undone.")
                .setPositiveButton("Complete Order") { _, _ ->
                    onStatusUpdate(order, newStatus)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        
        private fun callCustomer(order: Order) {
            if (order.customerPhone.isNotEmpty()) {
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_DIAL)
                    intent.data = android.net.Uri.parse("tel:${order.customerPhone}")
                    itemView.context.startActivity(intent)
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        itemView.context,
                        "Unable to make call: ${e.message}",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                android.widget.Toast.makeText(
                    itemView.context,
                    "No phone number available for this customer",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
        
        private fun assignDelivery(order: Order) {
            // Open delivery partner assignment activity
            val intent = android.content.Intent(itemView.context, 
                com.prajwalkulkarni.hercomfortvendor.DeliveryPartnerAssignmentActivity::class.java)
            intent.putExtra("orderId", order.id)
            intent.putExtra("orderNumber", order.orderNumber)
            itemView.context.startActivity(intent)
        }
        
        private fun cancelOrder(order: Order) {
            androidx.appcompat.app.AlertDialog.Builder(itemView.context)
                .setTitle("Cancel Order")
                .setMessage("Are you sure you want to cancel Order #${order.orderNumber}?\n\nCustomer: ${order.customerName}\nAmount: ₹${order.totalAmount}\n\nThis action cannot be undone.")
                .setPositiveButton("Cancel Order") { _, _ ->
                    onStatusUpdate(order, "cancelled")
                }
                .setNegativeButton("Keep Order", null)
                .show()
        }
        
        private fun formatDate(timestamp: Long): String {
            val date = Date(timestamp)
            val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
            return formatter.format(date)
        }
    }

    private class OrderDiffCallback : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean {
            return oldItem == newItem
        }
    }
} 