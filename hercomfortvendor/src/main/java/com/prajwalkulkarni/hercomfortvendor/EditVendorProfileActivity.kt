package com.prajwalkulkarni.hercomfortvendor

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditVendorProfileActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    private lateinit var nameEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var addressEditText: EditText
    private lateinit var categoryEditText: EditText
    private lateinit var descriptionEditText: EditText
    private lateinit var saveButton: Button
    private lateinit var progressBar: ProgressBar
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_vendor_profile)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        setupClickListeners()
        loadVendorData()
    }
    
    private fun setupViews() {
        nameEditText = findViewById(R.id.nameEditText)
        emailEditText = findViewById(R.id.emailEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        addressEditText = findViewById(R.id.addressEditText)
        categoryEditText = findViewById(R.id.categoryEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        saveButton = findViewById(R.id.saveButton)
        progressBar = findViewById(R.id.progressBar)
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
    
    private fun setupClickListeners() {
        saveButton.setOnClickListener {
            val name = nameEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val phone = phoneEditText.text.toString().trim()
            val address = addressEditText.text.toString().trim()
            val category = categoryEditText.text.toString().trim()
            val description = descriptionEditText.text.toString().trim()
            
            if (validateInputs(name, email, phone, address, category)) {
                updateVendorProfile(name, email, phone, address, category, description)
            }
        }
    }
    
    private fun loadVendorData() {
        showLoading(true)
        
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("vendors").document(vendorId).get()
                .addOnSuccessListener { document ->
                    showLoading(false)
                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: ""
                        val email = document.getString("email") ?: ""
                        val phone = document.getString("phone") ?: ""
                        val address = document.getString("address") ?: ""
                        val category = document.getString("category") ?: ""
                        val description = document.getString("description") ?: ""
                        
                        nameEditText.setText(name)
                        emailEditText.setText(email)
                        phoneEditText.setText(phone)
                        addressEditText.setText(address)
                        categoryEditText.setText(category)
                        descriptionEditText.setText(description)
                    }
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    Toast.makeText(this, "Error loading profile: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
    
    private fun validateInputs(
        name: String,
        email: String,
        phone: String,
        address: String,
        category: String
    ): Boolean {
        if (name.isEmpty()) {
            nameEditText.error = "Business name is required"
            return false
        }
        
        if (email.isEmpty()) {
            emailEditText.error = "Email is required"
            return false
        }
        
        if (phone.isEmpty()) {
            phoneEditText.error = "Phone number is required"
            return false
        }
        
        if (address.isEmpty()) {
            addressEditText.error = "Address is required"
            return false
        }
        
        if (category.isEmpty()) {
            categoryEditText.error = "Category is required"
            return false
        }
        
        return true
    }
    
    private fun updateVendorProfile(
        name: String,
        email: String,
        phone: String,
        address: String,
        category: String,
        description: String
    ) {
        showLoading(true)
        
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            val updates = hashMapOf<String, Any>(
                "name" to name,
                "email" to email,
                "phone" to phone,
                "address" to address,
                "category" to category,
                "description" to description,
                "updatedAt" to System.currentTimeMillis()
            )
            
            db.collection("vendors").document(vendorId)
                .update(updates)
                .addOnSuccessListener {
                    showLoading(false)
                    Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { exception ->
                    showLoading(false)
                    Toast.makeText(this, "Error updating profile: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        saveButton.isEnabled = !show
    }
} 