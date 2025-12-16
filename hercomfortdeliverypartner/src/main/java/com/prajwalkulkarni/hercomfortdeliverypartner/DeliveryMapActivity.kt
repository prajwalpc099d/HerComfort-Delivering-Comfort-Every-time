package com.prajwalkulkarni.hercomfortdeliverypartner

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DeliveryMapActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var tvActiveOrdersCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_map)

        setupViews()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.btnBack)
        tvActiveOrdersCount = findViewById(R.id.tvActiveOrdersCount)

        backButton.setOnClickListener {
            finish()
        }

        tvActiveOrdersCount.text = "0 Active Orders"
    }
} 