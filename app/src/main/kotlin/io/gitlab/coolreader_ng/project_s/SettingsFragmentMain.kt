/*
 * book reader based on crengine-ng
 * Copyright (C) 2024 by Aleksey Chernov <valexlin@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.gitlab.coolreader_ng.project_s

import android.os.Build
import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat

class SettingsFragmentMain : PreferenceFragmentCompat(),
    SettingsActivity.SettingsFragmentStorageHolder {

    private var mProperties = SRProperties()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.preferenceDataStore = SettingsActivity.CREPropsDataStorage(mProperties)

        setPreferencesFromResource(R.xml.preferences_main, rootKey)

        // Set entries & entryValues
        // Values must equal to associated crengine-ng properties
        val themePreference = findPreference<ListPreference>(SettingsActivity.PREF_KEY_THEME)
        val themeEntries = arrayOfNulls<String>(SettingsManager.SUPPORTED_THEMES.size)
        val themeEntryValues = arrayOfNulls<String>(SettingsManager.SUPPORTED_THEMES.size)
        for ((i, theme) in SettingsManager.SUPPORTED_THEMES.withIndex()) {
            themeEntryValues[i] = theme.name
            themeEntries[i] = requireContext().getString(theme.nameResId)
        }
        themePreference?.entries = themeEntries
        themePreference?.entryValues = themeEntryValues

        val langPreference = findPreference<ListPreference>(SettingsActivity.PREF_KEY_LANG)
        val langEntries = arrayOfNulls<String>(SettingsManager.SUPPORTED_LANGUAGES.size)
        val langEntryValues = arrayOfNulls<String>(SettingsManager.SUPPORTED_LANGUAGES.size)
        for ((i, lang) in SettingsManager.SUPPORTED_LANGUAGES.withIndex()) {
            langEntryValues[i] = lang.name
            langEntries[i] = requireContext().getString(lang.nameResId)
        }
        langPreference?.entries = langEntries
        langPreference?.entryValues = langEntryValues

        val toolbarPosPreference = findPreference<Preference>(SettingsActivity.PREF_KEY_TOOLBAR_POS)
        toolbarPosPreference?.isVisible = !mProperties.getBool(PropNames.App.FULLSCREEN, false)

        val screenOrientationPreference =
            findPreference<ListPreference>(SettingsActivity.PREF_KEY_SCREEN_ORIENTATION)
        val orientationEntries = arrayOfNulls<String>(SettingsManager.SUPPORTED_ORIENTATIONS.size)
        val orientationEntryValues =
            arrayOfNulls<String>(SettingsManager.SUPPORTED_ORIENTATIONS.size)
        for ((i, orientation) in SettingsManager.SUPPORTED_ORIENTATIONS.withIndex()) {
            orientationEntryValues[i] = i.toString()
            orientationEntries[i] = requireContext().getString(orientation.nameResId)
        }
        screenOrientationPreference?.entries = orientationEntries
        screenOrientationPreference?.entryValues = orientationEntryValues

        val fullScreenPreference =
            findPreference<SwitchPreferenceCompat>(SettingsActivity.PREF_KEY_FULLSCREEN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT)
            fullScreenPreference?.isVisible = true
        fullScreenPreference?.setOnPreferenceChangeListener { _, newValue ->
            toolbarPosPreference?.isVisible = !Utils.parseBool(newValue.toString(), false)
            return@setOnPreferenceChangeListener true
        }

        val pageFlipAnimPreference =
            findPreference<Preference>(SettingsActivity.PREF_KEY_PAGE_FLIP_ANIM_TYPE)
        pageFlipAnimPreference?.isVisible =
            mProperties.getInt(PropNames.Engine.PROP_PAGE_VIEW_MODE, 1) == 1
        val viewModePreference = findPreference<Preference>(SettingsActivity.PREF_KEY_VIEW_MODE)
        viewModePreference?.setOnPreferenceChangeListener { _, newValue ->
            pageFlipAnimPreference?.isVisible = Utils.parseInt(newValue.toString(), 1) == 1
            return@setOnPreferenceChangeListener true
        }

        val tsaDTPreference = findPreference<Preference>(SettingsActivity.PREF_KEY_TSA_DT)
        tsaDTPreference?.isVisible = mProperties.getBool(PropNames.App.DOUBLE_TAP_ACTIONS, false)

        val doubleTapModePreference =
            findPreference<Preference>(SettingsActivity.PREF_KEY_DOUBLE_TAP_MODE)
        doubleTapModePreference?.setOnPreferenceChangeListener { _, newValue ->
            tsaDTPreference?.isVisible = Utils.parseInt(newValue.toString(), 0) == 2
            return@setOnPreferenceChangeListener true
        }

        val tsaLTPreference = findPreference<Preference>(SettingsActivity.PREF_KEY_TSA_LT)
        tsaLTPreference?.isVisible = mProperties.getBool(PropNames.App.LONG_TAP_ACTIONS, false)

        val longTapModePreference =
            findPreference<Preference>(SettingsActivity.PREF_KEY_LONG_TAP_MODE)
        longTapModePreference?.setOnPreferenceChangeListener { _, newValue ->
            tsaLTPreference?.isVisible = Utils.parseInt(newValue.toString(), 0) == 2
            return@setOnPreferenceChangeListener true
        }

        val kaLTPreference = findPreference<Preference>(SettingsActivity.PREF_KEY_KEYS_LP)
        kaLTPreference?.isVisible =
            mProperties.getBool(PropNames.App.KEY_ACTIONS_HANDLE_LONG_PRESS, false)

        val handleLongKeyPressPreference =
            findPreference<Preference>(SettingsActivity.PREF_KEY_HANDLE_LONG_KEY_PRESS)
        handleLongKeyPressPreference?.setOnPreferenceChangeListener { _, newValue ->
            kaLTPreference?.isVisible = Utils.parseBool(newValue.toString(), false)
            return@setOnPreferenceChangeListener true
        }

        val extDictPreference = findPreference<ListPreference>(SettingsActivity.PREF_KEY_DICTIONARY)
        val extDictEntries = Array(ExtDictionaryRegistry.AVAILABLE_DICTIONARIES.size) { i ->
            ExtDictionaryRegistry.AVAILABLE_DICTIONARIES[i].name
        }
        val extDictValues = Array(ExtDictionaryRegistry.AVAILABLE_DICTIONARIES.size) { i ->
            ExtDictionaryRegistry.AVAILABLE_DICTIONARIES[i].id
        }
        extDictPreference?.entries = extDictEntries
        extDictPreference?.entryValues = extDictValues
    }

    override fun setProperties(props: SRProperties) {
        mProperties = props
    }

    override fun resetToDefaults() {
        for ((key, value) in SettingsManager.Defaults.ALL_PREFS) {
            mProperties.setProperty(key, value)
        }
    }
}