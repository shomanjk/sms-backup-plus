package com.zegoggles.smssync.utils;

import android.app.AppOpsManager;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.zegoggles.smssync.mail.DataType;

import java.util.Set;

import static com.zegoggles.smssync.App.TAG;

/**
 * Android 17 marks some messages (most RCS chats, a few SMS) as restricted. The SMS/MMS
 * providers silently omit those rows for apps without the READ_RESTRICTED_MESSAGES app-op,
 * so a backup looks successful while skipping them. The op has no permission prompt or
 * settings screen; it can only be granted over adb.
 */
public class RestrictedMessages {
    /** AppOpsManager.OPSTR_READ_RESTRICTED_MESSAGES, not in the SDK we compile against. */
    @VisibleForTesting static final String OP = "android:read_restricted_messages";
    @VisibleForTesting static final int FIRST_SDK = 37;

    interface OpChecker {
        int check(String op);
    }

    private RestrictedMessages() {}

    public static boolean isAccessMissing(@NonNull final Context context) {
        return isAccessMissing(Build.VERSION.SDK_INT, new OpChecker() {
            @Override public int check(String op) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return AppOpsManager.MODE_ALLOWED;
                final AppOpsManager manager =
                        (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
                return manager.unsafeCheckOpNoThrow(op, Process.myUid(), context.getPackageName());
            }
        });
    }

    @VisibleForTesting static boolean isAccessMissing(int sdkInt, OpChecker checker) {
        if (sdkInt < FIRST_SDK) return false;
        try {
            return checker.check(OP) != AppOpsManager.MODE_ALLOWED;
        } catch (IllegalArgumentException | SecurityException e) {
            // Unknown op, or not readable on this build: don't warn about what we can't verify
            Log.w(TAG, "cannot check " + OP, e);
            return false;
        }
    }

    /** Whether hidden messages matter for these backup types; call logs are not restricted. */
    public static boolean affects(@NonNull Set<DataType> enabledTypes) {
        return enabledTypes.contains(DataType.SMS) || enabledTypes.contains(DataType.MMS);
    }

    public static String grantCommand(@NonNull Context context) {
        return "adb shell appops set " + context.getPackageName() + " READ_RESTRICTED_MESSAGES allow";
    }
}
