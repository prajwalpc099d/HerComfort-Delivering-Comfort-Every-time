package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityProductCatalogBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProductCatalogActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductCatalogBinding
    private val auth = Firebase.auth
    private val firebaseManager = FirebaseManager()

    private var products = listOf<Product>()
    private val categories = listOf("All", "Pads", "Tampons", "Cups", "Panties", "Accessories", "Medicine")
    private var currentCategory = "All"
    private var filteredProducts = mutableListOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityProductCatalogBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerViews()
        loadProducts()
        loadCartItemCount()
    }

    override fun onResume() {
        super.onResume()
        // Refresh cart badge when returning to the activity
        startCartRealTimeUpdates()
    }

    override fun onPause() {
        super.onPause()
        // Stop real-time updates when activity pauses
        stopCartRealTimeUpdates()
    }

    private var cartListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startCartRealTimeUpdates() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val db = FirebaseFirestore.getInstance()
            
            cartListener = db.collection("users")
                .document(userId)
                .collection("cart")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        // Handle error silently for cart badge
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        val itemCount = snapshot.documents.sumOf { doc ->
                            doc.getLong("quantity")?.toInt() ?: 0
                        }
                        
                        runOnUiThread {
                            if (itemCount > 0) {
                                binding.cartBadge.visibility = View.VISIBLE
                                binding.cartBadge.text = itemCount.toString()
                            } else {
                                binding.cartBadge.visibility = View.GONE
                            }
                        }
                    }
                }
        }
    }

    private fun stopCartRealTimeUpdates() {
        cartListener?.remove()
        cartListener = null
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Shop Products"
        binding.deliveryInfo.text = "🚚 10-minute delivery available"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.searchButton.setOnClickListener {
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchProducts(query)
            } else {
                filterByCategory(currentCategory)
            }
        }

        binding.cartButton.setOnClickListener {
            navigateToCart()
        }

        binding.searchEditText.setOnEditorActionListener { _, _, _ ->
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchProducts(query)
            }
            true
        }
    }

    private fun setupRecyclerViews() {
        // Setup categories recycler view
        val categoryAdapter = CategoryAdapter(categories) { category ->
            currentCategory = category
            filterByCategory(category)
        }
        binding.categoriesRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@ProductCatalogActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
        }

        // Setup products recycler view
        val productAdapter = ProductAdapter(filteredProducts) { product ->
            navigateToProductDetail(product)
        }
        binding.productsRecyclerView.apply {
            layoutManager = GridLayoutManager(this@ProductCatalogActivity, 2)
            adapter = productAdapter
        }
    }

    private fun loadProducts() {
        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                
                // Get all vendors first
                val vendorsSnapshot = db.collection("vendors").get().await()
                val allProducts = mutableListOf<Product>()
                
                // Load products from each vendor's subcollection
                for (vendorDoc in vendorsSnapshot.documents) {
                    val vendorId = vendorDoc.id
                    val vendorData = vendorDoc.data
                    val vendorName = vendorData?.get("name")?.toString() ?: "Unknown Vendor"
                    
                    try {
                        val productsSnapshot = db.collection("vendors").document(vendorId).collection("products").get().await()
                        
                        val vendorProducts = productsSnapshot.documents.mapNotNull { doc ->
                            val data = doc.data ?: return@mapNotNull null
                            Product(
                                id = doc.id,
                                name = data["name"]?.toString() ?: "",
                                description = data["description"]?.toString() ?: "",
                                price = data["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                                category = data["category"]?.toString() ?: "",
                                imageUrl = data["imageUrl"]?.toString() ?: "",
                                rating = data["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                                vendorId = vendorId,
                                vendorName = vendorName
                            )
                        }
                        allProducts.addAll(vendorProducts)
                    } catch (e: Exception) {
                        // Skip vendors with no products or access issues
                        Log.w("ProductCatalog", "Error loading products for vendor $vendorId: ${e.message}")
                    }
                }
                
                products = allProducts
                filteredProducts.clear()
                filteredProducts.addAll(products)
                binding.productsRecyclerView.adapter?.notifyDataSetChanged()
                
                if (products.isEmpty()) {
                    binding.noResultsText.visibility = View.VISIBLE
                    binding.noResultsText.text = "No products available"
                } else {
                    binding.noResultsText.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProductCatalogActivity, "Error loading products: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun searchProducts(query: String) {
        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val allProducts = mutableListOf<Product>()
                
                // Get all vendors first
                val vendorsSnapshot = db.collection("vendors").get().await()
                
                // Search products from each vendor's subcollection
                for (vendorDoc in vendorsSnapshot.documents) {
                    val vendorId = vendorDoc.id
                    val vendorData = vendorDoc.data
                    val vendorName = vendorData?.get("name")?.toString() ?: "Unknown Vendor"
                    
                    try {
                        val snapshot = db.collection("vendors").document(vendorId).collection("products")
                            .whereGreaterThanOrEqualTo("name", query)
                            .whereLessThanOrEqualTo("name", query + '\uf8ff')
                            .get().await()
                        
                        val searchResults = snapshot.documents.mapNotNull { doc ->
                            val data = doc.data ?: return@mapNotNull null
                            Product(
                                id = doc.id,
                                name = data["name"]?.toString() ?: "",
                                description = data["description"]?.toString() ?: "",
                                price = data["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                                category = data["category"]?.toString() ?: "",
                                imageUrl = data["imageUrl"]?.toString() ?: "",
                                rating = data["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                                vendorId = vendorId,
                                vendorName = vendorName
                            )
                        }
                        allProducts.addAll(searchResults)
                    } catch (e: Exception) {
                        // Skip vendors with access issues
                        Log.w("ProductCatalog", "Error searching products for vendor $vendorId: ${e.message}")
                    }
                }
                
                filteredProducts.clear()
                filteredProducts.addAll(allProducts)
                binding.productsRecyclerView.adapter?.notifyDataSetChanged()
                
                if (filteredProducts.isEmpty()) {
                    binding.noResultsText.visibility = View.VISIBLE
                    binding.noResultsText.text = "No products found for '$query'"
                } else {
                    binding.noResultsText.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProductCatalogActivity, "Error searching products: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun filterByCategory(category: String) {
        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                if (category == "All") {
                    filteredProducts.clear()
                    filteredProducts.addAll(products)
                } else {
                    val allProducts = mutableListOf<Product>()
                    
                    // Get all vendors first
                    val vendorsSnapshot = db.collection("vendors").get().await()
                    
                    // Filter products from each vendor's subcollection
                    for (vendorDoc in vendorsSnapshot.documents) {
                        val vendorId = vendorDoc.id
                        val vendorData = vendorDoc.data
                        val vendorName = vendorData?.get("name")?.toString() ?: "Unknown Vendor"
                        
                        try {
                            val snapshot = db.collection("vendors").document(vendorId).collection("products")
                                .whereEqualTo("category", category)
                                .get().await()
                            
                            val categoryProducts = snapshot.documents.mapNotNull { doc ->
                                val data = doc.data ?: return@mapNotNull null
                                Product(
                                    id = doc.id,
                                    name = data["name"]?.toString() ?: "",
                                    description = data["description"]?.toString() ?: "",
                                    price = data["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                                    category = data["category"]?.toString() ?: "",
                                    imageUrl = data["imageUrl"]?.toString() ?: "",
                                    rating = data["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                                    vendorId = vendorId,
                                    vendorName = vendorName
                                )
                            }
                            allProducts.addAll(categoryProducts)
                        } catch (e: Exception) {
                            // Skip vendors with access issues
                            Log.w("ProductCatalog", "Error filtering products for vendor $vendorId: ${e.message}")
                        }
                    }
                    
                    filteredProducts.clear()
                    filteredProducts.addAll(allProducts)
                }
                binding.productsRecyclerView.adapter?.notifyDataSetChanged()
                
                if (filteredProducts.isEmpty()) {
                    binding.noResultsText.visibility = View.VISIBLE
                    binding.noResultsText.text = "No products found in category '$category'"
                } else {
                    binding.noResultsText.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProductCatalogActivity, "Error filtering products: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToProductDetail(product: Product) {
        // TODO: Create ProductDetailActivity
        Toast.makeText(this, "Opening ${product.name}", Toast.LENGTH_SHORT).show()
        // startActivity(Intent(this, ProductDetailActivity::class.java).apply {
        //     putExtra("PRODUCT_ID", product.id)
        // })
    }

    private fun navigateToCart() {
        startActivity(Intent(this, CartActivity::class.java))
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun loadCartItemCount() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    val snapshot = db.collection("users")
                        .document(userId)
                        .collection("cart")
                        .get().await()
                    
                    val itemCount = snapshot.documents.sumOf { doc ->
                        doc.getLong("quantity")?.toInt() ?: 0
                    }
                    
                    runOnUiThread {
                        if (itemCount > 0) {
                            binding.cartBadge.visibility = View.VISIBLE
                            binding.cartBadge.text = itemCount.toString()
                        } else {
                            binding.cartBadge.visibility = View.GONE
                        }
                    }
                } catch (e: Exception) {
                    // Handle error silently
                    runOnUiThread {
                        binding.cartBadge.visibility = View.GONE
                    }
                }
            }
        }
    }
}

// Data classes
data class Product(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val category: String,
    val imageUrl: String,
    val rating: Float,
    val vendorId: String? = null,
    val vendorName: String? = null
) 