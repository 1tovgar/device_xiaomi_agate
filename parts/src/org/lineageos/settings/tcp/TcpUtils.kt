/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.tcp

import android.content.Context
import android.os.SystemProperties
import android.util.Log
import androidx.preference.PreferenceManager
import org.lineageos.settings.utils.readOneLine
import org.lineageos.settings.utils.writeLine

object TcpUtils {
    private const val TAG = "TcpUtils"

    const val PREF_KEY = "tcp_congestion_control"
    const val DEFAULT_ALGO = "bbr"
    const val FALLBACK_ALGO = "cubic"

    private const val PROP = "persist.sys.tcp.congestion"
    private const val PROC_CURRENT = "/proc/sys/net/ipv4/tcp_congestion_control"
    private const val PROC_AVAILABLE = "/proc/sys/net/ipv4/tcp_available_congestion_control"

    fun getAvailableAlgorithms(): Set<String> =
        readOneLine(PROC_AVAILABLE)
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

    fun getCurrentAlgorithm(): String = readOneLine(PROC_CURRENT)?.trim().orEmpty()

    fun isAvailable(algo: String): Boolean = getAvailableAlgorithms().contains(algo)

    fun resolveAlgo(requested: String?): String {
        val available = getAvailableAlgorithms()
        val candidate = requested?.trim().orEmpty().ifEmpty { DEFAULT_ALGO }
        return when {
            available.isEmpty() -> candidate // can't verify, try anyway
            available.contains(candidate) -> candidate
            available.contains(FALLBACK_ALGO) -> FALLBACK_ALGO
            else -> available.first()
        }
    }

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
        val algo = resolveAlgo(requested)
        Log.i(TAG, "Applying TCP congestion control: requested=$requested resolved=$algo current=${getCurrentAlgorithm()}")

        setSavedChoice(context, algo)

        // Persist for init trigger (SELinux-safe path).
        try {
            SystemProperties.set(PROP, algo)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set $PROP", e)
        }

        // Best-effort direct write (works when SELinux allows).
        if (!writeLine(PROC_CURRENT, algo)) {
            Log.w(TAG, "Direct write to $PROC_CURRENT failed; relying on init property trigger")
        }

        return algo
    }

    fun onBootCompleted(context: Context) {
        apply(context, getSavedChoice(context))
    }
}
