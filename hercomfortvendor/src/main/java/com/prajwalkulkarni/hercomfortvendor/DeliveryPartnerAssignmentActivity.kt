package com.prajwalkulkarni.hercomfortvendor

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DeliveryPartnerAssignmentActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var orderId: String
    private lateinit var orderNumber: String
    private lateinit var deliveryAdapter: DeliveryPartnerAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyText: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_partner_assignment)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        orderId = intent.getStringExtra("orderId") ?: ""
        orderNumber = intent.getStringExtra("orderNumber") ?: ""
        
        if (orderId.isEmpty()) {
            finish()
            return
        }
        
        setupViews()
        setupRecyclerView()
        loadDeliveryPartners()
    }
    
    private fun setupViews() {
        recyclerView = findViewById(R.id.deliveryPartnersRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyText = findViewById(R.id.emptyText)
        
        findViewById<Button>(R.id.backButton).setOnClickListener {
            finish()
        }
        
        findViewById<TextView>(R.id.orderNumberText).text = "Order #$orderNumber"
    }
    
    private fun setupRecyclerView() {
        deliveryAdapter = DeliveryPartnerAdapter(
            onPartnerClick = { partner ->
                showAssignmentDialog(partner)
            }
        )
        
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = deliveryAdapter
    }
    
    private fun loadDeliveryPartners() {
        showLoading(true)
        
        db.collection("delivery_partners")
            .whereEqualTo("status", "active")
            .get()
            .addOnSuccessListener { documents ->
                showLoading(false)
                
                val partners = documents.mapNotNull { doc ->
                    try {
                        val data = doc.data ?: return@mapNotNull null
                        
                        DeliveryPartner(
                            id = doc.id,
                            name = data["name"]?.toString() ?: "",
                            phone = data["phone"]?.toString() ?: "",
                            vehicleNumber = data["vehicleNumber"]?.toString() ?: "",
                            vehicleType = data["vehicleType"]?.toString() ?: "",
                            status = data["status"]?.toString() ?: "active",
                            currentLocation = data["currentLocation"]?.toString() ?: "",
                            rating = data["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                            totalDeliveries = data["totalDeliveries"]?.toString()?.toIntOrNull() ?: 0
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                
                if (partners.isEmpty()) {
                    showEmptyState(true)
                } else {
                    showEmptyState(false)
                    deliveryAdapter.submitList(partners)
                }
            }
            .addOnFailureListener { exception ->
                showLoading(false)
                showEmptyState(true)
                android.widget.Toast.makeText(this, "Error loading delivery partners: ${exception.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showAssignmentDialog(partner: DeliveryPartner) {
        AlertDialog.Builder(this)
            .setTitle("Assign Delivery Partner")
            .setMessage("Assign order #$orderNumber to ${partner.name}?\n\nVehicle: ${partner.vehicleType} (${partner.vehicleNumber})\nPhone: ${partner.phone}\nRating: ${partner.rating}★")
            .setPositiveButton("Assign") { _, _ ->
                assignDeliveryPartner(partner)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun assignDeliveryPartner(partner: DeliveryPartner) {
        val assignmentData = mapOf(
            "orderId" to orderId,
            "orderNumber" to orderNumber,
            "deliveryPartnerId" to partner.id,
            "deliveryPartnerName" to partner.name,
            "deliveryPartnerPhone" to partner.phone,
            "vehicleNumber" to partner.vehicleNumber,
            "assignedAt" to java.util.Date(),
            "status" to "assigned"
        )
        
        // Add to delivery assignments collection
        db.collection("delivery_assignments").add(assignmentData)
            .addOnSuccessListener { assignmentRef ->
                // Update order status
                db.collection("orders").document(orderId)
                    .update(
                        mapOf(
                            "status" to "assigned",
                            "deliveryPartnerId" to partner.id,
                            "deliveryPartnerName" to partner.name,
                            "vehicleNumber" to partner.vehicleNumber,
                            "assignedAt" to java.util.Date()
                        )
                    )
                    .addOnSuccessListener {
                        android.widget.Toast.makeText(this, "Order assigned to ${partner.name}", android.widget.Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener { exception ->
                        android.widget.Toast.makeText(this, "Failed to update order: ${exception.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { exception ->
                android.widget.Toast.makeText(this, "Failed to assign delivery partner: ${exception.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }
    
    private fun showEmptyState(show: Boolean) {
        emptyText.visibility = if (show) View.VISIBLE else View.GONE
        recyclerView.visibility = if (show) View.GONE else View.VISIBLE
    }
}

data class DeliveryPartner(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleNumber: String = "",
    val vehicleType: String = "",
    val status: String = "active",
    val currentLocation: String = "",
    val rating: Float = 0f,
    val totalDeliveries: Int = 0
) 