package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ActiveOrdersAdapter : RecyclerView.Adapter<ActiveOrdersAdapter.ViewHolder>() {

    private val orders = mutableListOf<Order>()
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun updateOrders(newOrders: List<Order>) {
        orders.clear()
        orders.addAll(newOrders)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_active_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        holder.bind(order)
    }

    override fun getItemCount(): Int = orders.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvOrderNumber: TextView = itemView.findViewById(R.id.tvOrderNumber)
        private val tvPickupAddress: TextView = itemView.findViewById(R.id.tvPickupAddress)
        private val tvDeliveryAddress: TextView = itemView.findViewById(R.id.tvDeliveryAddress)
        private val tvTotalAmount: TextView = itemView.findViewById(R.id.tvTotalAmount)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvOrderDate: TextView = itemView.findViewById(R.id.tvOrderDate)
        private val btnPickup: MaterialButton = itemView.findViewById(R.id.btnPickup)
        private val btnDeliver: MaterialButton = itemView.findViewById(R.id.btnDeliver)
        private val btnCall: MaterialButton = itemView.findViewById(R.id.btnCall)

        fun bind(order: Order) {
            tvOrderNumber.text = "Order #${order.id}"
            tvPickupAddress.text = order.pickupAddress
            tvDeliveryAddress.text = order.deliveryAddress
            tvTotalAmount.text = "₹${String.format("%.2f", order.totalAmount)}"
            tvStatus.text = order.status.replaceFirstChar { it.uppercase() }
            tvOrderDate.text = order.orderDate

            // Show/hide buttons based on status
            when (order.status) {
                "assigned" -> {
                    btnPickup.visibility = View.VISIBLE
                    btnDeliver.visibility = View.GONE
                }
                "picked_up" -> {
                    btnPickup.visibility = View.GONE
                    btnDeliver.visibility = View.VISIBLE
                }
                else -> {
                    btnPickup.visibility = View.GONE
                    btnDeliver.visibility = View.GONE
                }
            }

            btnPickup.setOnClickListener {
                pickupOrder(order)
            }

            btnDeliver.setOnClickListener {
                deliverOrder(order)
            }

            btnCall.setOnClickListener {
                callCustomer(order)
            }
        }

        private fun pickupOrder(order: Order) {
            AlertDialog.Builder(itemView.context)
                .setTitle("Pickup Order")
                .setMessage("Are you sure you want to pickup order #${order.id}?")
                .setPositiveButton("Yes") { _, _ ->
                    updateOrderStatus(order.id, "picked_up")
                    Toast.makeText(itemView.context, "Order picked up successfully", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("No", null)
                .show()
        }

        private fun deliverOrder(order: Order) {
            AlertDialog.Builder(itemView.context)
                .setTitle("Deliver Order")
                .setMessage("Are you sure you want to deliver order #${order.id}?")
                .setPositiveButton("Yes") { _, _ ->
                    updateOrderStatus(order.id, "delivered")
                    addEarning(order)
                    Toast.makeText(itemView.context, "Order delivered successfully", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("No", null)
                .show()
        }

        private fun callCustomer(order: Order) {
            // This would typically get the customer phone from the order
            val phoneNumber = "+919876543210" // Placeholder
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
            itemView.context.startActivity(intent)
        }

        private fun updateOrderStatus(orderId: String, status: String) {
            db.collection("orders").document(orderId)
                .update("status", status)
                .addOnSuccessListener {
                    // Status updated successfully
                }
                .addOnFailureListener { e ->
                    Toast.makeText(itemView.context, "Failed to update order status", Toast.LENGTH_SHORT).show()
                }
        }

        private fun addEarning(order: Order) {
            val deliveryPartnerId = auth.currentUser?.uid
            if (deliveryPartnerId != null) {
                val earning = hashMapOf(
                    "deliveryPartnerId" to deliveryPartnerId,
                    "orderId" to order.id,
                    "amount" to 50.0, // Fixed delivery fee
                    "date" to java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
                    "timestamp" to com.google.firebase.Timestamp.now()
                )

                db.collection("earnings")
                    .add(earning)
                    .addOnSuccessListener {
                        // Earning added successfully
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(itemView.context, "Failed to add earning", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    data class Order(
        val id: String,
        val pickupAddress: String,
        val deliveryAddress: String,
        val totalAmount: Double,
        val status: String,
        val orderDate: String
    )
} 