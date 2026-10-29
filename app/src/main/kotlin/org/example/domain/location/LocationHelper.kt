package org.example.domain.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

class LocationHelper(private val context: Context) {

    // На части устройств (без Google Play Services) клиент может быть недоступен.
    private val fusedClient: FusedLocationProviderClient? by lazy {
        runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun getCurrentLocation(): GeoPoint? = suspendCancellableCoroutine { continuation ->
        val client = fusedClient
        if (!hasPermission() || client == null) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            10_000L,
        ).setWaitForAccurateLocation(false).setMinUpdateIntervalMillis(5_000L).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation
                if (location != null) {
                    client.removeLocationUpdates(this)
                    if (continuation.isActive) {
                        continuation.resume(GeoPoint(location.latitude, location.longitude))
                    }
                }
            }
        }

        try {
            client.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper(),
            )
        } catch (e: SecurityException) {
            continuation.resume(null)
        } catch (e: Exception) {
            continuation.resume(null)
        }

        continuation.invokeOnCancellation {
            client.removeLocationUpdates(callback)
        }
    }
}
