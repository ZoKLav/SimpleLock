package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.*;

final class Themes {
    private static final int MAX_FILE=16*1024*1024, MAX_TOTAL=64*1024*1024;
    private static final Set<String> COLORS=new HashSet<>(Arrays.asList("top","bottom","veil","fill","edge","marks","numerals","hour","minute","second","center"));
    private static final Set<String> FIELDS=new HashSet<>(Arrays.asList(
        "x","y","w","h","size","line","radius","fill","edge","align","font","visible","image","fontFile"));
    private static final java.util.regex.Pattern PART=java.util.regex.Pattern.compile("(?:pad(?:[0-9]|1[01])\\.)?([A-Z_]+)\\.([a-zA-Z]+)");
    static final String[] PRESETS={"Red & black","Lavender & dark grey","Neutral greys"};
    private static final String[][] PALETTES={
        {"241013","09090A","26191D","79303D","DE405C","F9DEE3","0F080A"},
        {"302C38","18171A","302D35","736683","C9AFFF","F1EAF9","2B2238"},
        {"353535","141414","2F2F2F","666666","C0C0C0","F2F2F2","242424"}
    };
    static void preset(Context c,int index) {
        String[] a=PALETTES[index]; SharedPreferences p=Store.of(c);
        SharedPreferences.Editor e=p.edit().putString("top",a[0]).putString("bottom",a[1]).putString("veil","B8000000");
        for (String key:p.getAll().keySet()) if (key.startsWith("pad") && field(key)!=null
            && COLORS.contains(field(key))) e.remove(key);
        for (Design.Part part:Design.Part.values()) {
            String fill=a[5],edge="000000";
            switch (part) {
                case THUMB: fill=a[4]; edge=a[5]; break;
                case TRACK: case PANEL: case KEY: fill=a[2]; edge=a[3]; break;
                case WEATHER_ICON: case TARGET: fill=a[4]; break;
                case HANDLE_ICON: fill=a[6]; break;
                default: break;
            }
            if (part==Design.Part.BATTERY) {
                e.putString(part.key("fill"),"FF"+a[4]).putString(part.key("edge"),"FF"+a[3]);
                continue;
            }
            if (part==Design.Part.ANALOG) {
                e.putString(part.key("fill"),"B0"+a[2]).putString(part.key("edge"),"FF"+a[3]);
                for (int i=0;i<AnalogClock.COLOR_KEYS.length;i++) e.putString(
                    part.key(AnalogClock.COLOR_KEYS[i]),"FF"+a[i>=4?4:5]);
                continue;
            }
            e.putString(part.key("fill"),"FF"+fill).putString(part.key("edge"),part.kind==Design.Kind.SURFACE?"FF"+edge:"00000000");
        }
        e.apply();
    }
    static String field(String key) {
        switch (key) {
            case "top": case "bottom": case "veil": case "wallpaper": case "fit": case "clock.analog":
            case GlassStyle.ENABLED: case GlassStyle.BATTERY_MODE:
            case GlassOptions.CHANNEL_IMAGE: case GlassOptions.CHANNEL_FIT:
            case GlassOptions.CHANNEL_SHAPE: case GlassOptions.HANDLE_SHAPE:
            case GlassOptions.BATTERY_VISIBILITY: case GlassOptions.CLOCK_FONT:
            case GlassOptions.CLOCK_PATTERN: case GlassOptions.DATE_PATTERN: case GlassOptions.SLIDER_TEXT:
            case GlassOptions.STATUS_VISIBLE:
                return key;
            default:
                break;
        }
        if (key.startsWith("glass.")) return GlassOptions.metric(key)!=null || GlassOptions.isTone(key)?key:null;
        if (key.startsWith("ANALOG.")) {
            String setting=key.substring("ANALOG.".length());
            if (Arrays.asList(AnalogClock.COLOR_KEYS).contains(setting) || Arrays.asList(AnalogClock.WIDTH_KEYS).contains(setting)
                || Arrays.asList(AnalogClock.LENGTH_KEYS).contains(setting)
                || Arrays.asList("ticks","numbers","seconds").contains(setting)) return setting;
        }
        java.util.regex.Matcher m=PART.matcher(key);
        if (!m.matches() || !FIELDS.contains(m.group(2))) return null;
        try {
            Design.Part part=Design.Part.valueOf(m.group(1));
            if (key.startsWith("pad") && part!=Design.Part.KEY && part!=Design.Part.KEY_LABEL) return null;
            return m.group(2);
        } catch (IllegalArgumentException ex) { return null; }
    }
    private static boolean artwork(String field) {
        return "wallpaper".equals(field)||"image".equals(field)||"fontFile".equals(field)
            ||GlassOptions.CHANNEL_IMAGE.equals(field);
    }
    private static int imageLimit(String field) {
        if (field.equals("fontFile")) return 0;
        return field.equals("wallpaper")||field.equals(GlassOptions.CHANNEL_IMAGE)?1920:640;
    }
    static Object value(String field,Object value) throws IOException {
        if ((COLORS.contains(field) || field.startsWith("glass.") && GlassOptions.isTone(field))
            && value instanceof String && ((String)value).matches("(?i)[a-f0-9]{6}([a-f0-9]{2})?")) return value;
        if (Arrays.asList("visible","clock.analog","ticks","numbers","seconds",GlassStyle.ENABLED,GlassOptions.STATUS_VISIBLE)
            .contains(field) && value instanceof Boolean) return value;
        if (field.equals(GlassStyle.BATTERY_MODE) && Arrays.asList(GlassStyle.ALWAYS,GlassStyle.PLUGGED,GlassStyle.HIDDEN).contains(value)) return value;
        if ((field.equals("fit") || field.equals(GlassOptions.CHANNEL_FIT)) && Arrays.asList(GlassOptions.IMAGE_FITS).contains(value)) return value;
        if (field.equals("font") && Arrays.asList("sans-serif","sans-serif-light","sans-serif-medium","sans-serif-condensed",
            "serif","monospace","casual","cursive").contains(value)) return value;
        if ((field.equals(GlassOptions.CHANNEL_SHAPE) || field.equals(GlassOptions.HANDLE_SHAPE))
            && Arrays.asList(GlassOptions.SHAPES).contains(value)) return value;
        if (field.equals(GlassOptions.CLOCK_FONT) && Arrays.asList(GlassOptions.FAMILIES).contains(value)) return value;
        if (field.equals(GlassOptions.BATTERY_VISIBILITY) && Arrays.asList(GlassOptions.VISIBILITIES).contains(value)) return value;
        if (field.equals(GlassOptions.SLIDER_TEXT) && value instanceof String) {
            String label=(String)value;
            if (!label.isEmpty() && label.length()<=90) return label;
        }
        if ((field.equals(GlassOptions.CLOCK_PATTERN) || field.equals(GlassOptions.DATE_PATTERN))
            && value instanceof String && ((String)value).length()<=120) {
            String pattern=(String)value;
            try {
                if (!pattern.isEmpty()) DateTimeFormatter.ofPattern(pattern).format(ZonedDateTime.now());
                return pattern;
            } catch (RuntimeException ex) { throw new IOException("Invalid theme date or time pattern",ex); }
        }
        if (artwork(field) && value instanceof String && ((String)value).matches("(?:assets/[0-9]{1,3})?")) return value;
        if (value instanceof Number) {
            double number=((Number)value).doubleValue();
            if (field.startsWith("glass.")) {
                GlassOptions.Metric metric=GlassOptions.metric(field);
                if (metric!=null && number>=metric.min && number<=metric.max) return (float)number;
            }
            switch (field) {
                case "align": if (number>=0 && number<=2 && number==(int)number) return (int)number; break;
                case "x": case "y": case "radius": if (number>=0 && number<=100) return (float)number; break;
                case "w": if (number>=5 && number<=100) return (float)number; break;
                case "h": if (number>=12 && number<=660) return (float)number; break;
                case "size": if (number>=5 && number<=200) return (float)number; break;
                case "hourWidth": case "minuteWidth": case "secondWidth": if (number>=.5 && number<=12) return (float)number; break;
                case "hourLength": case "minuteLength": case "secondLength": if (number>=15 && number<=96) return (float)number; break;
                case "line": if (number>=0 && number<=12) return (float)number; break;
                default: break;
            }
        }
        throw new IOException("Invalid theme setting");
    }
    static void write(Context c,Uri uri,Map<String,?> snapshot) throws Exception {
        File dir=Store.assetDir(c);
        Map<String,String> assets=new LinkedHashMap<>(); JSONObject values=new JSONObject();
        long total=0, pixels=0;
        for (Map.Entry<String,?> entry:snapshot.entrySet()) {
            String key=entry.getKey(),f=field(key);
            if (f==null) continue;
            Object setting=entry.getValue();
            if (artwork(f) && setting instanceof String && !((String)setting).isEmpty()) {
                String name=(String)setting;
                if (!name.matches("asset-?[0-9]+\\.(png|font)")) throw new IOException("Invalid artwork filename");
                File file=new File(dir,name);
                int bound=imageLimit(f);
                long area=bound==0?0:imagePixels(file,bound);
                if (!assets.containsKey(name)) {
                    long size=file.length(); total+=size;
                    if (size<1 || size>MAX_FILE || total>MAX_TOTAL) throw new IOException("Artwork exceeds theme limits or is missing");
                    pixels+=area;
                    if (pixels>18_000_000L) throw new IOException("Theme images are too large in total");
                    assets.put(name,"assets/"+assets.size());
                }
                setting=assets.get(name);
            }
            values.put(key,value(f,setting));
        }
        OutputStream target=c.getContentResolver().openOutputStream(uri,"wt");
        if (target==null) throw new IOException("Cannot open output");
        try (ZipOutputStream zip=new ZipOutputStream(target)) {
            zip.putNextEntry(new ZipEntry("theme.json"));
            zip.write(new JSONObject().put("version",1).put("appearance",values).toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (Map.Entry<String,String> asset:assets.entrySet()) {
                zip.putNextEntry(new ZipEntry(asset.getValue()));
                try (InputStream input=new FileInputStream(new File(dir,asset.getKey()))) { copy(input,zip,MAX_FILE); }
                zip.closeEntry();
            }
        }
    }
    static final class Import {
        final Map<String,Object> values=new HashMap<>();
        final Map<String,File> files=new HashMap<>();
        void discard() { for (File f:files.values()) f.delete(); }
        boolean apply(Context c) {
            SharedPreferences p=Store.of(c); SharedPreferences.Editor edit=p.edit();
            Set<String> oldAssets=new HashSet<>();
            for (Map.Entry<String,?> entry:p.getAll().entrySet()) {
                String f=field(entry.getKey());
                if (f==null) continue;
                if (artwork(f) && entry.getValue() instanceof String) oldAssets.add((String)entry.getValue());
                edit.remove(entry.getKey());
            }
            for (Map.Entry<String,Object> entry:values.entrySet()) {
                String key=entry.getKey(); Object v=entry.getValue();
                if (v instanceof Boolean) edit.putBoolean(key,(Boolean)v);
                else if (v instanceof Integer) edit.putInt(key,(Integer)v);
                else if (v instanceof Float) edit.putFloat(key,(Float)v);
                else {
                    String s=(String)v;
                    if (artwork(field(key)) && !s.isEmpty()) s=files.get(s).getName();
                    edit.putString(key,s);
                }
            }
            if (!edit.commit()) return false;
            for (String name:oldAssets) if (name.matches("asset-?[0-9]+\\.(png|font)")) new File(Store.assetDir(c),name).delete();
            return true;
        }
    }
    static Import read(Context c,Uri uri) throws Exception {
        Import result=new Import(); boolean complete=false;
        InputStream source=c.getContentResolver().openInputStream(uri);
        if (source==null) throw new IOException("Cannot open theme");
        try (ZipInputStream zip=new ZipInputStream(source)) {
            ZipEntry entry=zip.getNextEntry();
            if (entry==null || !entry.getName().equals("theme.json")) throw new IOException("Missing theme manifest");
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();
            copy(zip,buffer,131072);
            JSONObject manifest=new JSONObject(buffer.toString("UTF-8"));
            if (manifest.optInt("version")!=1) throw new IOException("Unsupported theme version");
            JSONObject values=manifest.getJSONObject("appearance");
            Map<String,Integer> imageBounds=new HashMap<>();
            for (Iterator<String> keys=values.keys();keys.hasNext();) {
                String key=keys.next(),f=field(key);
                if (f==null) throw new IOException("Unsupported theme setting");
                Object val=value(f,values.get(key));
                result.values.put(key,val);
                if (artwork(f) && !val.equals("")) {
                    int bound=imageLimit(f);
                    Integer previous=imageBounds.get(val);
                    if (previous!=null && (previous==0)!=(bound==0)) throw new IOException("Conflicting artwork type");
                    imageBounds.put((String)val,previous==null?bound:Math.min(previous,bound));
                }
            }
            File dir=Store.assetDir(c);
            if (!imageBounds.isEmpty() && !dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create theme assets");
            long total=0, pixels=0;
            while ((entry=zip.getNextEntry())!=null) {
                String name=entry.getName(); Integer bound=imageBounds.get(name);
                if (bound==null || result.files.containsKey(name)) throw new IOException("Unexpected artwork");
                File file=File.createTempFile("asset",bound==0?".font":".png",dir); result.files.put(name,file);
                try (OutputStream out=new FileOutputStream(file)) { total+=copy(zip,out,Math.min(MAX_FILE,MAX_TOTAL-total)); }
                if (bound==0) {
                    if (new Typeface.Builder(file).build()==null) throw new IOException("Invalid theme font");
                } else {
                    pixels+=imagePixels(file,bound);
                    if (pixels>18_000_000L) throw new IOException("Theme images are too large in total");
                }
            }
            if (result.files.size()!=imageBounds.size()) throw new IOException("Missing theme artwork");
            complete=true; return result;
        } finally { if (!complete) result.discard(); }
    }
    private static long imagePixels(File file,int bound) throws IOException {
        BitmapFactory.Options info=new BitmapFactory.Options();
        info.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(file.getPath(),info);
        if (info.outWidth<1 || info.outHeight<1 || info.outWidth>bound || info.outHeight>bound)
            throw new IOException("Invalid theme image dimensions");
        return (long)info.outWidth*info.outHeight;
    }
    private static long copy(InputStream from,OutputStream to,long limit) throws IOException {
        byte[] data=new byte[16384]; long total=0; int n;
        while ((n=from.read(data))!=-1) {
            total+=n; if (total>limit) throw new IOException("Theme size limit exceeded");
            to.write(data,0,n);
        }
        return total;
    }
    private Themes() {}
}
