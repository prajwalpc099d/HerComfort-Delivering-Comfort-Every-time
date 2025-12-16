package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityDoctorFinderBinding
import kotlinx.coroutines.launch

class DoctorFinderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorFinderBinding
    private val auth = Firebase.auth
    private val firebaseManager = FirebaseManager()

    private var doctors = listOf<Doctor>()
    private var filteredDoctors = mutableListOf<Doctor>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            navigateToMainActivity()
            return
        }

        binding = ActivityDoctorFinderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        loadDoctors()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Find Doctors"
        binding.locationText.text = "📍 Mumbai, Maharashtra"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.searchButton.setOnClickListener {
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchDoctors(query)
            } else {
                filteredDoctors.clear()
                filteredDoctors.addAll(doctors)
                updateUI()
            }
        }

        binding.filterButton.setOnClickListener {
            showFilterOptions()
        }

        binding.searchEditText.setOnEditorActionListener { _, _, _ ->
            val query = binding.searchEditText.text.toString().trim()
            if (query.isNotEmpty()) {
                searchDoctors(query)
            }
            true
        }
    }

    private fun setupRecyclerView() {
        val doctorAdapter = DoctorAdapter(filteredDoctors) { doctor ->
            navigateToDoctorDetail(doctor)
        }
        binding.doctorsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@DoctorFinderActivity)
            adapter = doctorAdapter
        }
    }

    private fun loadDoctors() {
        lifecycleScope.launch {
            try {
                // Show loading state
                showLoading(true)
                
                // Initialize sample data if needed
                firebaseManager.initializeSampleData()
                
                // Load doctors from Firebase
                doctors = firebaseManager.getDoctors()
                filteredDoctors.clear()
                filteredDoctors.addAll(doctors)
                
                // Update UI based on results
                updateUI()
                
            } catch (e: Exception) {
                // Handle permission denied or other errors gracefully
                showNoDoctorsFound()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun searchDoctors(query: String) {
        lifecycleScope.launch {
            try {
                // Show loading state
                showLoading(true)
                
                val searchResults = firebaseManager.searchDoctors(query)
                filteredDoctors.clear()
                filteredDoctors.addAll(searchResults)
                
                // Update UI based on results
                updateUI()
                
            } catch (e: Exception) {
                // Handle permission denied or other errors gracefully
                showNoDoctorsFound()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateUI() {
        if (filteredDoctors.isEmpty()) {
            showNoDoctorsFound()
        } else {
            showDoctorsList()
            binding.doctorsRecyclerView.adapter?.notifyDataSetChanged()
        }
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.doctorsRecyclerView.visibility = if (show) View.GONE else View.VISIBLE
        binding.noDoctorsLayout.visibility = View.GONE
    }

    private fun showNoDoctorsFound() {
        binding.doctorsRecyclerView.visibility = View.GONE
        binding.progressBar.visibility = View.GONE
        binding.noDoctorsLayout.visibility = View.VISIBLE
        
        // Show appropriate message based on context
        val searchQuery = binding.searchEditText.text.toString().trim()
        if (searchQuery.isNotEmpty()) {
            binding.noDoctorsTitle.text = "No Doctors Found"
            binding.noDoctorsMessage.text = "No doctors found matching '$searchQuery'. Try a different search term."
        } else {
            binding.noDoctorsTitle.text = "No Nearby Doctors Found"
            binding.noDoctorsMessage.text = "We couldn't find any doctors in your area at the moment. Please try again later or check back soon."
        }
    }

    private fun showDoctorsList() {
        binding.doctorsRecyclerView.visibility = View.VISIBLE
        binding.progressBar.visibility = View.GONE
        binding.noDoctorsLayout.visibility = View.GONE
    }

    private fun showFilterOptions() {
        // TODO: Create filter dialog
        Toast.makeText(this, "Filter Options - Coming Soon!", Toast.LENGTH_SHORT).show()
    }

    private fun navigateToDoctorDetail(doctor: Doctor) {
        // TODO: Create DoctorDetailActivity
        Toast.makeText(this, "Opening ${doctor.name}", Toast.LENGTH_SHORT).show()
        // startActivity(Intent(this, DoctorDetailActivity::class.java).apply {
        //     putExtra("DOCTOR_ID", doctor.id)
        // })
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}

// Data classes
data class Doctor(
    val id: String,
    val name: String,
    val specialization: String,
    val rating: String,
    val distance: String,
    val availability: String,
    val description: String,
    val consultationFee: String,
    val imageUrl: String
) 