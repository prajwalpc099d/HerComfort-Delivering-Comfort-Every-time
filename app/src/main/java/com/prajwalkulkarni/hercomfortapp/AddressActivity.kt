package com.prajwalkulkarni.hercomfortapp

import android.content.Intent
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
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityAddressBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.os.Parcel
import android.os.Parcelable

class AddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddressBinding
    private val auth = Firebase.auth
    private val addresses = mutableListOf<Address>()
    private lateinit var addressAdapter: AddressAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            finish()
            return
        }

        binding = ActivityAddressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        setupRecyclerView()
        loadAddresses()
    }

    private fun setupUI() {
        binding.toolbarTitle.text = "Delivery Addresses"
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            finish()
        }

        binding.addAddressButton.setOnClickListener {
            showAddAddressDialog()
        }

        binding.selectFromMapButton.setOnClickListener {
            openMapAddressSelection()
        }
    }

    private fun setupRecyclerView() {
        addressAdapter = AddressAdapter(
            addresses = addresses,
            onAddressClick = { address -> selectAddress(address) },
            onEditClick = { address -> showEditAddressDialog(address) },
            onDeleteClick = { address -> showDeleteAddressDialog(address) },
            onSetDefaultClick = { address -> setDefaultAddress(address) }
        )
        binding.addressesRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@AddressActivity)
            adapter = addressAdapter
        }
    }

    private fun loadAddresses() {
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
                    .collection("addresses")
                    .get().await()

                addresses.clear()
                for (doc in snapshot.documents) {
                    val data = doc.data ?: continue
                    val address = Address(
                        id = doc.id,
                        name = data["name"]?.toString() ?: "",
                        phone = data["phone"]?.toString() ?: "",
                        address = data["address"]?.toString() ?: "",
                        city = data["city"]?.toString() ?: "",
                        state = data["state"]?.toString() ?: "",
                        pincode = data["pincode"]?.toString() ?: "",
                        isDefault = data["isDefault"]?.toString()?.toBoolean() ?: false
                    )
                    addresses.add(address)
                }

                if (addresses.isEmpty()) {
                    // Add default address if no addresses exist
                    addDefaultAddress()
                }

                showEmptyState(addresses.isEmpty())
                addressAdapter.notifyDataSetChanged()

                // Debug logging
                android.util.Log.d("AddressActivity", "Loaded ${addresses.size} addresses")
                addresses.forEachIndexed { index, address ->
                    android.util.Log.d("AddressActivity", "Address $index: ${address.name} (Default: ${address.isDefault})")
                }

            } catch (e: Exception) {
                Toast.makeText(this@AddressActivity, "Error loading addresses: ${e.message}", Toast.LENGTH_SHORT).show()
                showEmptyState(true)
            }
        }
    }

    private fun addDefaultAddress() {
        val defaultAddress = Address(
            id = "default",
            name = "Home",
            phone = auth.currentUser?.phoneNumber ?: "",
            address = "123 Main Street, Apartment 4B",
            city = "Mumbai",
            state = "Maharashtra",
            pincode = "400001",
            isDefault = true
        )
        addresses.add(defaultAddress)
    }

    private fun showAddAddressDialog() {
        val dialogView = layoutInflater.inflate(com.prajwalkulkarni.hercomfortapp.R.layout.dialog_add_address, null)
        
        AlertDialog.Builder(this)
            .setTitle("Add New Address")
            .setView(dialogView)
            .setPositiveButton("Add") { dialog, _ ->
                // Extract data from dialog and save address
                val name = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.nameEditText).text.toString()
                val phone = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.phoneEditText).text.toString()
                val address = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.addressEditText).text.toString()
                val city = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.cityEditText).text.toString()
                val state = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.stateEditText).text.toString()
                val pincode = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.pincodeEditText).text.toString()

                if (name.isNotEmpty() && phone.isNotEmpty() && address.isNotEmpty()) {
                    saveAddress(name, phone, address, city, state, pincode)
                } else {
                    Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditAddressDialog(address: Address) {
        val dialogView = layoutInflater.inflate(com.prajwalkulkarni.hercomfortapp.R.layout.dialog_add_address, null)
        
        // Pre-fill the dialog with existing address data
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.nameEditText).setText(address.name)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.phoneEditText).setText(address.phone)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.addressEditText).setText(address.address)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.cityEditText).setText(address.city)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.stateEditText).setText(address.state)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.pincodeEditText).setText(address.pincode)
        
        AlertDialog.Builder(this)
            .setTitle("Edit Address")
            .setView(dialogView)
            .setPositiveButton("Update") { dialog, _ ->
                // Extract data from dialog and update address
                val name = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.nameEditText).text.toString()
                val phone = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.phoneEditText).text.toString()
                val addressText = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.addressEditText).text.toString()
                val city = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.cityEditText).text.toString()
                val state = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.stateEditText).text.toString()
                val pincode = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.pincodeEditText).text.toString()

                if (name.isNotEmpty() && phone.isNotEmpty() && addressText.isNotEmpty()) {
                    updateAddress(address.id, name, phone, addressText, city, state, pincode)
                } else {
                    Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteAddressDialog(address: Address) {
        AlertDialog.Builder(this)
            .setTitle("Delete Address")
            .setMessage("Are you sure you want to delete the address '${address.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                deleteAddress(address.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveAddress(name: String, phone: String, address: String, city: String, state: String, pincode: String) {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val addressData = mapOf(
                    "name" to name,
                    "phone" to phone,
                    "address" to address,
                    "city" to city,
                    "state" to state,
                    "pincode" to pincode,
                    "isDefault" to (addresses.isEmpty())
                )

                val docRef = db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .add(addressData).await()

                val newAddress = Address(
                    id = docRef.id,
                    name = name,
                    phone = phone,
                    address = address,
                    city = city,
                    state = state,
                    pincode = pincode,
                    isDefault = addresses.isEmpty()
                )

                addresses.add(newAddress)
                addressAdapter.notifyDataSetChanged()
                showEmptyState(false)

                Toast.makeText(this@AddressActivity, "Address added successfully", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@AddressActivity, "Error saving address: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateAddress(addressId: String, name: String, phone: String, address: String, city: String, state: String, pincode: String) {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val addressData = mapOf(
                    "name" to name,
                    "phone" to phone,
                    "address" to address,
                    "city" to city,
                    "state" to state,
                    "pincode" to pincode
                )

                db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .document(addressId)
                    .update(addressData).await()

                // Update the address in the local list
                val addressIndex = addresses.indexOfFirst { it.id == addressId }
                if (addressIndex != -1) {
                    addresses[addressIndex] = addresses[addressIndex].copy(
                        name = name,
                        phone = phone,
                        address = address,
                        city = city,
                        state = state,
                        pincode = pincode
                    )
                    addressAdapter.notifyItemChanged(addressIndex)
                }

                Toast.makeText(this@AddressActivity, "Address updated successfully", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@AddressActivity, "Error updating address: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteAddress(addressId: String) {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                
                // Delete from Firestore
                db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .document(addressId)
                    .delete().await()

                // Remove from local list
                val addressIndex = addresses.indexOfFirst { it.id == addressId }
                if (addressIndex != -1) {
                    addresses.removeAt(addressIndex)
                    addressAdapter.notifyItemRemoved(addressIndex)
                }

                // Show empty state if no addresses left
                if (addresses.isEmpty()) {
                    showEmptyState(true)
                }

                Toast.makeText(this@AddressActivity, "Address deleted successfully", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@AddressActivity, "Error deleting address: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setDefaultAddress(address: Address) {
        AlertDialog.Builder(this)
            .setTitle("Set Default Address")
            .setMessage("Do you want to set '${address.name}' as your default delivery address?")
            .setPositiveButton("Set Default") { _, _ ->
                performSetDefaultAddress(address)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performSetDefaultAddress(address: Address) {
        val userId = auth.currentUser?.uid
        if (userId == null) return

        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                
                // First, remove default from all addresses
                val batch = db.batch()
                addresses.forEach { addr ->
                    if (addr.isDefault) {
                        val docRef = db.collection("users")
                            .document(userId)
                            .collection("addresses")
                            .document(addr.id)
                        batch.update(docRef, "isDefault", false)
                    }
                }
                
                // Set the selected address as default
                val newDefaultRef = db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .document(address.id)
                batch.update(newDefaultRef, "isDefault", true)
                
                batch.commit().await()

                // Update local list
                addresses.forEachIndexed { index, addr ->
                    if (addr.id == address.id) {
                        addresses[index] = addr.copy(isDefault = true)
                    } else if (addr.isDefault) {
                        addresses[index] = addr.copy(isDefault = false)
                    }
                }
                
                addressAdapter.notifyDataSetChanged()

                Toast.makeText(this@AddressActivity, "${address.name} set as default address", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@AddressActivity, "Error setting default address: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectAddress(address: Address) {
        // Return selected address to checkout activity
        val resultIntent = Intent().apply {
            putExtra("SELECTED_ADDRESS", address)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun showEmptyState(show: Boolean) {
        if (show) {
            binding.emptyStateLayout.visibility = View.VISIBLE
            binding.addressesRecyclerView.visibility = View.GONE
        } else {
            binding.emptyStateLayout.visibility = View.GONE
            binding.addressesRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun openMapAddressSelection() {
        val intent = Intent(this, MapAddressSelectionActivity::class.java)
        startActivityForResult(intent, MAP_ADDRESS_SELECTION_REQUEST_CODE)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == MAP_ADDRESS_SELECTION_REQUEST_CODE && resultCode == RESULT_OK) {
            data?.let {
                val latitude = it.getDoubleExtra(MapAddressSelectionActivity.EXTRA_LATITUDE, 0.0)
                val longitude = it.getDoubleExtra(MapAddressSelectionActivity.EXTRA_LONGITUDE, 0.0)
                val address = it.getStringExtra(MapAddressSelectionActivity.EXTRA_ADDRESS) ?: ""
                
                if (latitude != 0.0 && longitude != 0.0) {
                    // Parse the address to extract components
                    parseAddressFromMapSelection(address, latitude, longitude)
                }
            }
        }
    }
    
    private fun parseAddressFromMapSelection(fullAddress: String, latitude: Double, longitude: Double) {
        // Try to parse the address components from the full address
        val addressParts = fullAddress.split(", ")
        
        val name = "Home" // Default name
        val phone = "" // Will be filled by user
        val address = if (addressParts.isNotEmpty()) addressParts[0] else ""
        val city = if (addressParts.size > 1) addressParts[1] else ""
        val state = if (addressParts.size > 2) addressParts[2] else ""
        val pincode = if (addressParts.size > 3) addressParts[3] else ""
        
        // Show dialog to confirm and add additional details
        showConfirmMapAddressDialog(name, phone, address, city, state, pincode)
    }
    
    private fun showConfirmMapAddressDialog(name: String, phone: String, address: String, city: String, state: String, pincode: String) {
        val dialogView = layoutInflater.inflate(com.prajwalkulkarni.hercomfortapp.R.layout.dialog_add_address, null)
        
        // Pre-fill with map data
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.nameEditText).setText(name)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.phoneEditText).setText(phone)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.addressEditText).setText(address)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.cityEditText).setText(city)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.stateEditText).setText(state)
        dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.pincodeEditText).setText(pincode)
        
        AlertDialog.Builder(this)
            .setTitle("Confirm Map Address")
            .setView(dialogView)
            .setPositiveButton("Add Address") { dialog, _ ->
                val finalName = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.nameEditText).text.toString()
                val finalPhone = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.phoneEditText).text.toString()
                val finalAddress = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.addressEditText).text.toString()
                val finalCity = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.cityEditText).text.toString()
                val finalState = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.stateEditText).text.toString()
                val finalPincode = dialogView.findViewById<android.widget.EditText>(com.prajwalkulkarni.hercomfortapp.R.id.pincodeEditText).text.toString()

                if (finalName.isNotEmpty() && finalPhone.isNotEmpty() && finalAddress.isNotEmpty()) {
                    saveAddress(finalName, finalPhone, finalAddress, finalCity, finalState, finalPincode)
                } else {
                    Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    companion object {
        private const val MAP_ADDRESS_SELECTION_REQUEST_CODE = 1002
    }
}

data class Address(
    val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val city: String,
    val state: String,
    val pincode: String,
    val isDefault: Boolean = false
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt() == 1
    )

    fun getFullAddress(): String {
        return "$address\n$city, $state $pincode"
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(name)
        parcel.writeString(phone)
        parcel.writeString(address)
        parcel.writeString(city)
        parcel.writeString(state)
        parcel.writeString(pincode)
        parcel.writeInt(if (isDefault) 1 else 0)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<Address> {
        override fun createFromParcel(parcel: Parcel): Address {
            return Address(parcel)
        }

        override fun newArray(size: Int): Array<Address?> {
            return arrayOfNulls(size)
        }
    }
} 