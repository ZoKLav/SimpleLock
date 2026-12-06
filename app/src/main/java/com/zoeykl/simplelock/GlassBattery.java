package com.zoeykl.simplelock;

import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import com.zoeykl.simplelock.GlassOptions.Tone;

final class GlassBattery {
    private static final float WIDTH=276,HEIGHT=199;
    private static final int SECTIONS=10, POINTS_PER_SECTION=10;
    private static final Typeface LABEL=Typeface.create("sans-serif-medium",Typeface.NORMAL);

    private final GlassOptions options;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reflectionMask=new Paint();
    private final RectF body=new RectF(9,12,252,148), cell=new RectF(31,28,230,132);
    private final Path outline=new Path(), highlight=new Path();

    GlassBattery(GlassOptions options) {
        this.options=options;
        reflectionMask.setShader(new LinearGradient(0,148,0,173,0x69FFFFFF,0x00FFFFFF,Shader.TileMode.CLAMP));
        reflectionMask.setBlendMode(BlendMode.DST_IN);
    }

    void draw(Canvas canvas,RectF bounds,PowerReading battery) {
        if (battery.percent<0 || bounds.isEmpty()) return;
        float unit=Math.min(bounds.width()/WIDTH,bounds.height()/HEIGHT);
        if (unit<.3f) return;
        int saved=canvas.save();
        canvas.translate(bounds.centerX()-WIDTH*unit/2,bounds.centerY()-HEIGHT*unit/2);
        canvas.scale(unit,unit);

        if (battery.charging && battery.percent>0) {
            float glow=cell.left+cell.width()*battery.percent/200f;
            use(new RadialGradient(glow,78,110,
                options.ramp(battery.percent<=15?Tone.LOW:Tone.FILLED,0x6E54EB9E,0x34268866,0x00268866),null,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,WIDTH,168,paint);
        }
        use(new RadialGradient(body.centerX(),147,118,
            new int[]{0xB400080D,0x57020B13,0x00020B13},null,Shader.TileMode.CLAMP));
        canvas.drawOval(0,137,WIDTH,168,paint);

        int layer=canvas.saveLayer(4,148,WIDTH,173,null);
        int mirror=canvas.save();
        canvas.clipRect(4,148,WIDTH,173);
        canvas.translate(0,2*body.bottom);
        canvas.scale(1,-1);
        drawCell(canvas,battery.percent);
        canvas.restoreToCount(mirror);
        canvas.drawRect(4,148,WIDTH,173,reflectionMask);
        canvas.restoreToCount(layer);

        drawCell(canvas,battery.percent);
        tint(options.color(Tone.POWER_TEXT));
        paint.setTypeface(LABEL);
        paint.setTextSize(15);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setShadowLayer(3,0,1.5f,0xDE020B16);
        canvas.drawText(battery.percent+"%  ·  "+battery.status(),WIDTH/2,191,paint);
        paint.clearShadowLayer();
        canvas.restoreToCount(saved);
    }

    private void drawCell(Canvas canvas,int percent) {
        gradient(53,107,options.ramp(Tone.SHELL,0xFF273844,0xFFE1EFF3,0xFF89A6B0,0xFF142530,0xFF597282),
            new float[]{0,.19f,.43f,.71f,1});
        canvas.drawRoundRect(240,53,273,107,9,9,paint);
        tint(options.shade(Tone.SHELL,0xA6EEFCFF));
        canvas.drawRoundRect(249,58,271,60,1,1,paint);
        tint(options.shade(Tone.SHELL,0xAE182A36));
        canvas.drawRoundRect(264,61,271,99,4,4,paint);

        gradient(12,148,options.ramp(Tone.SHELL,
            0xFFF4FFFF,0xFF718A99,0xFFB7CDD3,0xFF253A49,0xFF0B1722,0xFF849DA7,0xFF151F2A),
            new float[]{0,.10f,.22f,.47f,.77f,.92f,1});
        canvas.drawRoundRect(body,24,24,paint);
        tint(options.shade(Tone.SHELL,0xFF0B1D26));
        canvas.drawRoundRect(17,20,244,140,21,21,paint);

        outline.reset();
        outline.addRoundRect(cell,17,17,Path.Direction.CW);
        int inner=canvas.save();
        canvas.clipPath(outline);
        gradient(28,132,options.ramp(Tone.UNLIT,0xFF112832,0xFF090F18,0xFF0B1821,0xFF213741),null);
        canvas.drawRect(cell,paint);

        gradient(28,132,options.ramp(Tone.UNLIT,0xFF37505C,0xFF223541,0xFF10212D,0xFF29414B),
            new float[]{0,.30f,.68f,1});
        fillSections(canvas,100);
        if (percent>0) {
            int[] active=percent<=15
                ?options.ramp(Tone.LOW,0xFFFFE4AF,0xFFEAA254,0xFFAD552A,0xFFFFCB80)
                :options.ramp(Tone.FILLED,0xFFD1FFC0,0xFF53EF86,0xFF1A9651,0xFF84F9A5);
            gradient(28,132,active,new float[]{0,.26f,.65f,1});
            fillSections(canvas,percent);
        }

        highlight.reset();
        highlight.moveTo(cell.left,cell.top);
        highlight.lineTo(cell.right,cell.top);
        highlight.lineTo(cell.right,cell.top+37);
        highlight.cubicTo(169,cell.top+24,111,cell.top+62,cell.left,cell.top+47);
        highlight.close();
        gradient(28,84,new int[]{0x80FFFFFF,0x2DFFFFFF,0x00FFFFFF},
            new float[]{0,.44f,1});
        canvas.drawPath(highlight,paint);
        use(new LinearGradient(cell.left,0,cell.right,0,
            options.ramp(Tone.SHELL,0x8BC9EEF0,0x00C9EEF0,0x00C9EEF0,0x89C9EEF0),
            new float[]{0,.09f,.92f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(cell,paint);
        canvas.restoreToCount(inner);

        tint(options.shade(Tone.SHELL,0x84E8FAFD));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        canvas.drawRoundRect(cell,17,17,paint);
        tint(options.shade(Tone.SHELL,0xA8F1FCFE));
        canvas.drawRoundRect(38,17,222,19,1,1,paint);
        tint(options.shade(Tone.SHELL,0x73B7D6DD));
        canvas.drawRoundRect(39,141,221,143,1,1,paint);
        collar(canvas,19);
        collar(canvas,242);
    }

    private void fillSections(Canvas canvas,int percent) {
        float gap=1.8f;
        float width=(cell.width()-(SECTIONS-1)*gap)/SECTIONS;
        for (int section=0;section*POINTS_PER_SECTION<percent;section++) {
            int points=Math.min(POINTS_PER_SECTION,percent-section*POINTS_PER_SECTION);
            float left=cell.left+section*(width+gap);
            float right=left+width*points/POINTS_PER_SECTION;
            canvas.drawRect(left,cell.top,right,cell.bottom,paint);
        }
    }

    private void collar(Canvas canvas,float x) {
        use(new LinearGradient(x-6,0,x+6,0,
            options.ramp(Tone.SHELL,0x5E1B3645,0xD9E7F8FB,0x71688B9C,0xA4294252),
            new float[]{0,.34f,.58f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(x-6,23,x+6,137,6,6,paint);
    }

    private void gradient(float top,float bottom,int[] colors,float[] stops) {
        use(new LinearGradient(0,top,0,bottom,colors,stops,Shader.TileMode.CLAMP));
    }

    private void use(Shader shader) {
        tint(Color.WHITE);
        paint.setShader(shader);
    }

    private void tint(int color) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }
}
