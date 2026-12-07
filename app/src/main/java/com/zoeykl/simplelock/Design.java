package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.util.EnumMap;
import java.util.Locale;

final class Design {
    enum Kind { SURFACE, TYPE, ICON }
    enum Part {
        CLOCK("Clock", Kind.TYPE, 50, 13, 86, 108, 76, "E9F4E7", "00000000", 0, 0),
        ANALOG("Analog clock", Kind.SURFACE, 50, 12, 46, 156, 0, "30101413", "FFDCEAE0", 1.5f, 0),
        DATE("Date", Kind.TYPE, 50, 29, 86, 44, 22, "B5C4BA", "00000000", 0, 0),
        WEATHER_ICON("Weather icon", Kind.ICON, 50, 39, 15, 42, 33, "B8DC9D", "00000000", 0, 0),
        WEATHER("Weather text", Kind.TYPE, 50, 48, 72, 42, 18, "DEE8E0", "00000000", 0, 0),
        SMS("SMS count", Kind.TYPE, 50, 56, 64, 34, 16, "C5CFC7", "00000000", 0, 0),
        NOTICES("Notification count", Kind.TYPE, 50, 63, 64, 34, 16, "C5CFC7", "00000000", 0, 0),
        OWNER("Owner message", Kind.TYPE, 50, 72, 86, 76, 17, "DBE8DA", "00000000", 0, 0),
        BATTERY("Glass battery", Kind.SURFACE, 50, 54, 72, 136, 0, "FFF0B253", "FFADCBD0", 1.4f, 0),
        TRACK("Slider track", Kind.SURFACE, 50, 83, 89, 62, 0, "FF28332E", "FF617367", 1.5f, 18),
        THUMB("Sliding handle", Kind.SURFACE, 0, 50, 23, 54, 0, "FFA9D78B", "FFE1F3C8", 1.3f, 15),
        HANDLE_ICON("Handle icon", Kind.ICON, 50, 50, 88, 46, 27, "FF1C3527", "00000000", 0, 0),
        SLIDE_LABEL("Slider label", Kind.TYPE, 66, 50, 58, 40, 16, "FFD9E4D9", "00000000", 0, 0),
        TARGET("Slider arrows", Kind.ICON, 97, 50, 14, 39, 23, "FFA9CA9A", "00000000", 0, 0),
        PANEL("PIN panel", Kind.SURFACE, 50, 50, 88, 396, 0, "FF1B2823", "FF45574C", 1, 24),
        PIN_STATUS("PIN prompt and dots", Kind.TYPE, 50, 3, 92, 61, 22, "FFEBF2EA", "00000000", 0, 0),
        KEY("PIN keys", Kind.SURFACE, 50, 50, 91, 59, 0, "FF2A3931", "FF506456", 1, 14),
        KEY_LABEL("PIN key labels", Kind.TYPE, 50, 50, 92, 55, 24, "FFE1EDDF", "00000000", 0, 0);

        final String title, fill, edge;
        final Kind kind;
        final float x, y, w, h, size, line, radius;
        Part(String title, Kind kind, float x, float y, float w, float h, float size,
             String fill, String edge, float line, float radius) {
            this.title=title; this.kind=kind; this.x=x; this.y=y; this.w=w; this.h=h;
            this.size=size; this.fill=fill; this.edge=edge; this.line=line; this.radius=radius;
        }
        String key(String field) { return name()+"."+field; }
        boolean optional() {
            return this != TRACK && this != THUMB && this != PANEL && this != KEY
                && this != KEY_LABEL && this != PIN_STATUS;
        }
        boolean hasFrame() {
            return this==DATE || this==WEATHER || this==SMS || this==NOTICES || this==OWNER;
        }
        boolean keypad() { return ordinal() >= PANEL.ordinal(); }
    }

    static final class Look {
        final Part part;
        final float x,y,w,h,size,line,radius;
        final int fill,edge,align;
        final String font,image,fontFile;
        final boolean visible;
        Look(SharedPreferences p,Part a) { this(p,a,"",null); }
        Look(SharedPreferences p,Part a,String prefix,Look inherited) {
            part=a;
            String key=prefix+a.name()+".";
            x=p.getFloat(key+"x",inherited==null?a.x:inherited.x);
            y=p.getFloat(key+"y",inherited==null?a.y:inherited.y);
            w=p.getFloat(key+"w",inherited==null?a.w:inherited.w);
            h=p.getFloat(key+"h",inherited==null?a.h:inherited.h);
            size=p.getFloat(key+"size",inherited==null?a.size:inherited.size);
            line=p.getFloat(key+"line",inherited==null?a.line:inherited.line);
            radius=p.getFloat(key+"radius",inherited==null?a.radius:inherited.radius);
            fill=p.contains(key+"fill") ? color(p.getString(key+"fill",a.fill)) : inherited==null?color(a.fill):inherited.fill;
            edge=p.contains(key+"edge") ? color(p.getString(key+"edge",a.edge)) : inherited==null?color(a.edge):inherited.edge;
            int standard=1;
            align=p.getInt(key+"align",inherited==null?standard:inherited.align);
            String family=a==Part.CLOCK?"sans-serif-light":"sans-serif";
            font=p.getString(key+"font",inherited==null?family:inherited.font);
            fontFile=p.getString(key+"fontFile",inherited==null?"":inherited.fontFile);
            image=p.getString(key+"image",inherited==null?"":inherited.image);
            visible=!a.optional() || p.getBoolean(key+"visible",true);
        }
        String fontKey() { return fontFile.isEmpty()?font:fontFile; }
        RectF bounds(RectF parent, float density) {
            float width=Math.min(parent.width(),Math.max(1,parent.width()*w/100));
            float height=Math.min(parent.height(),Math.max(1,h*density));
            float left=parent.left+(parent.width()-width)*x/100;
            float top=parent.top+(parent.height()-height)*y/100;
            return new RectF(left,top,left+width,top+height);
        }
        Typeface builtin() { return Typeface.create(font,Typeface.NORMAL); }
    }

    final EnumMap<Part,Look> styles = new EnumMap<>(Part.class);
    static final String[] KEY_NAMES={"1","2","3","4","5","6","7","8","9","Delete","0","Enter"};
    final Look[] keys=new Look[KEY_NAMES.length], keyLabels=new Look[KEY_NAMES.length];
    static String keyPrefix(int index) { return index<0?"":"pad"+index+"."; }
    final int top,bottom,veil;
    final boolean glass;
    final int presetWallpaper;
    final String wallpaper,fit;
    Design(Context c) {
        SharedPreferences p=Store.of(c);
        glass=p.getBoolean(GlassStyle.ENABLED,false);
        for (Part a:Part.values()) styles.put(a,new Look(p,a));
        for (int i=0;i<keys.length;i++) {
            keys[i]=new Look(p,Part.KEY,keyPrefix(i),get(Part.KEY));
            keyLabels[i]=new Look(p,Part.KEY_LABEL,keyPrefix(i),get(Part.KEY_LABEL));
        }
        top=glass?0xFF324956:color(p.getString("top","FF22382F")); bottom=glass?0xFF0B151C:color(p.getString("bottom","FF0D1513"));
        veil=glass?0xB9000C15:color(p.getString("veil","A8000000"));
        wallpaper=p.getString("wallpaper",""); fit=p.getString("fit","Crop");
        presetWallpaper=Themes.wallpaperResource(p.getString(Themes.WALLPAPER_PRESET,""));
    }
    Look get(Part part) { return styles.get(part); }
    static int color(String hex) {
        String value=hex.startsWith("#") ? hex.substring(1) : hex;
        return Color.parseColor("#"+value);
    }
    static String hex(int color) { return String.format(Locale.ROOT,"%08X",color); }
}
