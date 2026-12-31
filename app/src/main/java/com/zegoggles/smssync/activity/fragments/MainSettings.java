package com.zegoggles.smssync.activity.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.CheckBoxPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.squareup.otto.Subscribe;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.Dialogs;
import com.zegoggles.smssync.activity.IncomingSmsPermissions;
import com.zegoggles.smssync.activity.events.AccountAddedEvent;
import com.zegoggles.smssync.activity.events.AccountRemovedEvent;
import com.zegoggles.smssync.activity.events.AutoBackupSettingsChangedEvent;
import com.zegoggles.smssync.activity.events.SettingsResetEvent;
import com.zegoggles.smssync.mail.DataType;
import com.zegoggles.smssync.preferences.AuthPreferences;
import com.zegoggles.smssync.utils.RestrictedMessages;

import java.util.ArrayList;
import java.util.List;

import static com.zegoggles.smssync.App.TAG;
import static com.zegoggles.smssync.preferences.Preferences.Keys.BACKUP_SETTINGS_SCREEN;
import static com.zegoggles.smssync.preferences.Preferences.Keys.ENABLE_AUTO_BACKUP;
import static com.zegoggles.smssync.preferences.Preferences.Keys.INCOMING_TIMEOUT_SECONDS;
import static com.zegoggles.smssync.preferences.Preferences.Keys.REGULAR_TIMEOUT_SECONDS;
import static com.zegoggles.smssync.preferences.Preferences.Keys.WIFI_ONLY;

public class MainSettings extends SMSBackupPreferenceFragment {
    private static final String RESTRICTED_MESSAGES_WARNING = "restricted_messages_warning";
    private AuthPreferences authPreferences;

    @Override
    public void onCreatePreferences(Bundle bundle, String rootKey) {
        super.onCreatePreferences(bundle, rootKey);
        authPreferences = new AuthPreferences(getContext());
        findPreference(AdvancedSettings.Server.class.getName()).setSummaryProvider(new Preference.SummaryProvider() {
            @Override
            public CharSequence provideSummary(Preference preference) {
                if (authPreferences.usePlain() && authPreferences.isLoginInformationSet()) {
                    return authPreferences.toString();
                } else {
                    return getString(R.string.custom_imap_not_configured);
                }
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        App.register(this);
    }

    @Override
    public void onStop() {
        App.unregister(this);
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();

        updateRestrictedMessagesWarning();
        updateAutoBackupPreferences();
        // Request RECEIVE_* from this fragment when the checkbox turns on so the
        // prompt is not dependant on Otto delivery / SharedPreferences timing.
        Preference autoBackup = findPreference(ENABLE_AUTO_BACKUP.key);
        autoBackup.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(Preference preference, final Object newValue) {
                final boolean enabled = Boolean.TRUE.equals(newValue);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        App.post(new AutoBackupSettingsChangedEvent());
                        if (enabled) {
                            requestIncomingSmsPermissionsFromUi();
                        }
                    }
                });
                return true;
            }
        });
    }

    private void updateRestrictedMessagesWarning() {
        final Preference warning = findPreference(RESTRICTED_MESSAGES_WARNING);
        warning.setVisible(RestrictedMessages.affects(preferences.getDataTypePreferences().enabled())
                && RestrictedMessages.isAccessMissing(getContext()));
        warning.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                new Dialogs.RestrictedMessagesHelp()
                        .show(getActivity().getSupportFragmentManager(), RESTRICTED_MESSAGES_WARNING);
                return true;
            }
        });
    }

    private void requestIncomingSmsPermissionsFromUi() {
        final FragmentActivity activity = getActivity();
        if (activity == null) {
            return;
        }
        if (IncomingSmsPermissions.missing(activity).length == 0) {
            return;
        }
        Log.i(TAG, "requesting incoming SMS permissions from settings (with rationale)");
        IncomingSmsPermissions.requestWithRationale(activity);
    }

    @Subscribe public void onAccountAdded(AccountAddedEvent event) {
        updateAutoBackupPreferences();
    }

    @Subscribe public void onAccountRemoved(AccountRemovedEvent event) {
        authPreferences.clearOauth2Data();
        preferences.getDataTypePreferences().clearLastSyncData();
        findAutoBackupPreference().setChecked(false);
        updateAutoBackupPreferences();
    }

    @Subscribe public void onAutoBackupSettingsChanged(final AutoBackupSettingsChangedEvent event) {
        updateAutoBackupPreferences();
    }

    @Subscribe public void onSettingsReset(SettingsResetEvent event) {
        preferences.getDataTypePreferences().clearLastSyncData();
        preferences.reset();
    }

    private void updateAutoBackupPreferences() {
        final CheckBoxPreference autoBackup = findAutoBackupPreference();
        autoBackup.setSummary(summarizeAutoBackupSettings());
        autoBackup.setEnabled(!authPreferences.useXOAuth() || authPreferences.hasOAuth2Tokens());

        final Preference autoBackupSettings = findPreference(BACKUP_SETTINGS_SCREEN.key);
        autoBackupSettings.setSummary(summarizeBackupScheduleSettings(autoBackup.isChecked()));
        autoBackupSettings.setEnabled(autoBackup.isEnabled() && autoBackup.isChecked());
    }

    private String summarizeAutoBackupSettings() {
        final List<String> enabled = new ArrayList<String>();
        for (DataType dataType : preferences.getDataTypePreferences().enabled()) {
            enabled.add(getString(dataType.resId));
        }
        StringBuilder summary = new StringBuilder();
        if (!enabled.isEmpty()) {
            summary.append(getString(R.string.ui_enable_auto_sync_summary, TextUtils.join(", ", enabled)));
            if (App.isInstalledOnSDCard(getContext())) {
                summary.append(' ').append(getString(R.string.sd_card_disclaimer));
            }
        } else {
            summary.append(getString(R.string.ui_enable_auto_sync_no_enabled_summary));
        }
        return summary.toString();
    }

    private String summarizeBackupScheduleSettings(boolean isEnabled) {
        if (!isEnabled) {
            return null;
        }

        final StringBuilder summary = new StringBuilder();
        final ListPreference regSchedule = findPreference(REGULAR_TIMEOUT_SECONDS.key);
        final ListPreference incomingSchedule = findPreference(INCOMING_TIMEOUT_SECONDS.key);

        // values are out-of sync
        regSchedule.setValue(String.valueOf(preferences.getRegularTimeoutSecs()));
        incomingSchedule.setValue(String.valueOf(preferences.getIncomingTimeoutSecs()));

        summary.append(regSchedule.getTitle())
                .append(": ")
                .append(regSchedule.getEntry())
                .append(", ")
                .append(incomingSchedule.getTitle())
                .append(": ")
                .append(incomingSchedule.getEntry());

        if (preferences.isWifiOnly()) {
            summary.append(" (")
                    .append(findPreference(WIFI_ONLY.key).getTitle())
                    .append(")");
        }
        return summary.toString();
    }

    private CheckBoxPreference findAutoBackupPreference() {
        return (CheckBoxPreference) findPreference(ENABLE_AUTO_BACKUP.key);
    }
}
