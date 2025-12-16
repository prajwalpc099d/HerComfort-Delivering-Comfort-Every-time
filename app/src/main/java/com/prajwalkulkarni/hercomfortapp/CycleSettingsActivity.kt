package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityCycleSettingsBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CycleSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCycleSettingsBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    // Default values
    private var cycleLength = 28
    private var periodDuration = 5
    private var lastPeriodDate = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCycleSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        loadUserSettings()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Cycle Settings"
        
        // Set up number pickers
        binding.cycleLengthPicker.minValue = 21
        binding.cycleLengthPicker.maxValue = 35
        binding.cycleLengthPicker.value = cycleLength
        
        binding.periodDurationPicker.minValue = 2
        binding.periodDurationPicker.maxValue = 10
        binding.periodDurationPicker.value = periodDuration
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.saveButton.setOnClickListener {
            saveSettings()
        }

        binding.resetButton.setOnClickListener {
            resetToDefaults()
        }

        // Update cycle length display when picker changes
        binding.cycleLengthPicker.setOnValueChangedListener { _, _, newVal ->
            cycleLength = newVal
            binding.cycleLengthText.text = "Cycle Length: $newVal days"
        }

        // Update period duration display when picker changes
        binding.periodDurationPicker.setOnValueChangedListener { _, _, newVal ->
            periodDuration = newVal
            binding.periodDurationText.text = "Period Duration: $newVal days"
        }
    }

    private fun loadUserSettings() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val userDoc = db.collection("users").document(userId).get().await()
                    val data = userDoc.data
                    
                    if (data != null) {
                        val settings = data["cycleSettings"] as? Map<String, Any>
                        if (settings != null) {
                            cycleLength = settings["cycleLength"]?.toString()?.toIntOrNull() ?: 28
                            periodDuration = settings["periodDuration"]?.toString()?.toIntOrNull() ?: 5
                            lastPeriodDate = settings["lastPeriodDate"]?.toString() ?: ""
                            
                            // Update UI
                            binding.cycleLengthPicker.value = cycleLength
                            binding.periodDurationPicker.value = periodDuration
                            binding.cycleLengthText.text = "Cycle Length: $cycleLength days"
                            binding.periodDurationText.text = "Period Duration: $periodDuration days"
                            
                            if (lastPeriodDate.isNotEmpty()) {
                                binding.lastPeriodDateText.text = "Last Period: $lastPeriodDate"
                            }
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@CycleSettingsActivity, "Error loading settings: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveSettings() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                try {
                    val settings = mapOf(
                        "cycleSettings" to mapOf(
                            "cycleLength" to cycleLength,
                            "periodDuration" to periodDuration,
                            "lastPeriodDate" to lastPeriodDate,
                            "updatedAt" to java.util.Date()
                        )
                    )
                    
                    db.collection("users").document(userId)
                        .set(settings, com.google.firebase.firestore.SetOptions.merge()).await()
                    
                    Toast.makeText(this@CycleSettingsActivity, "Settings saved successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this@CycleSettingsActivity, "Error saving settings: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun resetToDefaults() {
        cycleLength = 28
        periodDuration = 5
        lastPeriodDate = ""
        
        binding.cycleLengthPicker.value = cycleLength
        binding.periodDurationPicker.value = periodDuration
        binding.cycleLengthText.text = "Cycle Length: $cycleLength days"
        binding.periodDurationText.text = "Period Duration: $periodDuration days"
        binding.lastPeriodDateText.text = "Last Period: Not set"
        
        Toast.makeText(this, "Reset to default settings", Toast.LENGTH_SHORT).show()
    }
} 