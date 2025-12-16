package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ProductManagementActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyText: LinearLayout
    private lateinit var addProductButton: Button
    private lateinit var productAdapter: ProductAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_management)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        setupRecyclerView()
        loadProducts()
    }
    
    private fun setupViews() {
        recyclerView = findViewById(R.id.productsRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyText = findViewById(R.id.emptyText)
        addProductButton = findViewById(R.id.addProductButton)
        
        addProductButton.setOnClickListener {
            startActivity(Intent(this, AddProductActivity::class.java))
        }
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
    
    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(
            onProductClick = { product ->
                // Open edit product activity
                val intent = Intent(this, EditProductActivity::class.java)
                intent.putExtra("productId", product.id)
                startActivity(intent)
            },
            onDeleteClick = { product ->
                deleteProduct(product.id)
            }
        )
        
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = productAdapter
    }
    
    private fun loadProducts() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            showLoading(true)
            
            db.collection("vendors").document(vendorId).collection("products")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { documents ->
                    showLoading(false)
                    
                    val products = documents.mapNotNull { doc ->
                        doc.toObject(Product::class.java)?.apply {
                            id = doc.id
                        }
                    }
                    
                    if (products.isEmpty()) {
                        showEmptyState(true)
                    } else {
                        showEmptyState(false)
                        productAdapter.submitList(products)
                    }
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    showEmptyState(true)
                }
        }
    }
    
    private fun deleteProduct(productId: String) {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("vendors").document(vendorId).collection("products").document(productId).delete()
                .addOnSuccessListener {
                    loadProducts() // Reload the list
                }
                .addOnFailureListener { exception ->
                    // Handle error
                }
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

    private var productsListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startRealTimeUpdates() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            val db = FirebaseFirestore.getInstance()
            
            productsListener = db.collection("vendors")
                .document(vendorId)
                .collection("products")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this@ProductManagementActivity, "Error listening for products: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        lifecycleScope.launch {
                            try {
                                val updatedProducts = snapshot.documents.mapNotNull { doc ->
                                    val data = doc.data ?: return@mapNotNull null
                                    
                                    Product(
                                        id = doc.id,
                                        name = data["name"]?.toString() ?: "",
                                        description = data["description"]?.toString() ?: "",
                                        price = data["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                                        category = data["category"]?.toString() ?: "",
                                        imageUrl = data["imageUrl"]?.toString() ?: "",
                                        rating = data["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                                        stock = data["stock"]?.toString()?.toIntOrNull() ?: 0,
                                        vendorId = vendorId,
                                        vendorName = "Your Store"
                                    )
                                }
                                
                                // Assuming 'products' is a mutable list that holds the current product list
                                // This part of the original code was not provided, so I'm adding a placeholder
                                // For the purpose of this edit, I'll assume 'products' is a global or accessible list.
                                // In a real scenario, this would need to be managed differently.
                                // For now, I'll just update the adapter's list.
                                productAdapter.submitList(updatedProducts)
                                
                                // Update UI
                                // Assuming updateProductsCount() and applyCurrentFilter() are defined elsewhere
                                // or will be added in a subsequent edit.
                                // For now, I'll just call productAdapter.notifyDataSetChanged()
                                runOnUiThread {
                                    productAdapter.notifyDataSetChanged()
                                }
                                
                            } catch (e: Exception) {
                                Toast.makeText(this@ProductManagementActivity, "Error processing products: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
        }
    }

    private fun stopRealTimeUpdates() {
        productsListener?.remove()
        productsListener = null
    }
}

data class Product(
    var id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val imageUrl: String = "",
    val rating: Float = 0f, // Added missing field
    val vendorId: String = "",
    val vendorName: String = "", // Added missing field
    val stock: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) 