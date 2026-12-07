package com.zoeykl.simplelock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import com.zoeykl.simplelock.GlassOptions.Tone;
import static com.zoeykl.simplelock.GlassOptions.Metric.*;

final class GlassStyle {
    static final String ENABLED="glass.enabled";
    // Legacy ZIPs may still carry the old battery preference.
    static final String BATTERY_MODE="glass.battery";
    static final String ALWAYS="Always", PLUGGED="When plugged in", HIDDEN="Hidden";

    private static final Typeface TEXT=Typeface.create("sans-serif",Typeface.NORMAL);
    private static final int FRAME_MILLIS=32, SHIMMER_MILLIS=1500, SHIMMER_PERIOD=3800;

    private final GlassWallpaper wallpaper=new GlassWallpaper();
    private final GlassOptions options;
    private final GlassBattery battery;
    private final GlassWeather weatherArt=new GlassWeather();
    private final GlassStatusBar statusBar;
    private final Typeface clockFont;
    private final GlassFlipClock flipClock;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path mask=new Path(),highlight=new Path();
    private final RectF edge=new RectF(),header=new RectF(),footer=new RectF();
    private final Rect inkBounds=new Rect();
    private final Matrix shimmerMatrix=new Matrix();
    private final LinearGradient shimmer;
    private final int labelColor,shimmerBase;
    private float clockSafeTop;
    private long shimmerSince;

    GlassStyle(GlassOptions options) {
        this.options=options;
        this.battery=new GlassBattery(options);
        this.statusBar=new GlassStatusBar(options);
        this.clockFont=Typeface.create(options.clockFamily,Typeface.NORMAL);
        this.flipClock=options.flipClock?new GlassFlipClock(options.ramp(Tone.FLIP_CARD,
            0xFF526674,0xFF2B3E4C,0xFF243746,0xFF12222F,0xFF344652),
            options.color(Tone.FLIP_EDGE),options.color(Tone.CLOCK)):null;
        this.labelColor=options.color(Tone.SLIDE_LABEL);
        int alpha=Color.alpha(labelColor);
        this.shimmerBase=Color.argb(alpha,(int)(Color.red(labelColor)*.64f),
            (int)(Color.green(labelColor)*.64f),(int)(Color.blue(labelColor)*.64f));
        this.shimmer=options.sliderShimmer && alpha>0?new LinearGradient(-1,0,1,0,
            new int[]{shimmerBase,labelColor,Color.argb(alpha,255,255,255),labelColor,shimmerBase},
            new float[]{0,.32f,.5f,.68f,1},Shader.TileMode.CLAMP):null;
    }

    void resetMotion() {
        shimmerSince=0;
        if (flipClock!=null) flipClock.reset();
    }

    float layoutStatus(RectF safe,Rect cutout,int waterfallTop,float density) {
        return statusBar.layout(safe,cutout,waterfallTop,density);
    }

    boolean showsStatus() { return options.statusVisible; }

    void status(Canvas canvas,int width,int unread,PowerReading power) {
        statusBar.draw(canvas,width,unread,showsPower(power)?power:null);
    }

    void layoutFace(RectF available,int width,float d) {
        float maxHeight=available.height()*.46f;
        float headerHeight=Math.min(options.number(HEADER_HEIGHT)*d,maxHeight);
        float footerHeight=Math.min(options.number(FOOTER_HEIGHT)*d,maxHeight);
        clockSafeTop=available.top;
        header.set(0,options.statusVisible?available.top:0,width,available.top+headerHeight);
        footer.set(0,available.bottom-footerHeight,width,available.bottom);
    }

    float headerBottom() { return header.bottom; }
    float footerTop() { return footer.top; }

    RectF track(RectF available,float d) {
        float width=Math.min(406*d,available.width()*options.fraction(CHANNEL_WIDTH));
        float height=Math.min(options.number(CHANNEL_HEIGHT)*d,footer.height()*.88f);
        float room=footer.height()-height;
        float pad=Math.min(3*d,room*.25f);
        float y=footer.top+pad+(room-2*pad)*options.fraction(CHANNEL_Y);
        return centered(footer.centerX(),y,width,height);
    }

    RectF thumb(RectF inner) {
        float height=Math.min(inner.height()*options.fraction(HANDLE_SIZE),inner.width()*.28f);
        float width=options.roundHandle?height:Math.min(height*1.30f,inner.width()*.39f);
        return new RectF(inner.left,inner.centerY()-height/2,inner.left+width,inner.centerY()+height/2);
    }

    RectF panel(RectF safe,float d) {
        float width=Math.min(352*d,safe.width()*options.fraction(PIN_WIDTH));
        float height=Math.min(options.number(PIN_HEIGHT)*d,safe.height()*.92f);
        return centered(safe.centerX(),safe.centerY()-height/2,width,height);
    }

    boolean showsPower(PowerReading power) {
        return power.percent>=0 && (GlassOptions.VISIBILITIES[0].equals(options.batteryVisibility)
            || (GlassOptions.VISIBILITIES[1].equals(options.batteryVisibility) && power.plugged));
    }

    private static RectF centered(float x,float top,float width,float height) {
        return new RectF(x-width/2,top,x+width/2,top+height);
    }

    void background(Canvas canvas,Assets assets,String fit,int w,int h,boolean pin) {
        wallpaper.draw(canvas,assets,fit,w,h,pin?options.color(Tone.PIN_VEIL):0);
    }

    int face(Canvas canvas,RectF available,RectF track,RectF thumb,String time,String date,PowerReading power,
             float d,boolean dragging,float powerBottom,Assets assets,long animationTime,String weather,Weather.Reading reading) {
        float center=header.centerX();
        float clockHeight=header.bottom-clockSafeTop;
        float headerBottom=header.bottom;
        float dockTop=footer.top;
        if (showsPower(power) && power.plugged && headerBottom<dockTop) {
            int strength=Math.round(255*options.fraction(CHARGE_DIM));
            int[] stops=options.ramp(Tone.STATUS_SURFACE,0xB4091321,0xD6040810,0xD9060B13);
            for (int i=0;i<stops.length;i++) stops[i]=GlassOptions.opacity(stops[i],strength);
            use(new LinearGradient(0,headerBottom,0,dockTop,stops,
                new float[]{0,.48f,1},Shader.TileMode.CLAMP));
            canvas.drawRect(0,headerBottom,header.right,dockTop,paint);
        }

        shelf(canvas,header,true,d);
        shelf(canvas,footer,false,d);
        float textWidth=Math.min(430*d,available.width()*.89f);
        float clockSize=options.number(CLOCK_SIZE)*d;
        Typeface selectedFont=assets.glassClockFont==null?clockFont:assets.glassClockFont;
        boolean flipping=false;
        if (flipClock==null) {
            headerText(canvas,time,center,textWidth,options.fraction(CLOCK_Y),
                Math.min(clockSize,clockHeight*.60f),options.color(Tone.CLOCK),selectedFont);
        } else {
            float tileHeight=Math.min(clockSize*1.05f,clockHeight*.54f);
            float y=headerPosition(options.fraction(CLOCK_Y),tileHeight/2+2*d);
            flipping=flipClock.draw(canvas,time,center,y,tileHeight,textWidth,selectedFont,1,animationTime);
        }
        headerText(canvas,date,center,textWidth,options.fraction(DATE_Y),
            Math.min(options.number(DATE_SIZE)*d,clockHeight*.24f),options.color(Tone.DATE),TEXT);
        middle(canvas,center,track.width(),headerBottom,powerBottom,power,d,weather,reading);
        int sliderDelay=slider(canvas,track,thumb,d,dragging,assets.channelImage,animationTime);
        return flipping?(sliderDelay==0?FRAME_MILLIS:Math.min(FRAME_MILLIS,sliderDelay)):sliderDelay;
    }

    private float headerPosition(float position,float inset) {
        float pad=Math.min((header.bottom-clockSafeTop)/2,inset);
        return Mechanics.clamp(header.top+header.height()*position,clockSafeTop+pad,header.bottom-pad);
    }

    private void headerText(Canvas canvas,String value,float x,float width,float position,float size,int color,Typeface font) {
        text(canvas,value,x,headerPosition(position,size*.65f),size,width,color,font);
    }

    private void shelf(Canvas canvas,RectF bounds,boolean header,float d) {
        int alpha=Math.round(255*(1-options.fraction(header?HEADER_TRANSPARENCY:FOOTER_TRANSPARENCY)));
        if (bounds.isEmpty() || alpha==0) return;
        int layer=alpha<255?canvas.saveLayerAlpha(bounds.left,bounds.top-8*d,bounds.right,bounds.bottom+8*d,alpha):-1;
        Tone fill=header?Tone.HEADER:Tone.FOOTER;
        int saved=canvas.save();
        canvas.clipRect(bounds);
        wallpaper.frost(canvas,230);
        tint(options.color(fill));
        canvas.drawRect(bounds,paint);
        int[] highlights=header
            ?options.ramp(fill,0x59C4DAE5,0x3994B6C9,0x2652728D,0x2A010819,0x74244154)
            :options.ramp(fill,0x7889A8B8,0x52708098,0x2944596C,0x51040512,0x92375060);
        use(new LinearGradient(0,bounds.top,0,bounds.bottom,highlights,
            new float[]{0,.16f,.45f,.62f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(bounds,paint);
        canvas.restoreToCount(saved);

        float y=header?bounds.bottom:bounds.top;
        float rim=Math.max(1,1.15f*d);
        tint(header?options.shade(fill,0x93253A4E):options.color(Tone.FOOTER_RIM));
        canvas.drawRect(bounds.left,y-rim,bounds.right,y,paint);
        tint(header?options.color(Tone.HEADER_RIM):options.shade(fill,0xA5111C2C));
        canvas.drawRect(bounds.left,y,bounds.right,y+rim,paint);
        float edge=header?y+rim:y-rim;
        float outside=edge+(header?5*d:-5*d);
        use(new LinearGradient(0,edge,0,outside,0x9A03070C,0x0003070C,Shader.TileMode.CLAMP));
        canvas.drawRect(bounds.left,Math.min(edge,outside),bounds.right,Math.max(edge,outside),paint);
        if (layer>=0) canvas.restoreToCount(layer);
    }

    private void middle(Canvas canvas,float center,float laneWidth,float top,float bottom,PowerReading power,
                        float d,String weather,Weather.Reading reading) {
        if (weather!=null && bottom-top>=32*d) {
            float height=Math.min(66*d,(bottom-top)*.38f);
            float gap=Math.min(8*d,(bottom-top)*.06f);
            boolean bigBattery=showsPower(power) && power.plugged && bottom-top-height-gap>=105*d;
            float y;
            if (bigBattery) {
                float available=bottom-top-height-gap;
                float meterHeight=Math.min(available*.86f,options.number(BATTERY_HEIGHT)*d);
                y=top+(available-meterHeight)*options.fraction(BATTERY_Y);
                top+=height+gap;
            } else {
                y=top+(bottom-top-height)/2;
            }
            RectF card=centered(center,y,Math.min(laneWidth,230*d),height);
            if (!card.isEmpty()) {
                pane(canvas,card,Math.min(18*d,height*.3f),d*.55f,Tone.STATUS_SURFACE,false);
                float icon=Math.min(height*.61f,card.width()*.27f);
                weatherArt.draw(canvas,card.centerX()-icon/2,card.top+height*.07f,icon,
                    FaceArt.weatherIcon(reading==null?-1:reading.code),reading==null||reading.day);
                text(canvas,weather,center,card.top+height*.80f,Math.min(13*d,height*.24f),card.width()*.87f,
                    options.color(Tone.STATUS_TEXT),TEXT);
            }
            if (!bigBattery && showsPower(power)) {
                // Leave room for the weather when the battery uses its compact readout.
                power(canvas,center,laneWidth,top,y-gap,power,d);
                return;
            }
        }
        if (showsPower(power)) power(canvas,center,laneWidth,top,bottom,power,d);
    }

    private void power(Canvas canvas,float center,float laneWidth,float top,float bottom,PowerReading power,float d) {
        float room=bottom-top;
        if (power.plugged && room>=105*d) {
            float height=Math.min(room*.86f,options.number(BATTERY_HEIGHT)*d);
            float width=Math.min(laneWidth*options.fraction(BATTERY_WIDTH),296*d);
            float y=top+Math.max(0,room-height)*options.fraction(BATTERY_Y);
            battery.draw(canvas,centered(center,y,width,height),power);
            return;
        }
        if (room<18*d || statusBar.showsBattery()) return;
        String label=power.plugged?power.percent+"%  ·  "+power.status():power.percent+"%";
        float width=Math.min(laneWidth*.60f,(power.plugged?140:72)*d);
        float height=Math.min(room*.58f,27*d);
        RectF chip=centered(center,top+Math.min((room-height)/2,12*d),width,height);
        pane(canvas,chip,height/2,d,Tone.STATUS_SURFACE,false);
        text(canvas,label,chip.centerX(),chip.centerY(),Math.min(12*d,height*.57f),width*.78f,
            options.color(Tone.POWER_TEXT),TEXT);
    }

    private int slider(Canvas canvas,RectF track,RectF thumb,float d,boolean dragging,Bitmap channelImage,long now) {
        if (track.isEmpty() || thumb.isEmpty()) return 0;
        float corner=options.roundChannel?track.height()/2:Math.min(8*d,track.height()*.15f);
        shadow(canvas,track,corner,d);
        use(new LinearGradient(0,track.top,0,track.bottom,options.ramp(Tone.CHANNEL_RIM,
            0xFFF5FDFF,0xFF97BCD0,0xFF4C697E,0xFF233B53,0xFF759DAC,0xFFE0F1F5),
            new float[]{0,.06f,.18f,.63f,.92f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(track,corner,corner,paint);
        RectF well=new RectF(track);
        float lip=Math.min(2.6f*d,track.height()*.07f);
        well.inset(lip,lip);
        float innerCorner=Math.max(0,corner-lip);
        use(new LinearGradient(0,well.top,0,well.bottom,options.ramp(Tone.CHANNEL,
            0xFF070F1D,0xFF152B42,0xFF16344B,0xFF081524,0xFF34546A),
            new float[]{0,.20f,.49f,.51f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(well,innerCorner,innerCorner,paint);
        if (channelImage!=null) drawChannelImage(canvas,channelImage,well,innerCorner);
        stroke(canvas,well,innerCorner,options.shade(Tone.CHANNEL,0xBC050F1A),Math.min(1.1f*d,lip));

        float labelWidth=well.width()-2*(thumb.width()+Math.min(8*d,well.width()*.05f));
        float labelSize=Math.min(options.number(LABEL_SIZE)*d,well.height()*.50f);
        int nextFrame=sliderLabel(canvas,well,labelWidth,labelSize,dragging?0:now);
        if (dragging && thumb.centerX()>well.left+well.height()/2) {
            float y=well.bottom-Math.min(6*d,well.height()*.14f);
            use(new LinearGradient(well.left,0,thumb.centerX(),0,options.ramp(Tone.CHANNEL_RIM,0x0056D8F5,0xD692F9FF),
                null,Shader.TileMode.CLAMP));
            paint.setStrokeWidth(Math.min(1.5f*d,lip)); paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(well.left+well.height()/2,y,thumb.centerX(),y,paint);
        }
        knob(canvas,thumb,d,dragging);
        return nextFrame;
    }

    private int sliderLabel(Canvas canvas,RectF well,float width,float size,long now) {
        if (now==0 || shimmer==null || width<1 || size<1) {
            text(canvas,options.sliderText,well.centerX(),well.centerY(),size,width,labelColor,TEXT);
            return 0;
        }
        if (shimmerSince==0) shimmerSince=now;
        int phase=(int)((now-shimmerSince)%SHIMMER_PERIOD);
        if (phase>=SHIMMER_MILLIS) {
            text(canvas,options.sliderText,well.centerX(),well.centerY(),size,width,shimmerBase,TEXT);
            return SHIMMER_PERIOD-phase;
        }
        float band=width*.18f;
        float travel=width/2+band;
        float center=well.centerX()-travel+2*travel*phase/SHIMMER_MILLIS;
        shimmerMatrix.setScale(band,1);
        shimmerMatrix.postTranslate(center,0);
        shimmer.setLocalMatrix(shimmerMatrix);
        text(canvas,options.sliderText,well.centerX(),well.centerY(),size,width,labelColor,TEXT,shimmer);
        return Math.min(FRAME_MILLIS,SHIMMER_MILLIS-phase);
    }

    private void drawChannelImage(Canvas canvas,Bitmap image,RectF well,float radius) {
        int alpha=Math.round(options.fraction(CHANNEL_IMAGE_OPACITY)*255);
        if (alpha==0) return;
        RectF imageBounds=new RectF(well);
        if (!"Stretch".equals(options.channelFit)) {
            float sx=well.width()/image.getWidth(),sy=well.height()/image.getHeight();
            float ratio="Fit".equals(options.channelFit)?Math.min(sx,sy):Math.max(sx,sy);
            float halfWidth=image.getWidth()*ratio/2,halfHeight=image.getHeight()*ratio/2;
            imageBounds.set(well.centerX()-halfWidth,well.centerY()-halfHeight,
                well.centerX()+halfWidth,well.centerY()+halfHeight);
        }
        mask.reset();
        mask.addRoundRect(well,radius,radius,Path.Direction.CW);
        int saved=canvas.save();
        canvas.clipPath(mask);
        imagePaint.setAlpha(alpha);
        canvas.drawBitmap(image,null,imageBounds,imagePaint);
        canvas.restoreToCount(saved);
    }

    private void knob(Canvas canvas,RectF thumb,float d,boolean pressed) {
        float cx=thumb.centerX(),cy=thumb.centerY(),radius=Math.min(thumb.width(),thumb.height())/2;
        float corner=options.roundHandle?radius:Math.min(8*d,thumb.height()*.18f);
        shadow(canvas,thumb,corner,d*.55f);
        use(new LinearGradient(0,thumb.top,0,thumb.bottom,options.ramp(Tone.HANDLE_RIM,
            0xFFFFFFFF,0xFFD8EDF7,0xFF53768E,0xFF1B344D,0xFF9EC6D6,0xFFE9FDFF),
            new float[]{0,.13f,.36f,.67f,.91f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(thumb,corner,corner,paint);
        float rim=radius*.105f;
        RectF face=new RectF(thumb);
        face.inset(rim,rim);
        int[] colors=pressed?options.ramp(Tone.HANDLE,0xFFF1FEFF,0xFF91CBDC,0xFF4D89AE,0xFF264960)
            :options.ramp(Tone.HANDLE,0xFFFFFFFF,0xFFD8F3FB,0xFF82B6CD,0xFF38617F);
        use(new RadialGradient(cx-radius*.30f,cy-radius*.41f,radius*1.57f,colors,
            new float[]{0,.47f,.79f,1},Shader.TileMode.CLAMP));
        float innerCorner=Math.max(0,corner-rim);
        canvas.drawRoundRect(face,innerCorner,innerCorner,paint);
        highlight.reset();
        highlight.moveTo(cx-radius*.75f,cy);
        highlight.cubicTo(cx-radius*.55f,cy-radius*.93f,cx+radius*.30f,cy-radius*.98f,cx+radius*.65f,cy-radius*.37f);
        highlight.cubicTo(cx+radius*.25f,cy-radius*.35f,cx-radius*.10f,cy-radius*.09f,cx-radius*.75f,cy);
        highlight.close();
        use(new LinearGradient(0,cy-radius,0,cy,0xE9FFFFFF,0x06FFFFFF,Shader.TileMode.CLAMP));
        canvas.drawPath(highlight,paint);

        Path arrow=new Path();
        arrow.moveTo(cx-radius*.42f,cy-radius*.16f);
        arrow.lineTo(cx+radius*.05f,cy-radius*.16f);
        arrow.lineTo(cx+radius*.05f,cy-radius*.36f);
        arrow.lineTo(cx+radius*.49f,cy);
        arrow.lineTo(cx+radius*.05f,cy+radius*.36f);
        arrow.lineTo(cx+radius*.05f,cy+radius*.16f);
        arrow.lineTo(cx-radius*.42f,cy+radius*.16f);
        arrow.close();
        use(new LinearGradient(0,cy-radius*.36f,0,cy+radius*.36f,
            options.ramp(Tone.ARROW,0xFF4A748B,0xFF224358,0xFF417088),null,Shader.TileMode.CLAMP));
        canvas.drawPath(arrow,paint);
        tint(options.shade(Tone.HANDLE,0xB5E4F4FB)); paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(.7f,radius*.038f));
        canvas.drawPath(arrow,paint);
    }

    void keypad(Canvas canvas,RectF panel,RectF[] cells,String prompt,String[] keys,int pressed,float d) {
        pane(canvas,panel,Math.min(24*d,panel.width()*.085f),d,Tone.PIN_PANEL,true);
        text(canvas,prompt,panel.centerX(),panel.top+panel.height()*.105f,Math.min(23*d,panel.height()*.105f),
            panel.width()*.83f,options.color(Tone.PIN_TEXT),TEXT);
        for (int i=0;i<keys.length;i++) {
            if (keys[i].isEmpty()) continue;
            RectF cap=new RectF(cells[i]);
            cap.inset(Math.min(5*d,cap.width()*.085f),Math.min(5*d,cap.height()*.085f));
            if (cap.isEmpty()) continue;
            float radius=Math.min(13*d,cap.height()*.26f);
            if (i==pressed) cap.offset(0,Math.min(d,cap.height()*.05f));
            pane(canvas,cap,radius,.48f*d,i==pressed?Tone.PIN_PRESS:Tone.PIN_KEY,false);
            text(canvas,LockFace.displayKey(keys[i]),cap.centerX(),cap.centerY(),Math.min(27*d,cap.height()*.5f),
                cap.width()*.80f,options.color(Tone.PIN_TEXT),TEXT);
        }
    }

    void ice(Canvas canvas,RectF bounds,boolean pressed,float d) {
        if (bounds.isEmpty()) return;
        RectF button=new RectF(bounds);
        button.inset(Math.min(3*d,button.width()*.05f),Math.min(3*d,button.height()*.08f));
        pane(canvas,button,button.height()/2,.55f*d,pressed?Tone.PIN_PRESS:Tone.ICE,false);
        text(canvas,"ICE",button.centerX(),button.centerY(),Math.min(13*d,button.height()*.45f),
            button.width()*.80f,options.color(Tone.PIN_TEXT),TEXT);
    }

    private void pane(Canvas canvas,RectF box,float radius,float d,Tone tone,boolean deep) {
        if (box.width()<1 || box.height()<1) return;
        float bevel=Math.min(2.5f*d,Math.min(box.width(),box.height())*.06f);
        shadow(canvas,box,radius,d);
        mask.reset();
        mask.addRoundRect(box,radius,radius,Path.Direction.CW);
        int clipped=canvas.save();
        canvas.clipPath(mask);
        wallpaper.frost(canvas,deep?255:228);
        tint(options.color(tone));
        canvas.drawRect(box,paint);

        use(new LinearGradient(0,box.top,0,box.bottom,
            options.ramp(tone,0x46DDF9FF,0x283F7194,0x1B081729,0x07071627,0x4A50C1E4),
            new float[]{0,.24f,.61f,.80f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(box,paint);

        float w=box.width(),h=box.height();
        highlight.reset();
        highlight.moveTo(box.left,box.top);
        highlight.lineTo(box.right,box.top);
        highlight.lineTo(box.right,box.top+h*.33f);
        highlight.cubicTo(box.left+w*.74f,box.top+h*.24f,box.left+w*.33f,box.top+h*.64f,box.left,box.top+h*.47f);
        highlight.close();
        use(new LinearGradient(box.left,box.top,box.right,box.top+h*.54f,
            options.ramp(tone,0x92F3FEFF,0x28D6F7FF,0x12C7EFFF),new float[]{0,.54f,1},Shader.TileMode.CLAMP));
        canvas.drawPath(highlight,paint);

        edge.set(box);
        edge.inset(bevel,bevel);
        if (!edge.isEmpty()) {
            use(new LinearGradient(0,edge.top,0,edge.bottom,
                options.ramp(tone,0xA9DDF8FF,0x1CFFFFFF,0xA9092437,0x61ADE7F5),null,Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(.6f,bevel*.62f));
            float innerRadius=Math.max(0,radius-bevel);
            canvas.drawRoundRect(edge,innerRadius,innerRadius,paint);
        }
        canvas.restoreToCount(clipped);
        use(new LinearGradient(box.left,box.top,box.right,box.bottom,
            options.ramp(tone,0xFFF3FDFF,0xAD88BCDA,0x8244718C,0xD6B6F0FA),
            new float[]{0,.27f,.66f,1},Shader.TileMode.CLAMP));
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(1,bevel*.72f));
        canvas.drawRoundRect(box,radius,radius,paint);
    }

    private void shadow(Canvas canvas,RectF box,float radius,float d) {
        for (int layer=4;layer>=1;layer--) {
            float spread=layer*d*.73f;
            edge.set(box); edge.inset(-spread,-spread); edge.offset(0,d*2.4f);
            tint((0x12+layer*2)<<24|0x020D1A);
            canvas.drawRoundRect(edge,radius+spread,radius+spread,paint);
        }
    }

    private void stroke(Canvas canvas,RectF box,float radius,int ink,float size) {
        tint(ink); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(size);
        canvas.drawRoundRect(box,radius,radius,paint);
    }

    private void text(Canvas canvas,String value,float x,float y,float size,float width,int ink,Typeface font) {
        text(canvas,value,x,y,size,width,ink,font,null);
    }

    private void text(Canvas canvas,String value,float x,float y,float size,float width,int ink,Typeface font,Shader shader) {
        if (value.isEmpty() || width<1 || size<1 || Color.alpha(ink)==0) return;
        tint(shader==null?ink:Color.WHITE);
        paint.setShader(shader);
        paint.setTypeface(font); paint.setTextSize(size);
        float actual=paint.measureText(value);
        if (actual>width) {
            size*=width/actual;
            paint.setTextSize(size);
        }
        paint.getTextBounds(value,0,value.length(),inkBounds);
        paint.setShadowLayer(Math.max(1,size*.075f),0,Math.max(1,size*.06f),0xD7011023);
        canvas.drawText(value,x-inkBounds.exactCenterX(),y-inkBounds.exactCenterY(),paint);
        paint.clearShadowLayer();
        paint.setShader(null);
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
