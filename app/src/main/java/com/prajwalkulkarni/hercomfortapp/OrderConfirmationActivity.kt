package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityOrderConfirmationBinding
import java.text.SimpleDateFormat
import java.util.*

class OrderConfirmationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderConfirmationBinding
    private val auth = Firebase.auth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityOrderConfirmationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        loadOrderDetails()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Order Confirmed"
    }

    private fun setupClickListeners() {
        binding.backToHomeButton.setOnClickListener {
            navigateToHome()
        }

        binding.trackOrderButton.setOnClickListener {
            navigateToOrderTracking()
        }

        binding.continueShoppingButton.setOnClickListener {
            navigateToProductCatalog()
        }
    }

    private fun loadOrderDetails() {
        val orderId = intent.getStringExtra("ORDER_ID") ?: "HC${System.currentTimeMillis()}"
        val orderTotal = intent.getDoubleExtra("ORDER_TOTAL", 0.0)
        
        binding.orderIdText.text = orderId
        binding.orderTotalText.text = "₹${orderTotal.toInt()}"
        
        // Set delivery time (10 minutes from now)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MINUTE, 10)
        val deliveryTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(calendar.time)
        binding.deliveryTimeText.text = deliveryTime
        
        // Set current time
        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Calendar.getInstance().time)
        binding.orderTimeText.text = currentTime
    }

    private fun navigateToHome() {
        startActivity(Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun navigateToOrderTracking() {
        startActivity(Intent(this, OrderTrackingActivity::class.java))
        finish()
    }

    private fun navigateToProductCatalog() {
        startActivity(Intent(this, ProductCatalogActivity::class.java))
        finish()
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
} 