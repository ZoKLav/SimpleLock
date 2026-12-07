package com.zoeykl.simplelock;

import android.content.Context;
import android.graphics.*;
import android.util.TypedValue;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;


final class FaceArt {
    private final Context c;
    private final Design design;
    private final float d;
    private final Paint p=new Paint();
    Assets assets=new Assets();
    private Shader sky;
    private int skyHeight=-1;
    private StaticLayout ownerLayout;
    private final RectF ownerBox=new RectF();
    private Typeface ownerFont;
    FaceArt(Context c,Design design) { this.c=c; this.design=design; d=c.getResources().getDisplayMetrics().density; }

    private void pen(int color,Paint.Style style,float width) {
        p.reset(); p.setAntiAlias(true); p.setFilterBitmap(true); p.setColor(color);
        p.setStyle(style); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
    }
    void background(Canvas cv,int w,int h,boolean pin) {
        if (h<1 || w<1) return;
        if (skyHeight!=h) {
            sky=new LinearGradient(0,0,0,h,design.top,design.bottom,Shader.TileMode.CLAMP); skyHeight=h;
        }
        cv.drawColor(Color.BLACK);
        pen(Color.WHITE,Paint.Style.FILL,0); p.setShader(sky); cv.drawRect(0,0,w,h,p); p.setShader(null);
        if (assets.wallpaper!=null) picture(cv,assets.wallpaper,new RectF(0,0,w,h),design.fit);
        if (pin) cv.drawColor(design.veil);
    }
    private void picture(Canvas cv,Bitmap b,RectF box,String fit) {
        if (b==null || box.isEmpty()) return;
        RectF to=new RectF(box);
        if (!fit.equals("Stretch")) {
            float a=box.width()/b.getWidth(),v=box.height()/b.getHeight();
            float scale=fit.equals("Fit")?Math.min(a,v):Math.max(a,v);
            float hw=b.getWidth()*scale/2,hh=b.getHeight()*scale/2;
            to.set(box.centerX()-hw,box.centerY()-hh,box.centerX()+hw,box.centerY()+hh);
        }
        pen(Color.WHITE,Paint.Style.FILL,0);
        cv.save(); cv.clipRect(box); cv.drawBitmap(b,null,to,p); cv.restore();
    }
    void surface(Canvas cv,Design.Part part,RectF r) { surface(cv,design.get(part),r); }
    void surface(Canvas cv,Design.Look s,RectF r) {
        float rad=Math.min(s.radius*d,Math.min(r.width(),r.height())/2);
        pen(s.fill,Paint.Style.FILL,0); cv.drawRoundRect(r,rad,rad,p);
        Bitmap image=assets.images.get(s.image);
        if (image!=null) {
            Path clip=new Path(); clip.addRoundRect(r,rad,rad,Path.Direction.CW);
            cv.save(); cv.clipPath(clip); picture(cv,image,r,"Crop"); cv.restore();
        }
        if (s.line>0 && Color.alpha(s.edge)>0) {
            float line=Math.min(s.line*d,Math.min(r.width(),r.height())/2);
            RectF inset=new RectF(r); inset.inset(line/2,line/2);
            pen(s.edge,Paint.Style.STROKE,line); cv.drawRoundRect(inset,Math.max(0,rad-line/2),Math.max(0,rad-line/2),p);
        }
    }
    Typeface font(Design.Look style) {
        Typeface loaded=assets.fonts.get(style.fontKey());
        return loaded==null?style.builtin():loaded;
    }
    void frame(Canvas canvas,RectF box,int fill,int rim,float radius,float width) {
        if (box.isEmpty()) return;
        float line=Math.min(width*d,Math.min(box.width(),box.height())/4);
        float corner=Math.min(radius*d,box.height()/2);
        pen(fill,Paint.Style.FILL,0);
        p.setShader(new LinearGradient(0,box.top,0,box.bottom,
            new int[]{shade(fill,0,.45f),fill,shade(fill,0,.23f),shade(fill,255,.09f)},
            new float[]{0,.34f,.57f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(box,corner,corner,p);
        if (line>0) {
            RectF edge=new RectF(box);
            edge.inset(line/2,line/2);
            pen(rim,Paint.Style.STROKE,line);
            p.setShader(new LinearGradient(0,edge.top,0,edge.bottom,
                new int[]{shade(rim,255,.35f),shade(rim,0,.42f),rim},null,Shader.TileMode.CLAMP));
            canvas.drawRoundRect(edge,Math.max(0,corner-line/2),Math.max(0,corner-line/2),p);
        }
    }
    private static int shade(int color,int target,float amount) {
        float keep=1-amount;
        return Color.argb(Color.alpha(color),Math.round(Color.red(color)*keep+target*amount),
            Math.round(Color.green(color)*keep+target*amount),Math.round(Color.blue(color)*keep+target*amount));
    }
    void text(Canvas cv,Design.Part part,RectF box,String value) { text(cv,design.get(part),box,value); }
    void text(Canvas cv,Design.Look s,RectF box,String value) {
        if (!s.visible || value.isEmpty() || box.isEmpty()) return;
        Bitmap bg=assets.images.get(s.image); if (bg!=null) picture(cv,bg,box,"Crop");
        pen(s.fill,Paint.Style.FILL,0);
        p.setTypeface(font(s));
        float preferred=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,s.size,c.getResources().getDisplayMetrics());
        p.setTextSize(preferred);
        float stroke=s.line*d, pad=Math.max(d,stroke);
        float scale=Math.min(1,Math.min(Math.max(1,box.width()-2*pad)/Math.max(1,p.measureText(value)),
            Math.max(1,box.height()-2*pad)/(p.descent()-p.ascent())));
        p.setTextSize(Math.max(1,preferred*scale));
        float x=s.align==0?box.left+pad:s.align==2?box.right-pad:box.centerX();
        p.setTextAlign(s.align==0?Paint.Align.LEFT:s.align==2?Paint.Align.RIGHT:Paint.Align.CENTER);
        float y=box.centerY()-(p.ascent()+p.descent())/2;
        if (stroke>0 && Color.alpha(s.edge)>0) {
            p.setColor(s.edge); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*stroke); cv.drawText(value,x,y,p);
        }
        p.setColor(s.fill); p.setStyle(Paint.Style.FILL); cv.drawText(value,x,y,p);
    }
    void message(Canvas cv,RectF box,String value,float scroll) {
        Design.Look style=design.get(Design.Part.OWNER);
        if (!style.visible || value.isEmpty() || box.width()<4 || box.height()<4) return;
        Bitmap backdrop=assets.images.get(style.image);
        if (backdrop!=null) picture(cv,backdrop,box,"Crop");
        Typeface font=assets.fonts.get(style.fontKey());
        if (ownerLayout==null || !ownerBox.equals(box) || ownerFont!=font) {
            ownerBox.set(box); ownerFont=font;
            TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(font==null?style.builtin():font);
            paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,style.size,c.getResources().getDisplayMetrics()));
            Layout.Alignment align=style.align==1?Layout.Alignment.ALIGN_CENTER:
                style.align==2?Layout.Alignment.ALIGN_OPPOSITE:Layout.Alignment.ALIGN_NORMAL;
            int width=Math.max(1,(int)(box.width()-4*d));
            ownerLayout=StaticLayout.Builder.obtain(value,0,value.length(),paint,width)
                .setIncludePad(false).setAlignment(align).build();
        }
        cv.save(); cv.clipRect(box);
        float overflow=messageOverflow();
        float top=overflow==0?box.centerY()-ownerLayout.getHeight()/2f:box.top+d-Math.min(scroll,overflow);
        cv.translate(box.left+2*d,top);
        TextPaint paint=ownerLayout.getPaint();
        if (style.line>0 && Color.alpha(style.edge)>0) {
            paint.setColor(style.edge); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2*d*style.line);
            ownerLayout.draw(cv);
        }
        paint.setColor(style.fill); paint.setStyle(Paint.Style.FILL); ownerLayout.draw(cv); cv.restore();
    }

    float messageOverflow() {
        return ownerLayout==null?0:Math.max(0,ownerLayout.getHeight()+2*d-ownerBox.height());
    }
    private static Path icon(String kind,boolean day,boolean reverse) {
        Path path=new Path();
        if (kind.equals("lock")) {
            path.addRoundRect(new RectF(5,10,19,21),2,2,Path.Direction.CW);
            path.moveTo(8,10); path.lineTo(8,7); path.cubicTo(8,1,16,1,16,7); path.lineTo(16,10);
            path.moveTo(12,14); path.lineTo(12,17);
        } else if (kind.equals("arrows")) {
            for (int i=0;i<2;i++) {
                float x=reverse ? 11+i*8 : 4+i*8, t=reverse?-1:1;
                path.moveTo(x,6); path.lineTo(x+t*6,12); path.lineTo(x,18);
            }
        } else if (kind.equals("unknown")) {
            path.moveTo(7,15); path.lineTo(17,15);
        } else if (kind.equals("clear")) {
            if (day) sun(path,12,12,4.5f);
            else moon(path,12,12,9);
        } else {
            if (kind.equals("partly")) {
                if (day) sun(path,16,7,3.2f); else moon(path,16,6,5);
            }
            path.moveTo(6,16); path.cubicTo(0,16,1,9,6,9);
            path.cubicTo(7,3,16,4,17,10); path.cubicTo(23,9,24,16,18,16); path.close();
            if (kind.equals("rain")) {
                for (int i=0;i<3;i++) { path.moveTo(7+i*5,19); path.lineTo(5.5f+i*5,22); }
            } else if (kind.equals("drizzle")) {
                for (int i=0;i<3;i++) path.addCircle(7+i*5,20+i%2,.38f,Path.Direction.CW);
            } else if (kind.equals("snow") || kind.equals("sleet")) {
                for (int i=0;i<3;i++) {
                    float x=6+i*6,y=21;
                    if (kind.equals("sleet") && i==1) { path.moveTo(x+1,y-2); path.lineTo(x-1,y+2); }
                    else {
                        path.moveTo(x-1.6f,y); path.lineTo(x+1.6f,y);
                        path.moveTo(x,y-1.6f); path.lineTo(x,y+1.6f);
                    }
                }
            } else if (kind.equals("fog")) {
                path.moveTo(3,19); path.lineTo(17,19); path.moveTo(7,22); path.lineTo(21,22);
            } else if (kind.equals("storm")) {
                path.moveTo(13,15); path.lineTo(10,20); path.lineTo(14,20); path.lineTo(12,24);
            }
        }
        return path;
    }
    private static void moon(Path path,float x,float y,float r) {
        path.moveTo(x+r*.43f,y-r);
        path.cubicTo(x-r*.7f,y-r*1.18f,x-r*1.28f,y+r*.48f,x-r*.1f,y+r*.91f);
        path.cubicTo(x+r*.43f,y+r*1.08f,x+r*.9f,y+r*.8f,x+r,y+r*.46f);
        path.cubicTo(x+r*.1f,y+r*.55f,x-r*.15f,y-r*.35f,x+r*.43f,y-r);
    }
    private static void sun(Path path,float x,float y,float r) {
        path.addCircle(x,y,r,Path.Direction.CW);
        for (int k=0;k<8;k++) {
            double a=k*Math.PI/4; float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
            path.moveTo(x+dx*(r+2),y+dy*(r+2)); path.lineTo(x+dx*(r+4.5f),y+dy*(r+4.5f));
        }
    }
    static String weatherIcon(int code) {
        switch (code) {
            case 0: case 1: return "clear";
            case 2: return "partly";
            case 3: return "cloud";
            case 45: case 48: return "fog";
            case 51: case 53: case 55: return "drizzle";
            case 56: case 57: case 66: case 67: return "sleet";
            case 61: case 63: case 65: case 80: case 81: case 82: return "rain";
            case 71: case 73: case 75: case 77: case 85: case 86: return "snow";
            case 95: case 96: case 99: return "storm";
            default: return "unknown";
        }
    }
    void glyph(Canvas cv,Design.Part part,RectF region,String type,boolean day,boolean reverse) {
        Design.Look s=design.get(part);
        if (!s.visible || region.isEmpty()) return;
        float size=Math.min(s.size*d,Math.min(region.width(),region.height()));
        RectF r=new RectF(region.centerX()-size/2,region.centerY()-size/2,
            region.centerX()+size/2,region.centerY()+size/2);
        Bitmap image=assets.images.get(s.image);
        if (image!=null) { picture(cv,image,r,"Fit"); return; }
        Path path=icon(type,day,reverse);
        cv.save(); cv.translate(r.left,r.top); cv.scale(size/24,size/24);
        if (s.line>0 && Color.alpha(s.edge)>0) {
            pen(s.edge,Paint.Style.STROKE,1.8f+2*s.line*d*24/size); cv.drawPath(path,p);
        }
        pen(s.fill,Paint.Style.STROKE,1.8f); cv.drawPath(path,p); cv.restore();
    }
}
