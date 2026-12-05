package com.zoeykl.simplelock;

import android.app.Notification;
import android.os.Process;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public final class NoticeService extends NotificationListenerService {
    static volatile int count=-1;
    private boolean connected;
    private final Runnable recount=()->{
        if (!connected) return;
        try {
            StatusBarNotification[] all=getActiveNotifications();
            if (all==null) { count=-1; return; }
            int n=0;
            for (StatusBarNotification item:all) {
                if (item!=null && Process.myUserHandle().equals(item.getUser())
                    && !getPackageName().equals(item.getPackageName()) && item.isClearable()
                    && (item.getNotification().flags&Notification.FLAG_GROUP_SUMMARY)==0) n++;
            }
            count=n;
        } catch (RuntimeException e) { count=-1; }
    };
    @Override public void onListenerConnected() { connected=true; recount.run(); }
    @Override public void onNotificationPosted(StatusBarNotification n) { schedule(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { schedule(); }
    private void schedule() { Jobs.main.removeCallbacks(recount); Jobs.main.postDelayed(recount,120); }
    @Override public void onListenerDisconnected() {
        connected=false; count=-1; Jobs.main.removeCallbacks(recount);
    }
    @Override public void onDestroy() { onListenerDisconnected(); super.onDestroy(); }
}
