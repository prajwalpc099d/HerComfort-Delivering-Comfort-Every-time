package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityHomeBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if user is not logged in
        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        setupUI()
        loadUserStats()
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

    private var ordersListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var notificationsListener: com.google.firebase.firestore.ListenerRegistration? = null

    private fun startRealTimeUpdates() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val db = FirebaseFirestore.getInstance()
            
            // Real-time listener for user orders
            ordersListener = db.collection("orders")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        val totalOrders = snapshot.size()
                        val recentOrders = snapshot.documents.take(3)
                        
                        runOnUiThread {
                            // Update order count if you have a UI element for it
                            // binding.totalOrdersText.text = "$totalOrders orders"
                            
                            // Show notification for new orders
                            if (recentOrders.isNotEmpty()) {
                                val latestOrder = recentOrders.first()
                                val orderNumber = latestOrder.getString("orderNumber") ?: ""
                                val status = latestOrder.getString("status") ?: ""
                                
                                if (status.lowercase() in listOf("confirmed", "processing", "new")) {
                                    Toast.makeText(this@HomeActivity, "New order: $orderNumber", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            
            // Real-time listener for user notifications
            notificationsListener = db.collection("users")
                .document(userId)
                .collection("notifications")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(5)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null && !snapshot.isEmpty) {
                        val newNotifications = snapshot.documents.filter { doc ->
                            val data = doc.data
                            val isRead = data?.get("isRead") as? Boolean ?: false
                            !isRead
                        }
                        
                        if (newNotifications.isNotEmpty()) {
                            runOnUiThread {
                                Toast.makeText(this@HomeActivity, "You have ${newNotifications.size} new notifications", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
        }
    }

    private fun stopRealTimeUpdates() {
        ordersListener?.remove()
        ordersListener = null
        notificationsListener?.remove()
        notificationsListener = null
    }

    private fun refreshUserName() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val userDoc = db.collection("users").document(userId).get().await()
                val data = userDoc.data
                
                val userName = if (data != null) {
                    val personalInfo = data["personalInfo"] as? Map<String, Any>
                    personalInfo?.get("fullName")?.toString()
                } else {
                    auth.currentUser?.displayName
                } ?: "User"
                
                runOnUiThread {
                    binding.welcomeText.text = "Welcome, $userName!"
                }
            } catch (e: Exception) {
                val userName = auth.currentUser?.displayName ?: "User"
                runOnUiThread {
                    binding.welcomeText.text = "Welcome, $userName!"
                }
            }
        }
    }

    private fun setupUI() {
        // Update current date
        val dateFormat = SimpleDateFormat("EEEE, MMMM dd", Locale.getDefault())
        binding.currentDateText.text = dateFormat.format(Date())
    }

    private fun setupClickListeners() {
        // Quick Actions
        binding.shopProductsCard.setOnClickListener {
            navigateToProductCatalog()
        }

        binding.trackOrdersCard.setOnClickListener {
            navigateToOrderTracking()
        }

        // Health & Wellness
        binding.periodTrackingCard.setOnClickListener {
            navigateToPeriodTracker()
        }

        binding.findDoctorsCard.setOnClickListener {
            navigateToDoctorFinder()
        }

        binding.healthArticlesCard.setOnClickListener {
            navigateToHealthArticles()
        }

        // New Features
        binding.chatbotCard.setOnClickListener {
            navigateToChatbot()
        }

        binding.symptomsCard.setOnClickListener {
            navigateToSymptoms()
        }

        binding.healthInsightsCard.setOnClickListener {
            navigateToHealthInsights()
        }

        // Profile and Logout
        binding.profileButton.setOnClickListener {
            navigateToProfile()
        }

        binding.logoutButton.setOnClickListener {
            auth.signOut()
            navigateToMainActivity()
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadUserStats() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                // Load user's profile data
                val userDoc = db.collection("users").document(userId).get().await()
                val data = userDoc.data
                
                var userName = "User" // Default fallback
                
                if (data != null) {
                    // Load user's name from Firebase
                    val personalInfo = data["personalInfo"] as? Map<String, Any>
                    userName = if (personalInfo != null) {
                        personalInfo["fullName"]?.toString()
                    } else {
                        // Fallback to Firebase Auth display name
                        auth.currentUser?.displayName
                    } ?: "User"
                    
                } else {
                    // No profile data found, use Firebase Auth name
                    userName = auth.currentUser?.displayName ?: "User"
                }

                // Update welcome message with user's name (run on UI thread)
                runOnUiThread {
                    binding.welcomeText.text = "Welcome, $userName!"
                    // Add logging to debug
                    android.util.Log.d("HomeActivity", "Updated welcome text to: Welcome, $userName!")
                }

            } catch (e: Exception) {
                // Handle errors gracefully
                val userName = auth.currentUser?.displayName ?: "User"
                runOnUiThread {
                    binding.welcomeText.text = "Welcome, $userName!"
                }
                android.util.Log.e("HomeActivity", "Error loading user stats: ${e.message}")
            }
        }
    }

    private fun navigateToProductCatalog() {
        startActivity(Intent(this, ProductCatalogActivity::class.java))
    }

    private fun navigateToOrderTracking() {
        startActivity(Intent(this, OrderTrackingActivity::class.java))
    }

    private fun navigateToPeriodTracker() {
        startActivity(Intent(this, PeriodTrackerActivity::class.java))
    }

    private fun navigateToDoctorFinder() {
        startActivity(Intent(this, DoctorFinderActivity::class.java))
    }

    private fun navigateToHealthArticles() {
        startActivity(Intent(this, HealthArticlesActivity::class.java))
    }

    private fun navigateToChatbot() {
        startActivity(Intent(this, ChatbotActivity::class.java))
    }

    private fun navigateToSymptoms() {
        startActivity(Intent(this, SymptomsActivity::class.java))
    }

    private fun navigateToHealthInsights() {
        startActivity(Intent(this, HealthInsightsActivity::class.java))
    }

    private fun navigateToProfile() {
        startActivity(Intent(this, ProfileActivity::class.java))
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}