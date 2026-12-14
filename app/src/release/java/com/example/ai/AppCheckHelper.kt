package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

// The release variant never reads debug extras or packages the debug provider.
fun configureAppCheck(context: Context, @Suppress("UNUSED_PARAMETER") intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
        val key = context.getString(R.string.recaptcha_site_key).trim()
        require(key.isNotEmpty())
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(key)
        )
    } catch (e: Exception) {
        Log.e("AppCheckInit", "App Check indisponible (${e.javaClass.simpleName})")
    }
}
