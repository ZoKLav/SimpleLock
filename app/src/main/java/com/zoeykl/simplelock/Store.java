package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import java.io.File;

final class Store {
    static final String NAME = "simplelock";
    private static int generation;

    static SharedPreferences of(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static boolean armed(Context c) { return of(c).getBoolean("armed", false); }
    static boolean locked(Context c) {
        return armed(c) && (of(c).getBoolean("locked",false) || bootChanged(c));
    }

    static boolean bootChanged(Context c) {
        int current=bootCount(c);
        int saved=of(c).getInt("boot.count",-1);
        return current>=0 && saved>=0 && current!=saved;
    }

    static SharedPreferences.Editor rememberBoot(Context c,SharedPreferences.Editor edit) {
        return edit.putInt("boot.count",bootCount(c));
    }

    private static int bootCount(Context c) {
        return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
    }
    static int generation() { return generation; }

    // State transitions and worker completions that write preferences run on the main thread.
    static boolean reset(Context c) {
        if (!of(c).edit().clear().commit()) return false;
        generation++;
        File[] files = assetDir(c).listFiles();
        if (files != null) for (File file : files) file.delete();
        return true;
    }

    static File assetDir(Context c) { return new File(c.getFilesDir(), "appearance"); }
    private Store() {}
}
