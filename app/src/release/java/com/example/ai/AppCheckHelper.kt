package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

// The release variant never reads debug extras or packages the debug provider.
@Suppress("UNUSED_PARAMETER")
fun configureAppCheck(context: Context, intent: Intent? = null) {
    try {
        if (FirebaseApp.getApps(context).isEmpty() && FirebaseApp.initializeApp(context) == null) return
        val resId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        if (resId == 0) {
            Log.e("AppCheckInit", "recaptcha_site_key string resource not found.")
            return
        }
        val key = context.getString(resId).trim()
        require(key.isNotEmpty())
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(key)
        )
        Log.d("AppCheckInit", "RecaptchaAppCheckProviderFactory installed.")
    } catch (t: Throwable) {
        Log.e("AppCheckInit", "Failed to initialize Firebase App Check", t)
    }
}
