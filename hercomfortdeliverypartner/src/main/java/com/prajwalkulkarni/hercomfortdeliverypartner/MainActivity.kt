package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var ordersListener: ListenerRegistration? = null
    private var earningsListener: ListenerRegistration? = null
    private var notificationsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            startActivity(Intent(this, DeliveryLoginActivity::class.java))
            finish()
            return
        }

        setupViews()
        startRealTimeUpdates()
    }

    private fun setupViews() {
        findViewById<android.widget.ImageButton>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, DeliveryLoginActivity::class.java))
            finish()
        }

        findViewById<CardView>(R.id.cardActiveOrders).setOnClickListener {
            startActivity(Intent(this, ActiveOrdersActivity::class.java))
        }

        findViewById<CardView>(R.id.cardCompletedOrders).setOnClickListener {
            startActivity(Intent(this, CompletedOrdersActivity::class.java))
        }

        findViewById<CardView>(R.id.cardEarnings).setOnClickListener {
            startActivity(Intent(this, EarningsActivity::class.java))
        }

        findViewById<CardView>(R.id.cardProfile).setOnClickListener {
            startActivity(Intent(this, DeliveryProfileActivity::class.java))
        }

        findViewById<CardView>(R.id.cardNotifications).setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        findViewById<CardView>(R.id.cardMap).setOnClickListener {
            startActivity(Intent(this, DeliveryMapActivity::class.java))
        }
    }

    private fun startRealTimeUpdates() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            startOrdersListener(deliveryPartnerId)
            startEarningsListener(deliveryPartnerId)
            startNotificationsListener(deliveryPartnerId)
        }
    }

    private fun startOrdersListener(deliveryPartnerId: String) {
        ordersListener = db.collection("orders")
            .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvActiveOrders).text = "0"
                    findViewById<TextView>(R.id.tvCompletedOrders).text = "0"
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val activeOrders = snapshot.documents.count { doc ->
                        doc.getString("status") in listOf("assigned", "picked_up")
                    }
                    val completedOrders = snapshot.documents.count { doc ->
                        doc.getString("status") == "delivered"
                    }

                    findViewById<TextView>(R.id.tvActiveOrders).text = activeOrders.toString()
                    findViewById<TextView>(R.id.tvCompletedOrders).text = completedOrders.toString()
                }
            }
    }

    private fun startEarningsListener(deliveryPartnerId: String) {
        earningsListener = db.collection("earnings")
            .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvTodayEarnings).text = "₹0.00"
                    findViewById<TextView>(R.id.tvTotalEarnings).text = "₹0.00"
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

                    findViewById<TextView>(R.id.tvTodayEarnings).text = "₹${String.format("%.2f", todayEarnings)}"
                    findViewById<TextView>(R.id.tvTotalEarnings).text = "₹${String.format("%.2f", totalEarnings)}"
                }
            }
    }

    private fun startNotificationsListener(deliveryPartnerId: String) {
        notificationsListener = db.collection("notifications")
            .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
            .whereEqualTo("read", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    updateNotificationBadge(0)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val unreadCount = snapshot.size()
                    updateNotificationBadge(unreadCount)
                }
            }
    }

    private fun updateNotificationBadge(count: Int) {
        val badge = findViewById<View>(R.id.notificationBadge)
        val countText = findViewById<TextView>(R.id.tvNotificationCount)
        
        if (count > 0) {
            badge.visibility = View.VISIBLE
            countText.visibility = View.VISIBLE
            countText.text = count.toString()
        } else {
            badge.visibility = View.GONE
            countText.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ordersListener?.remove()
        earningsListener?.remove()
        notificationsListener?.remove()
    }

    override fun onPause() {
        super.onPause()
        ordersListener?.remove()
        earningsListener?.remove()
        notificationsListener?.remove()
    }

    override fun onResume() {
        super.onResume()
        startRealTimeUpdates()
    }
}