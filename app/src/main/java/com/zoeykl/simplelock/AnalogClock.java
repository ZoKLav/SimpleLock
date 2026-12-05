package com.zoeykl.simplelock;

import android.content.SharedPreferences;
import android.graphics.*;
import java.time.ZonedDateTime;
import static com.zoeykl.simplelock.Design.Part.ANALOG;

final class AnalogClock {
    static final String[] COLOR_KEYS={"marks","numerals","hour","minute","second","center"};
    static final String[] COLOR_LABELS={"Tick marks","Numerals","Hour hand","Minute hand","Second hand","Center pin"};
    static final String[] WIDTH_KEYS={"hourWidth","minuteWidth","secondWidth"};
    static final String[] LENGTH_KEYS={"hourLength","minuteLength","secondLength"};
    static final float[] WIDTHS={5,3,1.5f}, LENGTHS={48,69,77};
    private final Design.Look look;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors=new int[COLOR_KEYS.length];
    private final float[] widths=new float[3], lengths=new float[3];
    private final boolean ticks,numbers,seconds;
    AnalogClock(SharedPreferences prefs,Design design) {
        look=design.get(ANALOG);
        for (int i=0;i<colors.length;i++) colors[i]=Design.color(prefs.getString(ANALOG.key(COLOR_KEYS[i]),defaultColor(design,i)));
        for (int i=0;i<3;i++) {
            widths[i]=prefs.getFloat(ANALOG.key(WIDTH_KEYS[i]),WIDTHS[i]);
            lengths[i]=prefs.getFloat(ANALOG.key(LENGTH_KEYS[i]),LENGTHS[i])/100;
        }
        ticks=prefs.getBoolean("ANALOG.ticks",true);
        numbers=prefs.getBoolean("ANALOG.numbers",true);
        seconds=prefs.getBoolean("ANALOG.seconds",true);
        pen.setStrokeCap(Paint.Cap.ROUND);
    }
    static String defaultColor(Design design,int index) {
        return Design.hex(design.get(index>=4?Design.Part.THUMB:Design.Part.CLOCK).fill);
    }
    void draw(Canvas canvas,RectF box,ZonedDateTime time,float density) {
        if (!look.visible || box.isEmpty()) return;
        float radius=Math.min(box.width(),box.height())/2;
        canvas.save();
        canvas.translate(box.centerX(),box.centerY());
        pen.setStyle(Paint.Style.FILL); pen.setColor(look.fill);
        canvas.drawCircle(0,0,radius,pen);
        float rim=Math.min(look.line*density,radius/4);
        if (rim>0) {
            pen.setStyle(Paint.Style.STROKE); pen.setColor(look.edge); pen.setStrokeWidth(rim);
            canvas.drawCircle(0,0,radius-rim/2,pen);
        }
        if (ticks) {
            pen.setColor(colors[0]);
            for (int i=0;i<60;i++) {
                boolean major=i%5==0;
                pen.setStrokeWidth(radius*(major?.026f:.012f));
                float angle=i*6, outer=radius*.89f, inner=radius*(major?.80f:.85f);
                canvas.save(); canvas.rotate(angle);
                canvas.drawLine(0,-inner,0,-outer,pen);
                canvas.restore();
            }
        }
        if (numbers) {
            pen.setStyle(Paint.Style.FILL); pen.setColor(colors[1]); pen.setTextAlign(Paint.Align.CENTER);
            pen.setTextSize(radius*.21f);
            float baseline=-(pen.ascent()+pen.descent())/2;
            for (int n=1;n<=12;n++) {
                double angle=Math.toRadians(n*30);
                canvas.drawText(Integer.toString(n),(float)Math.sin(angle)*radius*.66f,
                    baseline-(float)Math.cos(angle)*radius*.66f,pen);
            }
        }
        float minute=time.getMinute()+time.getSecond()/60f;
        hand(canvas,0,(time.getHour()%12+minute/60)*30,radius,density);
        hand(canvas,1,minute*6,radius,density);
        if (seconds) hand(canvas,2,time.getSecond()*6,radius,density);
        pen.setStyle(Paint.Style.FILL); pen.setColor(colors[5]); canvas.drawCircle(0,0,radius*.043f,pen);
        canvas.restore();
    }
    private void hand(Canvas canvas,int hand,float angle,float radius,float density) {
        canvas.save(); canvas.rotate(angle);
        pen.setStrokeWidth(Math.min(widths[hand]*density,radius/4)); pen.setColor(colors[hand+2]);
        canvas.drawLine(0,radius*.07f,0,-radius*lengths[hand],pen);
        canvas.restore();
    }
}
