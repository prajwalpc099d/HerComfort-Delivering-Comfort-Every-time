package com.prajwalkulkarni.hercomfortapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityProfileSetupBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class ProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSetupBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val calendar = Calendar.getInstance()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val lastPeriodCalendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDatePickers()
        setupCompleteButton()
        checkExistingProfile()
        loadExistingData()
        prefillFieldsFromIntent()
    }

    private fun prefillFieldsFromIntent() {
        intent.getStringExtra("fullName")?.let { binding.fullNameEditText.setText(it) }
        intent.getStringExtra("email")?.let { binding.emailEditText.setText(it) }
        intent.getStringExtra("phone")?.let { binding.phoneEditText.setText(it) }
        intent.getStringExtra("dob")?.let { binding.dobEditText.setText(it) }
        intent.getStringExtra("address")?.let { binding.addressEditText.setText(it) }
        intent.getStringExtra("emergencyName")?.let { binding.emergencyNameEditText.setText(it) }
        intent.getStringExtra("emergencyPhone")?.let { binding.emergencyPhoneEditText.setText(it) }
        intent.getStringExtra("emergencyRelationship")?.let { binding.emergencyRelationshipEditText.setText(it) }
        intent.getStringExtra("cycleLength")?.let { binding.cycleLengthEditText.setText(it.filter { c -> c.isDigit() }) }
        intent.getStringExtra("periodDuration")?.let { binding.periodDurationEditText.setText(it.filter { c -> c.isDigit() }) }
        intent.getStringExtra("flowLevel")?.let {
            when (it) {
                "Light" -> binding.flowLevelRadioGroup.check(R.id.lightFlowRadio)
                "Medium" -> binding.flowLevelRadioGroup.check(R.id.mediumFlowRadio)
                "Heavy" -> binding.flowLevelRadioGroup.check(R.id.heavyFlowRadio)
            }
        }
        intent.getStringExtra("bloodType")?.let { bloodType ->
            val types = resources.getStringArray(R.array.blood_types)
            val idx = types.indexOf(bloodType)
            if (idx >= 0) binding.bloodTypeSpinner.setSelection(idx)
        }
        intent.getStringExtra("height")?.let { binding.heightEditText.setText(it.filter { c -> c.isDigit() }) }
        intent.getStringExtra("weight")?.let { binding.weightEditText.setText(it.filter { c -> c.isDigit() || c == '.' }) }
        intent.getStringExtra("medications")?.let { binding.medicationsEditText.setText(it) }
        intent.getStringExtra("allergies")?.let { binding.allergiesEditText.setText(it) }
        intent.getStringExtra("healthConditions")?.let { conditions ->
            if (conditions.contains("PCOS")) binding.pcosCheckBox.isChecked = true
            if (conditions.contains("Endometriosis")) binding.endometriosisCheckBox.isChecked = true
            if (conditions.contains("Fibroids")) binding.fibroidsCheckBox.isChecked = true
            if (conditions.contains("Irregular")) binding.irregularCheckBox.isChecked = true
            if (conditions.contains("Diabetes")) binding.diabetesCheckBox.isChecked = true
            if (conditions.contains("Hypertension")) binding.hypertensionCheckBox.isChecked = true
            if (conditions.contains("Thyroid")) binding.thyroidCheckBox.isChecked = true
        }
    }

    private fun checkExistingProfile() {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val userDoc = db.collection("users").document(userId).get().await()
                if (userDoc.exists()) {
                    // User already has a profile, redirect to home
                    navigateToHome()
                }
            } catch (e: Exception) {
                // Error checking profile, continue with setup
            }
        }
    }

    private fun setupDatePickers() {
        // Date of Birth picker
        binding.dobEditText.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    binding.dobEditText.setText(dateFormat.format(calendar.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.maxDate = System.currentTimeMillis()
                show()
            }
        }

        // Last Period Date picker
        binding.lastPeriodDateEditText.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    lastPeriodCalendar.set(year, month, day)
                    binding.lastPeriodDateEditText.setText(dateFormat.format(lastPeriodCalendar.time))
                },
                lastPeriodCalendar.get(Calendar.YEAR),
                lastPeriodCalendar.get(Calendar.MONTH),
                lastPeriodCalendar.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.maxDate = System.currentTimeMillis()
                show()
            }
        }
    }

    private fun setupCompleteButton() {
        binding.completeSetupButton.setOnClickListener {
            if (validateInputs()) {
                saveProfileData()
            }
        }
    }

    private fun loadExistingData() {
        val user = auth.currentUser
        if (user != null) {
            binding.emailEditText.setText(user.email ?: "")
            binding.fullNameEditText.setText(user.displayName ?: "")
        }
    }

    private fun validateInputs(): Boolean {
        var isValid = true

        if (binding.fullNameEditText.text.isNullOrBlank()) {
            binding.fullNameEditText.error = "Please enter your name"
            isValid = false
        }

        if (binding.phoneEditText.text.isNullOrBlank()) {
            binding.phoneEditText.error = "Please enter your phone number"
            isValid = false
        }

        if (binding.dobEditText.text.isNullOrBlank()) {
            Toast.makeText(this, "Please select your date of birth", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        val cycleLength = binding.cycleLengthEditText.text.toString().toIntOrNull()
        if (cycleLength == null || cycleLength !in 21..45) {
            binding.cycleLengthEditText.error = "Enter valid cycle length (21-45 days)"
            isValid = false
        }

        val periodDuration = binding.periodDurationEditText.text.toString().toIntOrNull()
        if (periodDuration == null || periodDuration !in 2..10) {
            binding.periodDurationEditText.error = "Enter valid duration (2-10 days)"
            isValid = false
        }

        // Validate last period duration if last period date is provided
        if (!binding.lastPeriodDateEditText.text.isNullOrBlank()) {
            val lastPeriodDuration = binding.lastPeriodDurationEditText.text.toString().toIntOrNull()
            if (lastPeriodDuration == null || lastPeriodDuration !in 1..15) {
                binding.lastPeriodDurationEditText.error = "Enter valid last period duration (1-15 days)"
                isValid = false
            }
        }

        return isValid
    }

    private fun saveProfileData() {
        lifecycleScope.launch {
            try {
                val userId = auth.currentUser?.uid
                if (userId == null) {
                    Toast.makeText(this@ProfileSetupActivity, "User not authenticated", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val profileData = mapOf(
                    "personalInfo" to mapOf(
                        "fullName" to binding.fullNameEditText.text.toString(),
                        "email" to binding.emailEditText.text.toString(),
                        "phone" to binding.phoneEditText.text.toString(),
                        "dateOfBirth" to calendar.timeInMillis,
                        "address" to binding.addressEditText.text.toString(),
                        "emergencyContact" to mapOf(
                            "name" to binding.emergencyNameEditText.text.toString(),
                            "phone" to binding.emergencyPhoneEditText.text.toString(),
                            "relationship" to binding.emergencyRelationshipEditText.text.toString()
                        )
                    ),
                    "cycleInfo" to mapOf(
                        "cycleLength" to binding.cycleLengthEditText.text.toString().toInt(),
                        "periodDuration" to binding.periodDurationEditText.text.toString().toInt(),
                        "flowLevel" to getSelectedFlowLevel(),
                        "lastPeriodDate" to if (!binding.lastPeriodDateEditText.text.isNullOrBlank()) lastPeriodCalendar.timeInMillis else null,
                        "lastPeriodDuration" to if (!binding.lastPeriodDurationEditText.text.isNullOrBlank()) binding.lastPeriodDurationEditText.text.toString().toInt() else null,
                        "lastPeriodFlowLevel" to getSelectedLastPeriodFlowLevel(),
                        "lastPeriodSymptoms" to getSelectedLastPeriodSymptoms(),
                        "nextPeriodDate" to null
                    ),
                    "healthInfo" to mapOf(
                        "healthConditions" to getSelectedHealthConditions(),
                        "medications" to binding.medicationsEditText.text.toString(),
                        "allergies" to binding.allergiesEditText.text.toString(),
                        "bloodType" to getSelectedBloodType(),
                        "height" to binding.heightEditText.text.toString(),
                        "weight" to binding.weightEditText.text.toString()
                    ),
                    "preferences" to mapOf(
                        "notifications" to mapOf(
                            "periodReminders" to binding.periodRemindersCheckBox.isChecked,
                            "symptomReminders" to binding.symptomRemindersCheckBox.isChecked,
                            "healthTips" to binding.healthTipsCheckBox.isChecked,
                            "medicationReminders" to binding.medicationRemindersCheckBox.isChecked
                        ),
                        "privacy" to mapOf(
                            "shareDataWithDoctors" to binding.shareDataCheckBox.isChecked,
                            "anonymousDataCollection" to binding.anonymousDataCheckBox.isChecked
                        )
                    ),
                    "createdAt" to Date(),
                    "updatedAt" to Date()
                )

                // Save to Firestore
                db.collection("users").document(userId)
                    .set(profileData, com.google.firebase.firestore.SetOptions.merge())
                    .await()

                Toast.makeText(this@ProfileSetupActivity, "Profile saved successfully!", Toast.LENGTH_SHORT).show()
                navigateToHome()

            } catch (e: Exception) {
                Toast.makeText(this@ProfileSetupActivity, "Error saving profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getSelectedFlowLevel(): String {
        return when (binding.flowLevelRadioGroup.checkedRadioButtonId) {
            R.id.lightFlowRadio -> "Light"
            R.id.mediumFlowRadio -> "Medium"
            R.id.heavyFlowRadio -> "Heavy"
            else -> "Medium"
        }
    }

    private fun getSelectedLastPeriodFlowLevel(): String {
        return when (binding.lastPeriodFlowLevelRadioGroup.checkedRadioButtonId) {
            R.id.lastPeriodLightFlowRadio -> "Light"
            R.id.lastPeriodMediumFlowRadio -> "Medium"
            R.id.lastPeriodHeavyFlowRadio -> "Heavy"
            else -> "Medium"
        }
    }

    private fun getSelectedBloodType(): String {
        return when (binding.bloodTypeSpinner.selectedItemPosition) {
            0 -> "A+"
            1 -> "A-"
            2 -> "B+"
            3 -> "B-"
            4 -> "AB+"
            5 -> "AB-"
            6 -> "O+"
            7 -> "O-"
            else -> "Unknown"
        }
    }

    private fun getSelectedHealthConditions(): List<String> {
        val conditions = mutableListOf<String>()
        if (binding.pcosCheckBox.isChecked) conditions.add("PCOS")
        if (binding.endometriosisCheckBox.isChecked) conditions.add("Endometriosis")
        if (binding.fibroidsCheckBox.isChecked) conditions.add("Fibroids")
        if (binding.irregularCheckBox.isChecked) conditions.add("Irregular")
        if (binding.diabetesCheckBox.isChecked) conditions.add("Diabetes")
        if (binding.hypertensionCheckBox.isChecked) conditions.add("Hypertension")
        if (binding.thyroidCheckBox.isChecked) conditions.add("Thyroid")
        return conditions
    }

    private fun getSelectedLastPeriodSymptoms(): List<String> {
        val symptoms = mutableListOf<String>()
        if (binding.crampsCheckBox.isChecked) symptoms.add("Cramps")
        if (binding.bloatingCheckBox.isChecked) symptoms.add("Bloating")
        if (binding.fatigueCheckBox.isChecked) symptoms.add("Fatigue")
        if (binding.moodSwingsCheckBox.isChecked) symptoms.add("Mood Swings")
        if (binding.backPainCheckBox.isChecked) symptoms.add("Back Pain")
        if (binding.breastTendernessCheckBox.isChecked) symptoms.add("Breast Tenderness")
        if (binding.headachesCheckBox.isChecked) symptoms.add("Headaches")
        if (binding.acneCheckBox.isChecked) symptoms.add("Acne")
        return symptoms
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}