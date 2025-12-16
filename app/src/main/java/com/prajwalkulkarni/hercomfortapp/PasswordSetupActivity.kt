package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityPasswordSetupBinding

class PasswordSetupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPasswordSetupBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var email: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPasswordSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase Auth
        auth = Firebase.auth

        // Get email from intent
        email = intent.getStringExtra("EMAIL") ?: run {
            showToast("Email not provided")
            finish()
            return
        }

        // Display the email being used
        binding.emailTextView.text = email

        // Set up click listener for create account button
        binding.createAccountButton.setOnClickListener {
            val password = binding.passwordEditText.text.toString().trim()
            val confirmPassword = binding.confirmPasswordEditText.text.toString().trim()

            if (validatePasswords(password, confirmPassword)) {
                createAccount(email, password)
            }
        }
    }

    private fun validatePasswords(password: String, confirmPassword: String): Boolean {
        return when {
            password.isEmpty() -> {
                binding.passwordEditText.error = "Password cannot be empty"
                false
            }
            password.length < 8 -> {
                binding.passwordEditText.error = "Password must be at least 8 characters"
                false
            }
            confirmPassword.isEmpty() -> {
                binding.confirmPasswordEditText.error = "Please confirm your password"
                false
            }
            password != confirmPassword -> {
                binding.confirmPasswordEditText.error = "Passwords don't match"
                false
            }
            else -> true
        }
    }

    private fun createAccount(email: String, password: String) {
        showToast("Creating account...")

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Send email verification
                    sendEmailVerification()
                } else {
                    // If sign in fails, display a message to the user.
                    showToast("Authentication failed: ${task.exception?.message}")
                }
            }
    }

    private fun sendEmailVerification() {
        val user = auth.currentUser
        user?.sendEmailVerification()
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    showToast("Verification email sent to $email")
                    navigateToEmailVerification()
                } else {
                    showToast("Failed to send verification email")
                }
            }
    }

    private fun navigateToEmailVerification() {
        val intent = Intent(this, EmailVerificationActivity::class.java).apply {
            putExtra("EMAIL", email)
        }
        startActivity(intent)
        finish()
    }

    private fun navigateToProfileSetup() {
        val intent = Intent(this, ProfileSetupActivity::class.java).apply {
            putExtra("EMAIL", email)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}