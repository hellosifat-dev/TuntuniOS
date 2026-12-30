package org.padforge.home;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Locale;

/**
 * What the hardware really has. Some cheap tablets patch Settings to show more
 * memory and storage than exists, so this asks the kernel directly.
 */
final class DeviceFacts {
    static String describe(Context context) {
        StatFs data = new StatFs(Environment.getDataDirectory().getPath());
        return context.getString(R.string.facts,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                gigabytes(memoryBytes()),
                gigabytes(data.getAvailableBytes()),
                gigabytes(data.getTotalBytes()))
                + "\n" + context.getString(encryption(context));
    }

    /** What Android itself says about the storage, not what a settings screen claims. */
    private static int encryption(Context context) {
        DevicePolicyManager policy = context.getSystemService(DevicePolicyManager.class);
        switch (policy.getStorageEncryptionStatus()) {
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVATING:
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE:
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER:
                return R.string.encryption_on;
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY:
                return R.string.encryption_default_key;
            case DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE:
                return R.string.encryption_off;
            default:
                return R.string.encryption_unsupported;
        }
    }

    private static long memoryBytes() {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MemTotal:")) {
                    return Long.parseLong(line.replaceAll("\\D", "")) * 1024;
                }
            }
        } catch (IOException | NumberFormatException e) {
            return -1;
        }
        return -1;
    }

    private static String gigabytes(long bytes) {
        if (bytes < 0) return "?";
        return String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private DeviceFacts() {}
}
