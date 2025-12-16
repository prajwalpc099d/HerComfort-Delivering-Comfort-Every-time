package com.prajwalkulkarni.hercomfortdeliverypartner

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class DeliveryProfileActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var btnSaveProfile: MaterialButton
    private lateinit var btnChangeStatus: MaterialButton
    private lateinit var tvRating: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvOnlineStatus: TextView
    private lateinit var tvMemberSince: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var profileListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupViews()
        startProfileListener()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.btnBack)
        btnSaveProfile = findViewById(R.id.btnSaveProfile)
        btnChangeStatus = findViewById(R.id.btnChangeStatus)
        tvRating = findViewById(R.id.tvRating)
        tvStatus = findViewById(R.id.tvStatus)
        tvOnlineStatus = findViewById(R.id.tvOnlineStatus)
        tvMemberSince = findViewById(R.id.tvMemberSince)

        backButton.setOnClickListener {
            finish()
        }

        btnSaveProfile.setOnClickListener {
            saveProfile()
        }

        btnChangeStatus.setOnClickListener {
            showStatusChangeDialog()
        }
    }

    private fun startProfileListener() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            profileListener = db.collection("deliveryPartners")
                .document(deliveryPartnerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        setDefaultProfile()
                        return@addSnapshotListener
                    }

                    if (snapshot != null && snapshot.exists()) {
                        val rating = snapshot.getDouble("rating") ?: 4.5
                        val status = snapshot.getString("status") ?: "Active"
                        val onlineStatus = snapshot.getBoolean("isOnline") ?: true
                        val memberSince = snapshot.getString("memberSince") ?: "January 2024"

                        tvRating.text = "$rating ⭐"
                        tvStatus.text = status
                        tvOnlineStatus.text = if (onlineStatus) "Online" else "Offline"
                        tvMemberSince.text = "Member Since: $memberSince"
                    } else {
                        setDefaultProfile()
                    }
                }
        }
    }

    private fun setDefaultProfile() {
        tvRating.text = "4.5 ⭐"
        tvStatus.text = "Active"
        tvOnlineStatus.text = "Online"
        tvMemberSince.text = "Member Since: January 2024"
    }

    private fun saveProfile() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            val profileData = hashMapOf(
                "status" to tvStatus.text.toString(),
                "isOnline" to (tvOnlineStatus.text == "Online"),
                "lastUpdated" to com.google.firebase.Timestamp.now()
            )

            db.collection("deliveryPartners")
                .document(deliveryPartnerId)
                .update(profileData as Map<String, Any>)
                .addOnSuccessListener {
                    android.widget.Toast.makeText(this, "Profile saved successfully", android.widget.Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    android.widget.Toast.makeText(this, "Failed to save profile", android.widget.Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showStatusChangeDialog() {
        val statuses = arrayOf("Active", "Busy", "Offline")
        AlertDialog.Builder(this)
            .setTitle("Change Status")
            .setItems(statuses) { _, which ->
                val newStatus = statuses[which]
                tvStatus.text = newStatus
                
                // Update online status based on selection
                tvOnlineStatus.text = if (newStatus == "Offline") "Offline" else "Online"
                
                saveProfile()
            }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        profileListener?.remove()
    }

    override fun onPause() {
        super.onPause()
        profileListener?.remove()
    }

    override fun onResume() {
        super.onResume()
        startProfileListener()
    }
} 