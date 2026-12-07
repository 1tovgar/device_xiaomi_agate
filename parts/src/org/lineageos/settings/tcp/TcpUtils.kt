/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.tcp

import android.content.Context
import android.os.SystemProperties
import android.util.Log
import androidx.preference.PreferenceManager

object TcpUtils {
    private const val TAG = "TcpUtils"

    const val PREF_KEY = "tcp_congestion_control"
    const val DEFAULT_ALGO = "bbr"
    const val FALLBACK_ALGO = "cubic"

    private const val PROP = "persist.sys.tcp.congestion"

    fun getCurrentAlgorithm(): String = SystemProperties.get(PROP, DEFAULT_ALGO)

    fun getSavedChoice(context: Context): String =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_KEY, DEFAULT_ALGO) ?: DEFAULT_ALGO

    fun setSavedChoice(context: Context, algo: String) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_KEY, algo)
            .apply()
    }

    fun apply(context: Context, requested: String? = getSavedChoice(context)): String {
        val candidate = requested?.trim().orEmpty().ifEmpty { DEFAULT_ALGO }
        val algo = if (candidate == "bbr" || candidate == "cubic") candidate else FALLBACK_ALGO
        Log.i(TAG, "Applying TCP congestion control: requested=$requested resolved=$algo")

        setSavedChoice(context, algo)

        // Set property; init.mt6893.rc applies it to /proc (SELinux-safe).
        try {
            SystemProperties.set(PROP, algo)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set $PROP", e)
        }

        return algo
    }

    fun onBootCompleted(context: Context) {
        apply(context, getSavedChoice(context))
    }
}
