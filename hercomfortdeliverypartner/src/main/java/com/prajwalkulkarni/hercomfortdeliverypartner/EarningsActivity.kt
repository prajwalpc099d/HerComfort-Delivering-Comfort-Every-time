package com.prajwalkulkarni.hercomfortdeliverypartner

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class EarningsActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var tvTodayTotal: TextView
    private lateinit var tvTodayDeliveries: TextView
    private lateinit var tvTodayAverage: TextView
    private lateinit var tvTotalEarnings: TextView
    private lateinit var tvTotalDeliveries: TextView
    private lateinit var tvTotalAverage: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var earningsListener: ListenerRegistration? = null
    private var ordersListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_earnings)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupViews()
        startRealTimeUpdates()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.btnBack)
        tvTodayTotal = findViewById(R.id.tvTodayTotal)
        tvTodayDeliveries = findViewById(R.id.tvTodayDeliveries)
        tvTodayAverage = findViewById(R.id.tvTodayAverage)
        tvTotalEarnings = findViewById(R.id.tvTotalEarnings)
        tvTotalDeliveries = findViewById(R.id.tvTotalDeliveries)
        tvTotalAverage = findViewById(R.id.tvTotalAverage)

        backButton.setOnClickListener {
            finish()
        }
    }

    private fun startRealTimeUpdates() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            startEarningsListener(deliveryPartnerId)
            startOrdersListener(deliveryPartnerId)
        }
    }

    private fun startEarningsListener(deliveryPartnerId: String) {
        earningsListener = db.collection("earnings")
            .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    setDefaultEarnings()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    val todayEarnings = snapshot.documents.sumOf { doc ->
                        if (doc.getString("date") == today) {
                            try {
                                doc.getDouble("amount") ?: 0.0
                            } catch (e: Exception) {
                                try {
                                    doc.getString("amount")?.toDoubleOrNull() ?: 0.0
                                } catch (e2: Exception) {
                                    0.0
                                }
                            }
                        } else 0.0
                    }
                    val totalEarnings = snapshot.documents.sumOf { doc ->
                        try {
                            doc.getDouble("amount") ?: 0.0
                        } catch (e: Exception) {
                            try {
                                doc.getString("amount")?.toDoubleOrNull() ?: 0.0
                            } catch (e2: Exception) {
                                0.0
                            }
                        }
                    }

                    tvTodayTotal.text = "₹${String.format("%.2f", todayEarnings)}"
                    tvTotalEarnings.text = "₹${String.format("%.2f", totalEarnings)}"
                }
            }
    }

    private fun startOrdersListener(deliveryPartnerId: String) {
        ordersListener = db.collection("orders")
            .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    setDefaultDeliveries()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    val todayDeliveries = snapshot.documents.count { doc ->
                        doc.getString("deliveryDate") == today && doc.getString("status") == "delivered"
                    }
                    val totalDeliveries = snapshot.documents.count { doc ->
                        doc.getString("status") == "delivered"
                    }

                    tvTodayDeliveries.text = todayDeliveries.toString()
                    tvTotalDeliveries.text = totalDeliveries.toString()

                    // Calculate averages
                    val todayEarnings = tvTodayTotal.text.toString().replace("₹", "").toDoubleOrNull() ?: 0.0
                    val totalEarnings = tvTotalEarnings.text.toString().replace("₹", "").toDoubleOrNull() ?: 0.0

                    val todayAverage = if (todayDeliveries > 0) todayEarnings / todayDeliveries else 0.0
                    val totalAverage = if (totalDeliveries > 0) totalEarnings / totalDeliveries else 0.0

                    tvTodayAverage.text = "₹${String.format("%.2f", todayAverage)}"
                    tvTotalAverage.text = "₹${String.format("%.2f", totalAverage)}"
                }
            }
    }

    private fun setDefaultEarnings() {
        tvTodayTotal.text = "₹0.00"
        tvTotalEarnings.text = "₹0.00"
    }

    private fun setDefaultDeliveries() {
        tvTodayDeliveries.text = "0"
        tvTotalDeliveries.text = "0"
        tvTodayAverage.text = "₹0.00"
        tvTotalAverage.text = "₹0.00"
    }

    override fun onDestroy() {
        super.onDestroy()
        earningsListener?.remove()
        ordersListener?.remove()
    }

    override fun onPause() {
        super.onPause()
        earningsListener?.remove()
        ordersListener?.remove()
    }

    override fun onResume() {
        super.onResume()
        startRealTimeUpdates()
    }
} 