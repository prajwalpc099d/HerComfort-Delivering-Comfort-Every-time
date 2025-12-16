package com.prajwalkulkarni.hercomfortvendor

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.*

class AnalyticsActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var salesListener: ListenerRegistration? = null
    private var orderStatsListener: ListenerRegistration? = null
    private var productListener: ListenerRegistration? = null
    private var revenueListener: ListenerRegistration? = null
    private var customerListener: ListenerRegistration? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        startRealTimeAnalytics()
    }
    
    private fun setupViews() {
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
    
    private fun startRealTimeAnalytics() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            startSalesDataListener(vendorId)
            startOrderStatsListener(vendorId)
            startProductAnalysisListener(vendorId)
            startRevenueTrendsListener(vendorId)
            startCustomerMetricsListener(vendorId)
        }
    }
    
    private fun startSalesDataListener(vendorId: String) {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        
        salesListener = db.collection("orders")
            .whereEqualTo("vendorId", vendorId)
            .whereGreaterThanOrEqualTo("orderDate", getMonthStartTimestamp())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvTotalSales).text = "₹0.00"
                    findViewById<TextView>(R.id.tvTotalOrders).text = "0"
                    findViewById<TextView>(R.id.tvAverageOrder).text = "₹0.00"
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val totalSales = snapshot.documents.sumOf { doc ->
                        try {
                            doc.getDouble("totalAmount") ?: 0.0
                        } catch (e: Exception) {
                            try {
                                doc.getString("totalAmount")?.toDoubleOrNull() ?: 0.0
                            } catch (e2: Exception) {
                                0.0
                            }
                        }
                    }
                    val totalOrders = snapshot.size()
                    val averageOrderValue = if (totalOrders > 0) totalSales / totalOrders else 0.0
                    
                    findViewById<TextView>(R.id.tvTotalSales).text = "₹${String.format("%.2f", totalSales)}"
                    findViewById<TextView>(R.id.tvTotalOrders).text = totalOrders.toString()
                    findViewById<TextView>(R.id.tvAverageOrder).text = "₹${String.format("%.2f", averageOrderValue)}"
                }
            }
    }
    
    private fun startOrderStatsListener(vendorId: String) {
        orderStatsListener = db.collection("orders")
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvCompletedOrders).text = "0"
                    findViewById<TextView>(R.id.tvPendingOrders).text = "0"
                    findViewById<TextView>(R.id.tvProcessingOrders).text = "0"
                    findViewById<TextView>(R.id.tvCompletionRate).text = "0%"
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val completedOrders = snapshot.documents.count { doc ->
                        val status = doc.getString("status")?.lowercase() ?: ""
                        status in listOf("completed", "delivered", "fulfilled")
                    }
                    
                    val pendingOrders = snapshot.documents.count { doc ->
                        val status = doc.getString("status")?.lowercase() ?: ""
                        status in listOf("confirmed", "pending", "processing", "new")
                    }
                    
                    val processingOrders = snapshot.documents.count { doc ->
                        val status = doc.getString("status")?.lowercase() ?: ""
                        status in listOf("processing", "preparing", "ready")
                    }
                    
                    val totalOrders = snapshot.size()
                    val completionRate = if (totalOrders > 0) (completedOrders.toDouble() / totalOrders) * 100 else 0.0
                    
                    findViewById<TextView>(R.id.tvCompletedOrders).text = completedOrders.toString()
                    findViewById<TextView>(R.id.tvPendingOrders).text = pendingOrders.toString()
                    findViewById<TextView>(R.id.tvProcessingOrders).text = processingOrders.toString()
                    findViewById<TextView>(R.id.tvCompletionRate).text = "${String.format("%.1f", completionRate)}%"
                }
            }
    }
    
    private fun startProductAnalysisListener(vendorId: String) {
        productListener = db.collection("orders")
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvTopProduct).text = "No product data available"
                    findViewById<TextView>(R.id.tvUniqueProducts).text = "0"
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val productSales = mutableMapOf<String, Int>()
                    
                    snapshot.documents.forEach { doc ->
                        val items = doc.getString("items") ?: ""
                        if (items.isNotEmpty()) {
                            // Parse items string to extract product names
                            val itemList = items.split(", ")
                            itemList.forEach { item ->
                                val productName = item.split(" x").firstOrNull() ?: item
                                productSales[productName] = productSales.getOrDefault(productName, 0) + 1
                            }
                        }
                    }
                    
                    val topProduct = productSales.maxByOrNull { it.value }
                    if (topProduct != null) {
                        findViewById<TextView>(R.id.tvTopProduct).text = "${topProduct.key} (${topProduct.value} orders)"
                    } else {
                        findViewById<TextView>(R.id.tvTopProduct).text = "No product data available"
                    }
                    
                    // Show total unique products
                    findViewById<TextView>(R.id.tvUniqueProducts).text = productSales.size.toString()
                }
            }
    }
    
    private fun startRevenueTrendsListener(vendorId: String) {
        revenueListener = db.collection("orders")
            .whereEqualTo("vendorId", vendorId)
            .whereGreaterThanOrEqualTo("orderDate", getWeekStartTimestamp())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvWeekRevenue).text = "₹0.00"
                    findViewById<TextView>(R.id.tvDailyAverage).text = "₹0.00"
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val calendar = Calendar.getInstance()
                    val last7Days = mutableListOf<Pair<String, Double>>()
                    
                    for (i in 6 downTo 0) {
                        calendar.add(Calendar.DAY_OF_YEAR, -i)
                        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
                        last7Days.add(Pair(dateStr, 0.0))
                        calendar.add(Calendar.DAY_OF_YEAR, i)
                    }
                    
                    snapshot.documents.forEach { doc ->
                        val orderDate = doc.getTimestamp("orderDate")
                        val totalAmount = try {
                            doc.getDouble("totalAmount") ?: 0.0
                        } catch (e: Exception) {
                            try {
                                doc.getString("totalAmount")?.toDoubleOrNull() ?: 0.0
                            } catch (e2: Exception) {
                                0.0
                            }
                        }
                        
                        orderDate?.let { timestamp ->
                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(timestamp.toDate())
                            val index = last7Days.indexOfFirst { it.first == dateStr }
                            if (index != -1) {
                                last7Days[index] = Pair(dateStr, last7Days[index].second + totalAmount)
                            }
                        }
                    }
                    
                    val totalWeekRevenue = last7Days.sumOf { it.second }
                    val averageDailyRevenue = if (last7Days.isNotEmpty()) totalWeekRevenue / last7Days.size else 0.0
                    
                    findViewById<TextView>(R.id.tvWeekRevenue).text = "₹${String.format("%.2f", totalWeekRevenue)}"
                    findViewById<TextView>(R.id.tvDailyAverage).text = "₹${String.format("%.2f", averageDailyRevenue)}"
                }
            }
    }
    
    private fun startCustomerMetricsListener(vendorId: String) {
        customerListener = db.collection("orders")
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    findViewById<TextView>(R.id.tvUniqueCustomers).text = "0"
                    findViewById<TextView>(R.id.tvAvgOrdersPerCustomer).text = "0.0"
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val uniqueCustomers = snapshot.documents.mapNotNull { doc ->
                        doc.getString("customerName") ?: doc.getString("userId")
                    }.distinct().size
                    
                    val totalOrders = snapshot.size()
                    val averageOrdersPerCustomer = if (uniqueCustomers > 0) totalOrders.toDouble() / uniqueCustomers else 0.0
                    
                    findViewById<TextView>(R.id.tvUniqueCustomers).text = uniqueCustomers.toString()
                    findViewById<TextView>(R.id.tvAvgOrdersPerCustomer).text = String.format("%.1f", averageOrdersPerCustomer)
                }
            }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clean up listeners
        salesListener?.remove()
        orderStatsListener?.remove()
        productListener?.remove()
        revenueListener?.remove()
        customerListener?.remove()
    }
    
    override fun onPause() {
        super.onPause()
        // Pause listeners to save resources
        salesListener?.remove()
        orderStatsListener?.remove()
        productListener?.remove()
        revenueListener?.remove()
        customerListener?.remove()
    }
    
    override fun onResume() {
        super.onResume()
        // Restart listeners when activity resumes
        startRealTimeAnalytics()
    }
    
    private fun getMonthStartTimestamp(): com.google.firebase.Timestamp {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return com.google.firebase.Timestamp(calendar.time)
    }
    
    private fun getWeekStartTimestamp(): com.google.firebase.Timestamp {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return com.google.firebase.Timestamp(calendar.time)
    }
} 