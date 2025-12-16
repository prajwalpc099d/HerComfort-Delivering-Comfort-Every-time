package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityPaymentMethodBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.os.Parcel
import android.os.Parcelable

class PaymentMethodActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentMethodBinding
    private val auth = Firebase.auth
    private val paymentMethods = mutableListOf<PaymentMethod>()
    private lateinit var paymentAdapter: PaymentMethodAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            finish()
            return
        }

        binding = ActivityPaymentMethodBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Debug: Check installed UPI apps
        debugInstalledApps()

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        loadPaymentMethods()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Payment Methods"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.addPaymentButton.setOnClickListener {
            showAddPaymentDialog()
        }
    }

    private fun setupRecyclerView() {
        paymentAdapter = PaymentMethodAdapter(paymentMethods) { paymentMethod ->
            if (paymentMethod.type == "UPI") {
                handleUPIPayment(paymentMethod)
            } else {
                selectPaymentMethod(paymentMethod)
            }
        }
        binding.paymentMethodsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@PaymentMethodActivity)
            adapter = paymentAdapter
        }
    }

    private fun handleUPIPayment(paymentMethod: PaymentMethod) {
        showUPIAppSelectionDialog(paymentMethod)
    }

    private fun showUPIAppSelectionDialog(paymentMethod: PaymentMethod) {
        val upiApps = mutableListOf<String>()
        
        // Check which UPI apps are available with correct package names
        val googlePayInstalled = isAppInstalled("com.google.android.apps.nbu.paisa.user")
        val phonePeInstalled = isAppInstalled("net.one97.paytm")
        
        // Debug logging
        android.util.Log.d("PaymentMethodActivity", "Google Pay installed: $googlePayInstalled")
        android.util.Log.d("PaymentMethodActivity", "PhonePe installed: $phonePeInstalled")
        
        if (googlePayInstalled) {
            upiApps.add("Google Pay")
        }
        if (phonePeInstalled) {
            upiApps.add("PhonePe")
        }
        
        // Also check alternative package names
        val alternativeGooglePay = isAppInstalled("com.google.android.apps.nbu.paisa")
        val alternativePhonePe = isAppInstalled("com.phonepe.app")
        
        android.util.Log.d("PaymentMethodActivity", "Alternative Google Pay installed: $alternativeGooglePay")
        android.util.Log.d("PaymentMethodActivity", "Alternative PhonePe installed: $alternativePhonePe")
        
        if (alternativeGooglePay && !googlePayInstalled) {
            upiApps.add("Google Pay")
        }
        if (alternativePhonePe && !phonePeInstalled) {
            upiApps.add("PhonePe")
        }
        
        // If no specific apps found, try to find any UPI-capable apps
        if (upiApps.isEmpty()) {
            val upiCapableApps = findUPICapableApps()
            upiApps.addAll(upiCapableApps)
        }
        
        if (upiApps.isEmpty()) {
            // No UPI apps installed, show option to install
            showUPIInstallDialog(paymentMethod)
        } else {
            // Show available UPI apps
            upiApps.add("Install from Play Store")
            
            AlertDialog.Builder(this)
                .setTitle("Select UPI App")
                .setItems(upiApps.toTypedArray()) { _, which ->
                    when (which) {
                        0 -> {
                            if (upiApps[0] == "Google Pay") {
                                openGooglePay(paymentMethod.number)
                            } else if (upiApps[0] == "PhonePe") {
                                openPhonePe(paymentMethod.number)
                            } else {
                                openGenericUPI(paymentMethod.number, upiApps[0])
                            }
                        }
                        1 -> {
                            if (upiApps.size > 2) { // More than 2 options (including "Install from Play Store")
                                if (upiApps[1] == "Google Pay") {
                                    openGooglePay(paymentMethod.number)
                                } else if (upiApps[1] == "PhonePe") {
                                    openPhonePe(paymentMethod.number)
                                } else {
                                    openGenericUPI(paymentMethod.number, upiApps[1])
                                }
                            } else {
                                showUPIInstallDialog(paymentMethod)
                            }
                        }
                        else -> {
                            showUPIInstallDialog(paymentMethod)
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun showUPIInstallDialog(paymentMethod: PaymentMethod) {
        AlertDialog.Builder(this)
            .setTitle("Install UPI App")
            .setMessage("No UPI apps found on your device. Would you like to install Google Pay or PhonePe?")
            .setPositiveButton("Google Pay") { _, _ ->
                openPlayStore("com.google.android.apps.nbu.paisa.user")
            }
            .setNegativeButton("PhonePe") { _, _ ->
                openPlayStore("net.one97.paytm")
            }
            .setNeutralButton("Cancel", null)
            .show()
    }

    private fun isAppInstalled(packageName: String): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            android.util.Log.d("PaymentMethodActivity", "App found: $packageName")
            true
        } catch (e: PackageManager.NameNotFoundException) {
            android.util.Log.d("PaymentMethodActivity", "App not found: $packageName")
            false
        }
    }

    private fun debugInstalledApps() {
        // Debug method to check for common UPI app package names
        val upiPackageNames = listOf(
            "com.google.android.apps.nbu.paisa.user",
            "com.google.android.apps.nbu.paisa",
            "net.one97.paytm",
            "com.phonepe.app",
            "com.phonepe.app",
            "com.whatsapp",
            "com.axis.bank.android",
            "com.hdfcbank.hdfcpay",
            "com.icici.bank.imobile",
            "com.sbi.SBIFreedomPlus"
        )
        
        android.util.Log.d("PaymentMethodActivity", "=== Checking UPI Apps ===")
        for (packageName in upiPackageNames) {
            val installed = isAppInstalled(packageName)
            android.util.Log.d("PaymentMethodActivity", "$packageName: $installed")
        }
        
        // Also check all installed apps for UPI-related keywords
        val installedApps = packageManager.getInstalledPackages(0)
        val upiRelatedApps = installedApps.filter { packageInfo -> 
            val appInfo = packageInfo.applicationInfo
            val appName = appInfo?.loadLabel(packageManager)?.toString() ?: ""
            
            appName.contains("pay", ignoreCase = true) ||
            appName.contains("upi", ignoreCase = true) ||
            appName.contains("google", ignoreCase = true) ||
            appName.contains("phone", ignoreCase = true)
        }
        
        android.util.Log.d("PaymentMethodActivity", "=== UPI Related Apps ===")
        for (packageInfo in upiRelatedApps) {
            val appInfo = packageInfo.applicationInfo
            val appName = appInfo?.loadLabel(packageManager)?.toString() ?: "Unknown"
            android.util.Log.d("PaymentMethodActivity", "$appName: ${packageInfo.packageName}")
        }
    }

    private fun findUPICapableApps(): List<String> {
        val upiIntent = Intent(Intent.ACTION_VIEW)
        upiIntent.data = Uri.parse("upi://pay?pa=test@upi&pn=Test&tn=Test&am=1&cu=INR")
        
        val resolveInfoList = packageManager.queryIntentActivities(upiIntent, 0)
        val appNames = mutableListOf<String>()
        
        android.util.Log.d("PaymentMethodActivity", "Found ${resolveInfoList.size} UPI-capable apps")
        
        for (resolveInfo in resolveInfoList) {
            val appName = resolveInfo.loadLabel(packageManager).toString()
            val packageName = resolveInfo.activityInfo.packageName
            android.util.Log.d("PaymentMethodActivity", "UPI App: $appName ($packageName)")
            
            // Filter out system apps and add user-friendly names
            if (!packageName.startsWith("com.android") && !packageName.startsWith("android")) {
                appNames.add(appName)
            }
        }
        
        return appNames.distinct()
    }

    private fun openGenericUPI(upiId: String, appName: String) {
        try {
            Toast.makeText(this, "Opening $appName...", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("upi://pay?pa=$upiId&pn=HerComfortApp&tn=Payment&am=0&cu=INR")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open $appName", Toast.LENGTH_SHORT).show()
            showUPIInstallDialog(PaymentMethod("", "UPI", upiId, "", false))
        }
    }

    private fun openGooglePay(upiId: String) {
        try {
            Toast.makeText(this, "Opening Google Pay...", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("upi://pay?pa=$upiId&pn=HerComfortApp&tn=Payment&am=0&cu=INR")
            
            // Try multiple package names for Google Pay
            val googlePayPackages = listOf(
                "com.google.android.apps.nbu.paisa.user",
                "com.google.android.apps.nbu.paisa"
            )
            
            var appOpened = false
            for (packageName in googlePayPackages) {
                try {
                    intent.setPackage(packageName)
                    startActivity(intent)
                    appOpened = true
                    break
                } catch (e: Exception) {
                    android.util.Log.d("PaymentMethodActivity", "Failed to open $packageName: ${e.message}")
                    continue
                }
            }
            
            if (!appOpened) {
                throw Exception("No Google Pay app found")
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open Google Pay", Toast.LENGTH_SHORT).show()
            openPlayStore("com.google.android.apps.nbu.paisa.user")
        }
    }

    private fun openPhonePe(upiId: String) {
        try {
            Toast.makeText(this, "Opening PhonePe...", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("upi://pay?pa=$upiId&pn=HerComfortApp&tn=Payment&am=0&cu=INR")
            
            // Try multiple package names for PhonePe
            val phonePePackages = listOf(
                "net.one97.paytm",
                "com.phonepe.app"
            )
            
            var appOpened = false
            for (packageName in phonePePackages) {
                try {
                    intent.setPackage(packageName)
                    startActivity(intent)
                    appOpened = true
                    break
                } catch (e: Exception) {
                    android.util.Log.d("PaymentMethodActivity", "Failed to open $packageName: ${e.message}")
                    continue
                }
            }
            
            if (!appOpened) {
                throw Exception("No PhonePe app found")
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open PhonePe", Toast.LENGTH_SHORT).show()
            openPlayStore("net.one97.paytm")
        }
    }

    private fun openPlayStore(packageName: String) {
        try {
            Toast.makeText(this, "Redirecting to Play Store...", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("market://details?id=$packageName")
            startActivity(intent)
        } catch (e: Exception) {
            // Fallback to web Play Store
            Toast.makeText(this, "Opening Play Store in browser...", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            startActivity(intent)
        }
    }

    private fun loadPaymentMethods() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            showEmptyState(true)
            return
        }

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val snapshot = db.collection("users")
                    .document(userId)
                    .collection("payment_methods")
                    .get().await()

                paymentMethods.clear()
                for (doc in snapshot.documents) {
                    val data = doc.data ?: continue
                    val paymentMethod = PaymentMethod(
                        id = doc.id,
                        type = data["type"]?.toString() ?: "",
                        number = data["number"]?.toString() ?: "",
                        name = data["name"]?.toString() ?: "",
                        isDefault = data["isDefault"]?.toString()?.toBoolean() ?: false
                    )
                    paymentMethods.add(paymentMethod)
                }

                if (paymentMethods.isEmpty()) {
                    // Add default payment method if none exist
                    addDefaultPaymentMethod()
                }

                showEmptyState(paymentMethods.isEmpty())
                paymentAdapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Toast.makeText(this@PaymentMethodActivity, "Error loading payment methods: ${e.message}", Toast.LENGTH_SHORT).show()
                showEmptyState(true)
            }
        }
    }

    private fun addDefaultPaymentMethod() {
        val defaultPayment = PaymentMethod(
            id = "default",
            type = "UPI",
            number = "user@upi",
            name = "UPI Payment",
            isDefault = true
        )
        paymentMethods.add(defaultPayment)
    }

    private fun showAddPaymentDialog() {
        val paymentTypes = arrayOf("UPI", "Credit Card", "Debit Card", "Net Banking")
        
        AlertDialog.Builder(this)
            .setTitle("Select Payment Type")
            .setItems(paymentTypes) { _, which ->
                val selectedType = paymentTypes[which]
                showAddPaymentDetailsDialog(selectedType)
            }
            .show()
    }

    private fun showAddPaymentDetailsDialog(paymentType: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_payment, null)
        
        // Set payment type specific hints
        when (paymentType) {
            "UPI" -> {
                dialogView.findViewById<android.widget.EditText>(R.id.numberEditText).hint = "UPI ID (e.g., user@upi)"
                dialogView.findViewById<android.widget.EditText>(R.id.nameEditText).hint = "Account Holder Name"
            }
            "Credit Card", "Debit Card" -> {
                dialogView.findViewById<android.widget.EditText>(R.id.numberEditText).hint = "Card Number"
                dialogView.findViewById<android.widget.EditText>(R.id.nameEditText).hint = "Card Holder Name"
            }
            "Net Banking" -> {
                dialogView.findViewById<android.widget.EditText>(R.id.numberEditText).hint = "Account Number"
                dialogView.findViewById<android.widget.EditText>(R.id.nameEditText).hint = "Account Holder Name"
            }
        }
        
        AlertDialog.Builder(this)
            .setTitle("Add $paymentType")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val number = dialogView.findViewById<android.widget.EditText>(R.id.numberEditText).text.toString()
                val name = dialogView.findViewById<android.widget.EditText>(R.id.nameEditText).text.toString()

                if (number.isNotEmpty() && name.isNotEmpty()) {
                    savePaymentMethod(paymentType, number, name)
                } else {
                    Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun savePaymentMethod(type: String, number: String, name: String) {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val paymentData = mapOf(
                    "type" to type,
                    "number" to number,
                    "name" to name,
                    "isDefault" to (paymentMethods.isEmpty())
                )

                val docRef = db.collection("users")
                    .document(userId)
                    .collection("payment_methods")
                    .add(paymentData).await()

                val newPaymentMethod = PaymentMethod(
                    id = docRef.id,
                    type = type,
                    number = number,
                    name = name,
                    isDefault = paymentMethods.isEmpty()
                )

                paymentMethods.add(newPaymentMethod)
                paymentAdapter.notifyDataSetChanged()
                showEmptyState(false)

                Toast.makeText(this@PaymentMethodActivity, "Payment method added successfully", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@PaymentMethodActivity, "Error saving payment method: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectPaymentMethod(paymentMethod: PaymentMethod) {
        // Return selected payment method to checkout activity
        val resultIntent = Intent().apply {
            putExtra("SELECTED_PAYMENT", paymentMethod)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun showEmptyState(show: Boolean) {
        if (show) {
            binding.emptyStateLayout.visibility = View.VISIBLE
            binding.paymentMethodsRecyclerView.visibility = View.GONE
        } else {
            binding.emptyStateLayout.visibility = View.GONE
            binding.paymentMethodsRecyclerView.visibility = View.VISIBLE
        }
    }
}

data class PaymentMethod(
    val id: String,
    val type: String,
    val number: String,
    val name: String,
    val isDefault: Boolean = false
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt() == 1
    )

    fun getDisplayText(): String {
        return when (type) {
            "UPI" -> "$type: $number"
            "Credit Card", "Debit Card" -> "$type ending in ${number.takeLast(4)}"
            "Net Banking" -> "$type: $number"
            else -> "$type: $number"
        }
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(type)
        parcel.writeString(number)
        parcel.writeString(name)
        parcel.writeInt(if (isDefault) 1 else 0)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<PaymentMethod> {
        override fun createFromParcel(parcel: Parcel): PaymentMethod {
            return PaymentMethod(parcel)
        }

        override fun newArray(size: Int): Array<PaymentMethod?> {
            return arrayOfNulls(size)
        }
    }
} 