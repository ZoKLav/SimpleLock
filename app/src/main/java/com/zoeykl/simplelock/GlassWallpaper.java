package com.zoeykl.simplelock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** The glass panes sample the same wallpaper placement as the clear space around them. */
final class GlassWallpaper {
    private static final int SAMPLE_SIDE=280;
    private static Bitmap defaultImage;
    private static Bitmap defaultBlur;

    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF picture=new RectF();
    private Bitmap sharp,blurred;
    private Shader darkening,background;
    private int width,height;
    private String scale="Crop";

    static void prepare(Assets assets) {
        if (assets.wallpaper==null) {
            synchronized (GlassWallpaper.class) {
                if (defaultImage==null) {
                    defaultImage=aurora();
                    defaultBlur=blur(defaultImage);
                }
                assets.wallpaper=defaultImage;
                assets.frostedWallpaper=defaultBlur;
            }
        } else {
            assets.frostedWallpaper=blur(assets.wallpaper);
        }
    }

    void draw(Canvas canvas,Assets assets,String fit,int w,int h,int veil) {
        if (w<1 || h<1) return;
        if (width!=w || height!=h || sharp!=assets.wallpaper || !fit.equals(scale)) {
            width=w;
            height=h;
            sharp=assets.wallpaper;
            blurred=assets.frostedWallpaper;
            scale=fit;
            position(w,h);
            background=new LinearGradient(0,0,w*.72f,h,
                new int[]{0xFF082336,0xFF123F54,0xFF0A1C2F},null,Shader.TileMode.CLAMP);
            darkening=new LinearGradient(0,0,0,h,new int[]{0x27000000,0x00000000,0x67000000},
                new float[]{0,.52f,1},Shader.TileMode.CLAMP);
        }
        useShader(background);
        canvas.drawRect(0,0,w,h,paint);
        if (sharp!=null) drawImage(canvas,sharp,255);
        useShader(darkening);
        canvas.drawRect(0,0,w,h,paint);
        if (Color.alpha(veil)>0) canvas.drawColor(veil);
        paint.setShader(null);
    }

    /** The caller clips to the glass shape before sampling. */
    void frost(Canvas canvas,int opacity) {
        if (blurred!=null) drawImage(canvas,blurred,opacity);
    }

    private void position(int w,int h) {
        picture.set(0,0,w,h);
        if (sharp==null || scale.equals("Stretch")) return;
        float sx=(float)w/sharp.getWidth(),sy=(float)h/sharp.getHeight();
        float factor=scale.equals("Fit")?Math.min(sx,sy):Math.max(sx,sy);
        float imageWidth=sharp.getWidth()*factor,imageHeight=sharp.getHeight()*factor;
        picture.set((w-imageWidth)/2,(h-imageHeight)/2,(w+imageWidth)/2,(h+imageHeight)/2);
    }

    private void drawImage(Canvas canvas,Bitmap image,int alpha) {
        paint.setShader(null);
        paint.setColor(Color.WHITE);
        paint.setAlpha(alpha);
        canvas.drawBitmap(image,null,picture,paint);
    }

    private void useShader(Shader shader) {
        paint.setColor(Color.WHITE);
        paint.setShader(shader);
    }

    private static Bitmap aurora() {
        Bitmap bitmap=Bitmap.createBitmap(420,760,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bitmap);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(14,0,356,760,
            new int[]{0xFF071737,0xFF0E3768,0xFF0A5066,0xFF081C36,0xFF040D24},
            new float[]{0,.26f,.52f,.78f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,420,760,p);

        p.setShader(new RadialGradient(343,368,330,new int[]{0xA548E2CF,0x4D24BDCD,0x0024BDCD},
            new float[]{0,.45f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,420,760,p);
        p.setShader(new RadialGradient(40,241,255,new int[]{0x83699FFF,0x274988FA,0x004988FA},
            new float[]{0,.56f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,420,760,p);

        Path sweep=new Path();
        sweep.moveTo(-46,520);
        sweep.cubicTo(89,298,239,248,469,288);
        sweep.cubicTo(273,285,149,375,-37,620);
        sweep.close();
        p.setShader(new LinearGradient(90,309,191,518,
            new int[]{0x1943DCFE,0xA86AF8E4,0x8B24BFC6,0x0013D8B3},
            new float[]{0,.43f,.62f,1},Shader.TileMode.CLAMP));
        c.drawPath(sweep,p);

        sweep.reset();
        sweep.moveTo(-29,575);
        sweep.cubicTo(193,472,192,285,446,331);
        sweep.cubicTo(288,364,271,504,-41,664);
        sweep.close();
        p.setShader(new LinearGradient(144,357,237,610,
            new int[]{0x1FA3F7FF,0x7E22CDD5,0x51367BD9,0x003E86F6},null,Shader.TileMode.CLAMP));
        c.drawPath(sweep,p);

        sweep.reset();
        sweep.moveTo(-25,526);
        sweep.cubicTo(100,405,177,311,412,315);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        p.setShader(new LinearGradient(0,440,390,312,
            new int[]{0x0072B9EF,0x94BBFFF8,0x0472FFE5},null,Shader.TileMode.CLAMP));
        c.drawPath(sweep,p);
        return bitmap;
    }

    private static Bitmap blur(Bitmap original) {
        float ratio=Math.min(1f,(float)SAMPLE_SIDE/Math.max(original.getWidth(),original.getHeight()));
        int w=Math.max(1,Math.round(original.getWidth()*ratio));
        int h=Math.max(1,Math.round(original.getHeight()*ratio));
        Bitmap sample=Bitmap.createScaledBitmap(original,w,h,true);
        int[] pixels=new int[w*h],work=new int[pixels.length];
        sample.getPixels(pixels,0,w,0,0,w,h);
        if (sample!=original) sample.recycle();
        for (int i=0;i<pixels.length;i++) {
            int value=pixels[i],a=value>>>24;
            pixels[i]=Color.argb(a,Color.red(value)*a/255,Color.green(value)*a/255,Color.blue(value)*a/255);
        }
        int radius=Math.max(2,Math.round(Math.min(w,h)*.055f));
        for (int i=0;i<3;i++) {
            blurAxis(pixels,work,w,h,1,w,radius);
            blurAxis(work,pixels,h,w,w,1,radius);
        }
        for (int i=0;i<pixels.length;i++) {
            int value=pixels[i],a=value>>>24;
            pixels[i]=a==0?0:Color.argb(a,Color.red(value)*255/a,Color.green(value)*255/a,Color.blue(value)*255/a);
        }
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
    }

    private static void blurAxis(int[] source,int[] dest,int length,int count,int step,int lineStep,int radius) {
        int window=radius*2+1;
        for (int line=0;line<count;line++) {
            int start=line*lineStep,a=0,r=0,g=0,b=0;
            for (int offset=-radius;offset<=radius;offset++) {
                int p=source[start+Math.min(length-1,Math.max(0,offset))*step];
                a+=p>>>24; r+=Color.red(p); g+=Color.green(p); b+=Color.blue(p);
            }
            for (int i=0;i<length;i++) {
                dest[start+i*step]=Color.argb(a/window,r/window,g/window,b/window);
                int remove=source[start+Math.max(0,i-radius)*step];
                int add=source[start+Math.min(length-1,i+radius+1)*step];
                a+=(add>>>24)-(remove>>>24);
                r+=Color.red(add)-Color.red(remove);
                g+=Color.green(add)-Color.green(remove);
                b+=Color.blue(add)-Color.blue(remove);
            }
        }
    }
}
