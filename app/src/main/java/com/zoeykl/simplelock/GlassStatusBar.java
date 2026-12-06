package com.zoeykl.simplelock;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import com.zoeykl.simplelock.GlassOptions.Tone;
import static com.zoeykl.simplelock.GlassOptions.Metric.HEADER_TRANSPARENCY;
import static com.zoeykl.simplelock.GlassOptions.Metric.STATUS_HEIGHT;

final class GlassStatusBar {
    private final GlassOptions options;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path symbol=new Path();
    private final RectF left=new RectF(),right=new RectF();
    private final int ink,surfaceAlpha;
    private float density,bottom;
    private Shader surface;

    GlassStatusBar(GlassOptions options) {
        this.options=options;
        ink=options.color(Tone.STATUS_TEXT);
        surfaceAlpha=Math.round(255*(1-options.fraction(HEADER_TRANSPARENCY)));
        paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        paint.setTextSize(11);
    }

    float layout(RectF safe,Rect cutout,int waterfallTop,float d) {
        if (!options.statusVisible || safe.isEmpty()) {
            bottom=0;
            left.setEmpty();
            right.setEmpty();
            return safe.top;
        }
        density=d;
        float height=Math.min(options.number(STATUS_HEIGHT)*d,safe.height()*.18f);
        float top=Math.min(waterfallTop,safe.top);
        float inset=Math.min(9*d,safe.width()*.06f);
        bottom=Math.max(safe.top,top+height);
        lanes(safe,top,inset);
        avoidCutout(left,cutout,inset);
        avoidCutout(right,cutout,inset);
        float minLane=Math.min(52*d,safe.width()*.38f);
        if (left.width()<minLane || right.width()<minLane) {
            // A wide notch can leave too little space for the readouts on either side.
            bottom=safe.top+height;
            lanes(safe,safe.top,inset);
        }
        if (surfaceAlpha>0) {
            int[] colors=options.ramp(Tone.STATUS_SURFACE,0xBE344A5D,0xBB182737,0xD006101D);
            for (int i=0;i<colors.length;i++) colors[i]=GlassOptions.opacity(colors[i],surfaceAlpha);
            surface=new LinearGradient(0,0,0,bottom,colors,null,Shader.TileMode.CLAMP);
        }
        return bottom;
    }

    private void lanes(RectF safe,float top,float inset) {
        left.set(safe.left+inset,top,safe.centerX()-inset,bottom);
        right.set(safe.centerX()+inset,top,safe.right-inset,bottom);
    }

    private static void avoidCutout(RectF lane,Rect cutout,float inset) {
        if (cutout.isEmpty() || !lane.intersects(cutout.left-inset,cutout.top,cutout.right+inset,cutout.bottom)) return;
        float before=cutout.left-inset-lane.left;
        float after=lane.right-cutout.right-inset;
        if (before>=after) lane.right=cutout.left-inset;
        else lane.left=cutout.right+inset;
    }

    private float scale(RectF lane) {
        return Math.min(density,Math.min(lane.width()/52f,lane.height()/16f));
    }

    boolean showsBattery() {
        return Color.alpha(ink)>0 && scale(right)>=.4f;
    }

    void draw(Canvas canvas,int width,int unread,PowerReading power) {
        if (bottom<=0) return;
        paint.setStyle(Paint.Style.FILL);
        if (surface!=null) {
            paint.setColor(Color.WHITE);
            paint.setShader(surface);
            canvas.drawRect(0,0,width,bottom,paint);
            paint.setShader(null);
            paint.setColor(GlassOptions.opacity(options.shade(Tone.STATUS_SURFACE,0x426B879D),surfaceAlpha));
            canvas.drawRect(0,bottom-Math.min(bottom,density),width,bottom,paint);
        }
        paint.setColor(ink);
        if (unread>0 && scale(left)>=.4f) notice(canvas,unread);
        if (power!=null && showsBattery()) battery(canvas,power);
    }

    private void notice(Canvas canvas,int count) {
        float unit=scale(left);
        int saved=canvas.save();
        canvas.translate(left.left,left.centerY());
        canvas.scale(unit,unit);
        symbol.reset();
        symbol.moveTo(1,3);
        symbol.cubicTo(3,1,2,.1f,3,-3);
        symbol.cubicTo(4,-7,11,-7,12,-3);
        symbol.cubicTo(13,.1f,12,1,14,3);
        symbol.close();
        canvas.drawPath(symbol,paint);
        canvas.drawCircle(7.5f,4.7f,1.1f,paint);
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(count>99?"99+":Integer.toString(count),19,baseline(),paint);
        canvas.restoreToCount(saved);
    }

    private void battery(Canvas canvas,PowerReading power) {
        float unit=scale(right);
        int saved=canvas.save();
        canvas.translate(right.right-20*unit,right.centerY());
        canvas.scale(unit,unit);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f);
        canvas.drawRoundRect(.6f,-4.8f,17.2f,4.8f,2.4f,2.4f,paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(18.4f,-2.2f,20,2.2f,.7f,.7f,paint);
        if (power.charging) {
            symbol.reset();
            symbol.moveTo(10,-4);
            symbol.lineTo(5.6f,.6f);
            symbol.lineTo(8.6f,.6f);
            symbol.lineTo(8,4);
            symbol.lineTo(12.4f,-.7f);
            symbol.lineTo(9.4f,-.7f);
            symbol.close();
            canvas.drawPath(symbol,paint);
        } else if (power.percent>0) {
            float filled=13.2f*power.percent/100f;
            canvas.drawRoundRect(2.3f,-3.1f,2.3f+filled,3.1f,1,1,paint);
        }
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(power.percent+"%",-4,baseline(),paint);
        canvas.restoreToCount(saved);
    }

    private float baseline() {
        return -(paint.ascent()+paint.descent())/2;
    }
}
