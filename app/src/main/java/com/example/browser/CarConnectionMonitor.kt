package com.example.browser

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.view.Display
import androidx.car.app.connection.CarConnection
import androidx.lifecycle.Observer

class CarConnectionMonitor(
    private val context: Context,
    private val onModeChanged: (CarDisplayMode) -> Unit
) {
    private var carConnection: CarConnection? = null
    private var observer: Observer<Int>? = null

    fun start() {
        val fallbackMode = detectFallbackCarMode()
        onModeChanged(fallbackMode)

        if (!isCarConnectionProviderAvailable()) {
            return
        }

        runCatching {
            val connection = CarConnection(context)
            val liveObserver = Observer<Int> { connectionType ->
                val isNonDefaultDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val displayId = runCatching { context.display?.displayId }.getOrNull()
                    displayId != null && displayId != Display.DEFAULT_DISPLAY
                } else {
                    false
                }

                val mode = when (connectionType) {
                    CarConnection.CONNECTION_TYPE_PROJECTION -> {
                        if (isNonDefaultDisplay) {
                            CarDisplayMode.ANDROID_AUTO_PROJECTION
                        } else {
                            CarDisplayMode.ANDROID_AUTO_PROJECTION
                        }
                    }
                    CarConnection.CONNECTION_TYPE_NATIVE -> CarDisplayMode.CAR_NATIVE
                    else -> fallbackMode
                }
                onModeChanged(mode)
            }
            connection.type.observeForever(liveObserver)
            carConnection = connection
            observer = liveObserver
        }.onFailure {
            onModeChanged(fallbackMode)
        }
    }

    fun stop() {
        val currentObserver = observer
        val currentConnection = carConnection
        if (currentObserver != null && currentConnection != null) {
            runCatching { currentConnection.type.removeObserver(currentObserver) }
        }
        observer = null
        carConnection = null
    }

    private fun isCarConnectionProviderAvailable(): Boolean {
        return runCatching {
            val pm = context.packageManager
            val providerInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveContentProvider(
                    CAR_CONNECTION_AUTHORITY,
                    PackageManager.ComponentInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.resolveContentProvider(CAR_CONNECTION_AUTHORITY, 0)
            }
            providerInfo != null
        }.getOrDefault(false)
    }

    private fun detectFallbackCarMode(): CarDisplayMode {
        val hasAutomotiveFeature = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
        }.getOrDefault(false)
        if (hasAutomotiveFeature) {
            return CarDisplayMode.CAR_NATIVE
        }
        val uiModeType = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        if (uiModeType == Configuration.UI_MODE_TYPE_CAR) {
            return CarDisplayMode.ANDROID_AUTO_PROJECTION
        }
        return CarDisplayMode.MOBILE_COMPANION
    }

    companion object {
        private const val CAR_CONNECTION_AUTHORITY = "androidx.car.app.connection"

        fun isDeviceSecure(context: Context): Boolean {
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            return keyguardManager?.isDeviceSecure == true
        }
    }
}
