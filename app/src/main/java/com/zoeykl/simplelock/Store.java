package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;

final class Store {
    static final String NAME = "simplelock";
    private static int generation;

    static SharedPreferences of(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static boolean armed(Context c) { return of(c).getBoolean("armed", false); }
    static boolean locked(Context c) { return armed(c) && of(c).getBoolean("locked", false); }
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
