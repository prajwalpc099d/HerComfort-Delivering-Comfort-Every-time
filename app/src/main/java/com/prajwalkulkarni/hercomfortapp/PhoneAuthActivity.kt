package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import java.util.concurrent.TimeUnit

class PhoneAuthActivity : AppCompatActivity() {

    private lateinit var phoneNumberEditText: EditText
    private lateinit var otpEditText: EditText
    private lateinit var sendOtpButton: Button
    private lateinit var verifyOtpButton: Button
    private lateinit var resendOtpButton: Button
    private lateinit var progressBar: ProgressBar

    private lateinit var auth: FirebaseAuth
    private var storedVerificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_phone_sign_in)

        phoneNumberEditText = findViewById(R.id.phoneNumberEditText)
        otpEditText = findViewById(R.id.otpEditText)
        sendOtpButton = findViewById(R.id.sendOtpButton)
        verifyOtpButton = findViewById(R.id.verifyOtpButton)
        resendOtpButton = findViewById(R.id.resendOtpButton)
        progressBar = findViewById(R.id.progressBar)

        auth = FirebaseAuth.getInstance()

        // Hide OTP inputs initially
        otpEditText.visibility = View.GONE
        verifyOtpButton.visibility = View.GONE
        resendOtpButton.visibility = View.GONE

        phoneNumberEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                sendOtpButton.isEnabled = s?.length == 10
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) { }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { }
        })

        sendOtpButton.setOnClickListener {
            val phoneNumber = "+91${phoneNumberEditText.text.toString().trim()}"
            if (phoneNumber.length == 13) {
                sendVerificationCode(phoneNumber)
            } else {
                showToast("Enter valid 10-digit number")
            }
        }

        verifyOtpButton.setOnClickListener {
            val code = otpEditText.text.toString().trim()
            if (code.isNotEmpty() && storedVerificationId != null) {
                verifyCode(code)
            } else {
                showToast("Invalid code or Verification ID missing")
            }
        }

        resendOtpButton.setOnClickListener {
            val phoneNumber = "+91${phoneNumberEditText.text.toString().trim()}"
            if (resendToken != null) {
                resendVerificationCode(phoneNumber, resendToken!!)
            } else {
                showToast("Resend token not available yet. Try sending OTP again.")
            }
        }
    }

    private fun sendVerificationCode(phoneNumber: String) {
        progressBar.visibility = View.VISIBLE
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private fun resendVerificationCode(phoneNumber: String, token: PhoneAuthProvider.ForceResendingToken) {
        progressBar.visibility = View.VISIBLE
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(callbacks)
            .setForceResendingToken(token)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            progressBar.visibility = View.GONE
            showToast("Auto-verification completed!")
            signInWithPhoneAuthCredential(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            progressBar.visibility = View.GONE
            showToast("Verification failed: ${e.localizedMessage}")
        }

        override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
            super.onCodeSent(verificationId, token)
            progressBar.visibility = View.GONE

            storedVerificationId = verificationId
            resendToken = token

            otpEditText.visibility = View.VISIBLE
            verifyOtpButton.visibility = View.VISIBLE
            resendOtpButton.visibility = View.VISIBLE

            showToast("OTP sent! Check your messages.")
        }
    }

    private fun verifyCode(code: String) {
        progressBar.visibility = View.VISIBLE
        val credential = PhoneAuthProvider.getCredential(storedVerificationId!!, code)
        signInWithPhoneAuthCredential(credential)
    }

    private fun signInWithPhoneAuthCredential(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                progressBar.visibility = View.GONE
                if (task.isSuccessful) {
                    val user = task.result?.user
                    showToast("Verified! ${user?.phoneNumber}")
                    navigateToProfileSetUp()
                } else {
                    showToast("Sign-in failed: ${task.exception?.message}")
                }
            }
    }

    private fun navigateToProfileSetUp() {
        startActivity(Intent(this, ProfileSetupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
