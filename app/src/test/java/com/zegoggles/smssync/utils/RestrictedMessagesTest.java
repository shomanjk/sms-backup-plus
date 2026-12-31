package com.zegoggles.smssync.utils;

import com.zegoggles.smssync.mail.DataType;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.EnumSet;

import static android.app.AppOpsManager.MODE_ALLOWED;
import static android.app.AppOpsManager.MODE_DEFAULT;
import static android.app.AppOpsManager.MODE_IGNORED;
import static com.google.common.truth.Truth.assertThat;

@RunWith(RobolectricTestRunner.class)
public class RestrictedMessagesTest {

    @Test public void missingUnlessAllowed() {
        assertThat(check(37, MODE_ALLOWED)).isFalse();
        assertThat(check(37, MODE_IGNORED)).isTrue();
        assertThat(check(37, MODE_DEFAULT)).isTrue();
    }

    @Test public void neverMissingBeforeAndroid17() {
        assertThat(check(36, MODE_IGNORED)).isFalse();
        assertThat(RestrictedMessages.isAccessMissing(RuntimeEnvironment.application)).isFalse();
    }

    @Test public void notMissingWhenOpCannotBeChecked() {
        assertThat(RestrictedMessages.isAccessMissing(37, op -> {
            throw new IllegalArgumentException("Unknown operation string: " + op);
        })).isFalse();
        assertThat(RestrictedMessages.isAccessMissing(37, op -> {
            throw new SecurityException();
        })).isFalse();
    }

    @Test public void affectsMessagesButNotCallLogs() {
        assertThat(RestrictedMessages.affects(EnumSet.of(DataType.SMS))).isTrue();
        assertThat(RestrictedMessages.affects(EnumSet.of(DataType.MMS, DataType.CALLLOG))).isTrue();
        assertThat(RestrictedMessages.affects(EnumSet.of(DataType.CALLLOG))).isFalse();
        assertThat(RestrictedMessages.affects(EnumSet.noneOf(DataType.class))).isFalse();
    }

    @Test public void grantCommandTargetsThisPackage() {
        assertThat(RestrictedMessages.grantCommand(RuntimeEnvironment.application)).isEqualTo(
                "adb shell appops set com.zegoggles.smssync READ_RESTRICTED_MESSAGES allow");
    }

    private static boolean check(int sdk, final int mode) {
        return RestrictedMessages.isAccessMissing(sdk, op -> {
            assertThat(op).isEqualTo("android:read_restricted_messages");
            return mode;
        });
    }
}
