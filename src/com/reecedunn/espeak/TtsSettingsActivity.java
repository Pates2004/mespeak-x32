/*
 * Copyright (C) 2022 Beka Gozalishvili
 * Copyright (C) 2013 Reece H. Dunn
 * Copyright (C) 2011 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.reecedunn.espeak;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.util.Log;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.CheckBoxPreference;
import android.preference.ListPreference;
import android.preference.MultiSelectListPreference;
import android.preference.Preference;
import android.preference.Preference.OnPreferenceChangeListener;
import android.preference.PreferenceActivity;
import android.preference.PreferenceFragment;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;

import com.reecedunn.espeak.BuildConfig;
import com.reecedunn.espeak.preference.ImportVoicePreference;
import com.reecedunn.espeak.preference.SeekBarPreference;
import com.reecedunn.espeak.preference.SpeakPunctuationPreference;
import com.reecedunn.espeak.preference.SupportedLanguagesPreference;
import com.reecedunn.espeak.preference.VoiceVariantPreference;
import com.reecedunn.espeak.preference.SpeechPreviewPreference;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;

public class TtsSettingsActivity extends PreferenceActivity {

    private SpeechPreviewPreference preview;
    private String previewText;
    private static Context storageContext;
    private static final String TAG = TtsSettingsActivity.class.getSimpleName();
    private static final java.util.HashMap<String, LangInfo> sLangInfo = new java.util.HashMap<String, LangInfo>();

    @Override
    protected void attachBaseContext(Context context) {
        super.attachBaseContext(AppearanceSettings.localizedContext(context));
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        // Restored fragments can start loading during super.onCreate().
        storageContext = EspeakApp.getStorageContext();
        if (savedInstanceState != null) {
            previewText = savedInstanceState.getString("preview_text");
        }
        AppearanceSettings.applyTheme(this);
        super.onCreate(savedInstanceState);
        setTaskDescription(new ActivityManager.TaskDescription(getString(R.string.app_name)));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
        {
            PreferenceManager preferenceManager = getPreferenceManager();
            preferenceManager.setStorageDeviceProtected ();
        }
        // Migrate old eyes-free settings to the new settings:

        storageContext = EspeakApp.getStorageContext();
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        VoiceSettings.migrateRateMode(prefs);
        final SharedPreferences.Editor editor = prefs.edit();

        String pitch = prefs.getString(VoiceSettings.PREF_PITCH, null);
        if (pitch == null) {
            // Try the old eyes-free setting:
            pitch = prefs.getString(VoiceSettings.PREF_DEFAULT_PITCH, "100");
            int pitchValue = parseLegacyNumber(pitch, 100) / 2;
            editor.putString(VoiceSettings.PREF_PITCH, Integer.toString(pitchValue));
        }

        if (!prefs.contains(VoiceSettings.PREF_RATE)) {
            editor.putString(VoiceSettings.PREF_RATE,
                    Integer.toString(VoiceSettings.getRateSliderValue(prefs, 175)));
        }

        String variant = prefs.getString(VoiceSettings.PREF_VARIANT, null);
        if (variant == null) {
            String gender = prefs.getString(VoiceSettings.PREF_DEFAULT_GENDER, "0");
            if (gender.equals("2")) {
                editor.putString(VoiceSettings.PREF_VARIANT, VoiceVariant.FEMALE);
            } else {
                editor.putString(VoiceSettings.PREF_VARIANT, VoiceVariant.MALE);
            }
        }

        editor.commit();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB)
        {
            if (savedInstanceState == null) getFragmentManager().beginTransaction().replace(
                    android.R.id.content,
                    new PrefsEspeakFragment()).commit();
        }
        else
        {
            addPreferencesFromResource(R.xml.preferences);
            createPreferences(TtsSettingsActivity.this, getPreferenceScreen());
        }
    }

    public static class PrefsEspeakFragment extends PreferenceFragment {
        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                getPreferenceManager().setStorageDeviceProtected();
            }
            addPreferencesFromResource(R.xml.preferences);
            createPreferences(getActivity(), getPreferenceScreen());
        }
    }

    private static int parseLegacyNumber(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("preview_text", preview == null ? previewText : preview.getText());
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onStop() {
        if (preview != null) preview.shutdown();
        super.onStop();
    }

    private static Preference createImportVoicePreference(Context context) {
        final String title = context.getString(R.string.import_voice_title);

        final ImportVoicePreference pref = new ImportVoicePreference(context);
        pref.setTitle(title);
        pref.setOnPreferenceChangeListener(mOnPreferenceChanged);
        AppearanceSettings.setOptionalSummary(pref, R.string.import_voice_description);
        return pref;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == ImportVoicePreference.REQUEST_IMPORT_DICTIONARY) {
            ImportVoicePreference.onDocumentResult(this, resultCode, data);
        }
    }

    private static Preference createVoiceVariantPreference(Context context, VoiceSettings settings, int titleRes) {
        final String title = context.getString(titleRes);

        final VoiceVariantPreference pref = new VoiceVariantPreference(context);
        pref.setTitle(title);
        pref.setDialogTitle(title);
        pref.setOnPreferenceChangeListener(mOnPreferenceChanged);
        pref.setPersistent(true);
        pref.setVoiceVariant(settings.getVoiceVariant());
        return pref;
    }

    private static Preference createSpeakPunctuationPreference(Context context, VoiceSettings settings, int titleRes) {
        final String title = context.getString(titleRes);

        final SpeakPunctuationPreference pref = new SpeakPunctuationPreference(context);
        pref.setTitle(title);
        pref.setDialogTitle(title);
        pref.setOnPreferenceChangeListener(mOnPreferenceChanged);
        pref.setPersistent(true);
        pref.setVoiceSettings(settings);
        return pref;
    }

    private static SeekBarPreference createSeekBarPreference(Context context, SpeechSynthesis.Parameter parameter, String key, int titleRes) {
        final String title = context.getString(titleRes);
        final int defaultValue = parameter.getDefaultValue();

        final SeekBarPreference pref = new SeekBarPreference(context);
        pref.setTitle(title);
        pref.setDialogTitle(title);
        pref.setKey(key);
        pref.setOnPreferenceChangeListener(mOnPreferenceChanged);
        pref.setPersistent(true);

        switch (parameter.getUnitType())
        {
            case Percentage:
                pref.setFormatter(context.getString(R.string.formatter_percentage));
                break;
            case WordsPerMinute:
                pref.setFormatter(context.getString(R.string.formatter_wpm));
                break;
            default:
                throw new IllegalStateException("Unsupported unit type for the parameter.");
        }

        pref.setMin(parameter.getMinValue());
        pref.setMax(parameter.getMaxValue());
        pref.setDefaultValue(defaultValue);

        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        if (VoiceSettings.PREF_RATE.equals(key)) {
            pref.setRateMode(VoiceSettings.getRateMode(prefs), VoiceSettings.getSonicMultiplier(prefs));
            pref.setProgress(VoiceSettings.getRateSliderValue(prefs, defaultValue));
            return pref;
        }
        final String prefString = prefs.getString(key, null);
        if (prefString == null) {
            pref.setProgress(defaultValue);
        } else {
            pref.setProgress(Math.max(parameter.getMinValue(),
                    Math.min(parameter.getMaxValue(), parseLegacyNumber(prefString, defaultValue))));
        }

        return pref;
    }

    private static Preference createRateModePreference(Context context, SeekBarPreference rate,
                                                        int defaultValue) {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        final ListPreference mode = new ListPreference(context);
        mode.setKey(VoiceSettings.PREF_RATE_MODE);
        mode.setTitle(R.string.setting_rate_mode);
        mode.setDialogTitle(R.string.setting_rate_mode);
        mode.setPersistent(false);
        mode.setEntries(new CharSequence[] { context.getString(R.string.rate_mode_smooth),
                context.getString(R.string.rate_mode_standard), context.getString(R.string.rate_mode_boost) });
        mode.setEntryValues(new CharSequence[] { VoiceSettings.RATE_MODE_SMOOTH,
                VoiceSettings.RATE_MODE_STANDARD, VoiceSettings.RATE_MODE_BOOST });
        mode.setValue(VoiceSettings.getRateMode(prefs));
        updateRateModeSummary(mode);
        mode.setOnPreferenceChangeListener((preference, value) -> {
            final String selection = value.toString();
            if (!VoiceSettings.setRateMode(prefs, selection, defaultValue)) {
                new android.app.AlertDialog.Builder(context).setMessage(R.string.rate_mode_save_error)
                        .setPositiveButton(android.R.string.ok, null).show();
                return false;
            }
            mode.setValue(selection);
            updateRateModeSummary(mode);
            rate.setRateMode(selection, VoiceSettings.getSonicMultiplier(prefs));
            rate.setProgress(VoiceSettings.getRateSliderValue(prefs, defaultValue));
            return true;
        });
        return mode;
    }

    private static Preference createSonicMultiplierPreference(Context context, SeekBarPreference rate,
                                                               int defaultRate) {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        final SeekBarPreference multiplier = new SeekBarPreference(context);
        multiplier.setKey(VoiceSettings.PREF_SONIC_MULTIPLIER);
        multiplier.setTitle(R.string.setting_sonic_multiplier);
        multiplier.setDialogTitle(R.string.setting_sonic_multiplier);
        multiplier.setPersistent(false);
        multiplier.setMin(1);
        multiplier.setMax(VoiceSettings.MAX_SONIC_MULTIPLIER);
        multiplier.setDefaultValue(VoiceSettings.RATE_BOOST_MULTIPLIER);
        multiplier.setFormatter(context.getString(R.string.formatter_multiplier));
        multiplier.setProgress(VoiceSettings.getSonicMultiplier(prefs));
        multiplier.setOnPreferenceChangeListener((preference, value) -> {
            final int selected = Integer.parseInt(value.toString());
            if (!VoiceSettings.setSonicMultiplier(prefs, selected)) {
                new android.app.AlertDialog.Builder(context).setMessage(R.string.rate_mode_save_error)
                        .setPositiveButton(android.R.string.ok, null).show();
                return false;
            }
            rate.setRateMode(VoiceSettings.getRateMode(prefs), selected);
            rate.setProgress(VoiceSettings.getRateSliderValue(prefs, defaultRate));
            return true;
        });
        return multiplier;
    }

    private static SeekBarPreference createPausePreference(Context context, String key, int titleRes, int maximum) {
        final SeekBarPreference preference = new SeekBarPreference(context);
        preference.setTitle(titleRes);
        preference.setDialogTitle(titleRes);
        preference.setKey(key);
        preference.setPersistent(true);
        preference.setMin(0);
        preference.setMax(maximum);
        preference.setDefaultValue(0);
        preference.setDisplayMultiplier(VoiceSettings.PAUSE_STEP_MS);
        preference.setFormatter(context.getString(R.string.formatter_ms));
        preference.setOnPreferenceChangeListener(mOnPreferenceChanged);
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        preference.setProgress(VoiceSettings.getPauseSteps(prefs, key, maximum));
        return preference;
    }

    private static void updateRateModeSummary(ListPreference preference) {
        AppearanceSettings.setOptionalSummary(preference, R.string.rate_mode_help);
        final CharSequence help = preference.getSummary();
        final CharSequence selected = preference.getEntry();
        preference.setSummary(help == null ? selected : selected + "\n" + help);
    }

    private static Preference createPreserveImportedDictionariesPreference(Context context) {
        final CheckBoxPreference pref = new CheckBoxPreference(context);
        pref.setKey(EspeakApp.PREF_PRESERVE_IMPORTED_DICTIONARIES);
        pref.setTitle(R.string.preserve_imported_dictionaries_title);
        pref.setSummary(R.string.preserve_imported_dictionaries_summary);
        pref.setPersistent(true);
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        if (!prefs.contains(EspeakApp.PREF_PRESERVE_IMPORTED_DICTIONARIES)) {
            prefs.edit().putBoolean(EspeakApp.PREF_PRESERVE_IMPORTED_DICTIONARIES, true).apply();
        }
        pref.setChecked(prefs.getBoolean(EspeakApp.PREF_PRESERVE_IMPORTED_DICTIONARIES, true));
        return pref;
    }

    private static Preference createIgnoreSystemRatePreference(Context context) {
        final CheckBoxPreference pref = new CheckBoxPreference(context);
        pref.setKey(VoiceSettings.PREF_IGNORE_SYSTEM_RATE);
        pref.setTitle(R.string.ignore_system_rate_title);
        AppearanceSettings.setOptionalSummary(pref, R.string.ignore_system_rate_summary);
        pref.setPersistent(true);
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        pref.setChecked(prefs.getBoolean(VoiceSettings.PREF_IGNORE_SYSTEM_RATE, false));
        return pref;
    }

    private static Preference createLauncherVisibilityPreference(final Context context) {
        final CheckBoxPreference pref = new CheckBoxPreference(context);
        pref.setKey(EspeakApp.PREF_SHOW_LAUNCHER);
        pref.setTitle(R.string.show_launcher_title);
        AppearanceSettings.setOptionalSummary(pref, R.string.show_launcher_summary);
        pref.setPersistent(true);

        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        final boolean visible = prefs.getBoolean(EspeakApp.PREF_SHOW_LAUNCHER, true);
        if (!prefs.contains(EspeakApp.PREF_SHOW_LAUNCHER)) {
            prefs.edit().putBoolean(EspeakApp.PREF_SHOW_LAUNCHER, true).apply();
        }
        pref.setChecked(visible);
        EspeakApp.setLauncherVisible(context, visible);
        pref.setOnPreferenceChangeListener(new OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(Preference preference, Object newValue) {
                return EspeakApp.setLauncherVisible(context, Boolean.TRUE.equals(newValue));
            }
        });
        return pref;
    }

    private static Preference createSystemTtsSettingsPreference(final Context context) {
        final Preference pref = new Preference(context);
        pref.setTitle(R.string.open_system_tts_settings_title);
        AppearanceSettings.setOptionalSummary(pref, R.string.open_system_tts_settings_summary);
        pref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                SystemTtsSettings.open(context);
                return true;
            }
        });
        return pref;
    }

    private static void addVoiceDataErrorPreferences(Context context, PreferenceGroup group) {
        AppearanceSettings.addPreferences((Activity) context, group);
        group.addPreference(createLauncherVisibilityPreference(context));
        group.addPreference(createSystemTtsSettingsPreference(context));
        Preference error = new Preference(context);
        error.setTitle(R.string.voice_data_unavailable);
        error.setEnabled(false);
        group.addPreference(error);
    }

    private static Preference createSupportedLanguagesPreference(Context context, List<Voice> voices) {
        final List<Voice> sortedVoices = new ArrayList<Voice>(voices);
        Collections.sort(sortedVoices, new Comparator<Voice>() {
            @Override
            public int compare(Voice lhs, Voice rhs) {
                return getDisplayName(lhs).compareToIgnoreCase(getDisplayName(rhs));
            }
        });

        final SupportedLanguagesPreference pref = new SupportedLanguagesPreference(context);
        pref.setTitle(R.string.espeak_supported_languages);
        pref.setDialogTitle(R.string.espeak_supported_languages);

        final CharSequence[] entries = new CharSequence[sortedVoices.size()];
        final CharSequence[] entryValues = new CharSequence[sortedVoices.size()];
        int index = 0;
        for (Voice voice : sortedVoices) {
            entries[index] = getVoiceLabel(voice);
            entryValues[index] = voice.toString();
            ++index;
        }
        pref.setEntries(entries);
        pref.setEntryValues(entryValues);

        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(storageContext);
        Set<String> selected = LanguageSettings.getSelectedLanguages(prefs);
        if (selected == null) {
            selected = new HashSet<String>();
            for (Voice voice : sortedVoices) {
                selected.add(voice.toString());
            }
        }
        pref.setValues(selected);
        pref.setSummary(getSupportedLanguagesSummary(context, selected, entries.length));
        pref.setOnPreferenceChangeListener(mOnPreferenceChanged);
        return pref;
    }

    private static String getSupportedLanguagesSummary(Context context, Set<String> selected, int total) {
        int enabled = (selected == null || selected.isEmpty()) ? total : selected.size();
        if (enabled >= total) {
            return context.getString(R.string.espeak_supported_languages_all);
        }
        return context.getString(R.string.espeak_supported_languages_summary, enabled, total);
    }

    private static String getDisplayName(Voice voice) {
        final String displayName = voice.locale.getDisplayName();
        return (displayName == null || displayName.isEmpty()) ? voice.toString() : displayName;
    }

    private static String getVoiceLabel(Voice voice) {
        String name = voice.name; // eSpeak voice id (from engine data)
        LangInfo info = lookupLangInfo(voice);
        if (info != null) {
            return info.language + " - " + info.displayName;
        }
        return name + " - " + name;
    }

    private static class LangInfo {
        final String language;
        final String displayName;
        LangInfo(String language, String displayName) {
            this.language = language;
            this.displayName = displayName;
        }
    }

    private static LangInfo lookupLangInfo(Voice voice) {
        ensureLangInfoLoaded();
        String key1 = voice.name;
        String key2 = null;
        if (voice.identifier != null) {
            int slash = voice.identifier.lastIndexOf('/');
            key2 = (slash >= 0 && slash < voice.identifier.length() - 1) ? voice.identifier.substring(slash + 1) : voice.identifier;
        }
        LangInfo info = sLangInfo.get(key1);
        if (info == null && key2 != null) {
            info = sLangInfo.get(key2);
        }
        return info;
    }

    // Synchronized because createPreferences() warms this from a worker thread
    // while lookupLangInfo() may reach it from the main thread. Readers always
    // come through here first, so they block until a build in progress
    // finishes rather than observing a half-populated map.
    private static synchronized void ensureLangInfoLoaded() {
        if (!sLangInfo.isEmpty() || storageContext == null) return;
        File root = new File(CheckVoiceData.getDataPath(storageContext), "lang");
        if (!root.exists()) return;
        Stack<File> stack = new Stack<File>();
        stack.push(root);
        while (!stack.isEmpty()) {
            File dir = stack.pop();
            File[] list = dir.listFiles();
            if (list == null) continue;
            for (File f : list) {
                if (f.isDirectory()) {
                    stack.push(f);
                } else {
                    LangInfo info = parseLangFile(f);
                    if (info != null) {
                        sLangInfo.put(f.getName(), info);
                    }
                }
            }
        }
    }

    private static LangInfo parseLangFile(File file) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String language = null;
            String name = null;
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("language")) {
                    language = line.substring("language".length()).trim();
                } else if (line.startsWith("name")) {
                    name = line.substring("name".length()).trim();
                }
                if (language != null && name != null) break;
            }
            if (language == null && name == null) return null;
            if (language == null) language = file.getName();
            if (name == null) name = file.getName();
            return new LangInfo(language, name);
        } catch (IOException e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Failed parsing lang file " + file.getName() + ": " + e.getMessage());
            }
            return null;
        }
    }

    /**
     * Gathers what the preference screen needs from the engine, then builds it.
     *
     * All of the expensive part used to run inline in onCreate(): constructing
     * SpeechSynthesis initialises the native library (nativeCreate loads
     * phondata and the dictionaries), getAvailableVoices() enumerates every
     * voice over JNI, and building the supported-languages list walks the whole
     * lang/ tree opening and parsing one file per voice. That is seconds of
     * disk and JNI work on a cold start with a slow filesystem, on the thread
     * that has to stay responsive -- the ANR risk reported in #2430.
     *
     * So it is gathered on a worker thread and the preferences are added when
     * it lands. The Preference objects themselves are still built on the main
     * thread, which is required: they bind to the hosting PreferenceGroup.
     */
    private static void createPreferences(final Context context, final PreferenceGroup group) {
        final Context storage = storageContext;
        final Handler handler = new Handler(Looper.getMainLooper());

        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean isWatch = context.getPackageManager()
                        .hasSystemFeature(PackageManager.FEATURE_WATCH);

                if (!CheckVoiceData.ensureVoiceData(storage)) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!isGone(context)) {
                                addVoiceDataErrorPreferences(context, group);
                            }
                        }
                    });
                    return;
                }

                final SpeechSynthesis engine = new SpeechSynthesis(storage, null);
                final List<Voice> voices = engine.getAvailableVoices();

                // Warm the lang/ metadata cache here rather than leaving it to
                // the first getVoiceLabel() call, which would drag the whole
                // scan back onto the main thread. Skipped on Wear, where the
                // supported-languages list is not built at all.
                if (!isWatch) {
                    ensureLangInfoLoaded();
                }

                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isGone(context)) {
                            return;
                        }
                        addPreferences(context, group, engine, voices, isWatch);
                    }
                });
            }
        }, "espeak-settings-load").start();
    }

    /**
     * True once the hosting activity can no longer accept preference updates.
     * The load outlives a screen the user backed straight out of, and adding
     * preferences to a dead activity's group would leak it.
     */
    private static boolean isGone(Context context) {
        if (!(context instanceof Activity)) {
            return false;
        }
        final Activity activity = (Activity) context;
        if (activity.isFinishing()) {
            return true;
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
                && activity.isDestroyed();
    }

    /**
     * Since the "%s" summary is currently broken, this sets the preference
     * change listener for all {@link ListPreference} views to fill in the
     * summary with the current entry value.
     */
    private static void addPreferences(Context context, PreferenceGroup group,
                                       SpeechSynthesis engine, List<Voice> voices,
                                       boolean isWatch) {
        VoiceSettings settings = new VoiceSettings(PreferenceManager.getDefaultSharedPreferences(storageContext), engine);

        AppearanceSettings.addPreferences((Activity) context, group);
        group.addPreference(createLauncherVisibilityPreference(context));
        group.addPreference(createSystemTtsSettingsPreference(context));

        // The supported-languages multi-select and the file-picker-driven
        // voice import don't fit on a watch screen and have no meaningful
        // input affordance there, so omit them on Wear.
        if (!isWatch) {
            group.addPreference(createSupportedLanguagesPreference(context, voices));
            group.addPreference(createImportVoicePreference(context));
            group.addPreference(createPreserveImportedDictionariesPreference(context));
        }
        group.addPreference(createVoiceVariantPreference(context, settings, R.string.espeak_variant));
        group.addPreference(createSpeakPunctuationPreference(context, settings, R.string.espeak_speak_punctuation));
        final SeekBarPreference rate = createSeekBarPreference(context, engine.Rate,
                VoiceSettings.PREF_RATE, R.string.setting_default_rate);
        group.addPreference(createRateModePreference(context, rate, engine.Rate.getDefaultValue()));
        group.addPreference(createSonicMultiplierPreference(context, rate, engine.Rate.getDefaultValue()));
        group.addPreference(rate);
        group.addPreference(createIgnoreSystemRatePreference(context));
        group.addPreference(createSeekBarPreference(context, engine.Pitch, VoiceSettings.PREF_PITCH, R.string.setting_default_pitch));
        group.addPreference(createSeekBarPreference(context, engine.PitchRange, VoiceSettings.PREF_PITCH_RANGE, R.string.espeak_pitch_range));
        group.addPreference(createSeekBarPreference(context, engine.Volume, VoiceSettings.PREF_VOLUME, R.string.espeak_volume));
        group.addPreference(createPausePreference(context, VoiceSettings.PREF_WORD_GAP,
                R.string.setting_word_gap, VoiceSettings.WORD_GAP_MAX_STEPS));
        group.addPreference(createPausePreference(context, VoiceSettings.PREF_PHRASE_PAUSE,
                R.string.setting_phrase_pause, VoiceSettings.PHRASE_PAUSE_MAX_STEPS));
        group.addPreference(createPausePreference(context, VoiceSettings.PREF_SENTENCE_PAUSE,
                R.string.setting_sentence_pause, VoiceSettings.SENTENCE_PAUSE_MAX_STEPS));
        final TtsSettingsActivity activity = (TtsSettingsActivity) context;
        activity.preview = new SpeechPreviewPreference(activity, activity.previewText);
        group.addPreference(activity.preview);
    }

    private static final OnPreferenceChangeListener mOnPreferenceChanged =
            new OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    if (newValue instanceof String) {
                        String summary = "";
                        if (preference instanceof ListPreference) {
                            final ListPreference listPreference = (ListPreference) preference;
                            final int index = listPreference.findIndexOfValue((String) newValue);
                            final CharSequence[] entries = listPreference.getEntries();

                            if (index >= 0 && index < entries.length) {
                                summary = entries[index].toString();
                            }
                        } else if (preference instanceof SeekBarPreference) {
                            final SeekBarPreference seekBarPreference = (SeekBarPreference) preference;
                            summary = seekBarPreference.formatValue((String)newValue);
                        } else {
                            summary = (String)newValue;
                        }
                        preference.setSummary(summary);
                    } else if (newValue instanceof Set && preference instanceof MultiSelectListPreference) {
                        @SuppressWarnings("unchecked")
                        final Set<String> values = new HashSet<String>((Set<String>) newValue);
                        final int total = ((MultiSelectListPreference) preference).getEntries().length;
                        preference.setSummary(getSupportedLanguagesSummary(preference.getContext(), values, total));
                    }
                    return true;
                }
            };
}
