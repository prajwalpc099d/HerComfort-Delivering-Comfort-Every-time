package com.prajwalkulkarni.hercomfortapp

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityEditProfileBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val calendar = Calendar.getInstance()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val lastPeriodCalendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDatePickers()
        setupSaveButton()
        loadProfileData()
    }

    private fun setupDatePickers() {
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

    private fun setupSaveButton() {
        binding.saveChangesButton.setOnClickListener {
            if (validateInputs()) {
                saveProfileData()
            }
        }
    }

    private fun loadProfileData() {
        val userId = auth.currentUser?.uid ?: return
        lifecycleScope.launch {
            try {
                val userDoc = db.collection("users").document(userId).get().await()
                if (userDoc.exists()) {
                    val profile = userDoc.data
                    val personalInfo = profile?.get("personalInfo") as? Map<*, *>
                    val cycleInfo = profile?.get("cycleInfo") as? Map<*, *>
                    val healthInfo = profile?.get("healthInfo") as? Map<*, *>
                    val preferences = profile?.get("preferences") as? Map<*, *>
                    // Personal Info
                    binding.fullNameEditText.setText(personalInfo?.get("fullName") as? String ?: "")
                    binding.emailEditText.setText(personalInfo?.get("email") as? String ?: "")
                    binding.phoneEditText.setText(personalInfo?.get("phone") as? String ?: "")
                    val dobMillis = personalInfo?.get("dateOfBirth") as? Long
                    dobMillis?.let {
                        calendar.timeInMillis = it
                        binding.dobEditText.setText(dateFormat.format(calendar.time))
                    }
                    binding.addressEditText.setText(personalInfo?.get("address") as? String ?: "")
                    val emergency = personalInfo?.get("emergencyContact") as? Map<*, *>
                    binding.emergencyNameEditText.setText(emergency?.get("name") as? String ?: "")
                    binding.emergencyPhoneEditText.setText(emergency?.get("phone") as? String ?: "")
                    binding.emergencyRelationshipEditText.setText(emergency?.get("relationship") as? String ?: "")
                    // Cycle Info
                    binding.cycleLengthEditText.setText((cycleInfo?.get("cycleLength") as? Long)?.toString() ?: "")
                    binding.periodDurationEditText.setText((cycleInfo?.get("periodDuration") as? Long)?.toString() ?: "")
                    when (cycleInfo?.get("flowLevel") as? String) {
                        "Light" -> binding.flowLevelRadioGroup.check(R.id.lightFlowRadio)
                        "Medium" -> binding.flowLevelRadioGroup.check(R.id.mediumFlowRadio)
                        "Heavy" -> binding.flowLevelRadioGroup.check(R.id.heavyFlowRadio)
                    }
                    val lastPeriodMillis = cycleInfo?.get("lastPeriodDate") as? Long
                    lastPeriodMillis?.let {
                        lastPeriodCalendar.timeInMillis = it
                        binding.lastPeriodDateEditText.setText(dateFormat.format(lastPeriodCalendar.time))
                    }
                    binding.lastPeriodDurationEditText.setText((cycleInfo?.get("lastPeriodDuration") as? Long)?.toString() ?: "")
                    when (cycleInfo?.get("lastPeriodFlowLevel") as? String) {
                        "Light" -> binding.lastPeriodFlowLevelRadioGroup.check(R.id.lastPeriodLightFlowRadio)
                        "Medium" -> binding.lastPeriodFlowLevelRadioGroup.check(R.id.lastPeriodMediumFlowRadio)
                        "Heavy" -> binding.lastPeriodFlowLevelRadioGroup.check(R.id.lastPeriodHeavyFlowRadio)
                    }
                    val lastPeriodSymptoms = cycleInfo?.get("lastPeriodSymptoms") as? List<*>
                    binding.crampsCheckBox.isChecked = lastPeriodSymptoms?.contains("Cramps") == true
                    binding.bloatingCheckBox.isChecked = lastPeriodSymptoms?.contains("Bloating") == true
                    binding.fatigueCheckBox.isChecked = lastPeriodSymptoms?.contains("Fatigue") == true
                    binding.moodSwingsCheckBox.isChecked = lastPeriodSymptoms?.contains("Mood Swings") == true
                    binding.backPainCheckBox.isChecked = lastPeriodSymptoms?.contains("Back Pain") == true
                    binding.breastTendernessCheckBox.isChecked = lastPeriodSymptoms?.contains("Breast Tenderness") == true
                    binding.headachesCheckBox.isChecked = lastPeriodSymptoms?.contains("Headaches") == true
                    binding.acneCheckBox.isChecked = lastPeriodSymptoms?.contains("Acne") == true
                    // Health Info
                    val healthConditions = healthInfo?.get("healthConditions") as? List<*>
                    binding.pcosCheckBox.isChecked = healthConditions?.contains("PCOS") == true
                    binding.endometriosisCheckBox.isChecked = healthConditions?.contains("Endometriosis") == true
                    binding.fibroidsCheckBox.isChecked = healthConditions?.contains("Fibroids") == true
                    binding.irregularCheckBox.isChecked = healthConditions?.contains("Irregular") == true
                    binding.diabetesCheckBox.isChecked = healthConditions?.contains("Diabetes") == true
                    binding.hypertensionCheckBox.isChecked = healthConditions?.contains("Hypertension") == true
                    binding.thyroidCheckBox.isChecked = healthConditions?.contains("Thyroid") == true
                    binding.medicationsEditText.setText(healthInfo?.get("medications") as? String ?: "")
                    binding.allergiesEditText.setText(healthInfo?.get("allergies") as? String ?: "")
                    val bloodType = healthInfo?.get("bloodType") as? String
                    val types = resources.getStringArray(R.array.blood_types)
                    val idx = types.indexOf(bloodType)
                    if (idx >= 0) binding.bloodTypeSpinner.setSelection(idx)
                    binding.heightEditText.setText(healthInfo?.get("height") as? String ?: "")
                    binding.weightEditText.setText(healthInfo?.get("weight") as? String ?: "")
                    // Preferences
                    val notifications = (preferences?.get("notifications") as? Map<*, *>)
                    binding.periodRemindersCheckBox.isChecked = notifications?.get("periodReminders") as? Boolean ?: false
                    binding.symptomRemindersCheckBox.isChecked = notifications?.get("symptomReminders") as? Boolean ?: false
                    binding.healthTipsCheckBox.isChecked = notifications?.get("healthTips") as? Boolean ?: false
                    binding.medicationRemindersCheckBox.isChecked = notifications?.get("medicationReminders") as? Boolean ?: false
                    val privacy = (preferences?.get("privacy") as? Map<*, *>)
                    binding.shareDataCheckBox.isChecked = privacy?.get("shareDataWithDoctors") as? Boolean ?: false
                    binding.anonymousDataCheckBox.isChecked = privacy?.get("anonymousDataCollection") as? Boolean ?: false
                }
            } catch (e: Exception) {
                Toast.makeText(this@EditProfileActivity, "Error loading profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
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
                    Toast.makeText(this@EditProfileActivity, "User not authenticated", Toast.LENGTH_SHORT).show()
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
                    "updatedAt" to Date()
                )
                db.collection("users").document(userId)
                    .set(profileData, com.google.firebase.firestore.SetOptions.merge())
                    .await()
                Toast.makeText(this@EditProfileActivity, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@EditProfileActivity, "Error updating profile: ${e.message}", Toast.LENGTH_SHORT).show()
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
} 