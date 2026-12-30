package codes.sifat.cognova;

import android.app.ActivityManager;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the hardware really has. The kernel of this tablet adds to "MemTotal", and the storage Android
 * counts leaves out the system, so both are put together here from the parts that are true.
 */
final class Facts {
    static final double GB = 1e9, GIB = 1024.0 * 1024 * 1024, MIB = 1024.0 * 1024;

    /** A chip and what fills it, in bytes. */
    static final class Room {
        final double total, system, used, free;

        Room(double total, double system, double used, double free) {
            this.total = total;
            this.system = system;
            this.used = used;
            this.free = free;
        }
    }

    static Room storage() {
        StatFs data = new StatFs(Environment.getDataDirectory().getPath());
        double mine = data.getTotalBytes(), free = data.getAvailableBytes();
        double chip = Math.max(mine, property("ro.cognova.flash_mib") * MIB);
        return new Room(chip, chip - mine, mine - free, free);
    }

    static Room memory(Context context) {
        Map<String, Double> kernel = meminfo();
        double usable = kernel.getOrDefault("MemTotal", 0.0), free = kernel.getOrDefault("MemAvailable", 0.0);
        // the two halves are counted from the pages themselves; their sum is right where MemTotal is not
        double halves = kernel.getOrDefault("LowTotal", 0.0) + kernel.getOrDefault("HighTotal", 0.0);
        if (halves > 0) usable = Math.min(usable, halves);
        if (usable <= 0) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            context.getSystemService(ActivityManager.class).getMemoryInfo(info);
            usable = info.totalMem;
            free = info.availMem;
        }
        free = Math.min(free, usable);
        double chip = Math.max(usable, property("ro.cognova.ram_mib") * MIB);
        return new Room(chip, chip - usable, usable - free, free);
    }

    private static Map<String, Double> meminfo() {
        Map<String, Double> values = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("[:\\s]+");
                if (parts.length > 1) values.put(parts[0], Double.parseDouble(parts[1]) * 1024);
            }
        } catch (IOException | NumberFormatException e) {
            values.clear();
        }
        return values;
    }

    /** Set at start by system/cognova-facts; 0 when that is not there. */
    private static long property(String name) {
        try {
            Object value = Class.forName("android.os.SystemProperties").getMethod("getLong", String.class, long.class)
                    .invoke(null, name, 0L);
            return (Long) value;
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** Storage is sold in thousands, memory in 1024s; Android counts them the same way. */
    static String storageSize(double bytes) {
        return String.format(Locale.getDefault(), "%.1f GB", bytes / GB);
    }

    static String memorySize(double bytes) {
        return String.format(Locale.getDefault(), "%.1f GB", bytes / GIB);
    }

    static String battery(Context context) {
        Intent now = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (now == null) return "";
        int percent = Math.round(100f * now.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                / Math.max(1, now.getIntExtra(BatteryManager.EXTRA_SCALE, 100)));
        boolean charging = now.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        return context.getString(charging ? R.string.battery_charging : R.string.battery_plain, percent);
    }

    /** The name the chip gives itself. Build.HARDWARE names the family, which here is a different chip. */
    static String processor() {
        String name = Build.HARDWARE;
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/cpuinfo"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("Hardware")) name = line.substring(line.indexOf(':') + 1).trim();
            }
        } catch (IOException e) {
            // the family name stays
        }
        Matcher mediatek = Pattern.compile("(?i)mt\\d{4}").matcher(name);
        return mediatek.find() ? "MediaTek " + mediatek.group().toUpperCase(Locale.ROOT) : name;
    }

    static int encryption(Context context) {
        switch (context.getSystemService(DevicePolicyManager.class).getStorageEncryptionStatus()) {
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE:
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER:
                return R.string.encrypted;
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY:
                return R.string.encrypted_no_password;
            default:
                return R.string.not_encrypted;
        }
    }

    private Facts() {}
}
