package com.example.worker

import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.api.RetrofitClient
import com.example.MainActivity

class NewMovieCheckWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d("NewMovieCheckWorker", "Background sync checking for new movies...")
        
        val context = applicationContext
        
        // 1. Check if notifications are enabled in app settings
        val settingsPrefs = context.getSharedPreferences("user_settings", Context.MODE_PRIVATE)
        val enabled = settingsPrefs.getBoolean("notifications_enabled", true)
        if (!enabled) {
            Log.d("NewMovieCheckWorker", "Notifications are disabled by user. Skipping background check.")
            return Result.success()
        }

        // 2. Query Supabase for latest movies
        return try {
            val apiKey = com.example.shortdrama.BuildConfig.SUPABASE_KEY
            val authHeader = "Bearer $apiKey"
            
            val supabaseDramas = RetrofitClient.supabaseApi.getDramas(apiKey, authHeader)
            if (supabaseDramas.isEmpty()) {
                return Result.success()
            }

            // 3. Compare with notified drama IDs
            val prefs = context.getSharedPreferences("notified_dramas", Context.MODE_PRIVATE)
            val notifiedSet = prefs.getStringSet("notified_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            
            if (notifiedSet.isEmpty()) {
                // Initialize the notified set on first install/sync so we don't spam notifications
                val initialIds = supabaseDramas.map { it.id.toString() }.toSet()
                prefs.edit().putStringSet("notified_ids", initialIds).apply()
                Log.d("NewMovieCheckWorker", "Initialized notified IDs cache with ${initialIds.size} dramas.")
                return Result.success()
            }

            val newAddedToNotify = mutableListOf<com.example.api.SupabaseDrama>()
            supabaseDramas.forEach { d ->
                val idStr = d.id.toString()
                if (!notifiedSet.contains(idStr)) {
                    newAddedToNotify.add(d)
                    notifiedSet.add(idStr)
                }
            }

            if (newAddedToNotify.isNotEmpty()) {
                prefs.edit().putStringSet("notified_ids", notifiedSet).apply()
                Log.d("NewMovieCheckWorker", "Found ${newAddedToNotify.size} new dramas!")
                // Notify the user about at most 2 new movies to avoid spamming
                newAddedToNotify.take(2).forEach { d ->
                    sendNewMovieNotification(d.title, d.genre ?: "Kịch tính")
                }
            } else {
                Log.d("NewMovieCheckWorker", "No new movies found in background sync.")
            }

            Result.success()
        } catch (e: Exception) {
            Log.e("NewMovieCheckWorker", "Error in background drama check", e)
            Result.retry()
        }
    }

    private fun sendNewMovieNotification(dramaTitle: String, dramaCategory: String) {
        val context = applicationContext

        // Double check runtime permissions on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                Log.d("NewMovieCheckWorker", "Skipped posting notification: permission is missing.")
                return
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, "new_movie_channel")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("🎬 Có Phim Mới Đăng Lên! 🎉")
            .setContentText("Bộ phim \"$dramaTitle\" thuộc thể loại $dramaCategory đã được đăng lên MovieBox. Xem ngay thôi!")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("Bộ phim \"$dramaTitle\" thuộc thể loại $dramaCategory cực kỳ hấp dẫn đã được đăng lên MovieBox. Nhấn để mở ứng dụng xem ngay thôi nào! 🥰"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
            Log.d("NewMovieCheckWorker", "Successfully sent background notification for: $dramaTitle")
        } catch (e: Exception) {
            Log.e("NewMovieCheckWorker", "Failed to send notification via manager", e)
        }
    }
}
