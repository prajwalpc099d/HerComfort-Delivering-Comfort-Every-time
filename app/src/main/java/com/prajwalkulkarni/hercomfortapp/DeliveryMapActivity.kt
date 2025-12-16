package com.prajwalkulkarni.hercomfortapp

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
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
import com.google.android.gms.maps.model.MarkerOptions
import com.prajwalkulkarni.hercomfortapp.databinding.ActivityDeliveryMapBinding
import java.util.Locale

class DeliveryMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityDeliveryMapBinding
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    
    // Delivery location coordinates (will be updated dynamically)
    private var deliveryLocation = LatLng(13.9663469, 75.5764008)
    private var deliveryLocationName = "Loading location..."
    private lateinit var geocoder: Geocoder
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeliveryMapBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        geocoder = Geocoder(this, Locale.getDefault())
        
        setupToolbar()
        setupMap()
        setupDeliveryInfo()
    }
    
    private fun setupToolbar() {
        binding.toolbarTitle.text = "Live Delivery Tracking"
        binding.backButton.setOnClickListener {
            finish()
        }
    }
    
    private fun setupMap() {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }
    
    private fun setupDeliveryInfo() {
        // Get current location and update delivery info
        if (checkLocationPermission()) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    deliveryLocation = LatLng(it.latitude, it.longitude)
                    
                    // Get location name using geocoding
                    getLocationName(deliveryLocation) { locationName ->
                        deliveryLocationName = locationName
                        binding.deliveryLocationName.text = locationName
                        binding.deliveryCoordinates.text = "${it.latitude}, ${it.longitude}"
                    }
                }
            }
        } else {
            // Fallback to default location
            binding.deliveryLocationName.text = "Location permission required"
            binding.deliveryCoordinates.text = "${deliveryLocation.latitude}, ${deliveryLocation.longitude}"
        }
        
        // Update delivery status
        updateDeliveryStatus("Out for Delivery")
        
        // Simulate delivery progress
        simulateDeliveryProgress()
    }
    
    private fun updateDeliveryStatus(status: String) {
        binding.deliveryStatus.text = "Status: $status"
    }
    
    private fun simulateDeliveryProgress() {
        // Simulate delivery partner movement
        binding.deliveryPartnerInfo.text = "Delivery Partner: John Doe"
        binding.estimatedTime.text = "Estimated Arrival: 15-20 minutes"
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        
        // Enable zoom controls
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isMyLocationButtonEnabled = true
        
        // Check location permission
        if (checkLocationPermission()) {
            enableMyLocation()
        } else {
            requestLocationPermission()
        }
        
        // Add delivery location marker
        addDeliveryMarker()
        
        // Move camera to delivery location
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(deliveryLocation, 15f))
        
        // Add delivery route simulation
        simulateDeliveryRoute()
    }
    
    private fun addDeliveryMarker() {
        val markerOptions = MarkerOptions()
            .position(deliveryLocation)
            .title("Delivery Location")
            .snippet(deliveryLocationName)
            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        
        mMap.addMarker(markerOptions)
    }
    
    private fun simulateDeliveryRoute() {
        // Simulate delivery partner location (slightly away from destination)
        val deliveryPartnerLocation = LatLng(13.9650, 75.5750)
        
        val partnerMarker = MarkerOptions()
            .position(deliveryPartnerLocation)
            .title("Delivery Partner")
            .snippet("John Doe")
            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
        
        mMap.addMarker(partnerMarker)
        
        // Add route line (simplified)
        // In a real app, you would use Google Directions API
        binding.routeInfo.text = "Distance: ~2.5 km | ETA: 15-20 minutes"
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
            
            // Get current location
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    val currentLocation = LatLng(it.latitude, it.longitude)
                    
                    // Add current location marker
                    val currentMarker = MarkerOptions()
                        .position(currentLocation)
                        .title("Your Location")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                    
                    mMap.addMarker(currentMarker)
                    
                    // Calculate distance to delivery location
                    val distance = calculateDistance(currentLocation, deliveryLocation)
                    binding.distanceInfo.text = "Distance to delivery: ${String.format("%.1f", distance)} km"
                }
            }
        }
    }
    
    private fun calculateDistance(from: LatLng, to: LatLng): Float {
        val results = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, results)
        return results[0] / 1000 // Convert to kilometers
    }
    
    private fun getLocationName(latLng: LatLng, callback: (String) -> Unit) {
        try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val locationName = when {
                    address.locality != null -> address.locality
                    address.subLocality != null -> address.subLocality
                    address.adminArea != null -> address.adminArea
                    else -> "Unknown Location"
                }
                callback(locationName)
            } else {
                callback("Unknown Location")
            }
        } catch (e: Exception) {
            callback("Location Unavailable")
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
                    Toast.makeText(this, "Location permission required for better tracking", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
} 