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
import com.google.firebase.firestore.Query
import android.widget.LinearLayout
import android.content.Intent
import android.widget.EditText
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class OrderManagementActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var orderAdapter: OrderAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyText: LinearLayout
    private lateinit var filterButton: Button
    private lateinit var searchButton: Button
    private lateinit var sortButton: Button
    private lateinit var refreshButton: Button
    
    private var allOrders = listOf<Order>()
    private var currentFilter = "All"
    private var currentSort = "Date (Newest)"
    private var searchQuery = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_management)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        setupRecyclerView()
        loadOrders()
    }
    
    private fun setupViews() {
        recyclerView = findViewById(R.id.ordersRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyText = findViewById(R.id.emptyText)
        filterButton = findViewById(R.id.filterButton)
        searchButton = findViewById(R.id.searchButton)
        sortButton = findViewById(R.id.sortButton)
        refreshButton = findViewById(R.id.refreshButton)
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
        
        filterButton.setOnClickListener {
            showFilterDialog()
        }
        
        searchButton.setOnClickListener {
            showSearchDialog()
        }
        
        sortButton.setOnClickListener {
            showSortDialog()
        }
        
        refreshButton.setOnClickListener {
            loadOrders()
        }
    }
    
    private fun setupRecyclerView() {
        orderAdapter = OrderAdapter(
            onOrderClick = { order ->
                // Open order details activity
                val intent = Intent(this, OrderDetailsActivity::class.java)
                intent.putExtra("orderId", order.id)
                startActivity(intent)
            },
            onStatusUpdate = { order, newStatus ->
                updateOrderStatus(order.id, newStatus)
            }
        )
        
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = orderAdapter
    }
    
    private fun loadOrders() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            showLoading(true)
            
            // Debug: Log the vendor ID being used
            android.util.Log.d("OrderManagement", "Loading orders for vendorId: $vendorId")
            
            db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                // .orderBy("orderDate", Query.Direction.DESCENDING) // Temporarily commented out until index is built
                .get()
                .addOnSuccessListener { documents ->
                    showLoading(false)
                    
                    // Debug: Log the number of orders found
                    android.util.Log.d("OrderManagement", "Found ${documents.size()} orders for vendor $vendorId")
                    
                    allOrders = documents.mapNotNull { doc ->
                        try {
                            val data = doc.data ?: return@mapNotNull null
                            
                            // Debug: Log each order's data
                            android.util.Log.d("OrderManagement", "Order ${doc.id}: vendorId=${data["vendorId"]}, status=${data["status"]}")
                            
                            Order(
                                id = doc.id,
                                orderNumber = data["orderNumber"]?.toString() ?: "",
                                customerName = data["customerName"]?.toString() ?: "Customer",
                                customerPhone = data["customerPhone"]?.toString() ?: "",
                                customerAddress = data["customerAddress"]?.toString() ?: "",
                                items = data["items"]?.toString() ?: "",
                                totalAmount = data["totalAmount"]?.toString() ?: "0.0",
                                status = data["status"]?.toString() ?: "pending",
                                vendorId = data["vendorId"]?.toString() ?: "",
                                createdAt = data["orderDate"]?.let { 
                                    if (it is java.util.Date) it.time else System.currentTimeMillis() 
                                } ?: System.currentTimeMillis(),
                                deliveryDate = null
                            )
                        } catch (e: Exception) {
                            android.util.Log.e("OrderManagement", "Error parsing order ${doc.id}: ${e.message}")
                            null
                        }
                    }
                    
                    applyFiltersAndSort()
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    showEmptyState(true)
                    // Log the error for debugging
                    android.util.Log.e("OrderManagement", "Error loading orders: ${exception.message}")
                }
        }
    }
    
    private fun applyFiltersAndSort() {
        var filteredOrders = allOrders
        
        // Apply status filter
        if (currentFilter != "All") {
            filteredOrders = filteredOrders.filter { order ->
                when (currentFilter) {
                    "Pending" -> order.status.lowercase() in listOf("confirmed", "pending")
                    "Processing" -> order.status.lowercase() in listOf("accepted", "processing")
                    "Ready" -> order.status.lowercase() == "ready"
                    "Completed" -> order.status.lowercase() == "completed"
                    "Cancelled" -> order.status.lowercase() == "cancelled"
                    else -> true
                }
            }
        }
        
        // Apply search filter
        if (searchQuery.isNotEmpty()) {
            filteredOrders = filteredOrders.filter { order ->
                order.orderNumber.contains(searchQuery, ignoreCase = true) ||
                order.customerName.contains(searchQuery, ignoreCase = true) ||
                order.customerPhone.contains(searchQuery, ignoreCase = true)
            }
        }
        
        // Apply sorting
        filteredOrders = when (currentSort) {
            "Date (Newest)" -> filteredOrders.sortedByDescending { it.createdAt }
            "Date (Oldest)" -> filteredOrders.sortedBy { it.createdAt }
            "Amount (High to Low)" -> filteredOrders.sortedByDescending { it.totalAmount.toDouble() }
            "Amount (Low to High)" -> filteredOrders.sortedBy { it.totalAmount.toDouble() }
            "Customer Name" -> filteredOrders.sortedBy { it.customerName }
            "Status" -> filteredOrders.sortedBy { it.status }
            else -> filteredOrders.sortedByDescending { it.createdAt } // Default to newest first
        }
        
        if (filteredOrders.isEmpty()) {
            showEmptyState(true)
            updateFilterStatus()
        } else {
            showEmptyState(false)
            orderAdapter.submitList(filteredOrders)
            updateFilterStatus()
        }
    }
    
    private fun updateFilterStatus() {
        val statusText = findViewById<TextView>(R.id.filterStatusText)
        statusText?.text = "Showing ${orderAdapter.itemCount} orders | Filter: $currentFilter | Sort: $currentSort"
    }
    
    private fun showFilterDialog() {
        val filterOptions = arrayOf("All", "Pending", "Processing", "Ready", "Completed", "Cancelled")
        
        AlertDialog.Builder(this)
            .setTitle("Filter Orders")
            .setItems(filterOptions) { _, which ->
                currentFilter = filterOptions[which]
                applyFiltersAndSort()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showSearchDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_search, null)
        val searchEditText = dialogView.findViewById<EditText>(R.id.searchEditText)
        
        AlertDialog.Builder(this)
            .setTitle("Search Orders")
            .setView(dialogView)
            .setPositiveButton("Search") { _, _ ->
                searchQuery = searchEditText.text.toString().trim()
                applyFiltersAndSort()
            }
            .setNegativeButton("Clear") { _, _ ->
                searchQuery = ""
                applyFiltersAndSort()
            }
            .setNeutralButton("Cancel", null)
            .show()
    }
    
    private fun showSortDialog() {
        val sortOptions = arrayOf("Date (Newest)", "Date (Oldest)", "Amount (High to Low)", "Amount (Low to High)", "Customer Name", "Status")
        
        AlertDialog.Builder(this)
            .setTitle("Sort Orders")
            .setItems(sortOptions) { _, which ->
                currentSort = sortOptions[which]
                applyFiltersAndSort()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun updateOrderStatus(orderId: String, newStatus: String) {
        // Show loading state
        android.widget.Toast.makeText(this, "Updating order status...", android.widget.Toast.LENGTH_SHORT).show()
        
        db.collection("orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener {
                // Show success message
                android.widget.Toast.makeText(this, "Order status updated to ${newStatus.capitalize()}", android.widget.Toast.LENGTH_SHORT).show()
                loadOrders() // Reload the list
            }
            .addOnFailureListener { exception ->
                // Show error message
                android.widget.Toast.makeText(this, "Failed to update order status: ${exception.message}", android.widget.Toast.LENGTH_LONG).show()
                android.util.Log.e("OrderManagement", "Error updating order status: ${exception.message}")
            }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }
    
    private fun showEmptyState(show: Boolean) {
        emptyText.visibility = if (show) View.VISIBLE else View.GONE
        recyclerView.visibility = if (show) View.GONE else View.VISIBLE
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

    private var ordersListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startRealTimeUpdates() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            val db = FirebaseFirestore.getInstance()
            
            ordersListener = db.collection("orders")
                .whereEqualTo("vendorId", vendorId)
                .orderBy("orderDate", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@OrderManagementActivity, "Error listening for orders: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        lifecycleScope.launch {
                            try {
                                val updatedOrders = snapshot.documents.mapNotNull { doc ->
                                    val data = doc.data ?: return@mapNotNull null
                                    
                                    val orderDate = data["orderDate"]
                                    val orderTimeString = when (orderDate) {
                                        is com.google.firebase.Timestamp -> {
                                            val date = orderDate.toDate()
                                            val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                                            formatter.format(date)
                                        }
                                        is java.util.Date -> {
                                            val formatter = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                                            formatter.format(orderDate)
                                        }
                                        else -> orderDate?.toString() ?: "Unknown"
                                    }
                                    
                                    Order(
                                        id = doc.id,
                                        orderNumber = data["orderNumber"]?.toString() ?: "",
                                        customerName = data["customerName"]?.toString() ?: "",
                                        customerPhone = data["customerPhone"]?.toString() ?: "",
                                        customerAddress = data["customerAddress"]?.toString() ?: "",
                                        items = data["items"]?.toString() ?: "",
                                        totalAmount = data["totalAmount"]?.toString() ?: "0.0",
                                        status = data["status"]?.toString() ?: "pending",
                                        vendorId = data["vendorId"]?.toString() ?: "",
                                        createdAt = data["orderDate"]?.let { 
                                            if (it is java.util.Date) it.time else System.currentTimeMillis() 
                                        } ?: System.currentTimeMillis(),
                                        deliveryDate = null
                                    )
                                }
                                
                                allOrders = updatedOrders
                                
                                // Apply current filter
                                applyFiltersAndSort()
                                
                                // Update UI
                                updateFilterStatus()
                                showEmptyState(allOrders.isEmpty())
                                
                                runOnUiThread {
                                    orderAdapter.notifyDataSetChanged()
                                }
                                
                            } catch (e: Exception) {
                                Toast.makeText(this@OrderManagementActivity, "Error processing orders: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
        }
    }

    private fun stopRealTimeUpdates() {
        ordersListener?.remove()
        ordersListener = null
    }
}

data class Order(
    var id: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val items: String = "", // Changed from List<OrderItem> to String
    val totalAmount: String = "", // Changed from Double to String
    val status: String = "pending",
    val vendorId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val deliveryDate: Long? = null,
    val orderTime: String = "",
    val expectedDelivery: String = "",
    val deliveryAddress: String = "",
    val deliveryPartner: String = "",
    val vehicleNumber: String = ""
)

data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0
) 