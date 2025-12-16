package com.prajwalkulkarni.hercomfortapp

import android.app.Application
import com.google.firebase.FirebaseApp

class HerComfortApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
