package com.prajwalkulkarni.hercomfortdeliverypartner

import android.app.Application
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

class DeliveryPartnerApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            // Configure Firebase App Check
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            
            // Use Debug provider for development, Play Integrity for production
            // For now, always use debug provider to avoid build issues
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } catch (e: Exception) {
            // Handle App Check initialization errors gracefully
            // App will continue to work without App Check
        }
    }
} 