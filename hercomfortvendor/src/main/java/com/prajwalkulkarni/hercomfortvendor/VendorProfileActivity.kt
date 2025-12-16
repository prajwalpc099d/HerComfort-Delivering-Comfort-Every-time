package com.prajwalkulkarni.hercomfortvendor

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class VendorProfileActivity : AppCompatActivity() {
    
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vendor_profile)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        setupViews()
        loadVendorProfile()
    }
    
    private fun setupViews() {
        findViewById<android.widget.ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }
        
        findViewById<Button>(R.id.editProfileButton).setOnClickListener {
            startActivity(Intent(this, EditVendorProfileActivity::class.java))
        }
        
        findViewById<Button>(R.id.logoutButton).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, VendorLoginActivity::class.java))
            finish()
        }
    }
    
    private fun loadVendorProfile() {
        val vendorId = auth.currentUser?.uid
        if (vendorId != null) {
            db.collection("vendors").document(vendorId).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val vendorName = document.getString("name") ?: "Vendor"
                        val vendorEmail = document.getString("email") ?: ""
                        val vendorPhone = document.getString("phone") ?: ""
                        val vendorAddress = document.getString("address") ?: ""
                        val vendorCategory = document.getString("category") ?: ""
                        val vendorDescription = document.getString("description") ?: ""
                        
                        findViewById<TextView>(R.id.tvVendorName).text = vendorName
                        findViewById<TextView>(R.id.tvVendorEmail).text = vendorEmail
                        findViewById<TextView>(R.id.tvVendorPhone).text = vendorPhone
                        findViewById<TextView>(R.id.tvVendorAddress).text = vendorAddress
                        findViewById<TextView>(R.id.tvVendorCategory).text = vendorCategory
                        findViewById<TextView>(R.id.tvVendorDescription).text = vendorDescription
                    }
                }
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadVendorProfile() // Reload when returning from edit
    }
} 