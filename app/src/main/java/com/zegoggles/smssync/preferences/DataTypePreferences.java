package com.zegoggles.smssync.preferences;

import android.content.SharedPreferences;
import android.text.TextUtils;
import com.zegoggles.smssync.mail.DataType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static com.zegoggles.smssync.mail.DataType.Defaults.MAX_SYNCED_DATE;
import static com.zegoggles.smssync.mail.DataType.MMS;

public class DataTypePreferences implements SharedPreferences.OnSharedPreferenceChangeListener {
    public interface DataTypeListener {
        void onChanged(DataType dataType, DataTypePreferences preferences);
    }

    private static final String MAX_SYNCED_IDS_MMS = "max_synced_ids_mms";

    private DataTypeListener listener;
    private final SharedPreferences sharedPreferences;

    DataTypePreferences(SharedPreferences sharedPreferences) {
        this.sharedPreferences = sharedPreferences;
        sharedPreferences.registerOnSharedPreferenceChangeListener(this);
    }

    public boolean isBackupEnabled(DataType dataType) {
        return sharedPreferences.getBoolean(dataType.backupEnabledPreference, dataType.backupEnabledByDefault);
    }

    public void setBackupEnabled(boolean enabled, DataType dataType) {
        sharedPreferences
            .edit()
            .putBoolean(dataType.backupEnabledPreference, enabled)
            .apply();
    }

    public boolean isRestoreEnabled(DataType dataType) {
        return dataType.restoreEnabledPreference != null &&
            sharedPreferences.getBoolean(dataType.restoreEnabledPreference, dataType.restoreEnabledByDefault);
    }

    public EnumSet<DataType> enabled() {
        List<DataType> enabledTypes = new ArrayList<DataType>();
        for (DataType t : DataType.values()) {
            if (isBackupEnabled(t)) {
                enabledTypes.add(t);
            }
        }
        return enabledTypes.isEmpty() ? EnumSet.noneOf(DataType.class) : EnumSet.copyOf(enabledTypes);
    }

    public String getFolder(DataType dataType) {
        return sharedPreferences.getString(dataType.folderPreference, dataType.defaultFolder);
    }

    /**
     * @return returns the last synced date in milliseconds (epoch)
     */
    public long getMaxSyncedDate(DataType dataType) {
        final long maxSynced = sharedPreferences.getLong(dataType.maxSyncedPreference, MAX_SYNCED_DATE);
        if (dataType == MMS && maxSynced > 0) {
            return maxSynced * 1000L;
        } else {
            return maxSynced;
        }
    }

    public boolean setMaxSyncedDate(DataType dataType, long max) {
        final SharedPreferences.Editor editor = sharedPreferences.edit().putLong(dataType.maxSyncedPreference, max);
        if (dataType == MMS) {
            editor.remove(MAX_SYNCED_IDS_MMS);
        }
        return editor.commit();
    }

    /**
     * Records a backed up MMS. MMS dates only have a resolution of one second, so the ids of the
     * messages backed up for the most recent second are kept as well. Others with the same
     * date can then still be picked up by a later backup.
     *
     * @param date the date of the message, in seconds (epoch)
     * @param id the id of the message in the MMS provider
     */
    public boolean setSyncedMms(long date, long id) {
        final Set<Long> ids = date == sharedPreferences.getLong(MMS.maxSyncedPreference, MAX_SYNCED_DATE) ?
            getMostRecentSyncedMmsIds() : new TreeSet<Long>();
        ids.add(id);
        return sharedPreferences.edit()
            .putLong(MMS.maxSyncedPreference, date)
            .putString(MAX_SYNCED_IDS_MMS, date + ":" + TextUtils.join(",", ids))
            .commit();
    }

    /**
     * @return the ids of all MMS with the last synced date which have been backed up. Empty if not
     * known, in which case all messages with that date need to be treated as backed up.
     */
    public Set<Long> getMostRecentSyncedMmsIds() {
        final Set<Long> ids = new TreeSet<Long>();
        final String[] stored = sharedPreferences.getString(MAX_SYNCED_IDS_MMS, "").split(":");
        // the date is stored along with the ids, older versions only update the date
        if (stored.length == 2 &&
            stored[0].equals(String.valueOf(sharedPreferences.getLong(MMS.maxSyncedPreference, MAX_SYNCED_DATE)))) {
            for (String id : stored[1].split(",")) {
                ids.add(Long.parseLong(id));
            }
        }
        return ids;
    }

    public long getMostRecentSyncedDate() {
        return Math.max(Math.max(
            getMaxSyncedDate(DataType.SMS),
            getMaxSyncedDate(DataType.CALLLOG)),
            getMaxSyncedDate(DataType.MMS));
    }

    public void clearLastSyncData() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        for (DataType type : DataType.values()) {
            editor.remove(type.maxSyncedPreference);
        }
        editor.remove(MAX_SYNCED_IDS_MMS);
        editor.commit();
    }

    public void registerDataTypeListener(DataTypeListener listener) {
        this.listener = listener;
        if (listener != null) {
            for (DataType type : DataType.values()) {
                listener.onChanged(type, this);
            }
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (listener == null) return;
        for (DataType type : DataType.values()) {
            if (type.backupEnabledPreference.equals(key)) {
                listener.onChanged(type, this);
            }
        }
    }
}
