package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class DeliveryLoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var etPhoneNumber: TextInputEditText
    private lateinit var etName: TextInputEditText
    private lateinit var etVehicleNumber: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnRegister: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_login)

        // Initialize Firebase
        try {
            auth = FirebaseAuth.getInstance()
            db = FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase initialization failed: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Check if user is already signed in
        if (auth.currentUser != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setupViews()
    }

    private fun setupViews() {
        try {
            etPhoneNumber = findViewById(R.id.etPhoneNumber)
            etName = findViewById(R.id.etName)
            etVehicleNumber = findViewById(R.id.etVehicleNumber)
            btnLogin = findViewById(R.id.btnLogin)
            btnRegister = findViewById(R.id.btnRegister)

            btnLogin.setOnClickListener {
                performLogin()
            }

            btnRegister.setOnClickListener {
                // Navigate to comprehensive registration
                startActivity(Intent(this, DeliveryPartnerRegistrationActivity::class.java))
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up views: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun performLogin() {
        val phoneNumber = etPhoneNumber.text.toString()
        val name = etName.text.toString()
        val vehicleNumber = etVehicleNumber.text.toString()

        if (TextUtils.isEmpty(phoneNumber) || TextUtils.isEmpty(name) || TextUtils.isEmpty(vehicleNumber)) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            // Check if delivery partner exists
            db.collection("delivery_partners")
                .whereEqualTo("phoneNumber", phoneNumber)
                .get()
                .addOnSuccessListener { documents ->
                    if (!documents.isEmpty) {
                        // Delivery partner exists, proceed with login
                        val document = documents.documents[0]
                        val partnerId = document.id
                        
                        // Create anonymous authentication for existing partner
                        auth.signInAnonymously()
                            .addOnSuccessListener { result ->
                                val user = result.user
                                if (user != null) {
                                    // Update last login time
                                    updateLastLogin(partnerId)
                                    Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, MainActivity::class.java))
                                    finish()
                                }
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        // Delivery partner doesn't exist
                        Toast.makeText(this, "No account found. Please register first.", Toast.LENGTH_LONG).show()
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Toast.makeText(this, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateLastLogin(partnerId: String) {
        try {
            val updateData = hashMapOf(
                "lastLoginAt" to com.google.firebase.Timestamp.now(),
                "isOnline" to true
            )

            db.collection("delivery_partners")
                .document(partnerId)
                .update(updateData as Map<String, Any>)
                .addOnFailureListener { e ->
                    // Log error but don't show to user as login was successful
                    println("Failed to update last login: ${e.message}")
                }
        } catch (e: Exception) {
            println("Error updating last login: ${e.message}")
        }
    }
} 