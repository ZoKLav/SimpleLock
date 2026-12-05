package com.zoeykl.simplelock;

import android.content.Intent;
import android.os.BatteryManager;

final class PowerReading {
    static final PowerReading UNAVAILABLE=new PowerReading(-1,false,false,false);
    static final PowerReading SAMPLE=new PowerReading(67,true,true,false);
    final int percent;
    final boolean plugged,charging,full;

    PowerReading(int percent,boolean plugged,boolean charging,boolean full) {
        this.percent=percent; this.plugged=plugged; this.charging=charging; this.full=full;
    }
    static PowerReading from(Intent intent) {
        if (intent==null) return UNAVAILABLE;
        int level=intent.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
        int scale=intent.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        int state=intent.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
        return of(level,scale,intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0,
            state==BatteryManager.BATTERY_STATUS_CHARGING,state==BatteryManager.BATTERY_STATUS_FULL);
    }
    static PowerReading of(int level,int scale,boolean plugged,boolean charging,boolean full) {
        if (level<0 || scale<=0) return UNAVAILABLE;
        int percent=(int)Math.round(Math.max(0,Math.min(100,level*100d/scale)));
        return new PowerReading(percent,plugged,charging,full);
    }
    String status() {
        if (full) return "Full";
        if (charging) return "Charging";
        return plugged?"Plugged in":"On battery";
    }
}
