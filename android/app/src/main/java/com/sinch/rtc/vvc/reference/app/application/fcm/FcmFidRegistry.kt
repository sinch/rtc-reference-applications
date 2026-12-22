package com.sinch.rtc.vvc.reference.app.application.fcm

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.sinch.rtc.vvc.reference.app.storage.prefs.SharedPrefsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FcmFidRegistry private constructor(private val prefsManager: SharedPrefsManager) {

    companion object {
        const val TAG = "FcmFidRegistry"

        @Volatile
        private var instance: FcmFidRegistry? = null

        fun getInstance(context: Context): FcmFidRegistry =
            instance ?: synchronized(this) {
                instance ?: FcmFidRegistry(
                    SharedPrefsManager(context.applicationContext as Application)
                ).also { instance = it }
            }
    }

    private val fidMutable = MutableStateFlow(prefsManager.fcmFid)

    val fid: StateFlow<String> = fidMutable.asStateFlow()

    fun register(onFailure: (Exception?) -> Unit = {}) {
        try {
            FirebaseMessaging.getInstance().register().addOnFailureListener { e ->
                Log.e(TAG, "FCM registration failed", e)
                onFailure(e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "FCM registration failed", e)
            onFailure(e)
        }
    }

    fun onRegistered(fid: String) {
        Log.d(TAG, "Registered with FCM, FID: $fid")
        val previousFid = prefsManager.fcmFid
        if (previousFid.isNotEmpty() && previousFid != fid) {
            Log.w(
                TAG,
                "FCM FID changed. The new FID is registered the next time SinchClient is built, " +
                    "until then incoming call push notifications might not be delivered."
            )
        }
        prefsManager.fcmFid = fid
        fidMutable.value = fid
    }

    fun onUnregistered(fid: String) {
        Log.d(TAG, "Unregistered from FCM, FID: $fid")
        if (fid != prefsManager.fcmFid) return
        prefsManager.fcmFid = ""
        fidMutable.value = ""
    }
}
