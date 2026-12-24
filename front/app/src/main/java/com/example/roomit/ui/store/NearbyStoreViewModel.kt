package com.example.roomit.ui.store

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.lifecycle.ViewModel
import com.example.roomit.data.ServerRepository
import com.example.roomit.data.remote.StoreInfo
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal sealed interface StoreState {
    object Loading : StoreState
    object Failed : StoreState
    class Ready(val stores: List<StoreInfo>, val location: Location?) : StoreState
}

internal class NearbyStoreViewModel(private val server: ServerRepository) : ViewModel() {
    suspend fun load(productId: Long, location: Location?): StoreState = try {
        StoreState.Ready(server.stores(productId, location?.latitude, location?.longitude), location)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        StoreState.Failed
    }
}

// Called only after foreground location permission is granted.
@SuppressLint("MissingPermission")
internal suspend fun currentLocation(context: Context): Location? = try {
    withTimeoutOrNull(10000L) {
        suspendCancellableCoroutine<Location?> { continuation ->
            val token = CancellationTokenSource()
            continuation.invokeOnCancellation { token.cancel() }
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(30000L)
                .build()
            LocationServices.getFusedLocationProviderClient(context)
                .getCurrentLocation(request, token.token)
                .addOnCompleteListener { continuation.resume(if (it.isSuccessful) it.result else null) }
        }
    }
} catch (_: SecurityException) {
    null
}
