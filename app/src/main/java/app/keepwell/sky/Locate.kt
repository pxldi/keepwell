package app.keepwell.sky

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The phone's rough position, from Android's own LocationManager (no Play services). Only
 * ACCESS_COARSE_LOCATION is asked for, so Android itself gives no more than about 2 km, and the
 * caller rounds that to one decimal.
 */
object Locate {
    /** A fix younger than this is close enough and costs no new request. */
    private const val RECENT_MS = 6 * 60 * 60_000L
    private const val WAIT_MS = 30_000L

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Null without the permission, with location turned off, or when no fix comes in [WAIT_MS]. */
    @SuppressLint("MissingPermission")
    suspend fun coarse(context: Context): Location? {
        if (!allowed(context)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        if (!lm.isLocationEnabled) return null
        val providers = lm.getProviders(true)
        val known = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (known != null && System.currentTimeMillis() - known.time < RECENT_MS) return known
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { it in providers } ?: return known
        val fresh = withTimeoutOrNull(WAIT_MS) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching { lm.getCurrentLocation(provider, signal, context.mainExecutor) { cont.resume(it) } }
                    .onFailure { cont.resume(null) }
            }
        }
        return fresh ?: known
    }
}
