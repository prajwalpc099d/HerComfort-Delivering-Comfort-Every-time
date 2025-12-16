package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityHistoryBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class HistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHistoryBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val moodHistory = mutableListOf<MoodEntry>()
    private lateinit var adapter: MoodHistoryAdapter
    private val symptomHistory = mutableListOf<SymptomEntry>()
    private lateinit var symptomAdapter: SymptomHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupUI()
        binding.backButton.setOnClickListener { finish() }
        fetchMoodHistory()
        fetchSymptomHistory()
    }

    override fun onResume() {
        super.onResume()
        val scrollTo = intent.getStringExtra("scrollTo")
        if (scrollTo == "symptoms") {
            binding.symptomHistoryRecyclerView.post {
                binding.symptomHistoryRecyclerView.requestFocus()
                binding.symptomHistoryRecyclerView.scrollToPosition(0)
            }
        }
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "History"
        adapter = MoodHistoryAdapter(moodHistory)
        binding.historyRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.historyRecyclerView.adapter = adapter
        // Symptom history
        symptomAdapter = SymptomHistoryAdapter(symptomHistory)
        binding.symptomHistoryRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.symptomHistoryRecyclerView.adapter = symptomAdapter
    }

    private fun fetchMoodHistory() {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                val snapshot = db.collection("users")
                    .document(user.uid)
                    .collection("mood_logs")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get().await()
                moodHistory.clear()
                for (doc in snapshot.documents) {
                    val mood = doc.getString("mood") ?: continue
                    val timestamp = doc.getDate("timestamp") ?: Date()
                    moodHistory.add(MoodEntry(mood, timestamp))
                }
                adapter.notifyDataSetChanged()
                binding.moodEmptyText.visibility = if (moodHistory.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, "Failed to load history: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fetchSymptomHistory() {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                val snapshot = db.collection("users")
                    .document(user.uid)
                    .collection("symptoms")
                    .get().await()
                symptomHistory.clear()
                for (doc in snapshot.documents) {
                    val date = doc.id
                    val dateObj = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date) ?: continue
                    val symptoms = doc.get("symptoms") as? List<String> ?: continue
                    symptomHistory.add(SymptomEntry(dateObj, symptoms))
                }
                symptomAdapter.notifyDataSetChanged()
                binding.symptomEmptyText.visibility = if (symptomHistory.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, "Failed to load symptom history: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
} 