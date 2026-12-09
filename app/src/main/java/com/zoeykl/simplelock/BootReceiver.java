package com.zoeykl.simplelock;

import android.content.*;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent) {
        String action=intent.getAction();
        boolean reboot=Intent.ACTION_BOOT_COMPLETED.equals(action);
        boolean updated=Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
        if (!Store.armed(c) || (!reboot && !updated)) return;
        if (reboot) Store.of(c).edit().putBoolean("locked",true).putBoolean("boot.lock",true).commit();

        // An update restarts the watcher without treating an awake, unlocked phone as a new lock.
        try { WatchService.start(c,reboot?WatchService.BOOT:null); }
        catch (IllegalStateException | SecurityException ignored) { /* A visible settings launch retries the watcher. */ }
    }
}
