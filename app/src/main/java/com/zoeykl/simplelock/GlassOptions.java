package com.zoeykl.simplelock;

import android.content.SharedPreferences;
import android.graphics.Color;
import java.util.EnumMap;

final class GlassOptions {
    static final String CHANNEL_IMAGE="glass.channelImage";
    static final String CHANNEL_FIT="glass.channelFit";
    static final String CHANNEL_SHAPE="glass.channelShape", HANDLE_SHAPE="glass.handleShape";
    static final String SLIDER_TEXT="glass.sliderText";
    static final String CLOCK_PATTERN="glass.clockPattern", DATE_PATTERN="glass.datePattern";
    static final String CLOCK_FONT_FILE="glass.clockFontFile";
    static final String CLOCK_FONT="glass.clockFont";
    static final String CLOCK_STYLE="glass.clockStyle";
    static final String SLIDER_SHIMMER="glass.sliderShimmer";
    static final String BATTERY_VISIBILITY="glass.batteryVisibility";
    static final String WEATHER_VISIBLE="glass.weatherVisible";
    static final String STATUS_VISIBLE="glass.statusVisible";
    static final String[] SHAPES={"Round","Rectangle"};
    static final String[] IMAGE_FITS={"Crop","Fit","Stretch"};
    static final String[] FONTS={"Light sans serif","Sans serif","Serif","Monospace","Condensed","Black sans serif"};
    static final String[] FAMILIES={"sans-serif-light","sans-serif","serif","monospace","sans-serif-condensed","sans-serif-black"};
    static final String[] CLOCK_STYLES={"Digital","Flip"};
    static final String[] VISIBILITIES={"Always","When plugged in","Hidden"};

    enum Metric {
        HEADER_HEIGHT("headerHeight","Header height",170,54,300,"dp"),
        FOOTER_HEIGHT("footerHeight","Footer height",113,50,280,"dp"),
        HEADER_TRANSPARENCY("headerTransparency","Header transparency",0,0,100,"%"),
        FOOTER_TRANSPARENCY("footerTransparency","Footer transparency",0,0,100,"%"),
        STATUS_HEIGHT("statusHeight","Status bar height",22,16,44,"dp"),
        CLOCK_SIZE("clockSize","Clock size",70,16,165,"dp"),
        DATE_SIZE("dateSize","Date size",17,8,55,"dp"),
        CLOCK_Y("clockY","Clock position in header",50,0,100,"%"),
        DATE_Y("dateY","Date position in header",82.5f,0,100,"%"),
        CHANNEL_WIDTH("channelWidth","Channel width",87,45,96,"%"),
        CHANNEL_HEIGHT("channelHeight","Channel height",66,30,140,"dp"),
        CHANNEL_Y("channelY","Channel position in footer",50,0,100,"%"),
        CHANNEL_IMAGE_OPACITY("channelImageOpacity","Channel image opacity",100,0,100,"%"),
        HANDLE_SIZE("handleSize","Handle size",100,45,100,"%"),
        LABEL_SIZE("labelSize","Slider text size",17,8,30,"dp"),
        BATTERY_WIDTH("batteryWidth","Battery width",89,45,100,"%"),
        BATTERY_HEIGHT("batteryHeight","Battery height",206,88,320,"dp"),
        BATTERY_Y("batteryY","Battery vertical position",50,0,100,"%"),
        CHARGE_DIM("chargeDim","Charging wallpaper dim",100,0,100,"%"),
        PIN_WIDTH("pinWidth","PIN panel width",88,48,96,"%"),
        PIN_HEIGHT("pinHeight","PIN panel height",402,225,580,"dp");

        final String key,title,unit;
        final float initial,min,max;
        Metric(String key,String title,float initial,float min,float max,String unit) {
            this.key="glass."+key;
            this.title=title;
            this.initial=initial;
            this.min=min;
            this.max=max;
            this.unit=unit;
        }
    }

    enum Tone {
        HEADER("headerColor","Header tint","C10F1B28"),
        HEADER_RIM("headerRim","Header edge","B0C6DBE6"),
        STATUS_SURFACE("statusColor","Status bar tint","B00C1928"),
        STATUS_TEXT("statusText","Status bar icons and text","FFEEF9FC"),
        CLOCK("clockColor","Clock text","FFF5FEFF"),
        DATE("dateColor","Date text","FFCEEBF5"),
        FLIP_CARD("flipCard","Flip card tint","FF243746"),
        FLIP_EDGE("flipEdge","Flip card edge","FF557280"),
        FOOTER("footerColor","Footer tint","E0172430"),
        FOOTER_RIM("footerRim","Footer edge","A9CEDFE6"),
        CHANNEL("channelColor","Channel tint","FF152B42"),
        CHANNEL_RIM("channelRim","Channel rim","FF97BCD0"),
        HANDLE("handleColor","Handle tint","FFD8F3FB"),
        HANDLE_RIM("handleRim","Handle rim","FF53768E"),
        ARROW("arrowColor","Handle arrow","FF224358"),
        SLIDE_LABEL("sliderLabelColor","Slider text","FFDAF4FF"),
        FILLED("chargeColor","Lit battery bars","FF53EF86"),
        LOW("lowChargeColor","Low battery bars","FFEAA254"),
        UNLIT("unlitColor","Unlit battery bars","FF223541"),
        SHELL("batteryColor","Battery casing","FF718A99"),
        POWER_TEXT("batteryText","Battery text","FFE9F8F3"),
        PIN_VEIL("pinVeil","Wallpaper tint behind PIN","95051120"),
        PIN_PANEL("pinPanel","PIN panel tint","DE0E253A"),
        PIN_KEY("pinKey","PIN key tint","A035536B"),
        PIN_PRESS("pinPress","Pressed key tint","D832728F"),
        PIN_TEXT("pinText","PIN text","FFF5FEFF"),
        ICE("iceColor","ICE button tint","A722435A");

        final String key,title,initial;
        final int initialColor;
        Tone(String key,String title,String initial) {
            this.key="glass."+key;
            this.title=title;
            this.initial=initial;
            this.initialColor=(int)Long.parseLong(initial,16);
        }
    }

    private final EnumMap<Metric,Float> metrics=new EnumMap<>(Metric.class);
    private final EnumMap<Tone,Integer> tones=new EnumMap<>(Tone.class);
    final boolean roundChannel,roundHandle,statusVisible,flipClock,sliderShimmer;
    final String channelFit,sliderText,clockFamily,batteryVisibility;

    GlassOptions(SharedPreferences prefs) {
        for (Metric item:Metric.values()) metrics.put(item,prefs.getFloat(item.key,item.initial));
        for (Tone tone:Tone.values()) tones.put(tone,Design.color(prefs.getString(tone.key,tone.initial)));
        roundChannel=!SHAPES[1].equals(prefs.getString(CHANNEL_SHAPE,SHAPES[0]));
        roundHandle=!SHAPES[1].equals(prefs.getString(HANDLE_SHAPE,SHAPES[0]));
        statusVisible=prefs.getBoolean(STATUS_VISIBLE,true);
        flipClock=CLOCK_STYLES[1].equals(prefs.getString(CLOCK_STYLE,CLOCK_STYLES[0]));
        sliderShimmer=prefs.getBoolean(SLIDER_SHIMMER,true);
        channelFit=prefs.getString(CHANNEL_FIT,IMAGE_FITS[0]);
        sliderText=prefs.getString(SLIDER_TEXT,"Slide to unlock");
        clockFamily=prefs.getString(CLOCK_FONT,FAMILIES[0]);
        batteryVisibility=prefs.getString(BATTERY_VISIBILITY,VISIBILITIES[0]);
    }

    static Metric metric(String key) {
        for (Metric item:Metric.values()) if (item.key.equals(key)) return item;
        return null;
    }

    static boolean isTone(String key) {
        for (Tone item:Tone.values()) if (item.key.equals(key)) return true;
        return false;
    }

    float number(Metric item) { return metrics.get(item); }
    float fraction(Metric item) { return number(item)/100f; }
    int color(Tone item) { return tones.get(item); }

    /** Recolor a shaded material without losing the light and dark stops in its original ramp. */
    int[] ramp(Tone item,int... standard) {
        int chosen=color(item);
        if (chosen==item.initialColor) return standard;
        for (int i=0;i<standard.length;i++) standard[i]=recolor(standard[i],item.initialColor,chosen);
        return standard;
    }

    int shade(Tone item,int standard) {
        int chosen=color(item);
        return chosen==item.initialColor?standard:recolor(standard,item.initialColor,chosen);
    }

    private static int recolor(int stop,int initial,int chosen) {
        float pivot=lightness(initial),level=lightness(stop);
        boolean lighter=level>=pivot;
        float scale=lighter?(level-pivot)/Math.max(.01f,1-pivot):(pivot-level)/Math.max(.01f,pivot);
        int extreme=lighter?255:0;
        int opacity=Math.min(255,Math.round(Color.alpha(stop)*Color.alpha(chosen)/(float)Color.alpha(initial)));
        return Color.argb(opacity,
            blend(Color.red(chosen),extreme,scale),
            blend(Color.green(chosen),extreme,scale),
            blend(Color.blue(chosen),extreme,scale));
    }

    static int opacity(int color,int alpha) {
        return (Math.round(Color.alpha(color)*alpha/255f)<<24)|(color&0xffffff);
    }

    private static float lightness(int color) {
        return (Color.red(color)*.2126f+Color.green(color)*.7152f+Color.blue(color)*.0722f)/255;
    }

    private static int blend(int from,int to,float fraction) { return Math.round(from+(to-from)*fraction); }
}
