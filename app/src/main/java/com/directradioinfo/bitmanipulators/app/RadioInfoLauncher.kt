package com.directradioinfo.bitmanipulators.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

data class RadioTarget(
    val packageName: String,
    val className: String,
)

sealed interface LaunchResult {
    data class Success(val target: RadioTarget) : LaunchResult
    data class Failure(val lastError: Throwable?) : LaunchResult
}

object RadioInfoLauncher {

    val DEFAULT_TARGETS: List<RadioTarget> = listOf(
        // Android 11+ (AOSP, Pixel, LineageOS, Nothing, Motorola, OxygenOS, HyperOS)
        RadioTarget("com.android.phone", "com.android.phone.settings.RadioInfo"),
        // Android 10 and older AOSP
        RadioTarget("com.android.settings", "com.android.settings.RadioInfo"),
        // Testing menu entry points (contain Phone Information / RadioInfo)
        RadioTarget("com.android.settings", "com.android.settings.Settings\$TestingSettingsActivity"),
        RadioTarget("com.android.settings", "com.android.settings.TestingSettings"),
        RadioTarget("com.android.phone", "com.android.phone.TestingSettings"),
        // Certain Samsung builds
        RadioTarget("com.samsung.android.settings", "com.samsung.android.settings.RadioInfo"),
    )

    fun launch(context: Context): LaunchResult {
        var lastError: Throwable? = null
        for (target in DEFAULT_TARGETS) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(target.packageName, target.className)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return LaunchResult.Success(target)
            } catch (t: Throwable) {
                lastError = t
            }
        }
        return LaunchResult.Failure(lastError)
    }

    fun openMobileNetworkSettings(context: Context): Boolean {
        val actions = listOf(
            Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
            Settings.ACTION_DATA_ROAMING_SETTINGS,
            Settings.ACTION_WIRELESS_SETTINGS,
            Settings.ACTION_SETTINGS,
        )
        for (action in actions) {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return true
            } catch (_: Throwable) {
                // Try next settings action
            }
        }
        return false
    }

    fun openDialerWithSecretCode(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode("*#*#4636#*#*")}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
