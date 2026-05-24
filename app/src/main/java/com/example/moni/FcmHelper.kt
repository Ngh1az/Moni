package com.example.moni

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.google.firebase.messaging.FirebaseMessaging
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

object FcmHelper {
    private const val TAG = "FcmHelper"
    const val CHANNEL_ID = "moni_expense_channel"
    private const val PREFS = "moni_fcm"
    private const val KEY_LAST_TOKEN = "last_token"
    private const val KEY_LAST_SENT_MS = "last_sent_ms"
    private const val MIN_RESEND_INTERVAL_MS = 6 * 60 * 60 * 1000L

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Moni thông báo",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo chi tiêu, ngân sách và ghi chú"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun requestPermissionIfNeeded(activity: FragmentActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    activity,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    fun registerToken(context: Context) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w(TAG, "FCM token failed", task.exception)
                return@addOnCompleteListener
            }
            val token = task.result ?: return@addOnCompleteListener
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val lastToken = prefs.getString(KEY_LAST_TOKEN, null)
            val lastSentMs = prefs.getLong(KEY_LAST_SENT_MS, 0L)
            val now = System.currentTimeMillis()
            if (token == lastToken && now - lastSentMs < MIN_RESEND_INTERVAL_MS) {
                Log.d(TAG, "Skip FCM token sync: unchanged and recent")
                return@addOnCompleteListener
            }
            ApiHelper.withToken(
                {
                    RetrofitClient.instance.updateFcmToken(FcmTokenRequest(token))
                        .enqueue(object : Callback<LoginResponse> {
                            override fun onResponse(
                                call: Call<LoginResponse>,
                                response: Response<LoginResponse>
                            ) {
                                Log.d(TAG, "FCM token saved: ${response.isSuccessful}")
                                if (response.isSuccessful) {
                                    prefs.edit()
                                        .putString(KEY_LAST_TOKEN, token)
                                        .putLong(KEY_LAST_SENT_MS, now)
                                        .apply()
                                }
                            }

                            override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                                Log.w(TAG, "FCM save failed", t)
                            }
                        })
                },
                { Log.w(TAG, "Auth missing for FCM") }
            )
        }
    }
}
