package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivitySymptomsBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import android.content.Intent

class SymptomsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySymptomsBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    private val selectedSymptoms = mutableSetOf<String>()
    private val symptomSeverity = mutableMapOf<String, Int>()

    private val commonSymptoms = listOf(
        "Cramps", "Bloating", "Fatigue", "Mood swings", "Headache",
        "Back pain", "Breast tenderness", "Acne", "Food cravings",
        "Irritability", "Anxiety", "Depression", "Insomnia", "Hot flashes",
        "Nausea", "Dizziness", "Constipation", "Diarrhea", "Gas",
        "Lower back pain", "Pelvic pain", "Leg cramps", "Swelling"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySymptomsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        loadRecentSymptoms()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Log Symptoms"
        setupSymptomCheckboxes()
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.saveButton.setOnClickListener {
            saveSymptoms()
        }

        binding.clearButton.setOnClickListener {
            clearAllSelections()
        }

        binding.viewHistoryButton.setOnClickListener {
            viewSymptomHistory()
        }
    }

    private fun setupSymptomCheckboxes() {
        // Create checkboxes for common symptoms
        val symptomsContainer = binding.symptomsContainer
        symptomsContainer.removeAllViews()

        commonSymptoms.forEach { symptom ->
            val symptomView = layoutInflater.inflate(R.layout.item_symptom, symptomsContainer, false)
            val symptomCheckbox = symptomView.findViewById<android.widget.CheckBox>(R.id.symptomCheckbox)
            val severitySeekBar = symptomView.findViewById<android.widget.SeekBar>(R.id.severitySeekBar)
            val severityText = symptomView.findViewById<android.widget.TextView>(R.id.severityText)

            symptomCheckbox.text = symptom
            symptomCheckbox.isChecked = selectedSymptoms.contains(symptom)

            // Set initial severity
            severitySeekBar.progress = symptomSeverity[symptom] ?: 0
            updateSeverityText(severityText, severitySeekBar.progress)

            // Handle checkbox changes
            symptomCheckbox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedSymptoms.add(symptom)
                    severitySeekBar.visibility = android.view.View.VISIBLE
                    severityText.visibility = android.view.View.VISIBLE
                } else {
                    selectedSymptoms.remove(symptom)
                    symptomSeverity.remove(symptom)
                    severitySeekBar.visibility = android.view.View.GONE
                    severityText.visibility = android.view.View.GONE
                }
            }

            // Handle severity changes
            severitySeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    symptomSeverity[symptom] = progress
                    updateSeverityText(severityText, progress)
                }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            })

            // Show/hide severity controls based on checkbox state
            if (selectedSymptoms.contains(symptom)) {
                severitySeekBar.visibility = android.view.View.VISIBLE
                severityText.visibility = android.view.View.VISIBLE
            } else {
                severitySeekBar.visibility = android.view.View.GONE
                severityText.visibility = android.view.View.GONE
            }

            symptomsContainer.addView(symptomView)
        }
    }

    private fun updateSeverityText(textView: android.widget.TextView, severity: Int) {
        val severityLevel = when (severity) {
            0 -> "None"
            1 -> "Mild"
            2 -> "Moderate"
            3 -> "Severe"
            else -> "None"
        }
        textView.text = "Severity: $severityLevel"
    }

    private fun saveSymptoms() {
        if (selectedSymptoms.isEmpty()) {
            Toast.makeText(this, "Please select at least one symptom", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Please log in to save symptoms", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val today = dateFormat.format(Date())
                
                val symptomsData = selectedSymptoms.map { symptom ->
                    mapOf(
                        "symptom" to symptom,
                        "severity" to (symptomSeverity[symptom] ?: 0),
                        "date" to today
                    )
                }

                val symptomEntry = mapOf(
                    "date" to today,
                    "symptoms" to symptomsData,
                    "timestamp" to Date(),
                    "notes" to binding.notesEditText.text.toString()
                )

                // Save to Firestore
                db.collection("users").document(userId)
                    .collection("symptoms")
                    .document(today)
                    .set(symptomEntry)
                    .await()

                Toast.makeText(this@SymptomsActivity, "Symptoms saved successfully!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@SymptomsActivity, "Error saving symptoms: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun clearAllSelections() {
        selectedSymptoms.clear()
        symptomSeverity.clear()
        setupSymptomCheckboxes()
        binding.notesEditText.text.clear()
    }

    private fun loadRecentSymptoms() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val today = dateFormat.format(Date())
                
                val symptomDoc = db.collection("users").document(userId)
                    .collection("symptoms")
                    .document(today)
                    .get()
                    .await()

                if (symptomDoc.exists()) {
                    val data = symptomDoc.data
                    if (data != null) {
                        val symptoms = data["symptoms"] as? List<Map<String, Any>>
                        symptoms?.forEach { symptomData ->
                            val symptom = symptomData["symptom"] as? String
                            val severity = symptomData["severity"] as? Long
                            
                            if (symptom != null && severity != null) {
                                selectedSymptoms.add(symptom)
                                symptomSeverity[symptom] = severity.toInt()
                            }
                        }
                        
                        val notes = data["notes"] as? String
                        if (notes != null) {
                            binding.notesEditText.setText(notes)
                        }
                        
                        setupSymptomCheckboxes()
                    }
                }
            } catch (e: Exception) {
                // Ignore errors when loading recent symptoms
            }
        }
    }

    private fun viewSymptomHistory() {
        val intent = Intent(this, HistoryActivity::class.java)
        intent.putExtra("scrollTo", "symptoms")
        startActivity(intent)
    }
} 