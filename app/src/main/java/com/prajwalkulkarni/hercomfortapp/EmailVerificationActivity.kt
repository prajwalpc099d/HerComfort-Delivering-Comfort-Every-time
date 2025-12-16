package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityEmailVerificationBinding

class EmailVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmailVerificationBinding
    private lateinit var auth: FirebaseAuth
    private var email: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmailVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Get email from intent
        email = intent.getStringExtra("EMAIL") ?: auth.currentUser?.email ?: "No Email"
        binding.emailTextView.text = email

        // Send verification link immediately (only if not verified)
        if (auth.currentUser != null && !auth.currentUser!!.isEmailVerified) {
            sendVerificationEmail()
        } else if (auth.currentUser?.isEmailVerified == true) {
            // User is already verified, go to profile setup
            navigateToProfileSetup()
        }

        binding.verifyButton.setOnClickListener {
            checkEmailVerification()
        }

        binding.resendCodeButton.setOnClickListener {
            sendVerificationEmail()
        }

        // Hide the code input since Firebase doesn't use manual codes for email link
        binding.verificationCodeLayout.visibility = View.GONE
    }

    private fun checkEmailVerification() {
        binding.verifyButton.isEnabled = false
        binding.verifyButton.text = "Checking..."
        
        // Reload the user to get the latest email verification status
        auth.currentUser?.reload()?.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                if (auth.currentUser?.isEmailVerified == true) {
                    Toast.makeText(this, "Email verified successfully!", Toast.LENGTH_SHORT).show()
                    navigateToProfileSetup()
                } else {
                    Toast.makeText(this, "Please verify your email by clicking the link in your inbox.", Toast.LENGTH_LONG).show()
                    binding.verifyButton.isEnabled = true
                    binding.verifyButton.text = "Verify Email"
                }
            } else {
                Toast.makeText(this, "Failed to check verification status. Please try again.", Toast.LENGTH_SHORT).show()
                binding.verifyButton.isEnabled = true
                binding.verifyButton.text = "Verify Email"
            }
        }
    }

    private fun sendVerificationEmail() {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "User not found. Please try signing up again.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.resendCodeButton.isEnabled = false
        binding.resendCodeButton.text = "Sending..."

        user.sendEmailVerification()?.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, "Verification email sent to $email", Toast.LENGTH_LONG).show()
                binding.resendCodeButton.isEnabled = true
                binding.resendCodeButton.text = "Resend Verification Email"
            } else {
                Toast.makeText(this, "Failed to send verification email: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                binding.resendCodeButton.isEnabled = true
                binding.resendCodeButton.text = "Resend Verification Email"
            }
        }
    }

    private fun navigateToProfileSetup() {
        startActivity(Intent(this, ProfileSetupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
