package com.zoeykl.simplelock;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.os.SystemClock;
import android.provider.Telephony;

final class FaceData {
    private final Context c;
    private final Runnable redraw;
    private final boolean showSms,showWeather;
    private final String coords;
    private final int generation;
    int sms=-1;
    Weather.Reading weather;
    String weatherState;
    private boolean open,observing,smsBusy,weatherBusy;
    private long lastSms=-60000,lastWeather=-300000;
    private final ContentObserver observer=new ContentObserver(Jobs.main) {
        @Override public void onChange(boolean self) { lastSms=-60000; if (open) update(); }
    };
    FaceData(Context c,Design design,Runnable redraw) {
        this.c=c.getApplicationContext(); this.redraw=redraw; generation=Store.generation();
        showSms=!design.glass && design.get(Design.Part.SMS).visible;
        showWeather=design.glass?Store.of(c).getBoolean(GlassOptions.WEATHER_VISIBLE,false):
            design.get(Design.Part.WEATHER).visible || design.get(Design.Part.WEATHER_ICON).visible;
        coords=Store.of(c).getString("coords",""); weather=Weather.cached(c,coords);
        weatherState=coords.isEmpty() ? "Weather location unset" : "Updating weather";
    }
    void start() {
        open=true;
        if (showSms && !observing && smsPermission()) {
            try { c.getContentResolver().registerContentObserver(Telephony.Sms.CONTENT_URI,true,observer); observing=true; }
            catch (RuntimeException ignored) { }
        }
        update();
    }
    void stop() {
        open=false;
        if (observing) { c.getContentResolver().unregisterContentObserver(observer); observing=false; }
    }
    private boolean smsPermission() {
        return c.checkSelfPermission(Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED;
    }
    void update() {
        if (!open || generation!=Store.generation()) return;
        long now=SystemClock.elapsedRealtime();
        if (showSms && !smsBusy && now-lastSms>=30000) {
            lastSms=now; smsBusy=true;
            Jobs.data.execute(()->{
                int n=readSms(); Jobs.main.post(()->{
                    smsBusy=false; if (open && generation==Store.generation()) { sms=n; redraw.run(); }
                });
            });
        }
        if (showWeather && !coords.isEmpty() && !weatherBusy && now-lastWeather>=180000
            && (weather==null || System.currentTimeMillis()-Store.of(c).getLong("weather.fetch",0)>=Weather.FRESH)) {
            lastWeather=now; weatherBusy=true;
            Jobs.data.execute(()->{
                Weather.Reading result=null;
                try { result=Weather.fetch(coords); } catch (Exception ignored) { }
                Weather.Reading reading=result;
                Jobs.main.post(()->{
                    weatherBusy=false;
                    if (generation!=Store.generation() || !coords.equals(Store.of(c).getString("coords",""))) return;
                    if (reading!=null) { weather=reading; Weather.cache(c,coords,reading); }
                    else weatherState="Weather offline";
                    if (open) redraw.run();
                });
            });
        }
    }
    private int readSms() {
        if (smsPermission()) {
            try (Cursor cursor=c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,
                new String[]{Telephony.Sms._ID},Telephony.Sms.READ+"=0",null,null)) {
                if (cursor!=null) return cursor.getCount();
            } catch (RuntimeException ignored) { }
        }
        return Store.of(c).getBoolean("root",false) && Store.of(c).getBoolean("rootSms",false)
            ? RootAccess.unreadSms() : -1;
    }
}
