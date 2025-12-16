package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class VendorRegisterActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    private lateinit var nameEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var addressEditText: EditText
    private lateinit var categoryEditText: EditText
    private lateinit var descriptionEditText: EditText
    private lateinit var registerButton: Button
    private lateinit var progressBar: ProgressBar
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vendor_register)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        setupClickListeners()
    }
    
    private fun setupViews() {
        nameEditText = findViewById(R.id.nameEditText)
        emailEditText = findViewById(R.id.emailEditText)
        passwordEditText = findViewById(R.id.passwordEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        addressEditText = findViewById(R.id.addressEditText)
        categoryEditText = findViewById(R.id.categoryEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        registerButton = findViewById(R.id.registerButton)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupClickListeners() {
        registerButton.setOnClickListener {
            val name = nameEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()
            val phone = phoneEditText.text.toString().trim()
            val address = addressEditText.text.toString().trim()
            val category = categoryEditText.text.toString().trim()
            val description = descriptionEditText.text.toString().trim()
            
            if (validateInputs(name, email, password, phone, address, category)) {
                registerVendor(name, email, password, phone, address, category, description)
            }
        }
        
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
    
    private fun validateInputs(
        name: String,
        email: String,
        password: String,
        phone: String,
        address: String,
        category: String
    ): Boolean {
        if (name.isEmpty()) {
            nameEditText.error = "Name is required"
            return false
        }
        
        if (email.isEmpty()) {
            emailEditText.error = "Email is required"
            return false
        }
        
        if (password.isEmpty()) {
            passwordEditText.error = "Password is required"
            return false
        }
        
        if (password.length < 6) {
            passwordEditText.error = "Password must be at least 6 characters"
            return false
        }
        
        if (phone.isEmpty()) {
            phoneEditText.error = "Phone is required"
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
    
    private fun registerVendor(
        name: String,
        email: String,
        password: String,
        phone: String,
        address: String,
        category: String,
        description: String
    ) {
        showLoading(true)
        
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        // Save vendor data to Firestore
                        val vendorData = hashMapOf(
                            "name" to name,
                            "email" to email,
                            "phone" to phone,
                            "address" to address,
                            "category" to category,
                            "description" to description,
                            "createdAt" to System.currentTimeMillis()
                        )
                        
                        db.collection("vendors").document(user.uid)
                            .set(vendorData)
                            .addOnSuccessListener {
                                showLoading(false)
                                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, MainActivity::class.java))
                                finish()
                            }
                            .addOnFailureListener { exception ->
                                showLoading(false)
                                Toast.makeText(this, "Error saving vendor data: ${exception.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                } else {
                    showLoading(false)
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        registerButton.isEnabled = !show
    }
} 