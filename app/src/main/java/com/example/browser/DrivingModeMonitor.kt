package com.example.browser

import android.content.Context
import android.content.pm.PackageManager
import java.lang.reflect.Proxy

/**
 * Monitors real Android Automotive CarUxRestrictionsManager when available on a vehicle,
 * while also allowing a safe Driving Simulation toggle for phones, emulators, and stationary testing.
 */
class DrivingModeMonitor(
    private val context: Context,
    private val onCarRestrictionChanged: (Boolean) -> Unit
) {
    private var carInstance: Any? = null
    private var uxManagerInstance: Any? = null

    fun start() {
        val isAutomotive = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
        }.getOrDefault(false)
        if (!isAutomotive) return

        runCatching {
            val carClass = Class.forName("android.car.Car")
            val createCarMethod = carClass.getMethod("createCar", Context::class.java)
            val car = createCarMethod.invoke(null, context) ?: return
            val serviceName = carClass.getField("CAR_UX_RESTRICTION_SERVICE").get(null) as? String ?: return
            val getCarManager = carClass.getMethod("getCarManager", String::class.java)
            val uxManager = getCarManager.invoke(car, serviceName) ?: return

            carInstance = car
            uxManagerInstance = uxManager

            // Read initial restriction state
            val currentRestrictions = uxManager.javaClass
                .getMethod("getCurrentCarUxRestrictions")
                .invoke(uxManager)
            val initialRestricted = currentRestrictions?.javaClass
                ?.getMethod("isRequiresDistractionOptimization")
                ?.invoke(currentRestrictions) as? Boolean ?: false
            onCarRestrictionChanged(initialRestricted)

            // Register live listener for gear / speed UX restriction transitions
            val listenerClass = Class.forName(
                "android.car.drivingstate.CarUxRestrictionsManager\$OnUxRestrictionsChangedListener"
            )
            val listenerProxy = Proxy.newProxyInstance(
                listenerClass.classLoader,
                arrayOf(listenerClass)
            ) { _, method, args ->
                if (method.name == "onUxRestrictionsChanged" && args != null && args.isNotEmpty()) {
                    val restrictions = args[0]
                    val restricted = runCatching {
                        restrictions?.javaClass
                            ?.getMethod("isRequiresDistractionOptimization")
                            ?.invoke(restrictions) as? Boolean ?: false
                    }.getOrDefault(false)
                    onCarRestrictionChanged(restricted)
                }
                null
            }
            uxManager.javaClass
                .getMethod("registerListener", listenerClass)
                .invoke(uxManager, listenerProxy)
        }
    }

    fun stop() {
        runCatching {
            uxManagerInstance?.let { manager ->
                manager.javaClass.getMethod("unregisterListener").invoke(manager)
            }
        }
        runCatching {
            carInstance?.let { car ->
                car.javaClass.getMethod("disconnect").invoke(car)
            }
        }
        uxManagerInstance = null
        carInstance = null
    }
}
