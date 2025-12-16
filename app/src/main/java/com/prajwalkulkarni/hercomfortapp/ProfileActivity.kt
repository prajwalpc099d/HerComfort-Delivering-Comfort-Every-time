package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityProfileBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        loadUserProfile()
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.editProfileButton.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            // Pass all current profile details as extras
            intent.putExtra("fullName", binding.profileName.text.toString())
            intent.putExtra("email", binding.profileEmail.text.toString())
            intent.putExtra("phone", binding.profilePhone.text.toString())
            intent.putExtra("dob", binding.profileDob.text.toString())
            intent.putExtra("address", binding.profileAddress.text.toString())
            intent.putExtra("emergencyName", binding.emergencyContactName.text.toString())
            intent.putExtra("emergencyPhone", binding.emergencyContactPhone.text.toString())
            intent.putExtra("emergencyRelationship", binding.emergencyContactRelationship.text.toString())
            intent.putExtra("cycleLength", binding.cycleLength.text.toString())
            intent.putExtra("periodDuration", binding.periodDuration.text.toString())
            intent.putExtra("flowLevel", binding.flowLevel.text.toString())
            intent.putExtra("bloodType", binding.bloodType.text.toString())
            intent.putExtra("height", binding.height.text.toString())
            intent.putExtra("weight", binding.weight.text.toString())
            intent.putExtra("medications", binding.medications.text.toString())
            intent.putExtra("allergies", binding.allergies.text.toString())
            intent.putExtra("healthConditions", binding.healthConditions.text.toString())
            // Add more as needed
            startActivity(intent)
        }

        binding.logoutButton.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
        }

        binding.cycleInfoCard.setOnClickListener {
            startActivity(Intent(this, PeriodTrackerActivity::class.java))
        }

        binding.healthInfoCard.setOnClickListener {
            startActivity(Intent(this, HealthInsightsActivity::class.java))
        }

        binding.symptomsCard.setOnClickListener {
            startActivity(Intent(this, SymptomsActivity::class.java))
        }
    }

    private fun loadUserProfile() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            showBasicInfo()
            return
        }

        lifecycleScope.launch {
            try {
                val userDoc = db.collection("users").document(userId).get().await()
                if (userDoc.exists()) {
                    val data = userDoc.data
                    if (data != null) {
                        displayProfileData(data)
                    } else {
                        showBasicInfo()
                    }
                } else {
                    showBasicInfo()
                }
            } catch (e: Exception) {
                showBasicInfo()
                Toast.makeText(this@ProfileActivity, "Error loading profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showBasicInfo() {
        val user = auth.currentUser
        binding.profileName.text = user?.displayName ?: "User"
        binding.profileEmail.text = user?.email ?: "No email"
        
        // Hide detailed sections
        binding.profileDetailsLayout.visibility = View.GONE
        binding.completeProfilePrompt.visibility = View.VISIBLE
    }

    private fun displayProfileData(data: Map<String, Any>) {
        binding.profileDetailsLayout.visibility = View.VISIBLE
        binding.completeProfilePrompt.visibility = View.GONE

        // Personal Information
        val personalInfo = data["personalInfo"] as? Map<String, Any>
        if (personalInfo != null) {
            binding.profileName.text = personalInfo["fullName"]?.toString() ?: "User"
            binding.profileEmail.text = personalInfo["email"]?.toString() ?: "No email"
            binding.profilePhone.text = personalInfo["phone"]?.toString() ?: "No phone"
            
            val dob = personalInfo["dateOfBirth"] as? Long
            if (dob != null) {
                binding.profileDob.text = dateFormat.format(Date(dob))
            } else {
                binding.profileDob.text = "Not set"
            }

            val address = personalInfo["address"]?.toString()
            if (!address.isNullOrBlank()) {
                binding.profileAddress.text = address
                binding.addressSection.visibility = View.VISIBLE
            } else {
                binding.addressSection.visibility = View.GONE
            }

            // Emergency Contact
            val emergencyContact = personalInfo["emergencyContact"] as? Map<String, Any>
            if (emergencyContact != null) {
                val emergencyName = emergencyContact["name"]?.toString()
                val emergencyPhone = emergencyContact["phone"]?.toString()
                val emergencyRelationship = emergencyContact["relationship"]?.toString()
                
                if (!emergencyName.isNullOrBlank() && !emergencyPhone.isNullOrBlank()) {
                    binding.emergencyContactName.text = emergencyName
                    binding.emergencyContactPhone.text = emergencyPhone
                    binding.emergencyContactRelationship.text = emergencyRelationship ?: ""
                    binding.emergencyContactSection.visibility = View.VISIBLE
                } else {
                    binding.emergencyContactSection.visibility = View.GONE
                }
            } else {
                binding.emergencyContactSection.visibility = View.GONE
            }
        }

        // Cycle Information
        val cycleInfo = data["cycleInfo"] as? Map<String, Any>
        if (cycleInfo != null) {
            val cycleLength = cycleInfo["cycleLength"]?.toString()
            val periodDuration = cycleInfo["periodDuration"]?.toString()
            val flowLevel = cycleInfo["flowLevel"]?.toString()
            
            if (!cycleLength.isNullOrBlank()) {
                binding.cycleLength.text = "$cycleLength days"
            }
            if (!periodDuration.isNullOrBlank()) {
                binding.periodDuration.text = "$periodDuration days"
            }
            if (!flowLevel.isNullOrBlank()) {
                binding.flowLevel.text = flowLevel
            }
        }

        // Health Information
        val healthInfo = data["healthInfo"] as? Map<String, Any>
        if (healthInfo != null) {
            val bloodType = healthInfo["bloodType"]?.toString()
            val height = healthInfo["height"]?.toString()
            val weight = healthInfo["weight"]?.toString()
            val medications = healthInfo["medications"]?.toString()
            val allergies = healthInfo["allergies"]?.toString()
            
            if (!bloodType.isNullOrBlank() && bloodType != "Unknown") {
                binding.bloodType.text = bloodType
            } else {
                binding.bloodType.text = "Not set"
            }
            
            if (!height.isNullOrBlank()) {
                binding.height.text = "$height cm"
            } else {
                binding.height.text = "Not set"
            }
            
            if (!weight.isNullOrBlank()) {
                binding.weight.text = "$weight kg"
            } else {
                binding.weight.text = "Not set"
            }

            if (!medications.isNullOrBlank()) {
                binding.medications.text = medications
                binding.medicationsSection.visibility = View.VISIBLE
            } else {
                binding.medicationsSection.visibility = View.GONE
            }

            if (!allergies.isNullOrBlank()) {
                binding.allergies.text = allergies
                binding.allergiesSection.visibility = View.VISIBLE
            } else {
                binding.allergiesSection.visibility = View.GONE
            }

            // Health Conditions
            val healthConditions = healthInfo["healthConditions"] as? List<String>
            if (!healthConditions.isNullOrEmpty()) {
                binding.healthConditions.text = healthConditions.joinToString(", ")
                binding.healthConditionsSection.visibility = View.VISIBLE
            } else {
                binding.healthConditionsSection.visibility = View.GONE
            }
        }

        // Preferences
        val preferences = data["preferences"] as? Map<String, Any>
        if (preferences != null) {
            val notifications = preferences["notifications"] as? Map<String, Any>
            if (notifications != null) {
                val periodReminders = notifications["periodReminders"] as? Boolean ?: false
                val symptomReminders = notifications["symptomReminders"] as? Boolean ?: false
                val healthTips = notifications["healthTips"] as? Boolean ?: false
                val medicationReminders = notifications["medicationReminders"] as? Boolean ?: false
                
                binding.periodRemindersStatus.text = if (periodReminders) "Enabled" else "Disabled"
                binding.symptomRemindersStatus.text = if (symptomReminders) "Enabled" else "Disabled"
                binding.healthTipsStatus.text = if (healthTips) "Enabled" else "Disabled"
                binding.medicationRemindersStatus.text = if (medicationReminders) "Enabled" else "Disabled"
            }
        }
    }

    fun onCompleteProfileClick(view: View) {
        startActivity(Intent(this, ProfileSetupActivity::class.java))
    }
} 