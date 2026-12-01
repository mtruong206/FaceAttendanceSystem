package com.example.campusfaceattendance.ui.lecturer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal

object LocationHelper {

    private const val TIMEOUT_MILLIS = 20000L

    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getCurrentLocation(
        context: Context,
        onResult: (Location?, String) -> Unit
    ) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER

            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER

            else -> null
        }

        if (provider == null) {
            onResult(null, "Vui lòng bật GPS (dịch vụ vị trí) trên điện thoại.")
            return
        }

        val handler = Handler(Looper.getMainLooper())
        val signal = CancellationSignal()
        var finished = false

        fun finish(location: Location?, message: String) {
            if (finished) return

            finished = true
            handler.removeCallbacksAndMessages(null)
            onResult(location, message)
        }

        handler.postDelayed({
            signal.cancel()
            finish(null, "Không lấy được vị trí GPS. Hãy ra nơi thoáng hơn rồi thử lại.")
        }, TIMEOUT_MILLIS)

        LocationManagerCompat.getCurrentLocation(
            manager,
            provider,
            signal,
            ContextCompat.getMainExecutor(context)
        ) { location ->
            if (location == null) {
                finish(null, "Không lấy được vị trí GPS. Hãy ra nơi thoáng hơn rồi thử lại.")
            } else {
                finish(location, "")
            }
        }
    }
}