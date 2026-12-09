package com.zoeykl.simplelock;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;

public final class WatchService extends Service implements DisplayManager.DisplayListener {
    static final String LOCK="com.zoeykl.simplelock.LOCK", BOOT="com.zoeykl.simplelock.BOOT";
    private static final int NOTIFICATION=17;
    static final String CHANNEL="screen_watch";
    private static WatchService instance;
    private WindowManager windows;
    private BarGuard bars,usb;
    private boolean activityVisible;
    private LockFace face;
    private DisplayManager displays;
    private boolean rootPending,dark;
    private final Runnable ensureFace=()->{
        if (Store.locked(this) && !Store.bootChanged(this) && !Store.of(this).getBoolean("boot.lock",false)
            && face==null && !activityVisible
            && getSystemService(PowerManager.class).isInteractive()) release(this,false);
    };
    private long lastRoot=-10000;
    private final BroadcastReceiver screen=new BroadcastReceiver() {
        @Override public void onReceive(Context c,Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) sleep();
            else if (Intent.ACTION_SCREEN_ON.equals(i.getAction()) && dark) wake(true);
        }
    };

    static void start(Context c,String action) {
        c.startForegroundService(new Intent(c,WatchService.class).setAction(action));
    }
    static void checkPower() {
        WatchService watcher=instance;
        if (watcher==null || !Store.armed(watcher)) return;
        boolean interactive=watcher.getSystemService(PowerManager.class).isInteractive();
        if (interactive && watcher.dark) watcher.wake(true);
        else if (!interactive && !watcher.dark) watcher.sleep();
    }
    static void activityVisible(boolean visible) {
        if (instance!=null) { instance.activityVisible=visible; instance.updateBars(); }
    }
    private void updateBars() {
        boolean rootedLock=Store.locked(this) && Store.of(this).getBoolean("root",false);
        bars.setActive(rootedLock && (face!=null || activityVisible) && Store.of(this).getBoolean("rootBars",true));
        usb.setActive(rootedLock && Store.of(this).getBoolean("rootUsb",false));
    }
    static boolean showing() { return instance!=null && instance.face!=null; }

    static boolean release(Context c,boolean reset) {
        if (!Store.locked(c)) return true;
        boolean ok=reset ? Store.reset(c) : Store.rememberBoot(c,Store.of(c).edit())
            .putBoolean("locked",false).remove("boot.lock").commit();
        if (!ok) return false;
        if (instance!=null) {
            instance.removeFace();
            if (reset) instance.stopSelf(); else instance.notice("Ready for the next wake");
        } else if (!reset && Store.armed(c)) {
            // A launcher visit can open the lock activity after Android has stopped its service.
            try { start(c,null); }
            catch (IllegalStateException | SecurityException e) {
                Store.of(c).edit().putBoolean("armed",false).commit();
                android.widget.Toast.makeText(c,"Lock on wake paused · watcher could not restart",
                    android.widget.Toast.LENGTH_LONG).show();
            }
        }
        return true;
    }
    @Override public void onCreate() {
        super.onCreate(); bars=new BarGuard(this,false); usb=new BarGuard(this,true); instance=this;
        if (Store.of(this).getBoolean("root",false) && !Store.locked(this)) usb.recoverUsb();
        NotificationManager nm=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Lock on wake",NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null,null); channel.enableVibration(false); channel.enableLights(false);
        channel.setShowBadge(false); nm.createNotificationChannel(channel);
        startForeground(NOTIFICATION,notification("Watching the main display"));
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF); filter.addAction(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT>=33) registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screen,filter);
        displays=getSystemService(DisplayManager.class); displays.registerDisplayListener(this,Jobs.main);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if (!Store.armed(this)) { stopSelf(); return START_NOT_STICKY; }
        if (!Store.of(this).contains("boot.count")) Store.rememberBoot(this,Store.of(this).edit()).apply();
        boolean awake=getSystemService(PowerManager.class).isInteractive();
        String action=intent==null?null:intent.getAction();
        if (!awake) sleep();
        else if (BOOT.equals(action) || LOCK.equals(action)) wake(true);
        else if (Store.locked(this)) wake(false);
        else notice("Ready for the next wake");
        return START_STICKY;
    }
    private void sleep() {
        if (!Store.armed(this)) return;
        dark=true; lastRoot=-10000; Jobs.main.removeCallbacks(ensureFace);
        if (!Store.locked(this)) Store.of(this).edit().putBoolean("locked",true).commit();
        if (face==null) attach(false);
        if (face!=null) face.awake(false);
        updateBars();
    }
    private void wake(boolean armNow) {
        if (!Store.armed(this)) return;
        dark=false;
        if (armNow && !Store.locked(this)) Store.of(this).edit().putBoolean("locked",true).commit();
        if (Store.locked(this)) {
            if (face==null) attach(true);
            if (face!=null) face.awake(true);
            updateBars();
        }
    }
    private void attach(boolean awake) { attach(awake,false); }
    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (face==null || !Store.locked(this)) return;
        boolean pin=face.pinVisible(); removeFace(false);
        boolean on=getSystemService(PowerManager.class).isInteractive();
        attach(on,on && pin);
        if (face!=null) face.awake(on);
        updateBars();
    }
    private void attach(boolean awake,boolean showPin) {
        if (Settings.canDrawOverlays(this)) {
            try {
                Display display=displays.getDisplay(Display.DEFAULT_DISPLAY);
                if (display!=null) {
                    Context ui=createDisplayContext(display);
                    if (Build.VERSION.SDK_INT>=30) ui=ui.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
                    windows=ui.getSystemService(WindowManager.class);
                    Context themed=new ContextThemeWrapper(ui,R.style.FaceTheme);
                    LockFace view=new LockFace(themed,false,showPin,reset->{
                        if (!release(this,reset) && face!=null) face.fresh();
                    });
                    WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_FULLSCREEN|
                        WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
                        PixelFormat.OPAQUE);
                    lp.gravity=Gravity.TOP|Gravity.START; lp.setTitle("SimpleLock");
                    lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                    if (Build.VERSION.SDK_INT>=30) lp.setFitInsetsTypes(0);
                    view.setSystemUiVisibility(Windows.IMMERSIVE);
                    windows.addView(view,lp); face=view; updateBars();
                    notice("Slide to unlock"); return;
                }
            } catch (RuntimeException ignored) { removeFace(); }
        }
        if (!awake) return;
        notice("Tap to open the lock screen");
        Jobs.main.removeCallbacks(ensureFace);
        Jobs.main.postDelayed(ensureFace,12000);
        if (Store.of(this).getBoolean("root",false) && !rootPending && SystemClock.elapsedRealtime()-lastRoot>=2500) {
            rootPending=true; lastRoot=SystemClock.elapsedRealtime();
            Jobs.shell.execute(()->{
                boolean ok=Store.locked(this) && RootAccess.presentLock();
                Jobs.main.post(()->{
                    rootPending=false;
                    if (!ok && instance==this && Store.locked(this)) notice("Root launch unavailable · tap to open");
                });
            });
        }
    }
    private void removeFace() { removeFace(true); }
    private void removeFace(boolean update) {
        LockFace old=face; face=null; if (update) updateBars();
        if (old!=null && windows!=null) try { windows.removeViewImmediate(old); } catch (RuntimeException ignored) { }
        windows=null;
    }
    @Override public void onDisplayChanged(int id) {
        if (id!=Display.DEFAULT_DISPLAY || !Store.armed(this)) return;
        Display d=displays.getDisplay(id); if (d==null) return;
        int state=d.getState();
        if (state==Display.STATE_OFF || state==Display.STATE_DOZE || state==Display.STATE_DOZE_SUSPEND) {
            if (!dark) sleep();
        } else if (state==Display.STATE_ON && dark && getSystemService(PowerManager.class).isInteractive()) wake(true);
    }
    @Override public void onDisplayRemoved(int id) { if (id==Display.DEFAULT_DISPLAY) removeFace(); }
    @Override public void onDisplayAdded(int id) {
        if (id==Display.DEFAULT_DISPLAY && Store.locked(this)) attach(getSystemService(PowerManager.class).isInteractive());
    }
    private Notification notification(String text) {
        Intent i=Store.locked(this)?new Intent(this,WakeActivity.class):new Intent(this,HomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi=PendingIntent.getActivity(this,Store.locked(this)?2:1,i,
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_service)
            .setContentTitle("SimpleLock").setContentText(text).setContentIntent(pi).setOngoing(true)
            .setOnlyAlertOnce(true).setDefaults(0).setVisibility(Notification.VISIBILITY_SECRET).build();
    }
    private void notice(String text) { getSystemService(NotificationManager.class).notify(NOTIFICATION,notification(text)); }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        Jobs.main.removeCallbacks(ensureFace);
        unregisterReceiver(screen); displays.unregisterDisplayListener(this);
        activityVisible=false; removeFace(); bars.setActive(false); usb.setActive(false);
        if (instance==this) instance=null;
        stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy();
    }
}
