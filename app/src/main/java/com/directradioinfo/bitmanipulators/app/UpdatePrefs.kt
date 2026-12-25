package com.directradioinfo.bitmanipulators.app

import android.content.Context
import android.content.SharedPreferences

object UpdatePrefs {
    private const val PREFS_NAME = "direct_radio_info_prefs"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
    private const val KEY_ASKED_NOTIF_PERM = "asked_notif_perm"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastCheckMs(context: Context): Long =
        prefs(context).getLong(KEY_LAST_CHECK_MS, 0L)

    fun setLastCheckMs(context: Context, timestampMs: Long) {
        prefs(context).edit().putLong(KEY_LAST_CHECK_MS, timestampMs).apply()
    }

    fun getLastNotifiedVersion(context: Context): String? =
        prefs(context).getString(KEY_LAST_NOTIFIED_VERSION, null)

    fun setLastNotifiedVersion(context: Context, version: String) {
        prefs(context).edit().putString(KEY_LAST_NOTIFIED_VERSION, version).apply()
    }

    fun hasAskedNotificationPermission(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ASKED_NOTIF_PERM, false)

    fun markAskedNotificationPermission(context: Context) {
        prefs(context).edit().putBoolean(KEY_ASKED_NOTIF_PERM, true).apply()
    }
}
