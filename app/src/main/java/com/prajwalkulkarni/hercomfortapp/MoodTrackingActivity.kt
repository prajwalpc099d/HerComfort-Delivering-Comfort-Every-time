package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityMoodTrackingBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class MoodTrackingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMoodTrackingBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMoodTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        val moods = listOf("😊 Happy", "😐 Neutral", "😔 Sad", "😠 Angry", "😰 Anxious", "😴 Tired")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, moods)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.moodSpinner.adapter = adapter
    }

    private fun setupClickListeners() {
        binding.saveMoodButton.setOnClickListener {
            val selectedMood = binding.moodSpinner.selectedItem.toString()
            saveMood(selectedMood)
        }
        binding.backButton.setOnClickListener { finish() }
    }

    private fun saveMood(mood: String) {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = dateFormat.format(Date())
        val moodData = hashMapOf(
            "mood" to mood,
            "timestamp" to Date()
        )
        lifecycleScope.launch {
            try {
                db.collection("users")
                    .document(user.uid)
                    .collection("mood_logs") // changed from moods
                    .document(today)
                    .set(moodData)
                    .await()
                Toast.makeText(this@MoodTrackingActivity, "Mood saved: $mood", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@MoodTrackingActivity, "Failed to save mood: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
} 