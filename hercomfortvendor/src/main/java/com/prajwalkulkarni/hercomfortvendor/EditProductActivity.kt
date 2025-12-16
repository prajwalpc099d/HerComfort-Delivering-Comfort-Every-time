package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class EditProductActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    
    private lateinit var productImage: ImageView
    private lateinit var nameEditText: EditText
    private lateinit var descriptionEditText: EditText
    private lateinit var priceEditText: EditText
    private lateinit var stockEditText: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var updateProductButton: Button
    private lateinit var progressBar: ProgressBar
    
    private var productId: String = ""
    private var selectedImageUri: Uri? = null
    private val PICK_IMAGE_REQUEST = 1
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_product)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
        
        productId = intent.getStringExtra("productId") ?: ""
        if (productId.isEmpty()) {
            Toast.makeText(this, "Product ID not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        setupViews()
        setupClickListeners()
        loadProductData()
    }
    
    private fun setupViews() {
        productImage = findViewById(R.id.productImage)
        nameEditText = findViewById(R.id.nameEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        priceEditText = findViewById(R.id.priceEditText)
        stockEditText = findViewById(R.id.stockEditText)
        categorySpinner = findViewById(R.id.categorySpinner)
        updateProductButton = findViewById(R.id.updateProductButton)
        progressBar = findViewById(R.id.progressBar)
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
    
    private fun setupClickListeners() {
        productImage.setOnClickListener {
            openImagePicker()
        }
        
        updateProductButton.setOnClickListener {
            val name = nameEditText.text.toString().trim()
            val description = descriptionEditText.text.toString().trim()
            val priceText = priceEditText.text.toString().trim()
            val stockText = stockEditText.text.toString().trim()
            val category = categorySpinner.selectedItem.toString()
            
            if (validateInputs(name, description, priceText, stockText)) {
                val price = priceText.toDouble()
                val stock = stockText.toInt()
                updateProduct(name, description, price, stock, category)
            }
        }
    }
    
    private fun loadProductData() {
        showLoading(true)
        
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("vendors").document(vendorId).collection("products").document(productId).get()
                .addOnSuccessListener { document ->
                    showLoading(false)
                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: ""
                        val description = document.getString("description") ?: ""
                        val price = document.getDouble("price") ?: 0.0
                        val stock = document.getLong("stock")?.toInt() ?: 0
                        val category = document.getString("category") ?: ""
                        val imageUrl = document.getString("imageUrl") ?: ""
                        
                        nameEditText.setText(name)
                        descriptionEditText.setText(description)
                        priceEditText.setText(price.toString())
                        stockEditText.setText(stock.toString())
                        
                        // Set category spinner
                        val categories = resources.getStringArray(R.array.product_categories)
                        val categoryIndex = categories.indexOf(category)
                        if (categoryIndex >= 0) {
                            categorySpinner.setSelection(categoryIndex)
                        }
                        
                        // Load product image
                        if (imageUrl.isNotEmpty()) {
                            Glide.with(this)
                                .load(imageUrl)
                                .placeholder(R.drawable.ic_products)
                                .into(productImage)
                        }
                    }
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    Toast.makeText(this, "Error loading product: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
    
    private fun validateInputs(
        name: String,
        description: String,
        priceText: String,
        stockText: String
    ): Boolean {
        if (name.isEmpty()) {
            nameEditText.error = "Product name is required"
            return false
        }
        
        if (description.isEmpty()) {
            descriptionEditText.error = "Product description is required"
            return false
        }
        
        if (priceText.isEmpty()) {
            priceEditText.error = "Price is required"
            return false
        }
        
        try {
            val price = priceText.toDouble()
            if (price <= 0) {
                priceEditText.error = "Price must be greater than 0"
                return false
            }
        } catch (e: NumberFormatException) {
            priceEditText.error = "Invalid price format"
            return false
        }
        
        if (stockText.isEmpty()) {
            stockEditText.error = "Stock quantity is required"
            return false
        }
        
        try {
            val stock = stockText.toInt()
            if (stock < 0) {
                stockEditText.error = "Stock cannot be negative"
                return false
            }
        } catch (e: NumberFormatException) {
            stockEditText.error = "Invalid stock format"
            return false
        }
        
        return true
    }
    
    private fun openImagePicker() {
        val intent = Intent()
        intent.type = "image/*"
        intent.action = Intent.ACTION_GET_CONTENT
        startActivityForResult(Intent.createChooser(intent, "Select Product Image"), PICK_IMAGE_REQUEST)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.data != null) {
            selectedImageUri = data.data
            productImage.setImageURI(selectedImageUri)
        }
    }
    
    private fun updateProduct(
        name: String,
        description: String,
        price: Double,
        stock: Int,
        category: String
    ) {
        showLoading(true)
        
        if (selectedImageUri != null) {
            // Upload new image first
            uploadImageAndUpdateProduct(name, description, price, stock, category)
        } else {
            // Update product without changing image
            updateProductInFirestore(name, description, price, stock, category, null)
        }
    }
    
    private fun uploadImageAndUpdateProduct(
        name: String,
        description: String,
        price: Double,
        stock: Int,
        category: String
    ) {
        val imageRef = storage.reference.child("vendors/${auth.currentUser?.uid}/products/${System.currentTimeMillis()}.jpg")
        
        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener { taskSnapshot ->
                imageRef.downloadUrl.addOnSuccessListener { uri ->
                    updateProductInFirestore(name, description, price, stock, category, uri.toString())
                }
            }
            .addOnFailureListener { exception ->
                showLoading(false)
                Toast.makeText(this, "Image upload failed: ${exception.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun updateProductInFirestore(
        name: String,
        description: String,
        price: Double,
        stock: Int,
        category: String,
        imageUrl: String?
    ) {
        val updates = hashMapOf<String, Any>(
            "name" to name,
            "description" to description,
            "price" to price,
            "stock" to stock,
            "category" to category,
            "updatedAt" to System.currentTimeMillis()
        )
        
        if (imageUrl != null) {
            updates["imageUrl"] = imageUrl
        }
        
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("vendors").document(vendorId).collection("products").document(productId)
                .update(updates)
                .addOnSuccessListener {
                    showLoading(false)
                    Toast.makeText(this, "Product updated successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    Toast.makeText(this, "Error updating product: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        updateProductButton.isEnabled = !show
    }
} 