package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityPeriodTrackerBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class PeriodTrackerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPeriodTrackerBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    private var cycleLength = 28
    private var lastPeriodDate = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -14) }
    private var nextPeriodDate = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 14) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityPeriodTrackerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        fetchPeriodData()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Period Tracker"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.logPeriodButton.setOnClickListener {
            logPeriodStart()
        }

        binding.symptomsButton.setOnClickListener {
            logSymptoms()
        }

        binding.cycleSettingsButton.setOnClickListener {
            openCycleSettings()
        }

        binding.insightsButton.setOnClickListener {
            showHealthInsights()
        }
    }

    private fun fetchPeriodData() {
        val userId = auth.currentUser?.uid ?: return
        lifecycleScope.launch {
            try {
                val doc = db.collection("users").document(userId)
                    .collection("cycle_settings").document("period").get().await()
                val lastPeriod = doc.getString("lastPeriodDate")
                val cycleLen = doc.getLong("cycleLength")?.toInt() ?: 28
                cycleLength = cycleLen
                if (lastPeriod != null) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val date = sdf.parse(lastPeriod)
                    if (date != null) {
                        lastPeriodDate = Calendar.getInstance().apply { time = date }
                        nextPeriodDate = Calendar.getInstance().apply {
                            time = date
                            add(Calendar.DAY_OF_YEAR, cycleLength)
                        }
                    }
                }
                updateCycleInfo()
            } catch (e: Exception) {
                // Use defaults if fetch fails
                updateCycleInfo()
            }
        }
    }

    private fun updateCycleInfo() {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        binding.lastPeriodDate.text = "Last Period: ${dateFormat.format(lastPeriodDate.time)}"
        binding.nextPeriodDate.text = "Next Period: ${dateFormat.format(nextPeriodDate.time)}"
        val daysUntilNext = ((nextPeriodDate.timeInMillis - Calendar.getInstance().timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
        if (daysUntilNext > 0) {
            binding.daysUntilNext.text = "$daysUntilNext days until next period"
            binding.daysUntilNext.setTextColor(getColor(R.color.infoBlue))
        } else if (daysUntilNext == 0) {
            binding.daysUntilNext.text = "Period expected today!"
            binding.daysUntilNext.setTextColor(getColor(R.color.errorRed))
        } else {
            binding.daysUntilNext.text = "Period is ${Math.abs(daysUntilNext)} days overdue"
            binding.daysUntilNext.setTextColor(getColor(R.color.errorRed))
        }
        val daysSinceLastPeriod = ((Calendar.getInstance().timeInMillis - lastPeriodDate.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
        val cyclePhase = when {
            daysSinceLastPeriod <= 7 -> "Menstrual Phase"
            daysSinceLastPeriod <= 14 -> "Follicular Phase"
            daysSinceLastPeriod <= 21 -> "Ovulation Phase"
            else -> "Luteal Phase"
        }
        binding.currentPhase.text = "Current Phase: $cyclePhase"
        binding.insightsSummaryText.text = getPhaseSummary(cyclePhase)
    }

    private fun getPhaseSummary(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "• You're in the menstrual phase - energy levels may be lower\n• Rest and gentle exercise are recommended.\n• Stay hydrated and eat iron-rich foods."
            "Follicular Phase" -> "• You're in the follicular phase - energy and creativity are rising.\n• Great time for new projects and strength training.\n• Focus on protein and colorful veggies."
            "Ovulation Phase" -> "• You're in the ovulation phase - peak energy and confidence.\n• Best time for high-intensity workouts.\n• Eat balanced meals and stay hydrated."
            "Luteal Phase" -> "• You're in the luteal phase - energy may decrease, PMS possible.\n• Gentle exercise and stress management are key.\n• Complex carbs and magnesium-rich foods help."
            else -> "Track your cycle to get personalized insights."
        }
    }

    private fun logPeriodStart() {
        val userId = auth.currentUser?.uid ?: return
        lastPeriodDate = Calendar.getInstance()
        nextPeriodDate = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, cycleLength) }
        updateCycleInfo()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val lastPeriodStr = sdf.format(lastPeriodDate.time)
        val data = mapOf(
            "lastPeriodDate" to lastPeriodStr,
            "cycleLength" to cycleLength
        )
        lifecycleScope.launch {
            try {
                db.collection("users").document(userId)
                    .collection("cycle_settings").document("period")
                    .set(data)
                    .await()
                Toast.makeText(this@PeriodTrackerActivity, "Period logged successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@PeriodTrackerActivity, "Failed to log period: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun logSymptoms() {
        startActivity(Intent(this, SymptomsActivity::class.java))
    }

    private fun openCycleSettings() {
        startActivity(Intent(this, CycleSettingsActivity::class.java))
    }

    private fun showHealthInsights() {
        val daysSinceLastPeriod = ((Calendar.getInstance().timeInMillis - lastPeriodDate.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
        val cyclePhase = when {
            daysSinceLastPeriod <= 7 -> "Menstrual Phase"
            daysSinceLastPeriod <= 14 -> "Follicular Phase"
            daysSinceLastPeriod <= 21 -> "Ovulation Phase"
            else -> "Luteal Phase"
        }
        val intent = Intent(this, HealthInsightsActivity::class.java)
        intent.putExtra("currentPhase", cyclePhase)
        startActivity(intent)
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
} 