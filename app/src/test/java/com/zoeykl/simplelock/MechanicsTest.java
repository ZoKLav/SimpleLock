package com.zoeykl.simplelock;

import org.junit.Test;
import static org.junit.Assert.*;

public class MechanicsTest {
    @Test public void leftHandleCrossesOnceAndKeepsTheGrabOffset() {
        Mechanics.Slide s=new Mechanics.Slide(); s.configure(10,90,67); s.grab(15);
        assertFalse(s.move(71)); assertTrue(s.move(72)); assertFalse(s.move(92));
        s.cancel(); assertEquals(10f,s.position,0); assertFalse(s.move(80));
    }
    @Test public void earlyReleaseAndDirectionChange() {
        Mechanics.Slide s=new Mechanics.Slide(); s.configure(90,10,33); s.grab(90);
        assertFalse(s.move(39)); s.cancel(); assertEquals(90f,s.position,0);
        s.grab(91); assertTrue(s.move(33));
    }
    @Test public void thresholdRemainsReachableWithWideHandle() {
        Mechanics.Slide s=new Mechanics.Slide(); s.configure(30,70,99);
        s.grab(30); assertTrue(s.move(71)); assertEquals(70f,s.position,0);
    }
    @Test public void distinctCornersAnyOrder() {
        Mechanics.Corners c=new Mechanics.Corners();
        assertFalse(c.tap(3,100)); assertFalse(c.tap(1,101)); assertFalse(c.tap(1,102));
        assertFalse(c.tap(0,104)); assertTrue(c.tap(2,110)); assertFalse(c.tap(2,111));
    }
    @Test public void unrelatedTouchesAndExpiryResetTheSet() {
        Mechanics.Corners c=new Mechanics.Corners();
        c.tap(0,0); c.tap(1,1); c.tap(2,2); assertFalse(c.tap(3,8001));
        c.tap(0,8002); c.tap(1,8003); assertFalse(c.tap(-1,8004)); assertFalse(c.tap(2,8005));
    }
    @Test public void insetAndScaledHitAreasStayDistinct() {
        for (float d:new float[]{1,1.5f,3,4}) {
            float l=2*d,t=30*d,r=358*d,b=760*d;
            assertEquals(0,Mechanics.Corners.hit(l+20*d,t+18*d,l,t,r,b,d));
            assertEquals(1,Mechanics.Corners.hit(r-12*d,0,l,t,r,b,d));
            assertEquals(2,Mechanics.Corners.hit(0,b+18*d,l,t,r,b,d));
            assertEquals(3,Mechanics.Corners.hit(r-10*d,b-10*d,l,t,r,b,d));
            assertEquals(-1,Mechanics.Corners.hit(r/2,b/2,l,t,r,b,d));
        }
        assertEquals(-1,Mechanics.Corners.hit(28,28,0,0,56,56,4));
    }
    @Test public void saltedPinDerivationAndLeadingZeros() throws Exception {
        assertTrue(Pin.valid("0042")); assertFalse(Pin.valid("12a4")); assertFalse(Pin.valid("123"));
        byte[] salt=new byte[16]; char[] input="0042".toCharArray();
        byte[] first=Pin.derive(input,salt);
        assertEquals(32,first.length); assertEquals(0,input[0]); assertArrayEquals(first,Pin.derive("0042".toCharArray(),salt));
        salt[0]=1; assertFalse(java.util.Arrays.equals(first,Pin.derive("0042".toCharArray(),salt)));
    }
}
