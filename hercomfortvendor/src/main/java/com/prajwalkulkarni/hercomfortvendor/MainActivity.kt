package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        // Check if user is logged in
        if (auth.currentUser == null) {
            startActivity(Intent(this, VendorLoginActivity::class.java))
            finish()
            return
        }
        
        setupDashboard()
        loadVendorStats()
        loadRecentOrders()
        setupNotifications()
    }
    
    private fun setupDashboard() {
        // Navigation buttons
        findViewById<CardView>(R.id.cardProducts).setOnClickListener {
            startActivity(Intent(this, ProductManagementActivity::class.java))
        }
        
        findViewById<CardView>(R.id.cardOrders).setOnClickListener {
            startActivity(Intent(this, OrderManagementActivity::class.java))
        }
        
        findViewById<CardView>(R.id.cardAnalytics).setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }
        
        findViewById<CardView>(R.id.cardProfile).setOnClickListener {
            startActivity(Intent(this, VendorProfileActivity::class.java))
        }
        
        // Quick action buttons
        findViewById<CardView>(R.id.cardQuickAdd).setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }
        
        findViewById<CardView>(R.id.cardNotifications).setOnClickListener {
            showNotifications()
        }
        
        // Recent Orders Card
        findViewById<CardView>(R.id.cardRecentOrders).setOnClickListener {
            startActivity(Intent(this, OrderManagementActivity::class.java))
        }
        
        // Logout button
        findViewById<android.widget.ImageButton>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, VendorLoginActivity::class.java))
            finish()
        }
    }
    
    private fun loadVendorStats() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            // Load vendor profile
            db.collection("vendors").document(vendorId).get()
                .addOnSuccessListener { document ->
                    if (document != null) {
                        val vendorName = document.getString("name") ?: "Vendor"
                        findViewById<TextView>(R.id.tvWelcome).text = "Welcome, $vendorName!"
                    }
                }
            
            // Load comprehensive order stats
            db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .get()
                .addOnSuccessListener { documents ->
                    val totalOrders = documents.size()
                    var totalRevenue = 0.0
                    var pendingOrders = 0
                    var completedOrders = 0
                    var cancelledOrders = 0
                    var todayOrders = 0
                    var todayRevenue = 0.0
                    
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    
                    documents.forEach { doc ->
                        val status = doc.getString("status")?.lowercase() ?: ""
                        val orderTotal = doc.getDouble("orderTotal") ?: 0.0
                        val orderDate = doc.getTimestamp("orderDate")
                        
                        totalRevenue += orderTotal
                        
                        when (status) {
                            in listOf("confirmed", "pending", "processing", "new") -> pendingOrders++
                            in listOf("completed", "delivered", "fulfilled") -> completedOrders++
                            in listOf("cancelled", "rejected") -> cancelledOrders++
                        }
                        
                        // Check if order is from today
                        orderDate?.let { timestamp ->
                            val orderDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(timestamp.toDate())
                            if (orderDateStr == today) {
                                todayOrders++
                                todayRevenue += orderTotal
                            }
                        }
                    }
                    
                    // Update UI
                    findViewById<TextView>(R.id.tvTotalOrders).text = totalOrders.toString()
                    findViewById<TextView>(R.id.tvPendingOrders).text = pendingOrders.toString()
                    findViewById<TextView>(R.id.tvCompletedOrders).text = completedOrders.toString()
                    findViewById<TextView>(R.id.tvRevenue).text = "₹${String.format("%.2f", totalRevenue)}"
                    findViewById<TextView>(R.id.tvTodayOrders).text = todayOrders.toString()
                    findViewById<TextView>(R.id.tvTodayRevenue).text = "₹${String.format("%.2f", todayRevenue)}"
                    
                    // Show/hide notification badge
                    val notificationBadge = findViewById<View>(R.id.notificationBadge)
                    if (pendingOrders > 0) {
                        notificationBadge.visibility = View.VISIBLE
                        findViewById<TextView>(R.id.tvNotificationCount).text = pendingOrders.toString()
                    } else {
                        notificationBadge.visibility = View.GONE
                    }
                }
                .addOnFailureListener { exception ->
                    Toast.makeText(this, "Error loading stats: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
    
    private fun loadRecentOrders() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .orderBy("orderDate", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(3)
                .get()
                .addOnSuccessListener { documents ->
                    val recentOrdersText = findViewById<TextView>(R.id.tvRecentOrders)
                    if (documents.isEmpty) {
                        recentOrdersText.text = "No recent orders"
                    } else {
                        val ordersList = documents.mapNotNull { doc ->
                            val customerName = doc.getString("customerName") ?: "Customer"
                            val status = doc.getString("status") ?: "Unknown"
                            val orderTotal = doc.getDouble("orderTotal") ?: 0.0
                            val orderDate = doc.getTimestamp("orderDate")
                            
                            val dateStr = orderDate?.let { timestamp ->
                                SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(timestamp.toDate())
                            } ?: "Unknown date"
                            
                            "• $customerName - ₹${String.format("%.2f", orderTotal)} ($status) - $dateStr"
                        }.joinToString("\n")
                        
                        recentOrdersText.text = ordersList
                    }
                }
        }
    }
    
    private fun setupNotifications() {
        // Check for new orders every 30 seconds
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(object : Runnable {
            override fun run() {
                checkForNewOrders()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this, 30000) // 30 seconds
            }
        }, 30000)
    }
    
    private fun checkForNewOrders() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .whereEqualTo("status", "new")
                .get()
                .addOnSuccessListener { documents ->
                    if (documents.size() > 0) {
                        Toast.makeText(this, "You have ${documents.size()} new order(s)!", Toast.LENGTH_SHORT).show()
                        loadVendorStats() // Refresh stats
                    }
                }
        }
    }
    
    private fun showNotifications() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            lifecycleScope.launch {
                try {
                    val snapshot = db.collection("vendors")
                        .document(vendorId)
                        .collection("notifications")
                        .whereEqualTo("isRead", false)
                        .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                        .get()
                        .await()
                    
                    if (snapshot.isEmpty) {
                        Toast.makeText(this@MainActivity, "No new notifications", Toast.LENGTH_SHORT).show()
                    } else {
                        val notifications = snapshot.documents.mapNotNull { doc ->
                            val data = doc.data
                            val type = data?.get("type")?.toString() ?: ""
                            val message = data?.get("message")?.toString() ?: ""
                            val timestamp = data?.get("timestamp") as? com.google.firebase.Timestamp
                            val timeStr = timestamp?.let { 
                                SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(it.toDate())
                            } ?: "Unknown time"
                            
                            "$type: $message ($timeStr)"
                        }
                        
                        val dialogMessage = notifications.joinToString("\n\n")
                        
                        runOnUiThread {
                            androidx.appcompat.app.AlertDialog.Builder(this@MainActivity)
                                .setTitle("📢 Notifications")
                                .setMessage(dialogMessage)
                                .setPositiveButton("Mark All Read") { _, _ ->
                                    // Mark all notifications as read
                                    lifecycleScope.launch {
                                        snapshot.documents.forEach { doc ->
                                            doc.reference.update("isRead", true).await()
                                        }
                                        Toast.makeText(this@MainActivity, "All notifications marked as read", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .setNegativeButton("Close", null)
                                .show()
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Error loading notifications: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Start real-time updates when activity resumes
        startRealTimeUpdates()
    }

    override fun onPause() {
        super.onPause()
        // Stop real-time updates when activity pauses
        stopRealTimeUpdates()
    }

    private var statsListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var ordersListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var notificationsListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startRealTimeUpdates() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            // Real-time listener for vendor stats
            statsListener = db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@MainActivity, "Error listening for stats updates: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        val totalOrders = snapshot.size()
                        var totalRevenue = 0.0
                        var pendingOrders = 0
                        var completedOrders = 0
                        var cancelledOrders = 0
                        var todayOrders = 0
                        var todayRevenue = 0.0
                        
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        
                        snapshot.documents.forEach { doc ->
                            val status = doc.getString("status")?.lowercase() ?: ""
                            val orderTotal = try {
                                doc.getDouble("totalAmount") ?: 0.0
                            } catch (e: Exception) {
                                try {
                                    doc.getString("totalAmount")?.toDoubleOrNull() ?: 0.0
                                } catch (e2: Exception) {
                                    0.0
                                }
                            }
                            val orderDate = doc.getTimestamp("orderDate")
                            
                            totalRevenue += orderTotal
                            
                            when (status) {
                                in listOf("confirmed", "pending", "processing", "new") -> pendingOrders++
                                in listOf("completed", "delivered", "fulfilled") -> completedOrders++
                                in listOf("cancelled", "rejected") -> cancelledOrders++
                            }
                            
                            // Check if order is from today
                            orderDate?.let { timestamp ->
                                val orderDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(timestamp.toDate())
                                if (orderDateStr == today) {
                                    todayOrders++
                                    todayRevenue += orderTotal
                                }
                            }
                        }
                        
                        // Update UI on main thread
                        runOnUiThread {
                            findViewById<TextView>(R.id.tvTotalOrders).text = totalOrders.toString()
                            findViewById<TextView>(R.id.tvPendingOrders).text = pendingOrders.toString()
                            findViewById<TextView>(R.id.tvCompletedOrders).text = completedOrders.toString()
                            findViewById<TextView>(R.id.tvRevenue).text = "₹${String.format("%.2f", totalRevenue)}"
                            findViewById<TextView>(R.id.tvTodayOrders).text = todayOrders.toString()
                            findViewById<TextView>(R.id.tvTodayRevenue).text = "₹${String.format("%.2f", todayRevenue)}"
                            
                            // Show/hide notification badge
                            val notificationBadge = findViewById<View>(R.id.notificationBadge)
                            if (pendingOrders > 0) {
                                notificationBadge.visibility = View.VISIBLE
                                findViewById<TextView>(R.id.tvNotificationCount).text = pendingOrders.toString()
                            } else {
                                notificationBadge.visibility = View.GONE
                            }
                        }
                    }
                }
            
            // Real-time listener for recent orders
            ordersListener = db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .orderBy("orderDate", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(3)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@MainActivity, "Error listening for orders updates: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        val recentOrdersText = findViewById<TextView>(R.id.tvRecentOrders)
                        if (snapshot.isEmpty) {
                            recentOrdersText.text = "No recent orders"
                        } else {
                            val ordersList = snapshot.documents.mapNotNull { doc ->
                                val customerName = doc.getString("customerName") ?: "Customer"
                                val status = doc.getString("status") ?: "Unknown"
                                val orderTotal = try {
                                    doc.getDouble("totalAmount") ?: 0.0
                                } catch (e: Exception) {
                                    try {
                                        doc.getString("totalAmount")?.toDoubleOrNull() ?: 0.0
                                    } catch (e2: Exception) {
                                        0.0
                                    }
                                }
                                val orderDate = doc.getTimestamp("orderDate")
                                
                                val dateStr = orderDate?.let { timestamp ->
                                    SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(timestamp.toDate())
                                } ?: "Unknown date"
                                
                                "• $customerName - ₹${String.format("%.2f", orderTotal)} ($status) - $dateStr"
                            }.joinToString("\n")
                            
                            recentOrdersText.text = ordersList
                        }
                    }
                }
            
            // Real-time listener for vendor notifications
            notificationsListener = db.collection("vendors")
                .document(vendorId)
                .collection("notifications")
                .whereEqualTo("isRead", false)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        val unreadCount = snapshot.size()
                        updateNotificationBadge(unreadCount)
                        
                        // Check for new order notifications
                        val newOrderNotifications = snapshot.documents.filter { doc ->
                            doc.getString("type") == "new_order"
                        }
                        
                        if (newOrderNotifications.isNotEmpty()) {
                            // Show real-time alert for new orders
                            showNewOrderAlert(newOrderNotifications.first())
                        }
                    }
                }
        }
    }

    private fun updateNotificationBadge(count: Int) {
        runOnUiThread {
            val notificationBadge = findViewById<View>(R.id.notificationBadge)
            val notificationCount = findViewById<TextView>(R.id.tvNotificationCount)
            
            if (count > 0) {
                notificationBadge.visibility = View.VISIBLE
                notificationCount.visibility = View.VISIBLE
                notificationCount.text = count.toString()
            } else {
                notificationBadge.visibility = View.GONE
                notificationCount.visibility = View.GONE
            }
        }
    }

    private fun stopRealTimeUpdates() {
        statsListener?.remove()
        statsListener = null
        ordersListener?.remove()
        ordersListener = null
        notificationsListener?.remove()
        notificationsListener = null
    }

    private fun showNewOrderAlert(notificationDoc: com.google.firebase.firestore.DocumentSnapshot) {
        val data = notificationDoc.data
        val customerName = data?.get("customerName")?.toString() ?: "Customer"
        val orderNumber = data?.get("orderNumber")?.toString() ?: ""
        val totalAmount = data?.get("totalAmount")?.toString() ?: "0"
        val items = data?.get("items")?.toString() ?: ""
        
        runOnUiThread {
            // Play notification sound (if available)
            try {
                val notification = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = android.media.RingtoneManager.getRingtone(this@MainActivity, notification)
                ringtone?.play()
            } catch (e: Exception) {
                // Ignore sound errors
            }
            
            // Show alert dialog
            androidx.appcompat.app.AlertDialog.Builder(this@MainActivity)
                .setTitle("🆕 New Order Alert!")
                .setMessage("""
                    Customer: $customerName
                    Order: $orderNumber
                    Amount: ₹$totalAmount
                    Items: $items
                    
                    Quick delivery assignment required!
                """.trimIndent())
                .setPositiveButton("View Order") { _, _ ->
                    // Navigate to order management
                    startActivity(Intent(this@MainActivity, OrderManagementActivity::class.java))
                }
                .setNegativeButton("Dismiss") { _, _ ->
                    // Mark notification as read
                    notificationDoc.reference.update("isRead", true)
                }
                .setCancelable(false)
                .show()
            
            // Also show toast
            Toast.makeText(this@MainActivity, "New order from $customerName!", Toast.LENGTH_LONG).show()
        }
    }
}