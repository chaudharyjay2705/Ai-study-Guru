package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

@Volatile
private var debugProviderInstalled = false

@Volatile
private var lastInjectedToken: String? = null

internal fun installAppCheckProvider(
    context: Context,
    firebaseApp: FirebaseApp,
    intent: Intent?
) {
    val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()
    val prefsName = "$DEBUG_STORE_PREFIX${firebaseApp.persistenceKey}"
    val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    if (debugToken.isNotEmpty() && debugToken != lastInjectedToken) {
        // Synchronous commit() ensures the secret is written before DebugAppCheckProviderFactory reads it.
        prefs.edit()
            .putString(DEBUG_SECRET_KEY, debugToken)
            .commit()
        lastInjectedToken = debugToken
        Log.d(TAG, "App Check debug secret persisted from launch Intent.")
    } else if (debugToken.isEmpty() && !debugProviderInstalled) {
        val hasStoredSecret = !prefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()
        if (hasStoredSecret) {
            Log.i(
                TAG,
                "Using stored App Check debug secret. If AI calls return 'App Check token is invalid', " +
                    "verify that this device's debug token is registered in Firebase Console -> App Check."
            )
        } else {
            Log.w(
                TAG,
                "No Intent debug token provided. DebugAppCheckProvider will generate one and log it " +
                    "under Logcat tag 'DebugAppCheckProvider' — register it in Firebase Console -> App Check -> Manage debug tokens."
            )
        }
    }

    if (!debugProviderInstalled || debugToken.isNotEmpty()) {
        val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
        appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        appCheck.setTokenAutoRefreshEnabled(true)
        debugProviderInstalled = true
        Log.d(TAG, "DebugAppCheckProviderFactory installed (DEBUG build only).")
    }
}

internal fun readDebugAppCheckToken(context: Context): String? {
    return try {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) ?: return null
        } else {
            FirebaseApp.getInstance()
        }
        val prefsName = "$DEBUG_STORE_PREFIX${app.persistenceKey}"
        val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read App Check debug secret: ${e.message}")
        null
    }
}

internal fun fetchOrReadDebugAppCheckToken(
    context: Context,
    onReady: (String?) -> Unit
) {
    val existing = readDebugAppCheckToken(context)
    if (!existing.isNullOrBlank()) {
        onReady(existing)
        return
    }
    try {
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) ?: run {
                onReady(null)
                return
            }
        } else {
            FirebaseApp.getInstance()
        }
        // Triggering getAppCheckToken causes DebugAppCheckProvider to generate and persist
        // its UUID debug secret locally even if backend exchange returns HTTP 403.
        FirebaseAppCheck.getInstance(app).getAppCheckToken(false)
            .addOnCompleteListener {
                onReady(readDebugAppCheckToken(context))
            }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to trigger App Check debug token generation: ${e.message}")
        onReady(readDebugAppCheckToken(context))
    }
}
