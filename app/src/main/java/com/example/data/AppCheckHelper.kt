package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

/**
 * Ensures FirebaseApp is initialized before installing the build-type-specific
 * Firebase App Check provider factory:
 * - debug builds: DebugAppCheckProviderFactory (src/debug)
 * - release builds: PlayIntegrityAppCheckProviderFactory (src/release)
 *
 * Must be called in MainActivity.onCreate() before any Firebase Auth, Firestore,
 * or Firebase AI Logic call.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) ?: run {
                Log.e(TAG, "FirebaseApp.initializeApp returned null; verify google-services.json.")
                return
            }
        } else {
            FirebaseApp.getInstance()
        }

        installAppCheckProvider(context.applicationContext, app, intent)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun getDebugAppCheckToken(context: Context): String? =
    readDebugAppCheckToken(context.applicationContext)

fun ensureDebugAppCheckToken(context: Context, onReady: (String?) -> Unit) {
    fetchOrReadDebugAppCheckToken(context.applicationContext, onReady)
}
