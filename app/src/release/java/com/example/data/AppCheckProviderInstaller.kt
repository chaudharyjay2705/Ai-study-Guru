package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"

@Volatile
private var releaseProviderInstalled = false

internal fun installAppCheckProvider(
    @Suppress("UNUSED_PARAMETER") context: Context,
    firebaseApp: FirebaseApp,
    @Suppress("UNUSED_PARAMETER") intent: Intent?
) {
    if (releaseProviderInstalled) return
    val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
    appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
    appCheck.setTokenAutoRefreshEnabled(true)
    releaseProviderInstalled = true
    Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed (RELEASE build).")
}

internal fun readDebugAppCheckToken(@Suppress("UNUSED_PARAMETER") context: Context): String? = null

internal fun fetchOrReadDebugAppCheckToken(
    @Suppress("UNUSED_PARAMETER") context: Context,
    onReady: (String?) -> Unit
) {
    onReady(null)
}
