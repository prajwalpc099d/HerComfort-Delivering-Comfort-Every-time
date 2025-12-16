package com.prajwalkulkarni.hercomfortdeliverypartner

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

class NotificationsActivity : AppCompatActivity() {

    private lateinit var backButton: ImageButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var notificationsListener: ListenerRegistration? = null
    private lateinit var adapter: NotificationsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupViews()
        setupRecyclerView()
        startNotificationsListener()
    }

    private fun setupViews() {
        backButton = findViewById(R.id.btnBack)
        recyclerView = findViewById(R.id.rvNotifications)
        tvEmptyState = findViewById(R.id.tvNoNotifications)

        backButton.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = NotificationsAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun startNotificationsListener() {
        val deliveryPartnerId = auth.currentUser?.uid
        if (deliveryPartnerId != null) {
            notificationsListener = db.collection("notifications")
                .whereEqualTo("deliveryPartnerId", deliveryPartnerId)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        showEmptyState()
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val notifications = snapshot.documents.mapNotNull { doc ->
                            try {
                                NotificationsAdapter.Notification(
                                    title = doc.getString("title") ?: "",
                                    message = doc.getString("message") ?: "",
                                    timestamp = doc.getString("timestamp") ?: "",
                                    isUnread = doc.getBoolean("read") == false
                                )
                            } catch (e: Exception) {
                                null
                            }
                        }

                        if (notifications.isNotEmpty()) {
                            adapter.updateNotifications(notifications)
                            showNotificationsList()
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

    private fun showNotificationsList() {
        recyclerView.visibility = View.VISIBLE
        tvEmptyState.visibility = View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        notificationsListener?.remove()
    }

    override fun onPause() {
        super.onPause()
        notificationsListener?.remove()
    }

    override fun onResume() {
        super.onResume()
        startNotificationsListener()
    }
} 