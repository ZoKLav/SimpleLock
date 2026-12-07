package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.net.Uri;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.*;
import com.zoeykl.simplelock.GlassOptions.Tone;

final class Themes {
    private static final int MAX_FILE=16*1024*1024, MAX_TOTAL=64*1024*1024;
    private static final Set<String> COLORS=new HashSet<>(Arrays.asList("top","bottom","veil","fill","edge","marks","numerals","hour","minute","second","center","frameFill","frameEdge","cardFill","cardEdge"));
    private static final Set<String> FIELDS=new HashSet<>(Arrays.asList(
        "x","y","w","h","size","line","radius","fill","edge","align","font","visible","image","fontFile","frame","frameFill","frameEdge","frameRadius","frameLine","cardFill","cardEdge"));
    private static final java.util.regex.Pattern PART=java.util.regex.Pattern.compile("(?:pad(?:[0-9]|1[01])\\.)?([A-Z_]+)\\.([a-zA-Z]+)");
    static final String WALLPAPER_PRESET="wallpaper.preset";

    private static final class Preset {
        final String name,id;
        final int artwork;
        final String top,bottom,surface,rim,accent,text,icon,pinVeil,pressedKey;

        Preset(String name,String id,int artwork,String top,String bottom,String surface,String rim,
               String accent,String text,String icon,String pinVeil,String pressedKey) {
            this.name=name;
            this.id=id;
            this.artwork=artwork;
            this.top=top;
            this.bottom=bottom;
            this.surface=surface;
            this.rim=rim;
            this.accent=accent;
            this.text=text;
            this.icon=icon;
            this.pinVeil=pinVeil;
            this.pressedKey=pressedKey;
        }
    }

    private static final Preset[] BUNDLED={
        new Preset("Red & black","red",R.drawable.preset_red,
            "241013","09090A","26191D","79303D","DE405C","F9DEE3","0F080A","000000","DE405C"),
        new Preset("Lavender & dark grey","lavender",R.drawable.preset_lavender,
            "302C38","18171A","302D35","736683","C9AFFF","F1EAF9","2B2238","000000","C9AFFF"),
        new Preset("Neutral greys","grey",R.drawable.preset_grey,
            "353535","141414","2F2F2F","666666","C0C0C0","F2F2F2","242424","000000","C0C0C0"),
        new Preset("Blue Lightning","blue_lightning",R.drawable.preset_blue_lightning,
            "081529","03060C","071C3E","176BEF","209BFF","D7F4FF","06192F","03060C","1450A7"),
        new Preset("Green Forest","green_forest",R.drawable.preset_green_forest,
            "14381B","061C0D","183F19","488B25","8DEB34","D6FFB1","123512","061C0D","286E24"),
        new Preset("Yellow Summer","yellow_summer",R.drawable.preset_yellow_summer,
            "46360E","201707","574312","57767F","FFC83B","FFF1AF","372800","201707","7B5603"),
        new Preset("Black & Gold Luxury","black_gold_luxury",R.drawable.preset_black_gold_luxury,
            "12110F","070706","1C1915","917044","DFB85D","F8E9BB","261A0A","070706","5B451B"),
        new Preset("Pink Pupper","pink_pupper",R.drawable.preset_pink_pupper,
            "4A092A","260717","621938","D63C79","FF3993","FFD2E6","420A25","260717","91134E"),
        new Preset("Brown Truck","brown_truck",R.drawable.preset_brown_truck,
            "39251B","1A100B","493020","80533D","B98156","EAC5A3","2B1A10","1A100B","6A452C"),
        new Preset("Cyberpunk Cyangenta","cyberpunk_cyangenta",R.drawable.preset_cyberpunk_cyangenta,
            "181126","0B0916","162337","10CDE4","F535BA","BBF6FA","1B0924","0B0916","793369")
    };

    static final String[] PRESETS=new String[BUNDLED.length];
    static final String[] WALLPAPER_NAMES=new String[BUNDLED.length+1];
    static final String[] WALLPAPER_IDS=new String[BUNDLED.length+1];
    static {
        WALLPAPER_NAMES[0]="Default";
        WALLPAPER_IDS[0]="";
        for (int i=0;i<BUNDLED.length;i++) {
            Preset preset=BUNDLED[i];
            PRESETS[i]=preset.name;
            WALLPAPER_NAMES[i+1]=preset.name;
            WALLPAPER_IDS[i+1]=preset.id;
        }
    }

    static void preset(Context c,int index) {
        Preset palette=BUNDLED[index];
        SharedPreferences p=Store.of(c);
        SharedPreferences.Editor e=p.edit().putString("top",palette.top).putString("bottom",palette.bottom)
            .putString("veil","B8"+palette.pinVeil).putString(WALLPAPER_PRESET,palette.id);
        for (String key:p.getAll().keySet()) if (key.startsWith("pad") && field(key)!=null
            && COLORS.contains(field(key))) e.remove(key);
        for (Design.Part part:Design.Part.values()) {
            String fill=palette.text,edge="000000";
            switch (part) {
                case THUMB: fill=palette.accent; edge=palette.text; break;
                case TRACK: case PANEL: case KEY: fill=palette.surface; edge=palette.rim; break;
                case WEATHER_ICON: case TARGET: fill=palette.accent; break;
                case HANDLE_ICON: fill=palette.icon; break;
                default: break;
            }
            if (part==Design.Part.BATTERY) {
                e.putString(part.key("fill"),"FF"+palette.accent).putString(part.key("edge"),"FF"+palette.rim);
                continue;
            }
            if (part==Design.Part.ANALOG) {
                e.putString(part.key("fill"),"B0"+palette.surface).putString(part.key("edge"),"FF"+palette.rim);
                for (int i=0;i<AnalogClock.COLOR_KEYS.length;i++) e.putString(
                    part.key(AnalogClock.COLOR_KEYS[i]),"FF"+(i>=4?palette.accent:palette.text));
                continue;
            }
            e.putString(part.key("fill"),"FF"+fill).putString(part.key("edge"),part.kind==Design.Kind.SURFACE?"FF"+edge:"00000000");
        }
        glassColors(e,palette.top,Tone.HEADER,Tone.FOOTER,Tone.PIN_PANEL);
        glassColors(e,palette.bottom,Tone.STATUS_SURFACE,Tone.PIN_VEIL);
        glassColors(e,palette.surface,Tone.CHANNEL,Tone.UNLIT,Tone.PIN_KEY,Tone.FLIP_CARD);
        glassColors(e,palette.rim,Tone.CHANNEL_RIM,Tone.HANDLE_RIM,Tone.SHELL,Tone.ICE,Tone.FLIP_EDGE);
        glassColors(e,palette.accent,Tone.HEADER_RIM,Tone.FOOTER_RIM,Tone.HANDLE,Tone.FILLED);
        glassColors(e,palette.text,Tone.STATUS_TEXT,Tone.CLOCK,Tone.DATE,Tone.SLIDE_LABEL,Tone.LOW,Tone.POWER_TEXT,Tone.PIN_TEXT);
        glassColors(e,palette.icon,Tone.ARROW);
        glassColors(e,palette.pressedKey,Tone.PIN_PRESS);
        e.apply();
    }

    private static void glassColors(SharedPreferences.Editor edit,String rgb,Tone... tones) {
        for (Tone tone:tones) edit.putString(tone.key,tone.initial.substring(0,2)+rgb);
    }

    static int wallpaperResource(String id) {
        for (Preset preset:BUNDLED) if (preset.id.equals(id)) return preset.artwork;
        return 0;
    }

    static String field(String key) {
        switch (key) {
            case GlassOptions.CLOCK_FONT_FILE: return "fontFile";
            case "top": case "bottom": case "veil": case "wallpaper": case "fit": case "clock.analog":
            case WALLPAPER_PRESET: case "clock.flip":
            case GlassStyle.ENABLED: case GlassStyle.BATTERY_MODE:
            case GlassOptions.CHANNEL_IMAGE: case GlassOptions.CHANNEL_FIT:
            case GlassOptions.CHANNEL_SHAPE: case GlassOptions.HANDLE_SHAPE:
            case GlassOptions.BATTERY_VISIBILITY: case GlassOptions.CLOCK_FONT:
            case GlassOptions.CLOCK_PATTERN: case GlassOptions.DATE_PATTERN: case GlassOptions.SLIDER_TEXT:
            case GlassOptions.WEATHER_VISIBLE: case GlassOptions.STATUS_VISIBLE: case GlassOptions.SLIDER_SHIMMER: case GlassOptions.CLOCK_STYLE:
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
            if (m.group(2).startsWith("frame") && !part.hasFrame()) return null;
            if (m.group(2).startsWith("card") && part!=Design.Part.CLOCK) return null;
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
        if (Arrays.asList("visible","frame","clock.analog","clock.flip","ticks","numbers","seconds",GlassStyle.ENABLED,
            GlassOptions.WEATHER_VISIBLE,GlassOptions.STATUS_VISIBLE,GlassOptions.SLIDER_SHIMMER).contains(field) && value instanceof Boolean) return value;
        if (WALLPAPER_PRESET.equals(field) && Arrays.asList(WALLPAPER_IDS).contains(value)) return value;
        if (field.equals(GlassStyle.BATTERY_MODE) && Arrays.asList(GlassStyle.ALWAYS,GlassStyle.PLUGGED,GlassStyle.HIDDEN).contains(value)) return value;
        if ((field.equals("fit") || field.equals(GlassOptions.CHANNEL_FIT)) && Arrays.asList(GlassOptions.IMAGE_FITS).contains(value)) return value;
        if (field.equals("font") && Arrays.asList("sans-serif","sans-serif-light","sans-serif-medium","sans-serif-condensed",
            "serif","monospace","casual","cursive").contains(value)) return value;
        if ((field.equals(GlassOptions.CHANNEL_SHAPE) || field.equals(GlassOptions.HANDLE_SHAPE))
            && Arrays.asList(GlassOptions.SHAPES).contains(value)) return value;
        if (field.equals(GlassOptions.CLOCK_FONT) && Arrays.asList(GlassOptions.FAMILIES).contains(value)) return value;
        if (field.equals(GlassOptions.CLOCK_STYLE) && Arrays.asList(GlassOptions.CLOCK_STYLES).contains(value)) return value;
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
                case "x": case "y": case "radius": case "frameRadius": if (number>=0 && number<=100) return (float)number; break;
                case "w": if (number>=5 && number<=100) return (float)number; break;
                case "h": if (number>=12 && number<=660) return (float)number; break;
                case "size": if (number>=5 && number<=200) return (float)number; break;
                case "hourWidth": case "minuteWidth": case "secondWidth": if (number>=.5 && number<=12) return (float)number; break;
                case "hourLength": case "minuteLength": case "secondLength": if (number>=15 && number<=96) return (float)number; break;
                case "line": case "frameLine": if (number>=0 && number<=12) return (float)number; break;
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
                    Assets.validateFont(file);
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
