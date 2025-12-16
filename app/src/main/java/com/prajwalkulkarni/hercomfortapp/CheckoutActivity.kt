package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityCheckoutBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.cancelChildren
import java.util.*

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private val auth = Firebase.auth
    private val firebaseManager = FirebaseManager()

    // Will be calculated from actual cart data
    private var orderTotal = 0.0
    private var deliveryFee = 0.0
    private var subtotal = 0.0
    
    // Selected address and payment method
    private var selectedAddress: Address? = null
    private var selectedPaymentMethod: PaymentMethod? = null

    // Checkout items
    private val checkoutItems = mutableListOf<CheckoutItem>()
    private var checkoutItemAdapter: CheckoutItemAdapter? = null

    companion object {
        private const val REQUEST_ADDRESS = 1001
        private const val REQUEST_PAYMENT = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize with default values to prevent UI blocking
        initializeDefaultValues()
        
        setupUI()
        setupRecyclerView()
        setupClickListeners()
        
        // Load data in background
        loadCheckoutData()
    }

    private fun initializeDefaultValues() {
        // Set default values immediately to prevent UI freezing
        binding.subtotalText.text = "₹0.00"
        binding.deliveryFeeText.text = "₹0.00"
        binding.totalText.text = "₹0.00"
        binding.payButton.text = "Place order"
    }

    private fun loadCheckoutData() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                loadUserData()
                calculateCartTotal()
                loadCheckoutItems()
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@CheckoutActivity, "Error loading checkout data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up any resources
        checkoutItemAdapter = null
    }

    override fun onPause() {
        super.onPause()
        // Cancel any ongoing operations if activity is paused
        lifecycleScope.coroutineContext.cancelChildren()
    }

    override fun onResume() {
        super.onResume()
        // Refresh data if needed
        if (checkoutItems.isEmpty()) {
            loadCheckoutData()
        }
    }

    private var orderListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var currentOrderId: String? = null

    private fun startRealTimeUpdates() {
        // Only start listener if we have a current order
        currentOrderId?.let { orderId ->
            val db = FirebaseFirestore.getInstance()
            
            orderListener = db.collection("orders")
                .document(orderId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@CheckoutActivity, "Error listening for order updates: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null && snapshot.exists()) {
                        val data = snapshot.data
                        val status = data?.get("status")?.toString() ?: ""
                        
                        runOnUiThread {
                            updateOrderStatus(status)
                        }
                    }
                }
        }
    }

    private fun stopRealTimeUpdates() {
        orderListener?.remove()
        orderListener = null
    }

    private fun updateOrderStatus(status: String) {
        when (status.lowercase()) {
            "confirmed" -> {
                binding.payButton.text = "Order Confirmed"
                binding.payButton.isEnabled = false
                Toast.makeText(this, "Order confirmed successfully!", Toast.LENGTH_SHORT).show()
            }
            "processing" -> {
                binding.payButton.text = "Processing Order..."
                binding.payButton.isEnabled = false
            }
            "cancelled" -> {
                binding.payButton.text = "Order Cancelled"
                binding.payButton.isEnabled = false
                Toast.makeText(this, "Order was cancelled", Toast.LENGTH_SHORT).show()
            }
            "completed" -> {
                binding.payButton.text = "Order Completed"
                binding.payButton.isEnabled = false
                Toast.makeText(this, "Order completed successfully!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Checkout"
        
        // Initial values - will be updated after calculation
        binding.subtotalText.text = "₹${String.format("%.2f", subtotal)}"
        binding.deliveryFeeText.text = "₹${String.format("%.2f", deliveryFee)}"
        binding.totalText.text = "₹${String.format("%.2f", orderTotal)}"
        binding.payButton.text = "Place order"
    }

    private fun setupRecyclerView() {
        checkoutItemAdapter = CheckoutItemAdapter(checkoutItems)
        binding.itemsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@CheckoutActivity)
            adapter = checkoutItemAdapter
        }
    }

    private fun loadCheckoutItems() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val cartSnapshot = db.collection("users")
                    .document(userId)
                    .collection("cart")
                    .get().await()

                checkoutItems.clear()
                
                for (doc in cartSnapshot.documents) {
                    val data = doc.data ?: continue
                    val productId = doc.id
                    val quantity = data["quantity"]?.toString()?.toIntOrNull() ?: 1
                    val productName = data["productName"]?.toString() ?: "Product"
                    val productPrice = data["productPrice"]?.toString()?.toDoubleOrNull() ?: 0.0
                    var imageUrl = data["imageUrl"]?.toString() ?: ""
                    val vendorId = data["vendorId"]?.toString() ?: ""
                    
                    // Fallback: Fetch image from vendor's product collection if not in cart
                    if (imageUrl.isEmpty() && vendorId.isNotEmpty()) {
                        try {
                            val productDoc = db.collection("vendors")
                                .document(vendorId)
                                .collection("products")
                                .document(productId)
                                .get().await()
                            
                            if (productDoc.exists()) {
                                imageUrl = productDoc.data?.get("imageUrl")?.toString() ?: ""
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("CheckoutActivity", "Error fetching product image for $productId", e)
                        }
                    }
                    
                    checkoutItems.add(CheckoutItem(
                        productId = productId,
                        productName = productName,
                        productDescription = "Sanitary Pads",
                        productPrice = productPrice,
                        quantity = quantity,
                        imageUrl = imageUrl
                    ))
                }

                runOnUiThread {
                    checkoutItemAdapter?.notifyDataSetChanged()
                }

            } catch (e: Exception) {
                android.util.Log.e("CheckoutActivity", "Error loading checkout items", e)
            }
        }
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.shippingRow.setOnClickListener {
            startActivityForResult(Intent(this, AddressActivity::class.java), REQUEST_ADDRESS)
        }

        binding.paymentRow.setOnClickListener {
            startActivityForResult(Intent(this, PaymentMethodActivity::class.java), REQUEST_PAYMENT)
        }

        binding.payButton.setOnClickListener {
            if (validateCheckout()) {
                processPayment()
            }
        }
    }

    private fun validateCheckout(): Boolean {
        if (selectedAddress == null) {
            Toast.makeText(this, "Please select a delivery address", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (selectedPaymentMethod == null) {
            Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (orderTotal <= 0) {
            Toast.makeText(this, "Cart is empty", Toast.LENGTH_SHORT).show()
            return false
        }
        
        return true
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (resultCode == RESULT_OK && data != null) {
            when (requestCode) {
                REQUEST_ADDRESS -> {
                    selectedAddress = data.getParcelableExtra("SELECTED_ADDRESS")
                    updateAddressDisplay()
                }
                REQUEST_PAYMENT -> {
                    selectedPaymentMethod = data.getParcelableExtra("SELECTED_PAYMENT")
                    updatePaymentDisplay()
                }
            }
        }
    }

    private fun updateAddressDisplay() {
        selectedAddress?.let { address ->
            binding.shippingText.text = "${address.name} - ${address.getFullAddress()}"
        }
    }

    private fun updatePaymentDisplay() {
        selectedPaymentMethod?.let { payment ->
            binding.paymentText.text = payment.getDisplayText()
        }
    }

    private fun loadUserData() {
        // Load user's saved addresses and payment methods
        lifecycleScope.launch {
            try {
                val userId = auth.currentUser?.uid
                if (userId == null) return@launch

                val db = FirebaseFirestore.getInstance()
                
                // Load default address
                val addressSnapshot = db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .whereEqualTo("isDefault", true)
                    .limit(1)
                    .get().await()

                if (!addressSnapshot.isEmpty) {
                    val addressDoc = addressSnapshot.documents[0]
                    val addressData = addressDoc.data
                    selectedAddress = Address(
                        id = addressDoc.id,
                        name = addressData?.get("name")?.toString() ?: "",
                        phone = addressData?.get("phone")?.toString() ?: "",
                        address = addressData?.get("address")?.toString() ?: "",
                        city = addressData?.get("city")?.toString() ?: "",
                        state = addressData?.get("state")?.toString() ?: "",
                        pincode = addressData?.get("pincode")?.toString() ?: "",
                        isDefault = true
                    )
                    updateAddressDisplay()
                } else {
                    // Set default address
                    binding.shippingText.text = "Add shipping address"
                }

                // Load default payment method
                val paymentSnapshot = db.collection("users")
                    .document(userId)
                    .collection("payment_methods")
                    .whereEqualTo("isDefault", true)
                    .limit(1)
                    .get().await()

                if (!paymentSnapshot.isEmpty) {
                    val paymentDoc = paymentSnapshot.documents[0]
                    val paymentData = paymentDoc.data
                    selectedPaymentMethod = PaymentMethod(
                        id = paymentDoc.id,
                        type = paymentData?.get("type")?.toString() ?: "",
                        number = paymentData?.get("number")?.toString() ?: "",
                        name = paymentData?.get("name")?.toString() ?: "",
                        isDefault = true
                    )
                    updatePaymentDisplay()
                } else {
                    // Set default payment method
                    binding.paymentText.text = "Visa *1234"
                }

            } catch (e: Exception) {
                // Set default values if loading fails
                binding.shippingText.text = "Add shipping address"
                binding.paymentText.text = "Visa *1234"
            }
        }
    }

    private fun calculateCartTotal() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val db = FirebaseFirestore.getInstance()
                val cartSnapshot = db.collection("users")
                    .document(userId)
                    .collection("cart")
                    .get().await()

                var calculatedSubtotal = 0.0
                val cartItems = mutableListOf<String>()

                for (doc in cartSnapshot.documents) {
                    val data = doc.data ?: continue
                    val quantity = data["quantity"]?.toString()?.toIntOrNull() ?: 1
                    val productPrice = data["productPrice"]?.toString()?.toDoubleOrNull() ?: 0.0
                    val productName = data["productName"]?.toString() ?: "Product"

                    val itemTotal = productPrice * quantity
                    calculatedSubtotal += itemTotal
                    cartItems.add("$productName x$quantity")
                }

                // Calculate fees
                subtotal = calculatedSubtotal
                deliveryFee = if (subtotal > 0) 20.0 else 0.0
                orderTotal = subtotal + deliveryFee

                // Update UI on main thread efficiently
                runOnUiThread {
                    binding.subtotalText.text = "₹${String.format("%.2f", subtotal)}"
                    binding.deliveryFeeText.text = "₹${String.format("%.2f", deliveryFee)}"
                    binding.totalText.text = "₹${String.format("%.2f", orderTotal)}"
                    binding.payButton.text = "Place order"
                }

                // Debug logging
                android.util.Log.d("CheckoutActivity", "Cart calculation - Subtotal: ₹$subtotal, Delivery: ₹$deliveryFee, Total: ₹$orderTotal")
                android.util.Log.d("CheckoutActivity", "Cart items: $cartItems")

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@CheckoutActivity, "Error loading cart: ${e.message}", Toast.LENGTH_SHORT).show()
                }
                android.util.Log.e("CheckoutActivity", "Error calculating cart total", e)
            }
        }
    }

    private fun processPayment() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading state immediately
        binding.payButton.text = "Processing..."
        binding.payButton.isEnabled = false
        
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val db = FirebaseFirestore.getInstance()
                
                // Get cart items first
                val cartSnapshot = db.collection("users")
                    .document(userId)
                    .collection("cart")
                    .get().await()
                
                val cartItems = mutableListOf<String>()
                val vendorIds = mutableSetOf<String>()
                val vendorNames = mutableSetOf<String>()
                
                for (doc in cartSnapshot.documents) {
                    val data = doc.data ?: continue
                    val productId = doc.id
                    val quantity = data["quantity"]?.toString()?.toIntOrNull() ?: 1
                    val productName = data["productName"]?.toString() ?: "Product $productId"
                    val vendorId = data["vendorId"]?.toString() ?: ""
                    val vendorName = data["vendorName"]?.toString() ?: "Unknown Vendor"
                    
                    cartItems.add("$productName x$quantity")
                    if (vendorId.isNotEmpty()) {
                        vendorIds.add(vendorId)
                        if (vendorName.isNotEmpty()) {
                            vendorNames.add(vendorName)
                        }
                    }
                }
                
                val itemsString = if (cartItems.isNotEmpty()) cartItems.joinToString(", ") else "Products from cart"
                val vendorId = vendorIds.firstOrNull() ?: ""
                val vendorName = vendorNames.firstOrNull() ?: "Unknown Vendor"
                
                // Get user profile data for customer information
                val userProfile = db.collection("users").document(userId).get().await()
                val personalInfo = userProfile.data?.get("personalInfo") as? Map<String, Any>
                val customerName = personalInfo?.get("fullName")?.toString() ?: "Customer"
                val customerPhone = personalInfo?.get("phone")?.toString() ?: auth.currentUser?.phoneNumber ?: ""
                
                // Debug: Log the vendor information
                android.util.Log.d("CheckoutActivity", "Creating order with vendorId: $vendorId, vendorName: $vendorName")
                android.util.Log.d("CheckoutActivity", "Cart items: $cartItems")
                android.util.Log.d("CheckoutActivity", "All vendor IDs found: $vendorIds")
                android.util.Log.d("CheckoutActivity", "Customer info - Name: $customerName, Phone: $customerPhone")
                
                // Create order in Firestore
                val orderData = mapOf(
                    "userId" to userId,
                    "orderNumber" to "HC${System.currentTimeMillis()}", // Generate order number
                    "items" to itemsString,
                    "orderDate" to java.util.Date(),
                    "status" to "Confirmed",
                    "totalAmount" to orderTotal.toString(),
                    "deliveryFee" to deliveryFee.toString(),
                    "subtotal" to subtotal.toString(),
                    "deliveryAddress" to (selectedAddress?.getFullAddress() ?: binding.shippingText.text.toString()),
                    "paymentMethod" to (selectedPaymentMethod?.getDisplayText() ?: binding.paymentText.text.toString()),
                    "expectedDelivery" to "10 minutes", // Changed from estimatedDelivery
                    "imageUrl" to "", // Placeholder for order image
                    "deliveryPartner" to "", // Will be assigned later
                    "vehicleNumber" to "", // Will be assigned later
                    "vendorId" to vendorId, // Add vendor ID for vendor app
                    "vendorName" to vendorName, // Add vendor name for vendor app
                    "customerName" to customerName, // Get from user profile
                    "customerPhone" to customerPhone, // Get from user profile
                    "customerAddress" to (selectedAddress?.getFullAddress() ?: binding.shippingText.text.toString())
                )
                
                // Debug: Log the order data
                android.util.Log.d("CheckoutActivity", "Order data: $orderData")
                
                val orderRef = db.collection("orders").add(orderData).await()
                
                // Create vendor notification for real-time alert (in background)
                if (vendorId.isNotEmpty()) {
                    try {
                        val notificationData = mapOf(
                            "type" to "new_order",
                            "orderId" to orderRef.id,
                            "orderNumber" to orderData["orderNumber"],
                            "customerName" to customerName,
                            "totalAmount" to orderTotal.toString(),
                            "items" to itemsString,
                            "timestamp" to java.util.Date(),
                            "isRead" to false,
                            "message" to "New order received from $customerName - ₹${orderTotal.toString()}"
                        )
                        
                        // Add notification to vendor's notifications collection
                        db.collection("vendors")
                            .document(vendorId)
                            .collection("notifications")
                            .add(notificationData)
                            .await()
                        
                        // Also update vendor's order count for real-time dashboard
                        db.collection("vendors")
                            .document(vendorId)
                            .update("pendingOrders", com.google.firebase.firestore.FieldValue.increment(1))
                            .await()
                    } catch (e: Exception) {
                        // Log but don't fail the order if notification fails
                        android.util.Log.e("CheckoutActivity", "Error creating vendor notification", e)
                    }
                }
                
                // Debug: Log the created order ID
                android.util.Log.d("CheckoutActivity", "Created order with ID: ${orderRef.id}")
                
                // Clear cart after successful order (in background)
                try {
                    for (doc in cartSnapshot.documents) {
                        doc.reference.delete().await()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CheckoutActivity", "Error clearing cart", e)
                }
                
                // Payment successful - navigate on main thread
                runOnUiThread {
                    navigateToOrderConfirmation(orderRef.id, orderTotal)
                }
                
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@CheckoutActivity, "Error processing payment: ${e.message}", Toast.LENGTH_SHORT).show()
                    binding.payButton.text = "Pay ₹${orderTotal.toInt()}"
                    binding.payButton.isEnabled = true
                }
            }
        }
    }

    private fun navigateToOrderConfirmation(orderId: String, total: Double) {
        startActivity(Intent(this, OrderConfirmationActivity::class.java).apply {
            putExtra("ORDER_ID", orderId)
            putExtra("ORDER_TOTAL", total)
        })
        finish()
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
} 