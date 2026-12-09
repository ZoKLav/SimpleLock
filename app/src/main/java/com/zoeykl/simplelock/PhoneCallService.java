package com.zoeykl.simplelock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.telecom.Call;
import android.telecom.InCallService;
import java.util.ArrayList;
import java.util.List;

public final class PhoneCallService extends InCallService {
    private static final int NOTICE=508;
    private static PhoneCallService instance;
    private final List<Call> tracked=new ArrayList<>();
    private final Call.Callback callback=new Call.Callback() {
        @Override public void onStateChanged(Call call,int state) { updateNotice(); }
        @Override public void onDetailsChanged(Call call,Call.Details details) { updateNotice(); }
    };

    static Call current() {
        if (instance==null) return null;
        Call candidate=null;
        for (Call call:instance.tracked) {
            int state=call.getState();
            if (state==Call.STATE_RINGING) return call;
            if (state==Call.STATE_ACTIVE) candidate=call;
            else if (candidate==null && state!=Call.STATE_DISCONNECTED && state!=Call.STATE_DISCONNECTING) candidate=call;
        }
        return candidate;
    }

    @Override public void onCallAdded(Call call) {
        instance=this;
        tracked.add(call);
        call.registerCallback(callback);
        updateNotice();
    }

    @Override public void onCallRemoved(Call call) {
        call.unregisterCallback(callback);
        tracked.remove(call);
        updateNotice();
    }

    private void updateNotice() {
        NotificationManager manager=getSystemService(NotificationManager.class);
        Call call=current();
        if (call==null) { manager.cancel(NOTICE); return; }
        boolean ringing=call.getState()==Call.STATE_RINGING;
        String channel=ringing?"incoming_phone":"active_phone";
        manager.createNotificationChannel(new NotificationChannel(channel,ringing?"Incoming calls":"Active calls",
            ringing?NotificationManager.IMPORTANCE_HIGH:NotificationManager.IMPORTANCE_LOW));
        PendingIntent screen=PendingIntent.getActivity(this,0,new Intent(this,PhoneActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder notification=new Notification.Builder(this,channel)
            .setSmallIcon(R.drawable.ic_app).setCategory(Notification.CATEGORY_CALL)
            .setContentTitle(ringing?"Incoming call":"Call in progress")
            .setContentText("Tap for call controls").setContentIntent(screen)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true);
        if (ringing && !Store.locked(this)) notification.setFullScreenIntent(screen,true);
        manager.notify(NOTICE,notification.build());
    }

    @Override public void onDestroy() {
        for (Call call:tracked) call.unregisterCallback(callback);
        tracked.clear();
        if (instance==this) instance=null;
        getSystemService(NotificationManager.class).cancel(NOTICE);
        super.onDestroy();
    }
}
