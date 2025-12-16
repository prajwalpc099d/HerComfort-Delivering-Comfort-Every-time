package com.prajwalkulkarni.hercomfortapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityMapAddressSelectionBinding
import java.util.Locale

class MapAddressSelectionActivity : AppCompatActivity(), OnMapReadyCallback, GoogleMap.OnMapClickListener {

    private lateinit var binding: ActivityMapAddressSelectionBinding
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var geocoder: Geocoder
    
    private var selectedLocation: LatLng? = null
    private var selectedMarker: Marker? = null
    private var selectedAddress: String = ""
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_ADDRESS = "address"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapAddressSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        geocoder = Geocoder(this, Locale.getDefault())
        
        setupToolbar()
        setupMap()
    }
    
    private fun setupToolbar() {
        binding.toolbarTitle.text = "Select Address on Map"
        binding.backButton.setOnClickListener {
            finish()
        }
        
        binding.confirmButton.setOnClickListener {
            if (selectedLocation != null) {
                val intent = Intent().apply {
                    putExtra(EXTRA_LATITUDE, selectedLocation!!.latitude)
                    putExtra(EXTRA_LONGITUDE, selectedLocation!!.longitude)
                    putExtra(EXTRA_ADDRESS, selectedAddress)
                }
                setResult(RESULT_OK, intent)
                finish()
            } else {
                Toast.makeText(this, "Please select a location on the map", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupMap() {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }
    
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        
        // Enable zoom controls and my location button
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isMyLocationButtonEnabled = true
        
        // Set map click listener
        mMap.setOnMapClickListener(this)
        
        // Check location permission and enable my location
        if (checkLocationPermission()) {
            enableMyLocation()
        } else {
            requestLocationPermission()
        }
    }
    
    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }
    
    private fun enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            mMap.isMyLocationEnabled = true
            
            // Get current location and move camera
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val currentLocation = LatLng(it.latitude, it.longitude)
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15f))
                }
            }
        }
    }
    
    override fun onMapClick(latLng: LatLng) {
        // Remove previous marker
        selectedMarker?.remove()
        
        // Add new marker
        val markerOptions = MarkerOptions()
            .position(latLng)
            .title("Selected Location")
            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        
        selectedMarker = mMap.addMarker(markerOptions)
        selectedLocation = latLng
        
        // Get address for the selected location
        getAddressFromLocation(latLng) { address ->
            selectedAddress = address
            binding.selectedAddressText.text = address
            binding.confirmButton.isEnabled = true
        }
    }
    
    private fun getAddressFromLocation(latLng: LatLng, callback: (String) -> Unit) {
        try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val fullAddress = buildString {
                    address.getAddressLine(0)?.let { append(it) }
                    if (address.locality != null) {
                        if (isNotEmpty()) append(", ")
                        append(address.locality)
                    }
                    if (address.adminArea != null) {
                        if (isNotEmpty()) append(", ")
                        append(address.adminArea)
                    }
                    if (address.postalCode != null) {
                        if (isNotEmpty()) append(" ")
                        append(address.postalCode)
                    }
                }
                callback(fullAddress.ifEmpty { "Unknown Address" })
            } else {
                callback("Unknown Address")
            }
        } catch (e: Exception) {
            callback("Address Unavailable")
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    enableMyLocation()
                } else {
                    Toast.makeText(this, "Location permission required for better experience", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
} 