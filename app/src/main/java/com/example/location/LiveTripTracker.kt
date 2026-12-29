package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.max

data class LiveTripState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val startTimeMillis: Long = 0L,
    val elapsedMillis: Long = 0L,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val fuelUsedLiters: Double = 0.0,
    val fuelCost: Double = 0.0,
    val remainingTankLiters: Double = 0.0,
    val gpsAccuracyMeters: Float? = null,
    val statusMessage: String = "Готовий до поїздки"
)

class LiveTripTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _state = MutableStateFlow(LiveTripState())
    val state: StateFlow<LiveTripState> = _state.asStateFlow()

    private var lastLocation: Location? = null
    private var consumptionPer100Km: Double = 8.5
    private var fuelPricePerLiter: Double = 56.0
    private var startingTankLiters: Double = 42.0
    private var activeStartMillis: Long = 0L
    private var accumulatedElapsedMillis: Long = 0L

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val current = _state.value
            if (!current.isTracking || current.isPaused) return

            for (loc in result.locations) {
                processLocation(loc)
            }
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startTrip(
        avgConsumptionPer100Km: Double,
        pricePerLiter: Double,
        currentTankLiters: Double
    ): Boolean {
        if (!hasLocationPermission()) {
            _state.update { it.copy(statusMessage = "Потрібен дозвіл на геолокацію (GPS)") }
            return false
        }

        consumptionPer100Km = avgConsumptionPer100Km.coerceIn(1.0, 50.0)
        fuelPricePerLiter = pricePerLiter.coerceAtLeast(0.0)
        startingTankLiters = currentTankLiters.coerceAtLeast(0.0)
        lastLocation = null
        activeStartMillis = System.currentTimeMillis()
        accumulatedElapsedMillis = 0L

        _state.value = LiveTripState(
            isTracking = true,
            isPaused = false,
            startTimeMillis = activeStartMillis,
            remainingTankLiters = startingTankLiters,
            statusMessage = "Пошук GPS-сигналу..."
        )

        requestLocationUpdates()
        return true
    }

    fun togglePause() {
        val current = _state.value
        if (!current.isTracking) return
        if (current.isPaused) {
            activeStartMillis = System.currentTimeMillis()
            lastLocation = null
            _state.update { it.copy(isPaused = false, statusMessage = "Відстеження руху активне") }
        } else {
            accumulatedElapsedMillis += (System.currentTimeMillis() - activeStartMillis).coerceAtLeast(0L)
            _state.update {
                it.copy(
                    isPaused = true,
                    currentSpeedKmh = 0.0,
                    elapsedMillis = accumulatedElapsedMillis,
                    statusMessage = "Поїздка на паузі"
                )
            }
        }
    }

    fun stopTrip(): LiveTripState {
        fusedClient.removeLocationUpdates(locationCallback)
        val current = _state.value
        val totalElapsed = if (current.isTracking && !current.isPaused) {
            accumulatedElapsedMillis + (System.currentTimeMillis() - activeStartMillis).coerceAtLeast(0L)
        } else {
            accumulatedElapsedMillis
        }
        val finalState = current.copy(
            isTracking = false,
            isPaused = false,
            currentSpeedKmh = 0.0,
            elapsedMillis = totalElapsed,
            statusMessage = "Поїздку завершено"
        )
        _state.value = LiveTripState(
            remainingTankLiters = finalState.remainingTankLiters,
            statusMessage = "Готовий до поїздки"
        )
        lastLocation = null
        return finalState
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(3f)
            .build()
        try {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            _state.update { it.copy(isTracking = false, statusMessage = "Доступ до GPS відхилено") }
        }
    }

    private fun processLocation(loc: Location) {
        val accuracy = if (loc.hasAccuracy()) loc.accuracy else null
        if (accuracy != null && accuracy > 45f) {
            _state.update {
                it.copy(
                    gpsAccuracyMeters = accuracy,
                    statusMessage = "Слабкий сигнал GPS (±${accuracy.toInt()} м)"
                )
            }
            return
        }

        val prev = lastLocation
        var addedKm = 0.0
        if (prev != null) {
            val deltaMeters = prev.distanceTo(loc).toDouble()
            // Filter out GPS jitter (<3m) and impossible teleport jumps (>300m in 2s)
            if (deltaMeters in 3.0..300.0) {
                addedKm = deltaMeters / 1000.0
            }
        }
        lastLocation = loc

        val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6).toDouble().coerceAtLeast(0.0) else 0.0
        val now = System.currentTimeMillis()
        val elapsed = accumulatedElapsedMillis + (now - activeStartMillis).coerceAtLeast(0L)

        _state.update { cur ->
            val newDistKm = cur.distanceKm + addedKm
            val fuelUsed = newDistKm * (consumptionPer100Km / 100.0)
            val cost = fuelUsed * fuelPricePerLiter
            val remainingTank = max(0.0, startingTankLiters - fuelUsed)
            val hours = elapsed / 3_600_000.0
            val avgSpeed = if (hours > 0.001 && newDistKm > 0.02) newDistKm / hours else 0.0
            cur.copy(
                elapsedMillis = elapsed,
                distanceKm = newDistKm,
                currentSpeedKmh = speedKmh,
                maxSpeedKmh = max(cur.maxSpeedKmh, speedKmh),
                avgSpeedKmh = avgSpeed,
                fuelUsedLiters = fuelUsed,
                fuelCost = cost,
                remainingTankLiters = remainingTank,
                gpsAccuracyMeters = accuracy,
                statusMessage = if (speedKmh >= 3.0) "Рух зафіксовано • GPS активний" else "GPS підключено • очікування руху"
            )
        }
    }
}
