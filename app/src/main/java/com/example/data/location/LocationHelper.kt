package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.settings.LocationMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val mode: LocationMode,
    val placeName: String?,
    val downgradedFromPrecise: Boolean = false,
) {
    fun displayPlaceOrCoordinates(): String =
        placeName?.takeIf { it.isNotBlank() }
            ?: LocationHelper.formatCoordinates(latitude, longitude, mode)
}

enum class LocationFetchError {
    MODE_OFF,
    PERMISSION_DENIED,
    LOCATION_DISABLED,
    TIMEOUT,
    UNAVAILABLE,
}

sealed class LocationFetchResult {
    data class Success(val snapshot: LocationSnapshot) : LocationFetchResult()
    data class Error(
        val reason: LocationFetchError,
        val message: String,
    ) : LocationFetchResult()
}

class LocationHelper(
    private val context: Context,
) {
    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun hasFinePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun isGranted(mode: LocationMode): Boolean = when (mode) {
        LocationMode.OFF -> true
        LocationMode.APPROXIMATE -> hasCoarsePermission() || hasFinePermission()
        LocationMode.PRECISE -> hasFinePermission()
    }

    fun hasAnyLocationPermission(): Boolean = hasCoarsePermission() || hasFinePermission()

    fun isLocationServiceEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return try {
            LocationManagerCompat.isLocationEnabled(manager)
        } catch (_: Throwable) {
            try {
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            } catch (_: Throwable) {
                false
            }
        }
    }

    suspend fun getLocationOnce(requestedMode: LocationMode): LocationFetchResult {
        if (requestedMode == LocationMode.OFF) {
            return LocationFetchResult.Error(
                reason = LocationFetchError.MODE_OFF,
                message = "Mode lokasi sedang mati",
            )
        }

        val fineGranted = hasFinePermission()
        val coarseGranted = hasCoarsePermission()
        if (!fineGranted && !coarseGranted) {
            return LocationFetchResult.Error(
                reason = LocationFetchError.PERMISSION_DENIED,
                message = "Izin lokasi ditolak",
            )
        }

        val effectiveMode = if (requestedMode == LocationMode.PRECISE && fineGranted) {
            LocationMode.PRECISE
        } else {
            LocationMode.APPROXIMATE
        }
        val downgraded = requestedMode == LocationMode.PRECISE && !fineGranted

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationFetchResult.Error(
                reason = LocationFetchError.UNAVAILABLE,
                message = TIMEOUT_ERROR_MESSAGE,
            )

        if (!isLocationServiceEnabled()) {
            return LocationFetchResult.Error(
                reason = LocationFetchError.LOCATION_DISABLED,
                message = "Nyalakan lokasi di HP",
            )
        }

        val location = fetchSingleLocationWithTimeout(
            manager = locationManager,
            mode = effectiveMode,
        ) ?: return LocationFetchResult.Error(
            reason = LocationFetchError.TIMEOUT,
            message = TIMEOUT_ERROR_MESSAGE,
        )

        val placeName = reverseGeocodePlaceName(
            latitude = location.latitude,
            longitude = location.longitude,
            mode = effectiveMode,
        )

        return LocationFetchResult.Success(
            LocationSnapshot(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                mode = effectiveMode,
                placeName = placeName,
                downgradedFromPrecise = downgraded,
            ),
        )
    }

    private suspend fun fetchSingleLocationWithTimeout(
        manager: LocationManager,
        mode: LocationMode,
    ): Location? = withTimeoutOrNull(TOTAL_TIMEOUT_MS) {
        when (mode) {
            LocationMode.OFF -> null
            LocationMode.APPROXIMATE -> {
                if (!isProviderEnabledSafe(manager, LocationManager.NETWORK_PROVIDER)) {
                    null
                } else {
                    requestSingleProviderLocation(manager, LocationManager.NETWORK_PROVIDER, TOTAL_TIMEOUT_MS)
                }
            }
            LocationMode.PRECISE -> {
                val gpsEnabled = isProviderEnabledSafe(manager, LocationManager.GPS_PROVIDER)
                val networkEnabled = isProviderEnabledSafe(manager, LocationManager.NETWORK_PROVIDER)
                val gpsTimeout = if (networkEnabled) PRECISE_GPS_WINDOW_MS else TOTAL_TIMEOUT_MS

                val gpsLocation = if (gpsEnabled) {
                    requestSingleProviderLocation(manager, LocationManager.GPS_PROVIDER, gpsTimeout)
                } else {
                    null
                }

                if (gpsLocation != null) {
                    gpsLocation
                } else if (networkEnabled) {
                    requestSingleProviderLocation(manager, LocationManager.NETWORK_PROVIDER, PRECISE_FALLBACK_WINDOW_MS)
                } else {
                    null
                }
            }
        }
    }

    private fun isProviderEnabledSafe(manager: LocationManager, provider: String): Boolean {
        return try {
            manager.isProviderEnabled(provider)
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleProviderLocation(
        manager: LocationManager,
        provider: String,
        timeoutMs: Long,
    ): Location? = withTimeoutOrNull(timeoutMs) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation {
                    try {
                        signal.cancel()
                    } catch (_: Throwable) {
                    }
                }
                try {
                    manager.getCurrentLocation(
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context),
                    ) { location ->
                        if (cont.isActive) {
                            cont.resume(location)
                        }
                    }
                } catch (_: SecurityException) {
                    if (cont.isActive) cont.resume(null)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            try {
                                manager.removeUpdates(this)
                            } catch (_: Throwable) {
                            }
                            if (cont.isActive) {
                                cont.resume(location)
                            }
                        }

                        @Deprecated("Deprecated in Android API 29")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
                        }

                        override fun onProviderEnabled(provider: String) {
                        }

                        override fun onProviderDisabled(provider: String) {
                            try {
                                manager.removeUpdates(this)
                            } catch (_: Throwable) {
                            }
                            if (cont.isActive) {
                                cont.resume(null)
                            }
                        }
                    }
                    cont.invokeOnCancellation {
                        try {
                            manager.removeUpdates(listener)
                        } catch (_: Throwable) {
                        }
                    }
                    try {
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    private suspend fun reverseGeocodePlaceName(
        latitude: Double,
        longitude: Double,
        mode: LocationMode,
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
            try {
                val geocoder = Geocoder(context, Locale("id", "ID"))
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                                if (cont.isActive) {
                                    cont.resume(addresses.firstOrNull())
                                }
                            }
                        } catch (_: Throwable) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
                formatAddressPlaceName(address, mode)
            } catch (_: Throwable) {
                null
            }
        }
    }

    companion object {
        const val TOTAL_TIMEOUT_MS = 15_000L
        private const val PRECISE_GPS_WINDOW_MS = 7_500L
        private const val PRECISE_FALLBACK_WINDOW_MS = 7_000L
        private const val GEOCODE_TIMEOUT_MS = 4_000L
        const val TIMEOUT_ERROR_MESSAGE = "Lokasi tidak ditemukan, coba lagi di tempat terbuka"

        fun requiredPermissionsFor(mode: LocationMode): Array<String> = when (mode) {
            LocationMode.OFF -> emptyArray()
            LocationMode.APPROXIMATE -> arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
            LocationMode.PRECISE -> arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        }

        fun resolveEffectiveModeAfterPermissionResult(
            requestedMode: LocationMode,
            coarseGranted: Boolean,
            fineGranted: Boolean,
        ): LocationMode? = when (requestedMode) {
            LocationMode.OFF -> LocationMode.OFF
            LocationMode.APPROXIMATE -> if (coarseGranted || fineGranted) LocationMode.APPROXIMATE else null
            LocationMode.PRECISE -> when {
                fineGranted -> LocationMode.PRECISE
                coarseGranted -> LocationMode.APPROXIMATE
                else -> null
            }
        }

        fun formatCoordinates(
            latitude: Double,
            longitude: Double,
            mode: LocationMode,
        ): String {
            val decimals = if (mode == LocationMode.PRECISE) 5 else 2
            val pattern = "%.${decimals}f, %.${decimals}f"
            return pattern.format(Locale.US, latitude, longitude)
        }

        fun formatAddressPlaceName(
            address: Address?,
            mode: LocationMode,
        ): String? {
            if (address == null) return null
            val parts = if (mode == LocationMode.PRECISE) {
                listOfNotNull(
                    address.thoroughfare?.takeIf { it.isNotBlank() },
                    address.subLocality?.takeIf { it.isNotBlank() },
                    address.locality?.takeIf { it.isNotBlank() } ?: address.subAdminArea?.takeIf { it.isNotBlank() },
                    address.adminArea?.takeIf { it.isNotBlank() },
                )
            } else {
                listOfNotNull(
                    address.subLocality?.takeIf { it.isNotBlank() },
                    address.locality?.takeIf { it.isNotBlank() } ?: address.subAdminArea?.takeIf { it.isNotBlank() },
                    address.adminArea?.takeIf { it.isNotBlank() },
                )
            }
            return parts.distinct().take(3).joinToString(", ").ifBlank { null }
        }
    }
}
