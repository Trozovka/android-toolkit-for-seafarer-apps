package com.trozovka.toolkit.reliability

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/**
 * The fine/coarse location -> background location -> POST_NOTIFICATIONS -> battery-optimization-
 * exemption permission chain needed by any foreground service that must keep running with the
 * screen off. Must be constructed as an Activity property, not from inside onCreate --
 * ActivityResultContracts registration requires that timing.
 */
class LocationReliabilityPermissionFlow(
    private val activity: ComponentActivity,
    private val onReady: () -> Unit,
    private val onDenied: () -> Unit = {},
    /** Shown once before Android's own "Allow all the time" page, so the user knows what to choose there. */
    private val backgroundExplanation: String =
        "One more step. On the next page choose \"Allow all the time\".\n\n" +
            "This keeps the app working with the screen off and after the phone restarts.",
) {
    private var pending = false

    private val requestForegroundPermissions = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        // Ask the system what is granted NOW. The result map only lists what was requested this
        // time: when location was already granted and only notifications were asked for, the map
        // has no location entry, and reading it wrongly reported "location denied".
        // Refusing notifications never blocks the service: only precise location is required.
        val fineGranted = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (fineGranted) {
            requestBackgroundLocationIfNeeded()
        } else {
            pending = false
            onDenied()
        }
    }

    private val requestBackgroundLocation = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        requestBatteryOptimizationExemptionIfNeeded()
    }

    private val batteryOptimizationSettings = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (pending) {
            pending = false
            onReady()
        }
    }

    /** Kicks off the full chain. Calls [onReady] once every step is satisfied (or already was), [onDenied] if the core fine-location permission is refused. */
    fun begin() {
        pending = true
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
            needed += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }

        if (needed.isNotEmpty()) {
            requestForegroundPermissions.launch(needed.toTypedArray())
        } else {
            requestBackgroundLocationIfNeeded()
        }
    }

    private fun requestBackgroundLocationIfNeeded() {
        val backgroundGranted = ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (!backgroundGranted) {
            // Android opens a settings page here with no explanation of its own.
            android.app.AlertDialog.Builder(activity)
                .setMessage(backgroundExplanation)
                .setCancelable(false)
                .setPositiveButton("Continue") { _, _ ->
                    requestBackgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
                .show()
        } else {
            requestBatteryOptimizationExemptionIfNeeded()
        }
    }

    private fun requestBatteryOptimizationExemptionIfNeeded() {
        if (!BatteryOptimizationHelper.isIgnoringBatteryOptimizations(activity)) {
            batteryOptimizationSettings.launch(BatteryOptimizationHelper.exemptionRequestIntent(activity))
        } else {
            pending = false
            onReady()
        }
    }
}
