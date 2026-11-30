package org.t285.chargelimit;

import android.os.SystemProperties;

import java.io.BufferedReader;
import java.io.FileReader;

/** Shared state. The property is applied to the kernel by /system/etc/init/chargelimit.rc. */
final class ChargeLimit {
    static final String PROP = "persist.sys.charge_limit";        // 0 = off, else %
    static final String PROP_LAST = "persist.sys.charge_limit_pct"; // last chosen %
    static final String SYSFS = "/sys/class/power_supply/battery/batt_charge_limit";
    static final int MIN = 40, MAX = 95, STEP = 5, HYST = 5, DEFAULT = 80;

    private ChargeLimit() {}

    static boolean isOn() { return SystemProperties.getInt(PROP, 0) > 0; }

    static int chosen() {
        int v = SystemProperties.getInt(PROP_LAST, DEFAULT);
        v = Math.max(MIN, Math.min(MAX, v));
        return v - (v % STEP);
    }

    static void apply(boolean on, int pct) {
        SystemProperties.set(PROP_LAST, Integer.toString(pct));
        SystemProperties.set(PROP, on ? Integer.toString(pct) : "0");
    }

    /** Value the kernel currently uses, or -1 if the kernel has no charge limit support. */
    static int kernelValue() {
        try (BufferedReader r = new BufferedReader(new FileReader(SYSFS))) {
            return Integer.parseInt(r.readLine().trim());
        } catch (Exception e) {
            return -1;
        }
    }
}
