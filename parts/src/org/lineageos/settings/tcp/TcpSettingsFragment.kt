/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.tcp

import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragment
import org.lineageos.settings.R

class TcpSettingsFragment : PreferenceFragment(), Preference.OnPreferenceChangeListener {

    private lateinit var pref: ListPreference

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.tcp_settings)

        pref = findPreference<ListPreference>(TcpUtils.PREF_KEY)!!
        val ctx = preferenceManager.context
        val saved = TcpUtils.getSavedChoice(ctx)
        pref.value = saved
        updateSummary(saved)
        pref.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any?): Boolean {
        if (preference.key != TcpUtils.PREF_KEY) return false
        val requested = newValue as? String ?: return false
        val applied = TcpUtils.apply(preferenceManager.context, requested)
        pref.value = applied
        updateSummary(applied)
        return false
    }

    private fun updateSummary(algo: String) {
        val current = TcpUtils.getCurrentAlgorithm().ifEmpty { algo }
        pref.summary = getString(R.string.tcp_congestion_summary) + "\nCurrent: " + current
    }
}
