package com.zoeykl.simplelock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.net.Uri;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

final class Assets {
    Bitmap wallpaper,frostedWallpaper,channelImage;
    Typeface glassClockFont;
    final Map<String,Bitmap> images=new HashMap<>();
    final Map<String,Typeface> fonts=new HashMap<>();

    static Assets load(Context c,Design design) {
        Assets assets=new Assets(); File dir=Store.assetDir(c);
        assets.wallpaper=bitmap(dir,design.wallpaper);
        if (assets.wallpaper==null && design.presetWallpaper!=0)
            assets.wallpaper=BitmapFactory.decodeResource(c.getResources(),design.presetWallpaper);
        if (design.glass) {
            assets.channelImage=bitmap(dir,Store.of(c).getString(GlassOptions.CHANNEL_IMAGE,""));
            String font=Store.of(c).getString(GlassOptions.CLOCK_FONT_FILE,"");
            if (!font.isEmpty()) assets.glassClockFont=loadFont(new File(dir,font),null);
            GlassWallpaper.prepare(assets);
            return assets;
        }
        for (Design.Look look:design.styles.values()) assets.loadStyle(dir,look);
        for (Design.Look look:design.keys) assets.loadStyle(dir,look);
        for (Design.Look look:design.keyLabels) assets.loadStyle(dir,look);
        return assets;
    }
    private void loadStyle(File dir,Design.Look look) {
        if (!look.image.isEmpty() && !images.containsKey(look.image)) images.put(look.image,bitmap(dir,look.image));
        if (!fonts.containsKey(look.fontKey())) {
            Typeface f=look.builtin();
            if (!look.fontFile.isEmpty()) {
                f=loadFont(new File(dir,look.fontFile),f);
            }
            fonts.put(look.fontKey(),f);
        }
    }
    private static Typeface loadFont(File file,Typeface fallback) {
        try { return validateFont(file); } catch (IOException ignored) { return fallback; }
    }

    static Typeface validateFont(File file) throws IOException {
        try {
            Typeface font=new Typeface.Builder(file).build();
            if (font!=null) return font;
        } catch (RuntimeException e) { throw new IOException("Invalid font",e); }
        throw new IOException("Invalid font");
    }

    private static Bitmap bitmap(File dir,String name) {
        return name.isEmpty() ? null : BitmapFactory.decodeFile(new File(dir,name).getPath());
    }
    static File read(Context c,Uri uri,boolean font,boolean wallpaper) throws IOException {
        File dir=Store.assetDir(c);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot open the appearance folder.");
        File file=File.createTempFile("asset",font ? ".font" : ".png",dir);
        boolean ok=false;
        try {
            if (font) {
                try (InputStream in=c.getContentResolver().openInputStream(uri);
                     OutputStream out=new FileOutputStream(file)) {
                    if (in==null) throw new IOException("Cannot open font.");
                    byte[] buffer=new byte[16384]; int n,total=0;
                    while ((n=in.read(buffer))!=-1) {
                        total+=n; if (total>16*1024*1024) throw new IOException("Font exceeds 16 MB.");
                        out.write(buffer,0,n);
                    }
                }
                validateFont(file);
            } else {
                int max=wallpaper?1920:640;
                ImageDecoder.Source source=ImageDecoder.createSource(c.getContentResolver(),uri);
                Bitmap b=ImageDecoder.decodeBitmap(source,(decoder,info,src)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    float scale=Math.min(1f,(float)max/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                try (OutputStream out=new FileOutputStream(file)) {
                    if (!b.compress(Bitmap.CompressFormat.PNG,100,out)) throw new IOException("Cannot save image.");
                } finally { b.recycle(); }
            }
            ok=true; return file;
        } finally { if (!ok) file.delete(); }
    }
    static void use(Context c,String key,File file) {
        String old=Store.of(c).getString(key,"");
        boolean ok=file==null ? Store.of(c).edit().remove(key).commit()
            : Store.of(c).edit().putString(key,file.getName()).commit();
        if (ok && !old.isEmpty() && !Store.of(c).getAll().containsValue(old))
            new File(Store.assetDir(c),old).delete();
        if (!ok && file!=null) file.delete();
    }
}
