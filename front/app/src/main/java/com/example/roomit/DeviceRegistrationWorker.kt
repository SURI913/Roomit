package com.example.roomit

import android.app.NotificationManager
import android.content.Context
import androidx.work.*
import com.example.roomit.data.TokenStore
import com.example.roomit.data.remote.*
import com.google.android.gms.tasks.Tasks
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

// WorkManager에는 인증 정보나 기기 토큰을 저장하지 않는다.
class DeviceRegistrationWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val store = TokenStore(applicationContext)
            val session = store.read() ?: return@withContext Result.success()
            val token = Tasks.await(FirebaseMessaging.getInstance().token, 30, TimeUnit.SECONDS)
            if (isStopped || store.read() != session) return@withContext Result.success()
            val api = RetrofitClient.create(RetrofitClient.BASE_URL).create(RoomitService::class.java)
            val response = api.registerDevice("Bearer $session", DeviceRegistration(token))
            when {
                response.isSuccessful -> Result.success()
                response.code() in listOf(408, 429) || response.code() >= 500 -> retryLater()
                else -> Result.failure()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            retryLater()
        }
    }

    private fun retryLater() = if (runAttemptCount < 5) Result.retry() else Result.failure()

    companion object {
        private const val NAME = "roomit-device-registration"

        fun schedule(context: Context) {
            val work = OneTimeWorkRequestBuilder<DeviceRegistrationWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, work)
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
            context.getSystemService(NotificationManager::class.java).cancelAll()
            FirebaseMessaging.getInstance().deleteToken()
        }
    }
}