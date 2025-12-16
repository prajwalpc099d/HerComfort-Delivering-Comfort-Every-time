package com.prajwalkulkarni.hercomfortapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityHealthInsightsBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import android.content.Intent

class HealthInsightsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHealthInsightsBinding
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()

    private var currentPhase = "Luteal Phase"
    private var cycleLength = 28
    private var lastPeriodDate = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHealthInsightsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        val phaseFromIntent = intent.getStringExtra("currentPhase")
        if (phaseFromIntent != null) {
            currentPhase = phaseFromIntent
            updateInsights()
        } else {
            loadUserData()
        }
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Health Insights"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.trackMoodButton.setOnClickListener {
            trackMood()
        }

        binding.trackSymptomsButton.setOnClickListener {
            trackSymptoms()
        }

        binding.viewHistoryButton.setOnClickListener {
            viewHistory()
        }
    }

    private fun loadUserData() {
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
                            lastPeriodDate = settings["lastPeriodDate"]?.toString() ?: ""
                            
                            // Calculate current phase
                            if (lastPeriodDate.isNotEmpty()) {
                                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                try {
                                    val lastPeriod = dateFormat.parse(lastPeriodDate)
                                    val daysSinceLastPeriod = ((Calendar.getInstance().timeInMillis - lastPeriod.time) / (1000 * 60 * 60 * 24)).toInt()
                                    currentPhase = when {
                                        daysSinceLastPeriod <= 7 -> "Menstrual Phase"
                                        daysSinceLastPeriod <= 14 -> "Follicular Phase"
                                        daysSinceLastPeriod <= 21 -> "Ovulation Phase"
                                        else -> "Luteal Phase"
                                    }
                                } catch (e: Exception) {
                                    // Use default phase if date parsing fails
                                }
                            }
                            
                            updateInsights()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@HealthInsightsActivity, "Error loading data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateInsights() {
        binding.phaseTitle.text = currentPhase
        binding.phaseDescription.text = getPhaseDescription(currentPhase)
        
        // Update insights based on phase
        val insights = getPhaseInsights(currentPhase)
        binding.insightsText.text = insights
        
        // Update recommendations
        val recommendations = getPhaseRecommendations(currentPhase)
        binding.recommendationsText.text = recommendations
        
        // Update nutrition tips
        val nutritionTips = getNutritionTips(currentPhase)
        binding.nutritionText.text = nutritionTips
        
        // Update exercise tips
        val exerciseTips = getExerciseTips(currentPhase)
        binding.exerciseText.text = exerciseTips
    }

    private fun getPhaseDescription(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "Days 1-7: Your period is here. Energy levels are typically lower."
            "Follicular Phase" -> "Days 8-14: Rising estrogen levels boost energy and creativity."
            "Ovulation Phase" -> "Days 15-21: Peak fertility and highest energy levels."
            "Luteal Phase" -> "Days 22-28: Progesterone rises, energy may decrease, PMS possible."
            else -> "Track your cycle to get personalized insights."
        }
    }

    private fun getPhaseInsights(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "• Iron levels may be lower - consider iron-rich foods\n• Rest is important - listen to your body\n• Gentle exercise like yoga or walking is beneficial\n• Stay hydrated to help with bloating"
            "Follicular Phase" -> "• Energy levels are rising - great time for new projects\n• Creativity and social energy are high\n• Good time for strength training and cardio\n• Focus on protein-rich foods for muscle building"
            "Ovulation Phase" -> "• Peak energy and confidence levels\n• Best time for high-intensity workouts\n• Communication skills are enhanced\n• Focus on balanced nutrition"
            "Luteal Phase" -> "• Energy may decrease as progesterone rises\n• PMS symptoms may appear\n• Cravings for carbs and sweets are common\n• Gentle exercise and stress management are key"
            else -> "Track your cycle regularly to get personalized insights."
        }
    }

    private fun getPhaseRecommendations(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "• Prioritize rest and self-care\n• Use heating pads for cramps\n• Practice gentle yoga or meditation\n• Stay warm and comfortable"
            "Follicular Phase" -> "• Start new projects or hobbies\n• Plan social activities\n• Try new workout routines\n• Focus on personal growth"
            "Ovulation Phase" -> "• Schedule important meetings or presentations\n• Plan high-energy activities\n• Focus on relationship building\n• Take on challenging tasks"
            "Luteal Phase" -> "• Practice stress management techniques\n• Prepare for your period\n• Focus on comfort foods in moderation\n• Plan relaxing activities"
            else -> "Continue tracking your cycle for personalized recommendations."
        }
    }

    private fun getNutritionTips(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "• Iron-rich foods: spinach, red meat, lentils\n• Vitamin C to help iron absorption\n• Magnesium for muscle relaxation\n• Stay hydrated with water and herbal teas"
            "Follicular Phase" -> "• Protein for muscle building\n• Complex carbs for sustained energy\n• Omega-3 fatty acids for brain health\n• Colorful fruits and vegetables"
            "Ovulation Phase" -> "• Balanced meals with all macronutrients\n• Antioxidant-rich foods\n• Adequate protein for energy\n• Stay hydrated"
            "Luteal Phase" -> "• Complex carbs to manage cravings\n• Magnesium-rich foods\n• B vitamins for mood support\n• Limit caffeine and alcohol"
            else -> "Focus on a balanced diet with plenty of fruits, vegetables, and whole grains."
        }
    }

    private fun getExerciseTips(phase: String): String {
        return when (phase) {
            "Menstrual Phase" -> "• Gentle yoga or stretching\n• Walking or light cardio\n• Swimming (if comfortable)\n• Listen to your body - rest if needed"
            "Follicular Phase" -> "• Strength training\n• High-intensity cardio\n• Team sports\n• Try new workout classes"
            "Ovulation Phase" -> "• Peak performance workouts\n• High-intensity training\n• Competitive sports\n• Push your limits safely"
            "Luteal Phase" -> "• Moderate cardio\n• Pilates or barre\n• Walking or cycling\n• Focus on consistency over intensity"
            else -> "Aim for 150 minutes of moderate exercise per week."
        }
    }

    private fun trackMood() {
        startActivity(Intent(this, MoodTrackingActivity::class.java))
    }

    private fun trackSymptoms() {
        startActivity(Intent(this, SymptomsActivity::class.java))
    }

    private fun viewHistory() {
        startActivity(Intent(this, HistoryActivity::class.java))
    }
} 