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
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zoeykl.simplelock.GlassOptions.Tone;

final class GlassFlipClock {
    private static final Pattern GLYPHS=Pattern.compile("\\p{Nd}|\\P{Nd}+");
    private static final int FLIP_MILLIS=420;

    private final GlassOptions options;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF tile=new RectF();
    private final Path outline=new Path();
    private final Rect glyphBounds=new Rect();
    private String value;
    private String[] glyphs=new String[0],previous;
    private long started;
    private Shader surface;
    private float surfaceHeight;

    GlassFlipClock(GlassOptions options,Typeface clockFont) {
        this.options=options;
        paint.setTypeface(Typeface.create(clockFont,Typeface.BOLD));
    }

    void reset() {
        value=null;
        previous=null;
    }

    boolean draw(Canvas canvas,String time,float x,float y,float height,float maxWidth,long now) {
        if (time.isEmpty() || height<2 || maxWidth<2) return false;
        if (!time.equals(value)) {
            previous=value==null?null:glyphs;
            Matcher matcher=GLYPHS.matcher(time);
            ArrayList<String> next=new ArrayList<>();
            while (matcher.find()) next.add(matcher.group());
            glyphs=next.toArray(new String[0]);
            value=time;
            started=now;
        }
        if (now==0 || now-started>=FLIP_MILLIS) previous=null;
        float fraction=previous==null?1:(now-started)/(float)FLIP_MILLIS;
        if (height!=surfaceHeight) {
            surfaceHeight=height;
            surface=new LinearGradient(0,-height/2,0,height/2,options.ramp(Tone.FLIP_CARD,
                0xFF526674,0xFF2B3E4C,0xFF243746,0xFF12222F,0xFF344652),
                new float[]{0,.14f,.49f,.51f,1},Shader.TileMode.CLAMP);
        }

        float cardWidth=height*.72f,gap=height*.055f;
        paint.setTextSize(height*.57f);
        float width=gap*(glyphs.length-1);
        for (String glyph:glyphs) width+=digit(glyph)?cardWidth:paint.measureText(glyph);
        if (width<=0) return false;
        int saved=canvas.save();
        canvas.translate(x,y);
        float scale=Math.min(1,maxWidth/width);
        canvas.scale(scale,scale);
        float left=-width/2;
        for (int i=0;i<glyphs.length;i++) {
            String glyph=glyphs[i];
            paint.setTextSize(height*.57f);
            if (digit(glyph)) {
                int oldIndex=previous==null?-1:i+previous.length-glyphs.length;
                String old=oldIndex<0?glyph:previous[oldIndex];
                tile.set(left,-height/2,left+cardWidth,height/2);
                card(canvas,glyph,old,fraction);
                left+=cardWidth+gap;
            } else {
                float advance=paint.measureText(glyph);
                text(canvas,glyph,left+advance/2);
                left+=advance+gap;
            }
        }
        canvas.restoreToCount(saved);
        return previous!=null;
    }

    private static boolean digit(String glyph) { return Character.isDigit(glyph.codePointAt(0)); }

    private void card(Canvas canvas,String glyph,String old,float fraction) {
        float corner=tile.height()*.095f;
        float line=Math.max(.6f,tile.height()*.018f);
        paint.setTextSize(tile.height()*.88f);
        float width=paint.measureText(glyph),limit=tile.width()*.82f;
        if (width>limit) paint.setTextSize(paint.getTextSize()*limit/width);
        outline.reset();
        outline.addRoundRect(tile,corner,corner,Path.Direction.CW);
        int saved=canvas.save();
        canvas.clipPath(outline);
        if (fraction>=1 || old.equals(glyph) || !digit(old)) {
            face(canvas,glyph);
        } else {
            half(canvas,glyph,true,1,0);
            half(canvas,old,false,1,0);
            boolean upper=fraction<.5f;
            float fold=(float)Math.abs(Math.cos(Math.PI*fraction));
            half(canvas,upper?old:glyph,upper,fold,Math.round(86*(1-fold)));
        }
        tint(0xDD090E14);
        canvas.drawRect(tile.left,-line*.5f,tile.right,line*.5f,paint);
        canvas.restoreToCount(saved);
        tint(options.color(Tone.FLIP_EDGE));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(line);
        canvas.drawRoundRect(tile,corner,corner,paint);
    }

    private void half(Canvas canvas,String glyph,boolean upper,float scale,int shade) {
        if (scale<.01f) return;
        int saved=canvas.save();
        canvas.scale(1,scale);
        canvas.clipRect(tile.left,upper?tile.top:0,tile.right,upper?0:tile.bottom);
        face(canvas,glyph);
        if (shade>0) {
            tint(shade<<24);
            canvas.drawRect(tile,paint);
        }
        canvas.restoreToCount(saved);
    }

    private void face(Canvas canvas,String glyph) {
        tint(Color.WHITE);
        paint.setShader(surface);
        canvas.drawRect(tile,paint);
        text(canvas,glyph,tile.centerX());
    }

    private void text(Canvas canvas,String glyph,float center) {
        tint(options.color(Tone.CLOCK));
        paint.getTextBounds(glyph,0,glyph.length(),glyphBounds);
        canvas.drawText(glyph,center-glyphBounds.exactCenterX(),-glyphBounds.exactCenterY(),paint);
    }

    private void tint(int color) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }
}
