package com.zoeykl.simplelock;

final class Mechanics {
    static float clamp(float value, float low, float high) {
        return Math.max(low, Math.min(value,high));
    }

    static final class Slide {
        float start, end, threshold, position, offset;
        boolean dragging;
        void configure(float start, float end, float target) {
            this.start=start; this.end=end;
            float span=end-start;
            float portion=span==0 ? 1 : clamp((target-start)/span,.15f,1);
            threshold=start+span*portion;
            cancel();
        }
        void grab(float coordinate) { dragging=true; offset=coordinate-position; }
        boolean move(float coordinate) {
            if (!dragging || start==end) return false;
            position=clamp(coordinate-offset,Math.min(start,end),Math.max(start,end));
            boolean crossed=end>start ? position>=threshold : position<=threshold;
            if (crossed) dragging=false;
            return crossed;
        }
        void cancel() { dragging=false; position=start; }
    }

    static final class Corners {
        private int mask;
        private long first;
        static final long WINDOW_MS=8000;
        // Inset bounds also admit taps between the safe area and the physical edge.
        static int hit(float x,float y,float left,float top,float right,float bottom,float density) {
            float shortSide=Math.min(right-left,bottom-top);
            if (shortSide<=0 || density<=0) return -1;
            float reach=Math.min(shortSide*.20f,clamp(shortSide*.105f,32*density,60*density));
            int col=x<=left+reach ? 0 : x>=right-reach ? 1 : -1;
            int row=y<=top+reach ? 0 : y>=bottom-reach ? 1 : -1;
            return row<0 || col<0 ? -1 : 2*row+col;
        }
        boolean tap(int corner,long now) {
            if (corner<0 || corner>3) { clear(); return false; }
            if (mask==0 || now-first>WINDOW_MS || now<first) { mask=0; first=now; }
            mask |= 1<<corner;
            if (mask!=15) return false;
            clear(); return true;
        }
        void clear() { mask=0; first=0; }
    }
    private Mechanics() {}
}
