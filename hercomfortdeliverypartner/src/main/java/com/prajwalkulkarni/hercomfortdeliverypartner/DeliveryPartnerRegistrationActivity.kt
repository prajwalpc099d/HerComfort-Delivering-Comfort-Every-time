package com.prajwalkulkarni.hercomfortdeliverypartner

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class DeliveryPartnerRegistrationActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    // Personal Information
    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhoneNumber: TextInputEditText
    private lateinit var etDateOfBirth: TextInputEditText
    private lateinit var etAddress: TextInputEditText
    private lateinit var etCity: TextInputEditText
    private lateinit var etState: TextInputEditText
    private lateinit var etPincode: TextInputEditText
    
    // Vehicle Information
    private lateinit var etVehicleType: TextInputEditText
    private lateinit var etVehicleNumber: TextInputEditText
    private lateinit var etVehicleModel: TextInputEditText
    private lateinit var etVehicleColor: TextInputEditText
    
    // Documents
    private lateinit var etAadharNumber: TextInputEditText
    private lateinit var etPANNumber: TextInputEditText
    private lateinit var etDrivingLicense: TextInputEditText
    
    // Emergency Contact
    private lateinit var etEmergencyContactName: TextInputEditText
    private lateinit var etEmergencyContactPhone: TextInputEditText
    private lateinit var etEmergencyContactRelation: TextInputEditText
    
    // Banking Information
    private lateinit var etBankName: TextInputEditText
    private lateinit var etAccountNumber: TextInputEditText
    private lateinit var etIFSCCode: TextInputEditText
    private lateinit var etAccountHolderName: TextInputEditText
    
    // Terms and Conditions
    private lateinit var etTermsAccepted: TextInputEditText
    
    private lateinit var btnRegister: MaterialButton
    private lateinit var btnBack: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_partner_registration)

        // Initialize Firebase
        try {
            auth = FirebaseAuth.getInstance()
            db = FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase initialization failed: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setupViews()
        setupClickListeners()
    }

    private fun setupViews() {
        try {
            // Personal Information
            etFullName = findViewById(R.id.etFullName)
            etEmail = findViewById(R.id.etEmail)
            etPhoneNumber = findViewById(R.id.etPhoneNumber)
            etDateOfBirth = findViewById(R.id.etDateOfBirth)
            etAddress = findViewById(R.id.etAddress)
            etCity = findViewById(R.id.etCity)
            etState = findViewById(R.id.etState)
            etPincode = findViewById(R.id.etPincode)
            
            // Vehicle Information
            etVehicleType = findViewById(R.id.etVehicleType)
            etVehicleNumber = findViewById(R.id.etVehicleNumber)
            etVehicleModel = findViewById(R.id.etVehicleModel)
            etVehicleColor = findViewById(R.id.etVehicleColor)
            
            // Documents
            etAadharNumber = findViewById(R.id.etAadharNumber)
            etPANNumber = findViewById(R.id.etPANNumber)
            etDrivingLicense = findViewById(R.id.etDrivingLicense)
            
            // Emergency Contact
            etEmergencyContactName = findViewById(R.id.etEmergencyContactName)
            etEmergencyContactPhone = findViewById(R.id.etEmergencyContactPhone)
            etEmergencyContactRelation = findViewById(R.id.etEmergencyContactRelation)
            
            // Banking Information
            etBankName = findViewById(R.id.etBankName)
            etAccountNumber = findViewById(R.id.etAccountNumber)
            etIFSCCode = findViewById(R.id.etIFSCCode)
            etAccountHolderName = findViewById(R.id.etAccountHolderName)
            
            // Terms
            etTermsAccepted = findViewById(R.id.etTermsAccepted)
            
            // Buttons
            btnRegister = findViewById(R.id.btnRegister)
            btnBack = findViewById(R.id.btnBack)
        } catch (e: Exception) {
            Toast.makeText(this, "Error setting up views: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupClickListeners() {
        btnRegister.setOnClickListener {
            if (validateInputs()) {
                performRegistration()
            }
        }
        
        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun validateInputs(): Boolean {
        try {
            // Personal Information Validation
            if (TextUtils.isEmpty(etFullName.text)) {
                etFullName.error = "Full name is required"
                return false
            }
            
            if (TextUtils.isEmpty(etEmail.text) || !Patterns.EMAIL_ADDRESS.matcher(etEmail.text.toString()).matches()) {
                etEmail.error = "Valid email is required"
                return false
            }
            
            if (TextUtils.isEmpty(etPhoneNumber.text) || etPhoneNumber.text.toString().length < 10) {
                etPhoneNumber.error = "Valid phone number is required"
                return false
            }
            
            if (TextUtils.isEmpty(etDateOfBirth.text)) {
                etDateOfBirth.error = "Date of birth is required"
                return false
            }
            
            if (TextUtils.isEmpty(etAddress.text)) {
                etAddress.error = "Address is required"
                return false
            }
            
            if (TextUtils.isEmpty(etCity.text)) {
                etCity.error = "City is required"
                return false
            }
            
            if (TextUtils.isEmpty(etState.text)) {
                etState.error = "State is required"
                return false
            }
            
            if (TextUtils.isEmpty(etPincode.text) || etPincode.text.toString().length != 6) {
                etPincode.error = "Valid 6-digit pincode is required"
                return false
            }
            
            // Vehicle Information Validation
            if (TextUtils.isEmpty(etVehicleType.text)) {
                etVehicleType.error = "Vehicle type is required"
                return false
            }
            
            if (TextUtils.isEmpty(etVehicleNumber.text)) {
                etVehicleNumber.error = "Vehicle number is required"
                return false
            }
            
            if (TextUtils.isEmpty(etVehicleModel.text)) {
                etVehicleModel.error = "Vehicle model is required"
                return false
            }
            
            if (TextUtils.isEmpty(etVehicleColor.text)) {
                etVehicleColor.error = "Vehicle color is required"
                return false
            }
            
            // Documents Validation
            if (TextUtils.isEmpty(etAadharNumber.text) || etAadharNumber.text.toString().length != 12) {
                etAadharNumber.error = "Valid 12-digit Aadhar number is required"
                return false
            }
            
            if (TextUtils.isEmpty(etPANNumber.text) || etPANNumber.text.toString().length != 10) {
                etPANNumber.error = "Valid 10-character PAN number is required"
                return false
            }
            
            if (TextUtils.isEmpty(etDrivingLicense.text)) {
                etDrivingLicense.error = "Driving license number is required"
                return false
            }
            
            // Emergency Contact Validation
            if (TextUtils.isEmpty(etEmergencyContactName.text)) {
                etEmergencyContactName.error = "Emergency contact name is required"
                return false
            }
            
            if (TextUtils.isEmpty(etEmergencyContactPhone.text) || etEmergencyContactPhone.text.toString().length < 10) {
                etEmergencyContactPhone.error = "Valid emergency contact phone is required"
                return false
            }
            
            if (TextUtils.isEmpty(etEmergencyContactRelation.text)) {
                etEmergencyContactRelation.error = "Emergency contact relation is required"
                return false
            }
            
            // Banking Information Validation
            if (TextUtils.isEmpty(etBankName.text)) {
                etBankName.error = "Bank name is required"
                return false
            }
            
            if (TextUtils.isEmpty(etAccountNumber.text) || etAccountNumber.text.toString().length < 9) {
                etAccountNumber.error = "Valid account number is required"
                return false
            }
            
            if (TextUtils.isEmpty(etIFSCCode.text) || etIFSCCode.text.toString().length != 11) {
                etIFSCCode.error = "Valid 11-character IFSC code is required"
                return false
            }
            
            if (TextUtils.isEmpty(etAccountHolderName.text)) {
                etAccountHolderName.error = "Account holder name is required"
                return false
            }
            
            // Terms Validation
            if (TextUtils.isEmpty(etTermsAccepted.text) || etTermsAccepted.text.toString().lowercase() != "yes") {
                etTermsAccepted.error = "Please accept terms and conditions by typing 'YES'"
                return false
            }
            
            return true
        } catch (e: Exception) {
            Toast.makeText(this, "Validation error: ${e.message}", Toast.LENGTH_LONG).show()
            return false
        }
    }

    private fun performRegistration() {
        btnRegister.isEnabled = false
        btnRegister.text = "Registering..."
        
        try {
            // Create anonymous authentication for delivery partner
            auth.signInAnonymously()
                .addOnSuccessListener { result ->
                    val user = result.user
                    if (user != null) {
                        saveDeliveryPartnerData(user.uid)
                    } else {
                        showError("Registration failed: User creation failed")
                    }
                }
                .addOnFailureListener { e ->
                    showError("Registration failed: ${e.message}")
                }
        } catch (e: Exception) {
            showError("Registration failed: ${e.message}")
        }
    }

    private fun saveDeliveryPartnerData(userId: String) {
        try {
            val deliveryPartnerData = hashMapOf(
                // Personal Information
                "fullName" to etFullName.text.toString(),
                "email" to etEmail.text.toString(),
                "phoneNumber" to etPhoneNumber.text.toString(),
                "dateOfBirth" to etDateOfBirth.text.toString(),
                "address" to etAddress.text.toString(),
                "city" to etCity.text.toString(),
                "state" to etState.text.toString(),
                "pincode" to etPincode.text.toString(),
                
                // Vehicle Information
                "vehicleType" to etVehicleType.text.toString(),
                "vehicleNumber" to etVehicleNumber.text.toString(),
                "vehicleModel" to etVehicleModel.text.toString(),
                "vehicleColor" to etVehicleColor.text.toString(),
                
                // Documents
                "aadharNumber" to etAadharNumber.text.toString(),
                "panNumber" to etPANNumber.text.toString(),
                "drivingLicense" to etDrivingLicense.text.toString(),
                
                // Emergency Contact
                "emergencyContactName" to etEmergencyContactName.text.toString(),
                "emergencyContactPhone" to etEmergencyContactPhone.text.toString(),
                "emergencyContactRelation" to etEmergencyContactRelation.text.toString(),
                
                // Banking Information
                "bankName" to etBankName.text.toString(),
                "accountNumber" to etAccountNumber.text.toString(),
                "ifscCode" to etIFSCCode.text.toString(),
                "accountHolderName" to etAccountHolderName.text.toString(),
                
                // Status and Metadata
                "status" to "Pending",
                "isOnline" to false,
                "isVerified" to false,
                "rating" to 0.0,
                "totalDeliveries" to 0,
                "totalEarnings" to 0.0,
                "memberSince" to SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()),
                "createdAt" to com.google.firebase.Timestamp.now(),
                "updatedAt" to com.google.firebase.Timestamp.now(),
                
                // Terms
                "termsAccepted" to true,
                "termsAcceptedDate" to com.google.firebase.Timestamp.now()
            )

            db.collection("delivery_partners")
                .document(userId)
                .set(deliveryPartnerData)
                .addOnSuccessListener {
                    showSuccess("Registration successful! Your application is under review.")
                    // Navigate to main activity
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    showError("Failed to save registration data: ${e.message}")
                }
        } catch (e: Exception) {
            showError("Failed to prepare registration data: ${e.message}")
        }
    }

    private fun showSuccess(message: String) {
        btnRegister.isEnabled = true
        btnRegister.text = "Register"
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun showError(message: String) {
        btnRegister.isEnabled = true
        btnRegister.text = "Register"
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
} 