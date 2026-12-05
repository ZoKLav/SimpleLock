package com.zoeykl.simplelock;

import org.junit.Test;
import java.io.IOException;
import static org.junit.Assert.*;

public class ThemeAndIceTest {
    @Test public void themeAllowsAppearanceButExcludesPrivateState() {
        assertEquals("fill",Themes.field("CLOCK.fill"));
        assertEquals("fontFile",Themes.field("pad11.KEY_LABEL.fontFile"));
        assertNull(Themes.field("pad12.KEY_LABEL.fontFile"));
        assertNull(Themes.field("pad1.CLOCK.fill"));
        assertNull(Themes.field("pin.encrypted"));
        assertNull(Themes.field("ice.contacts"));
        assertNull(Themes.field("owner.message"));
        assertNull(Themes.field("armed"));
        assertNull(Themes.field("coords"));
    }
    @Test public void themeRejectsPathsAndOutOfRangeValues() throws Exception {
        assertEquals("assets/0",Themes.value("image","assets/0"));
        assertEquals(2,Themes.value("align",2));
        for (Object value:new Object[]{"../wallpaper","/sdcard/font","assets/../settings"})
            assertThrows(IOException.class,()->Themes.value("image",value));
        assertThrows(IOException.class,()->Themes.value("align",3));
        assertThrows(IOException.class,()->Themes.value("size",Float.NaN));
    }
    @Test public void analogSettingsArePortable() throws Exception {
        assertEquals("clock.analog",Themes.field("clock.analog"));
        assertEquals("secondWidth",Themes.field("ANALOG.secondWidth"));
        assertEquals(.5f,(Float)Themes.value("secondWidth",.5),0);
        assertEquals("FFCC0022",Themes.value("hour","FFCC0022"));
        assertThrows(IOException.class,()->Themes.value("hourLength",100));
    }
    @Test public void weatherConditionsUseRepresentativeGlyphs() {
        assertEquals("clear",FaceArt.weatherIcon(0));
        assertEquals("partly",FaceArt.weatherIcon(2));
        assertEquals("fog",FaceArt.weatherIcon(45));
        assertEquals("drizzle",FaceArt.weatherIcon(53));
        assertEquals("sleet",FaceArt.weatherIcon(66));
        assertEquals("rain",FaceArt.weatherIcon(82));
        assertEquals("snow",FaceArt.weatherIcon(86));
        assertEquals("storm",FaceArt.weatherIcon(99));
        assertEquals("unknown",FaceArt.weatherIcon(999));
    }
    @Test public void glassOptionsArePortable() throws Exception {
        assertEquals(GlassStyle.ENABLED,Themes.field(GlassStyle.ENABLED));
        assertEquals(true,Themes.value(GlassStyle.ENABLED,true));
        assertEquals(GlassStyle.PLUGGED,Themes.value(GlassStyle.BATTERY_MODE,GlassStyle.PLUGGED));
        assertThrows(IOException.class,()->Themes.value(GlassStyle.BATTERY_MODE,"unknown"));
    }
    @Test public void batteryDistinguishesPluggedInFromCharging() {
        PowerReading plugged=PowerReading.of(8,12,true,false,false);
        assertEquals(67,plugged.percent);
        assertEquals("Plugged in",plugged.status());
        assertEquals("Charging",PowerReading.of(2,10,true,true,false).status());
        assertEquals("Full",PowerReading.of(200,100,true,false,true).status());
        assertEquals(0,PowerReading.of(0,100,false,false,false).percent);
        assertEquals(100,PowerReading.of(200,100,true,false,true).percent);
        assertEquals(-1,PowerReading.of(-1,100,false,false,false).percent);
        assertEquals(-1,PowerReading.of(0,0,false,false,false).percent);
    }
    @Test public void iceNumberCannotContainServiceCodesOrPostDialCommands() {
        assertEquals("+12025550123",IceContacts.normalize("+1 (202) 555-0123"));
        for (String bad:new String[]{"123;456","123,456","*123#","tel:123","1+23","١٢٣","1234567890123456"})
            assertEquals("",IceContacts.normalize(bad));
    }
}
