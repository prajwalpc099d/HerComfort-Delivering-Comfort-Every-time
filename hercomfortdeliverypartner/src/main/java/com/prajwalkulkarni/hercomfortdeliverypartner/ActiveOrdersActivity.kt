package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ActiveOrdersActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var ordersListener: ListenerRegistration? = null
    private lateinit var adapter: ActiveOrdersAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_active_orders)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupViews()
        setupRecyclerView()
        startOrdersListener()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.backButton)
        recyclerView = findViewById(R.id.recyclerView)
        tvEmptyState = findViewById(R.id.tvEmptyState)

        backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = ActiveOrdersAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun startOrdersListener() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            ordersListener = db.collection("orders")
                .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
                .whereIn("status", listOf("assigned", "picked_up"))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        showEmptyState()
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val orders = snapshot.documents.mapNotNull { doc ->
                            try {
                                ActiveOrdersAdapter.Order(
                                    id = doc.id,
                                    pickupAddress = doc.getString("pickupAddress") ?: "",
                                    deliveryAddress = doc.getString("deliveryAddress") ?: "",
                                    totalAmount = doc.getDouble("totalAmount") ?: 0.0,
                                    status = doc.getString("status") ?: "assigned",
                                    orderDate = doc.getString("orderDate") ?: ""
                                )
                            } catch (e: Exception) {
                                null
                            }
                        }

                        if (orders.isNotEmpty()) {
                            adapter.updateOrders(orders)
                            showOrdersList()
                        } else {
                            showEmptyState()
                        }
                    }
                }
        }
    }

    private fun showEmptyState() {
        recyclerView.visibility = View.GONE
        tvEmptyState.visibility = View.VISIBLE
    }

    private fun showOrdersList() {
        recyclerView.visibility = View.VISIBLE
        tvEmptyState.visibility = View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        ordersListener?.remove()
    }

    override fun onPause() {
        super.onPause()
        ordersListener?.remove()
    }

    override fun onResume() {
        super.onResume()
        startOrdersListener()
    }
} 