package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityCartBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private val auth = Firebase.auth
    private val firebaseManager = FirebaseManager()
    private val cartItems = mutableListOf<CartItem>()
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        // Start real-time updates immediately
        startRealTimeUpdates()
    }

    override fun onResume() {
        super.onResume()
        // Only start real-time updates if not already started
        if (cartListener == null) {
            startRealTimeUpdates()
        }
    }

    override fun onPause() {
        super.onPause()
        // Stop real-time updates when activity pauses
        stopRealTimeUpdates()
    }

    private var cartListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startRealTimeUpdates() {
        val userId = auth.currentUser?.uid
        if (userId != null && cartListener == null) { // Only start if not already listening
            val db = FirebaseFirestore.getInstance()
            
            cartListener = db.collection("users")
                .document(userId)
                .collection("cart")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@CartActivity, "Error listening for cart updates: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        lifecycleScope.launch {
                            try {
                                // Clear existing items to prevent duplicates
                                cartItems.clear()
                                
                                // Process each cart document
                                for (doc in snapshot.documents) {
                                    val data = doc.data ?: continue
                                    val productId = data["productId"]?.toString() ?: continue
                                    val quantity = data["quantity"]?.toString()?.toIntOrNull() ?: 1
                                    
                                    // Find product details across vendor subcollections
                                    val product = findProductById(productId)
                                    if (product != null) {
                                        // Check if item already exists to prevent duplicates
                                        val existingItem = cartItems.find { it.product.id == productId }
                                        if (existingItem == null) {
                                            cartItems.add(CartItem(product, quantity))
                                        }
                                    }
                                }
                                
                                updateCartSummary()
                                cartAdapter.notifyDataSetChanged()
                                
                                if (cartItems.isEmpty()) {
                                    binding.emptyCartLayout.visibility = View.VISIBLE
                                    binding.cartRecyclerView.visibility = View.GONE
                                    binding.checkoutButton.visibility = View.GONE
                                } else {
                                    binding.emptyCartLayout.visibility = View.GONE
                                    binding.cartRecyclerView.visibility = View.VISIBLE
                                    binding.checkoutButton.visibility = View.VISIBLE
                                }
                                
                            } catch (e: Exception) {
                                Toast.makeText(this@CartActivity, "Error processing cart updates: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
        }
    }

    private fun stopRealTimeUpdates() {
        cartListener?.remove()
        cartListener = null
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Shopping Cart"
        updateCartSummary()
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.continueShoppingButton.setOnClickListener {
            finish()
        }

        binding.checkoutButton.setOnClickListener {
            if (cartItems.isNotEmpty()) {
                navigateToCheckout()
            } else {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(cartItems) { cartItem, action ->
            when (action) {
                CartAction.INCREASE -> increaseQuantity(cartItem)
                CartAction.DECREASE -> decreaseQuantity(cartItem)
                CartAction.REMOVE -> removeItem(cartItem)
            }
        }
        
        binding.cartRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@CartActivity)
            adapter = cartAdapter
        }
    }

    private suspend fun findProductById(productId: String): Product? {
        val db = FirebaseFirestore.getInstance()
        
        // Get all vendors first
        val vendorsSnapshot = db.collection("vendors").get().await()
        
        // Search for the product in each vendor's subcollection
        for (vendorDoc in vendorsSnapshot.documents) {
            val vendorId = vendorDoc.id
            val vendorData = vendorDoc.data
            val vendorName = vendorData?.get("name")?.toString() ?: "Unknown Vendor"
            
            try {
                val productDoc = db.collection("vendors").document(vendorId).collection("products").document(productId).get().await()
                if (productDoc.exists()) {
                    val productData = productDoc.data ?: return null
                    return Product(
                        id = productId,
                        name = productData["name"]?.toString() ?: "",
                        description = productData["description"]?.toString() ?: "",
                        price = productData["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                        category = productData["category"]?.toString() ?: "",
                        imageUrl = productData["imageUrl"]?.toString() ?: "",
                        rating = productData["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                        vendorId = vendorId,
                        vendorName = vendorName
                    )
                }
            } catch (e: Exception) {
                // Continue searching in other vendors
                continue
            }
        }
        return null
    }

    private fun loadCartItems() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    val snapshot = db.collection("users")
                        .document(userId)
                        .collection("cart")
                        .get().await()
                    
                    cartItems.clear()
                    for (doc in snapshot.documents) {
                        val data = doc.data ?: continue
                        val productId = data["productId"]?.toString() ?: continue
                        val quantity = data["quantity"]?.toString()?.toIntOrNull() ?: 1
                        
                        // Find product details across vendor subcollections
                        val product = findProductById(productId)
                        if (product != null) {
                            cartItems.add(CartItem(product, quantity))
                        }
                    }
                    updateCartSummary()
                    cartAdapter.notifyDataSetChanged()
                    if (cartItems.isEmpty()) {
                        binding.emptyCartLayout.visibility = View.VISIBLE
                        binding.cartRecyclerView.visibility = View.GONE
                        binding.checkoutButton.visibility = View.GONE
                    } else {
                        binding.emptyCartLayout.visibility = View.GONE
                        binding.cartRecyclerView.visibility = View.VISIBLE
                        binding.checkoutButton.visibility = View.VISIBLE
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@CartActivity, "Error loading cart: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun increaseQuantity(cartItem: CartItem) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    val newQuantity = cartItem.quantity + 1
                    db.collection("users")
                        .document(userId)
                        .collection("cart")
                        .document(cartItem.product.id)
                        .update("quantity", newQuantity).await()
                    cartItem.quantity++
                    updateCartSummary()
                    cartAdapter.notifyDataSetChanged()
                } catch (e: Exception) {
                    Toast.makeText(this@CartActivity, "Error updating quantity: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun decreaseQuantity(cartItem: CartItem) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    if (cartItem.quantity > 1) {
                        val newQuantity = cartItem.quantity - 1
                        db.collection("users")
                            .document(userId)
                            .collection("cart")
                            .document(cartItem.product.id)
                            .update("quantity", newQuantity).await()
                        cartItem.quantity--
                        updateCartSummary()
                        cartAdapter.notifyDataSetChanged()
                    } else {
                        removeItem(cartItem)
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@CartActivity, "Error updating quantity: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun removeItem(cartItem: CartItem) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    db.collection("users")
                        .document(userId)
                        .collection("cart")
                        .document(cartItem.product.id)
                        .delete().await()
                    cartItems.remove(cartItem)
                    updateCartSummary()
                    cartAdapter.notifyDataSetChanged()
                    if (cartItems.isEmpty()) {
                        binding.emptyCartLayout.visibility = View.VISIBLE
                        binding.cartRecyclerView.visibility = View.GONE
                        binding.checkoutButton.visibility = View.GONE
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@CartActivity, "Error removing item: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateCartSummary() {
        val totalItems = cartItems.sumOf { it.quantity }
        val subtotal = cartItems.sumOf { it.product.price * it.quantity }
        val deliveryFee = if (subtotal > 0) 20.0 else 0.0
        val total = subtotal + deliveryFee

        binding.itemCountText.text = "$totalItems items"
        binding.subtotalText.text = "₹${String.format("%.2f", subtotal)}"
        binding.deliveryFeeText.text = "₹${String.format("%.2f", deliveryFee)}"
        binding.totalText.text = "₹${String.format("%.2f", total)}"
        
        binding.checkoutButton.text = "Proceed to Checkout - ₹${total.toInt()}"
    }

    private fun navigateToCheckout() {
        startActivity(Intent(this, CheckoutActivity::class.java))
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}

// Data classes
data class CartItem(
    val product: Product,
    var quantity: Int
)

enum class CartAction {
    INCREASE, DECREASE, REMOVE
} 