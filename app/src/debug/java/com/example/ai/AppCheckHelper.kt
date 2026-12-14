package com.example.ai

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInit"

fun configureAppCheck(context: Context) {
    try {
        if (FirebaseApp.getApps(context).isEmpty() && FirebaseApp.initializeApp(context) == null) return
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "DebugAppCheckProviderFactory installed.")
    } catch (e: Exception) {
        Log.e(TAG, "App Check indisponible")
    }
}
