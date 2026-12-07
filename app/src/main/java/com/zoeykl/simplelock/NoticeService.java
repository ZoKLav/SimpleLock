package com.zoeykl.simplelock;

import android.app.Notification;
import android.os.Process;
import android.telecom.TelecomManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public final class NoticeService extends NotificationListenerService {
    static volatile int count=-1;
    private static NoticeService listener;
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
    static String ringingCaller(TelecomManager telecom) {
        NoticeService service=listener;
        if (service==null || !service.connected) return null;
        try {
            String dialer=telecom.getDefaultDialerPackage();
            if (dialer==null) return null;
            StatusBarNotification[] notifications=service.getActiveNotifications();
            if (notifications==null) return null;
            StatusBarNotification newest=null;
            for (StatusBarNotification item:notifications) {
                if (item==null || !dialer.equals(item.getPackageName()) || !Process.myUserHandle().equals(item.getUser())) continue;
                Notification call=item.getNotification();
                if (!Notification.CATEGORY_CALL.equals(call.category) || call.fullScreenIntent==null) continue;
                if (newest==null || item.getPostTime()>newest.getPostTime()) newest=item;
            }
            if (newest==null) return null;
            CharSequence title=newest.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
            if (title==null) return null;
            String label=title.toString().replace('\n',' ').replace('\r',' ').trim();
            return label.isEmpty()?null:label.substring(0,Math.min(label.length(),96));
        } catch (RuntimeException ignored) { return null; }
    }

    @Override public void onListenerConnected() { listener=this; connected=true; recount.run(); }
    @Override public void onNotificationPosted(StatusBarNotification n) { schedule(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { schedule(); }
    private void schedule() { Jobs.main.removeCallbacks(recount); Jobs.main.postDelayed(recount,120); }
    @Override public void onListenerDisconnected() {
        if (listener==this) listener=null;
        connected=false; count=-1; Jobs.main.removeCallbacks(recount);
    }
    @Override public void onDestroy() { onListenerDisconnected(); super.onDestroy(); }
}
