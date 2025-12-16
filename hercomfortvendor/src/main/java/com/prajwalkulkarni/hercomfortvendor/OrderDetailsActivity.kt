package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class OrderDetailsActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var orderId: String
    private var order: Order? = null
    
    // UI Elements
    private lateinit var orderNumberText: TextView
    private lateinit var orderDateText: TextView
    private lateinit var customerNameText: TextView
    private lateinit var customerPhoneText: TextView
    private lateinit var customerAddressText: TextView
    private lateinit var orderItemsText: TextView
    private lateinit var totalAmountText: TextView
    private lateinit var statusText: TextView
    private lateinit var assignDeliveryButton: Button
    private lateinit var cancelOrderButton: Button
    private lateinit var updateStatusButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_details)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        orderId = intent.getStringExtra("orderId") ?: ""
        if (orderId.isEmpty()) {
            finish()
            return
        }
        
        setupViews()
        loadOrderDetails()
    }
    
    private fun setupViews() {
        orderNumberText = findViewById(R.id.orderNumberText)
        orderDateText = findViewById(R.id.orderDateText)
        customerNameText = findViewById(R.id.customerNameText)
        customerPhoneText = findViewById(R.id.customerPhoneText)
        customerAddressText = findViewById(R.id.customerAddressText)
        orderItemsText = findViewById(R.id.orderItemsText)
        totalAmountText = findViewById(R.id.totalAmountText)
        statusText = findViewById(R.id.statusText)
        assignDeliveryButton = findViewById(R.id.assignDeliveryButton)
        cancelOrderButton = findViewById(R.id.cancelOrderButton)
        updateStatusButton = findViewById(R.id.updateStatusButton)
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
        
        assignDeliveryButton.setOnClickListener {
            openDeliveryPartnerAssignment()
        }
        
        cancelOrderButton.setOnClickListener {
            showCancelOrderDialog()
        }
        
        updateStatusButton.setOnClickListener {
            showStatusUpdateDialog()
        }
    }
    
    private fun loadOrderDetails() {
        db.collection("orders").document(orderId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val data = document.data ?: return@addOnSuccessListener
                    
                    order = Order(
                        id = orderId,
                        orderNumber = data["orderNumber"]?.toString() ?: "",
                        customerName = data["customerName"]?.toString() ?: "Customer",
                        customerPhone = data["customerPhone"]?.toString() ?: "",
                        customerAddress = data["customerAddress"]?.toString() ?: "",
                        items = data["items"]?.toString() ?: "", // Changed to String
                        totalAmount = data["totalAmount"]?.toString() ?: "0.0", // Changed to String
                        status = data["status"]?.toString() ?: "pending",
                        vendorId = data["vendorId"]?.toString() ?: "",
                        createdAt = data["orderDate"]?.let { 
                            if (it is java.util.Date) it.time else System.currentTimeMillis() 
                        } ?: System.currentTimeMillis(),
                        deliveryDate = null
                    )
                    
                    displayOrderDetails()
                }
            }
            .addOnFailureListener { exception ->
                // Handle error
            }
    }
    
    private fun displayOrderDetails() {
        order?.let { orderData ->
            orderNumberText.text = "Order #${orderData.orderNumber}"
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
            orderDateText.text = "Ordered on ${dateFormat.format(Date(orderData.createdAt))}"
            
            customerNameText.text = orderData.customerName
            customerPhoneText.text = orderData.customerPhone
            customerAddressText.text = orderData.customerAddress
            orderItemsText.text = orderData.items // Use items as String directly
            totalAmountText.text = "₹${orderData.totalAmount}"
            statusText.text = orderData.status.replaceFirstChar { it.uppercase() } // Use replaceFirstChar instead of capitalize
            
            // Update button visibility based on status
            updateButtonVisibility(orderData.status)
        }
    }
    
    private fun updateButtonVisibility(status: String) {
        when (status.lowercase()) {
            "confirmed", "pending" -> {
                assignDeliveryButton.visibility = View.VISIBLE
                cancelOrderButton.visibility = View.VISIBLE
                updateStatusButton.visibility = View.VISIBLE
            }
            "assigned", "processing" -> {
                assignDeliveryButton.visibility = View.GONE
                cancelOrderButton.visibility = View.VISIBLE
                updateStatusButton.visibility = View.VISIBLE
            }
            "completed", "cancelled" -> {
                assignDeliveryButton.visibility = View.GONE
                cancelOrderButton.visibility = View.GONE
                updateStatusButton.visibility = View.GONE
            }
            else -> {
                assignDeliveryButton.visibility = View.VISIBLE
                cancelOrderButton.visibility = View.VISIBLE
                updateStatusButton.visibility = View.VISIBLE
            }
        }
    }
    
    private fun openDeliveryPartnerAssignment() {
        order?.let { orderData ->
            val intent = Intent(this, DeliveryPartnerAssignmentActivity::class.java)
            intent.putExtra("orderId", orderId)
            intent.putExtra("orderNumber", orderData.orderNumber)
            startActivity(intent)
        }
    }
    
    private fun showCancelOrderDialog() {
        AlertDialog.Builder(this)
            .setTitle("Cancel Order")
            .setMessage("Are you sure you want to cancel this order? This action cannot be undone.")
            .setPositiveButton("Cancel Order") { _, _ ->
                updateOrderStatus("cancelled")
            }
            .setNegativeButton("Keep Order", null)
            .show()
    }
    
    private fun showStatusUpdateDialog() {
        val statusOptions = arrayOf("Processing", "Ready for Pickup", "Completed")
        
        AlertDialog.Builder(this)
            .setTitle("Update Order Status")
            .setItems(statusOptions) { _, which ->
                val newStatus = statusOptions[which].lowercase()
                updateOrderStatus(newStatus)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun updateOrderStatus(newStatus: String) {
        db.collection("orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener {
                order?.let { orderData ->
                    order = orderData.copy(status = newStatus)
                    displayOrderDetails()
                }
                // Show success message
                android.widget.Toast.makeText(this, "Order status updated to $newStatus", android.widget.Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { exception ->
                android.widget.Toast.makeText(this, "Failed to update order status: ${exception.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
    }
} 