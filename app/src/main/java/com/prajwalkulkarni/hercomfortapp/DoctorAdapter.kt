package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemDoctorBinding
import kotlinx.coroutines.launch

class DoctorAdapter(
    private val doctors: List<Doctor>,
    private val onDoctorClick: (Doctor) -> Unit
) : RecyclerView.Adapter<DoctorAdapter.DoctorViewHolder>() {

    inner class DoctorViewHolder(private val binding: ItemDoctorBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(doctor: Doctor) {
            binding.doctorName.text = doctor.name
            binding.doctorSpecialization.text = doctor.specialization
            binding.doctorRating.text = "★ ${doctor.rating}"
            binding.doctorDistance.text = doctor.distance
            binding.doctorAvailability.text = doctor.availability
            binding.doctorDescription.text = doctor.description
            binding.consultationFee.text = doctor.consultationFee
            
            // TODO: Load doctor image using Glide or Picasso
            // For now, using placeholder
            binding.doctorImage.setImageResource(android.R.drawable.ic_menu_myplaces)
            
            binding.doctorCard.setOnClickListener {
                onDoctorClick(doctor)
            }
            
            binding.bookAppointmentButton.setOnClickListener {
                // Implement booking functionality
                binding.bookAppointmentButton.text = "Booked ✓"
                binding.bookAppointmentButton.isEnabled = false
                
                // Book appointment in Firebase
                val userId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                if (userId != null) {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        try {
                            val firebaseManager = FirebaseManager()
                            val appointmentData = mapOf(
                                "userId" to userId,
                                "doctorId" to doctor.id,
                                "doctorName" to doctor.name,
                                "appointmentDate" to java.util.Date(),
                                "status" to "Confirmed",
                                "consultationFee" to doctor.consultationFee
                            )
                            
                            firebaseManager.bookAppointment(userId, doctor.id, appointmentData)
                            
                            // Show success message on main thread
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(
                                    binding.root.context,
                                    "Appointment booked with ${doctor.name}!",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (e: Exception) {
                            // Show error message on main thread
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(
                                    binding.root.context,
                                    "Error booking appointment: ${e.message}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                // Reset button
                                binding.bookAppointmentButton.text = "Book Appointment"
                                binding.bookAppointmentButton.isEnabled = true
                            }
                        }
                    }
                } else {
                    android.widget.Toast.makeText(
                        binding.root.context,
                        "Please login to book appointments",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    // Reset button
                    binding.bookAppointmentButton.text = "Book Appointment"
                    binding.bookAppointmentButton.isEnabled = true
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DoctorViewHolder {
        val binding = ItemDoctorBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DoctorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DoctorViewHolder, position: Int) {
        holder.bind(doctors[position])
    }

    override fun getItemCount(): Int = doctors.size
} 