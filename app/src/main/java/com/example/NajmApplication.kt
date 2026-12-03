package com.example

import android.app.Application
import com.example.data.firebase.FirebaseConfigHelper

class NajmApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseConfigHelper.ensureInitialized(this)
    }
}
