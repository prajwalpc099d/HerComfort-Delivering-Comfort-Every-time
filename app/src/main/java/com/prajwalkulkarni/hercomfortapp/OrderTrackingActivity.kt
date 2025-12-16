package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityOrderTrackingBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.tasks.await
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import android.location.Location
import android.location.Geocoder
import java.util.Locale

class OrderTrackingActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityOrderTrackingBinding
    private val auth = Firebase.auth
    private val firebaseManager = FirebaseManager()
    private lateinit var deliveryMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var orders = listOf<Order>()
    private var filteredOrders = mutableListOf<Order>()
    private var selectedStatusFilter = "All"
    private var currentSelectedOrder: Order? = null
    private var isRefreshing = false
    
    // Delivery location coordinates (will be updated dynamically)
    private var deliveryLocation = LatLng(13.9663469, 75.5764008)
    private var deliveryLocationName = "Loading location..."
    private lateinit var geocoder: Geocoder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityOrderTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        geocoder = Geocoder(this, Locale.getDefault())

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        loadOrders()
        startRealTimeUpdates()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Track Orders"
        binding.currentStatusText.text = "Current Status: -"
        binding.estimatedDeliveryText.text = "Estimated Delivery: -"
        binding.ordersCountText.text = "0 orders"
        setStepperStatus(null)
        showEmptyState(true)
        binding.refreshButton.visibility = View.GONE
        
        // Setup delivery map
        setupDeliveryMap()
    }
    
    private fun setupDeliveryMap() {
        try {
            val mapFragment = supportFragmentManager
                .findFragmentById(R.id.deliveryMapFragment) as SupportMapFragment
            mapFragment.getMapAsync(this)
        } catch (e: Exception) {
            // Fallback if map fragment is not available
            showMapError()
        }
    }
    
    private fun showMapError() {
        // Show a message that map is not available
        binding.deliveryLocationName.text = "Map not available"
        binding.deliveryCoordinates.text = "Please check your internet connection"
        binding.openMapButton.text = "Open in Google Maps"
        binding.openMapButton.setOnClickListener {
            openGoogleMaps()
        }
    }
    
    override fun onMapReady(googleMap: GoogleMap) {
        deliveryMap = googleMap
        
        // Enable zoom controls and my location button
        deliveryMap.uiSettings.isZoomControlsEnabled = true
        deliveryMap.uiSettings.isMyLocationButtonEnabled = true
        
        // Check location permission and enable my location
        if (checkLocationPermission()) {
            enableMyLocation()
        } else {
            requestLocationPermission()
        }
        
        // Add delivery location marker
        addDeliveryMarker()
        
        // Move camera to current location first, then to delivery location
        moveToCurrentLocation()
        
        // Add delivery route simulation
        simulateDeliveryRoute()
    }
    
    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }
    
    private fun enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            deliveryMap.isMyLocationEnabled = true
            
            // Get current location
            fusedLocationClient.lastLocation.addOnSuccessListener { location: android.location.Location? ->
                location?.let {
                    val currentLocation = LatLng(it.latitude, it.longitude)
                    
                    // Update delivery location to current location
                    deliveryLocation = currentLocation
                    
                    // Get location name using geocoding
                    getLocationName(currentLocation) { locationName ->
                        deliveryLocationName = locationName
                        binding.deliveryLocationName.text = locationName
                    }
                    
                    // Add current location marker
                    val currentMarker = MarkerOptions()
                        .position(currentLocation)
                        .title("Your Location")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                    
                    deliveryMap.addMarker(currentMarker)
                    
                    // Move camera to current location
                    deliveryMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15f))
                    
                    // Update coordinates text
                    binding.deliveryCoordinates.text = "${it.latitude}, ${it.longitude}"
                }
            }
        }
    }
    
    private fun getLocationName(latLng: LatLng, callback: (String) -> Unit) {
        try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val locationName = when {
                    address.locality != null -> address.locality
                    address.subLocality != null -> address.subLocality
                    address.adminArea != null -> address.adminArea
                    else -> "Unknown Location"
                }
                callback(locationName)
            } else {
                callback("Unknown Location")
            }
        } catch (e: Exception) {
            callback("Location Unavailable")
        }
    }
    
    private fun moveToCurrentLocation() {
        if (checkLocationPermission()) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: android.location.Location? ->
                location?.let {
                    val currentLocation = LatLng(it.latitude, it.longitude)
                    deliveryMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15f))
                }
            }
        } else {
            // Fallback to delivery location if no permission
            deliveryMap.moveCamera(CameraUpdateFactory.newLatLngZoom(deliveryLocation, 15f))
        }
    }
    
    private fun calculateDistance(from: LatLng, to: LatLng): Float {
        val results = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, results)
        return results[0] / 1000 // Convert to kilometers
    }
    
    private fun addDeliveryMarker() {
        val markerOptions = MarkerOptions()
            .position(deliveryLocation)
            .title("Current Location")
            .snippet(deliveryLocationName)
            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        
        deliveryMap.addMarker(markerOptions)
    }

    private fun simulateDeliveryRoute() {
        // For now, we'll just show the current location as the delivery point
        // In a real app, this would be the actual delivery address from the order
        Toast.makeText(this, "Delivery tracking active at: $deliveryLocationName", Toast.LENGTH_SHORT).show()
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.searchButton.setOnClickListener {
            performSearch()
        }

        binding.filterButton.setOnClickListener {
            showFilterOptions()
        }

        binding.refreshButton.setOnClickListener {
            refreshOrders()
        }

        binding.searchEditText.setOnEditorActionListener { _, _, _ ->
            performSearch()
            true
        }

        binding.contactDeliveryButton.setOnClickListener {
            contactDeliveryPartner()
        }

        binding.viewMapButton.setOnClickListener {
            showMapView()
        }

        binding.shareOrderButton.setOnClickListener {
            shareOrderDetails()
        }

        binding.openMapButton.setOnClickListener {
            openDeliveryMap()
        }
    }

    private fun setupRecyclerView() {
        val orderAdapter = OrderAdapter(filteredOrders) { order ->
            // When an order is clicked, update the real-time tracking UI
            updateTrackingUI(order)
            currentSelectedOrder = order
            showOrderDetailsDialog(order)
        }
        binding.ordersRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@OrderTrackingActivity)
            adapter = orderAdapter
        }
    }

    private fun loadOrders() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    showLoadingState(true)
                    
                    val db = FirebaseFirestore.getInstance()
                    val snapshot = db.collection("orders")
                        .whereEqualTo("userId", userId)
                        .get().await()
                    
                    orders = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        
                        // Handle orderDate which is a Firestore Timestamp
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
                            items = data["items"]?.toString() ?: "",
                            totalAmount = data["totalAmount"]?.toString() ?: "",
                            status = data["status"]?.toString() ?: "",
                            orderTime = orderTimeString,
                            expectedDelivery = data["expectedDelivery"]?.toString() ?: "",
                            imageUrl = data["imageUrl"]?.toString() ?: "",
                            deliveryPartner = data["deliveryPartner"]?.toString() ?: "",
                            vehicleNumber = data["vehicleNumber"]?.toString() ?: "",
                            vendorName = data["vendorName"]?.toString() ?: "",
                            customerPhone = data["customerPhone"]?.toString() ?: ""
                        )
                    }.sortedByDescending { order ->
                        // Client-side sorting by orderDate
                        try {
                            val orderDate = snapshot.documents.find { it.id == order.id }?.data?.get("orderDate")
                            when (orderDate) {
                                is com.google.firebase.Timestamp -> orderDate.toDate().time
                                is java.util.Date -> orderDate.time
                                else -> 0L
                            }
                        } catch (e: Exception) {
                            0L
                        }
                    }
                    
                    filteredOrders.clear()
                    filteredOrders.addAll(orders)
                    
                    updateOrdersCount()
                    showEmptyState(orders.isEmpty())
                    showLoadingState(false)
                    
                    binding.ordersRecyclerView.adapter?.notifyDataSetChanged()
                    binding.ordersRecyclerView.visibility = View.VISIBLE
                    
                    // Show tracking for the first order by default (if any)
                    if (orders.isNotEmpty()) {
                        updateTrackingUI(orders[0])
                        currentSelectedOrder = orders[0]
                    }
                    
                    // Show refresh button if there are orders
                    binding.refreshButton.visibility = if (orders.isNotEmpty()) View.VISIBLE else View.GONE
                    
                } catch (e: Exception) {
                    Toast.makeText(this@OrderTrackingActivity, "Error loading orders: ${e.message}", Toast.LENGTH_SHORT).show()
                    showEmptyState(true)
                    showLoadingState(false)
                }
            }
        }
    }

    private fun startRealTimeUpdates() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val db = FirebaseFirestore.getInstance()
            
            // Real-time listener for orders
            val ordersListener = db.collection("orders")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@OrderTrackingActivity, "Error listening for updates: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        lifecycleScope.launch {
                            try {
                                val updatedOrders = snapshot.documents.mapNotNull { doc ->
                                    val data = doc.data ?: return@mapNotNull null
                                    
                                    // Handle orderDate which is a Firestore Timestamp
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
                                        items = data["items"]?.toString() ?: "",
                                        totalAmount = data["totalAmount"]?.toString() ?: "",
                                        status = data["status"]?.toString() ?: "",
                                        orderTime = orderTimeString,
                                        expectedDelivery = data["expectedDelivery"]?.toString() ?: "",
                                        imageUrl = data["imageUrl"]?.toString() ?: "",
                                        deliveryPartner = data["deliveryPartner"]?.toString() ?: "",
                                        vehicleNumber = data["vehicleNumber"]?.toString() ?: "",
                                        vendorName = data["vendorName"]?.toString() ?: "",
                                        customerPhone = data["customerPhone"]?.toString() ?: ""
                                    )
                                }.sortedByDescending { order ->
                                    // Client-side sorting by orderDate
                                    try {
                                        val orderDate = snapshot.documents.find { it.id == order.id }?.data?.get("orderDate")
                                        when (orderDate) {
                                            is com.google.firebase.Timestamp -> orderDate.toDate().time
                                            is java.util.Date -> orderDate.time
                                            else -> 0L
                                        }
                                    } catch (e: Exception) {
                                        0L
                                    }
                                }
                                
                                orders = updatedOrders
                                filteredOrders.clear()
                                filteredOrders.addAll(orders)
                                
                                updateOrdersCount()
                                showEmptyState(orders.isEmpty())
                                
                                binding.ordersRecyclerView.adapter?.notifyDataSetChanged()
                                binding.ordersRecyclerView.visibility = View.VISIBLE
                                
                                // Update tracking UI for current selected order
                                currentSelectedOrder?.let { selectedOrder ->
                                    val updatedOrder = orders.find { it.id == selectedOrder.id }
                                    if (updatedOrder != null) {
                                        updateTrackingUI(updatedOrder)
                                        currentSelectedOrder = updatedOrder
                                    }
                                }
                                
                                // Show tracking for the first order by default (if any)
                                if (orders.isNotEmpty() && currentSelectedOrder == null) {
                                    updateTrackingUI(orders[0])
                                    currentSelectedOrder = orders[0]
                                }
                                
                                // Show refresh button if there are orders
                                binding.refreshButton.visibility = if (orders.isNotEmpty()) View.VISIBLE else View.GONE
                                
                            } catch (e: Exception) {
                                Toast.makeText(this@OrderTrackingActivity, "Error processing updates: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
        }
    }

    private fun refreshOrders() {
        if (isRefreshing) return
        
        isRefreshing = true
        binding.refreshButton.text = "Refreshing..."
        
        lifecycleScope.launch {
            try {
                loadOrders()
                Toast.makeText(this@OrderTrackingActivity, "Orders updated", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@OrderTrackingActivity, "Error refreshing orders", Toast.LENGTH_SHORT).show()
            } finally {
                isRefreshing = false
                binding.refreshButton.text = "Refresh"
            }
        }
    }

    private fun showLoadingState(show: Boolean) {
        if (show) {
            binding.loadingLayout.visibility = View.VISIBLE
            binding.ordersRecyclerView.visibility = View.GONE
        } else {
            binding.loadingLayout.visibility = View.GONE
            binding.ordersRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun performSearch() {
        val query = binding.searchEditText.text.toString().trim()
        if (query.isNotEmpty()) {
            searchOrders(query)
        } else {
            resetFilters()
        }
    }

    private fun searchOrders(query: String) {
        filteredOrders.clear()
        filteredOrders.addAll(orders.filter { order ->
            order.orderNumber.contains(query, ignoreCase = true) ||
            order.items.contains(query, ignoreCase = true) ||
            order.status.contains(query, ignoreCase = true) ||
            order.vendorName.contains(query, ignoreCase = true)
        })
        
        updateOrdersCount()
        binding.ordersRecyclerView.adapter?.notifyDataSetChanged()
        
        // Show tracking for the first filtered order (if any)
        if (filteredOrders.isNotEmpty()) {
            updateTrackingUI(filteredOrders[0])
            currentSelectedOrder = filteredOrders[0]
        } else {
            updateTrackingUI(null)
            currentSelectedOrder = null
        }
    }

    private fun showFilterOptions() {
        val statusOptions = arrayOf("All", "Ordered", "Packed", "Out for Delivery", "Delivered", "Cancelled")
        
        AlertDialog.Builder(this)
            .setTitle("Filter by Status")
            .setSingleChoiceItems(statusOptions, statusOptions.indexOf(selectedStatusFilter)) { dialog, which ->
                selectedStatusFilter = statusOptions[which]
                applyStatusFilter()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun applyStatusFilter() {
        filteredOrders.clear()
        if (selectedStatusFilter == "All") {
            filteredOrders.addAll(orders)
        } else {
            filteredOrders.addAll(orders.filter { it.status == selectedStatusFilter })
        }
        
        updateOrdersCount()
        binding.ordersRecyclerView.adapter?.notifyDataSetChanged()
        
        // Show tracking for the first filtered order (if any)
        if (filteredOrders.isNotEmpty()) {
            updateTrackingUI(filteredOrders[0])
            currentSelectedOrder = filteredOrders[0]
        } else {
            updateTrackingUI(null)
            currentSelectedOrder = null
        }
    }

    private fun resetFilters() {
        selectedStatusFilter = "All"
        filteredOrders.clear()
        filteredOrders.addAll(orders)
        updateOrdersCount()
        binding.ordersRecyclerView.adapter?.notifyDataSetChanged()
        
        if (orders.isNotEmpty()) {
            updateTrackingUI(orders[0])
            currentSelectedOrder = orders[0]
        }
    }

    private fun updateOrdersCount() {
        val count = filteredOrders.size
        binding.ordersCountText.text = "$count order${if (count != 1) "s" else ""}"
    }

    private fun showEmptyState(show: Boolean) {
        if (show) {
            binding.emptyStateLayout.visibility = View.VISIBLE
            binding.ordersRecyclerView.visibility = View.GONE
        } else {
            binding.emptyStateLayout.visibility = View.GONE
            binding.ordersRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun updateTrackingUI(order: Order?) {
        if (order == null) {
            binding.currentStatusText.text = "Current Status: -"
            binding.estimatedDeliveryText.text = "Estimated Delivery: -"
            setStepperStatus(null)
            binding.deliveryPartnerInfo.visibility = View.GONE
            binding.actionButtonsLayout.visibility = View.GONE
            return
        }
        
        binding.currentStatusText.text = "Current Status: ${order.status}"
        binding.estimatedDeliveryText.text = "Estimated Delivery: ${order.expectedDelivery}"
        setStepperStatus(order.status)
        
        // Show delivery partner info if order is out for delivery
        if (order.status == "Out for Delivery" && order.deliveryPartner.isNotEmpty()) {
            binding.deliveryPartnerName.text = "Delivery Partner: ${order.deliveryPartner}"
            binding.deliveryPartnerInfo.visibility = View.VISIBLE
        } else {
            binding.deliveryPartnerInfo.visibility = View.GONE
        }
        
        // Show action buttons for active orders
        if (order.status in listOf("Ordered", "Packed", "Out for Delivery")) {
            binding.actionButtonsLayout.visibility = View.VISIBLE
        } else {
            binding.actionButtonsLayout.visibility = View.GONE
        }
    }

    private fun setStepperStatus(status: String?) {
        // Reset all steps to default
        val defaultBg = R.drawable.bg_white_rounded
        val activeBg = R.drawable.bg_rounded_button
        val defaultTextColor = getColor(R.color.black)
        val activeTextColor = getColor(R.color.white)
        
        binding.stepOrdered.setBackgroundResource(defaultBg)
        binding.stepPacked.setBackgroundResource(defaultBg)
        binding.stepOutForDelivery.setBackgroundResource(defaultBg)
        binding.stepDelivered.setBackgroundResource(defaultBg)
        binding.stepOrdered.setTextColor(defaultTextColor)
        binding.stepPacked.setTextColor(defaultTextColor)
        binding.stepOutForDelivery.setTextColor(defaultTextColor)
        binding.stepDelivered.setTextColor(defaultTextColor)
        
        when (status) {
            "Ordered" -> {
                binding.stepOrdered.setBackgroundResource(activeBg)
                binding.stepOrdered.setTextColor(activeTextColor)
            }
            "Packed" -> {
                binding.stepOrdered.setBackgroundResource(activeBg)
                binding.stepOrdered.setTextColor(activeTextColor)
                binding.stepPacked.setBackgroundResource(activeBg)
                binding.stepPacked.setTextColor(activeTextColor)
            }
            "Out for Delivery" -> {
                binding.stepOrdered.setBackgroundResource(activeBg)
                binding.stepOrdered.setTextColor(activeTextColor)
                binding.stepPacked.setBackgroundResource(activeBg)
                binding.stepPacked.setTextColor(activeTextColor)
                binding.stepOutForDelivery.setBackgroundResource(activeBg)
                binding.stepOutForDelivery.setTextColor(activeTextColor)
            }
            "Delivered" -> {
                binding.stepOrdered.setBackgroundResource(activeBg)
                binding.stepOrdered.setTextColor(activeTextColor)
                binding.stepPacked.setBackgroundResource(activeBg)
                binding.stepPacked.setTextColor(activeTextColor)
                binding.stepOutForDelivery.setBackgroundResource(activeBg)
                binding.stepOutForDelivery.setTextColor(activeTextColor)
                binding.stepDelivered.setBackgroundResource(activeBg)
                binding.stepDelivered.setTextColor(activeTextColor)
            }
        }
    }

    private fun contactDeliveryPartner() {
        currentSelectedOrder?.let { order ->
            if (order.deliveryPartner.isNotEmpty()) {
                val options = arrayOf("Call Delivery Partner", "Send SMS", "Cancel")
                AlertDialog.Builder(this)
                    .setTitle("Contact Delivery Partner")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> {
                                Toast.makeText(this, "Calling ${order.deliveryPartner}...", Toast.LENGTH_SHORT).show()
                                // TODO: Implement actual call functionality
                            }
                            1 -> {
                                Toast.makeText(this, "Sending SMS to ${order.deliveryPartner}...", Toast.LENGTH_SHORT).show()
                                // TODO: Implement SMS functionality
                            }
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun showMapView() {
        currentSelectedOrder?.let { order ->
            Toast.makeText(this, "Opening live map for ${order.orderNumber}...", Toast.LENGTH_SHORT).show()
            // TODO: Implement actual map integration
        }
    }

    private fun shareOrderDetails() {
        currentSelectedOrder?.let { order ->
            val shareText = """
                📦 Order Tracking Update
                
                Order: ${order.orderNumber}
                Status: ${order.status}
                Expected Delivery: ${order.expectedDelivery}
                Items: ${order.items}
                Amount: ₹${order.totalAmount}
                
                Track your order in HerComfortApp!
            """.trimIndent()
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(intent, "Share Order Details"))
        }
    }

    private fun openGoogleMaps() {
        try {
            // Use the current delivery location coordinates
            val latitude = deliveryLocation.latitude
            val longitude = deliveryLocation.longitude
            
            val gmmIntentUri = android.net.Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($deliveryLocationName)")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                // Fallback to web browser if Google Maps app is not installed
                val webIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/place/$latitude,$longitude"))
                startActivity(webIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open Google Maps", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showOrderDetailsDialog(order: Order) {
        val details = """
            📦 Order Details
            
            Order Number: ${order.orderNumber}
            Vendor: ${order.vendorName}
            Items: ${order.items}
            Total Amount: ₹${order.totalAmount}
            Status: ${order.status}
            Order Time: ${order.orderTime}
            Expected Delivery: ${order.expectedDelivery}
            ${if (order.deliveryPartner.isNotEmpty()) "Delivery Partner: ${order.deliveryPartner}" else ""}
            ${if (order.vehicleNumber.isNotEmpty()) "Vehicle Number: ${order.vehicleNumber}" else ""}
            ${if (order.customerPhone.isNotEmpty()) "Contact: ${order.customerPhone}" else ""}
        """.trimIndent()
        
        AlertDialog.Builder(this)
            .setTitle("Order Details")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .setNegativeButton("Share") { _, _ ->
                shareOrderDetails()
            }
            .show()
    }

    private fun navigateToOrderDetail(order: Order) {
        // TODO: Create OrderDetailActivity
        Toast.makeText(this, "Opening ${order.orderNumber}", Toast.LENGTH_SHORT).show()
        // startActivity(Intent(this, OrderDetailActivity::class.java).apply {
        //     putExtra("ORDER_ID", order.id)
        // })
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun openDeliveryMap() {
        val intent = Intent(this, DeliveryMapActivity::class.java)
        startActivity(intent)
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    enableMyLocation()
                } else {
                    Toast.makeText(this, "Location permission required for better tracking", Toast.LENGTH_SHORT).show()
                    // Still show the map with delivery location
                    deliveryMap.moveCamera(CameraUpdateFactory.newLatLngZoom(deliveryLocation, 15f))
                }
            }
        }
    }
}

// Enhanced Data class with more fields
data class Order(
    val id: String,
    val orderNumber: String,
    val items: String,
    val totalAmount: String,
    val status: String,
    val orderTime: String,
    val expectedDelivery: String,
    val imageUrl: String,
    val deliveryPartner: String = "",
    val vehicleNumber: String = "",
    val vendorName: String = "",
    val customerPhone: String = ""
) 