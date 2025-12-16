package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OrderDetailsActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var btnPickup: MaterialButton
    private lateinit var btnDeliver: MaterialButton
    private lateinit var btnCallCustomer: MaterialButton
    private lateinit var btnNavigate: MaterialButton
    private lateinit var tvOrderNumber: TextView
    private lateinit var tvCustomerPhone: TextView
    private lateinit var tvPickupAddress: TextView
    private lateinit var tvDeliveryAddress: TextView
    private lateinit var tvItems: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvOrderDate: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var orderId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_details)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        orderId = intent.getStringExtra("orderId")

        setupViews()
        loadOrderDetails()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.btnBack)
        btnPickup = findViewById(R.id.btnPickup)
        btnDeliver = findViewById(R.id.btnDeliver)
        btnCallCustomer = findViewById(R.id.btnCallCustomer)
        btnNavigate = findViewById(R.id.btnNavigate)
        tvOrderNumber = findViewById(R.id.tvOrderNumber)
        tvCustomerPhone = findViewById(R.id.tvCustomerPhone)
        tvPickupAddress = findViewById(R.id.tvPickupAddress)
        tvDeliveryAddress = findViewById(R.id.tvDeliveryAddress)
        tvItems = findViewById(R.id.tvItems)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        tvStatus = findViewById(R.id.tvStatus)
        tvOrderDate = findViewById(R.id.tvOrderDate)

        backButton.setOnClickListener {
            finish()
        }

        btnPickup.setOnClickListener {
            pickupOrder()
        }

        btnDeliver.setOnClickListener {
            deliverOrder()
        }

        btnCallCustomer.setOnClickListener {
            callCustomer()
        }

        btnNavigate.setOnClickListener {
            navigateToDelivery()
        }
    }

    private fun loadOrderDetails() {
        orderId?.let { id ->
            db.collection("orders").document(id)
                .get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        tvOrderNumber.text = "Order #${document.id}"
                        tvCustomerPhone.text = "Phone: ${document.getString("customerPhone") ?: "+91 98765 43210"}"
                        tvPickupAddress.text = "Pickup: ${document.getString("pickupAddress") ?: "123 Main Street, City"}"
                        tvDeliveryAddress.text = "Delivery: ${document.getString("deliveryAddress") ?: "456 Oak Avenue, City"}"
                        tvItems.text = "Items: ${document.getString("items") ?: "3 items"}"
                        
                        val totalAmount = document.getDouble("totalAmount") ?: 150.0
                        tvTotalAmount.text = "Total: ₹${String.format("%.2f", totalAmount)}"
                        
                        val status = document.getString("status") ?: "Assigned"
                        tvStatus.text = "Status: ${status.replaceFirstChar { it.uppercase() }}"
                        tvOrderDate.text = "Date: ${document.getString("orderDate") ?: "2024-01-15"}"

                        // Show/hide buttons based on status
                        when (document.getString("status")) {
                            "assigned" -> {
                                btnPickup.visibility = android.view.View.VISIBLE
                                btnDeliver.visibility = android.view.View.GONE
                            }
                            "picked_up" -> {
                                btnPickup.visibility = android.view.View.GONE
                                btnDeliver.visibility = android.view.View.VISIBLE
                            }
                            else -> {
                                btnPickup.visibility = android.view.View.GONE
                                btnDeliver.visibility = android.view.View.GONE
                            }
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to load order details", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun pickupOrder() {
        AlertDialog.Builder(this)
            .setTitle("Pickup Order")
            .setMessage("Are you sure you want to pickup this order?")
            .setPositiveButton("Yes") { _, _ ->
                orderId?.let { id ->
                    db.collection("orders").document(id)
                        .update("status", "picked_up")
                        .addOnSuccessListener {
                            Toast.makeText(this, "Order picked up successfully", Toast.LENGTH_SHORT).show()
                            btnPickup.visibility = android.view.View.GONE
                            btnDeliver.visibility = android.view.View.VISIBLE
                            tvStatus.text = "Status: Picked up"
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to update order status", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun deliverOrder() {
        AlertDialog.Builder(this)
            .setTitle("Deliver Order")
            .setMessage("Are you sure you want to deliver this order?")
            .setPositiveButton("Yes") { _, _ ->
                orderId?.let { id ->
                    db.collection("orders").document(id)
                        .update("status", "delivered")
                        .addOnSuccessListener {
                            addEarning()
                            Toast.makeText(this, "Order delivered successfully", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to update order status", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun callCustomer() {
        val phoneNumber = tvCustomerPhone.text.toString().replace("Phone: ", "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
        startActivity(intent)
    }

    private fun navigateToDelivery() {
        val address = tvDeliveryAddress.text.toString().replace("Delivery: ", "")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$address"))
        startActivity(intent)
    }

    private fun addEarning() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            val earning = hashMapOf(
                "deliveryPartnerId" to deliveryPartnerId,
                "orderId" to orderId,
                "amount" to 50.0, // Fixed delivery fee
                "timestamp" to com.google.firebase.Timestamp.now()
            )

            db.collection("earnings")
                .add(earning)
                .addOnSuccessListener {
                    // Earning added successfully
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to add earning", Toast.LENGTH_SHORT).show()
                }
        }
    }
} 