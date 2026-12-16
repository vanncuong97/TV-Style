package com.tvstyle.app;
import android.app.Application;
import android.net.Uri;
import android.os.*;
import java.nio.file.Files;
import java.time.*;
import java.util.Arrays;
import java.util.concurrent.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;
import static org.junit.Assert.*;

// Instrument app packages so System.currentTimeMillis() follows Robolectric's
// virtual clock, including UTC+7 hour boundaries. No network requests.
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk={34}, qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi",
    instrumentedPackages={"com.tvstyle.app"}, shadows={WeatherUiTest.Rename.class},
    manifest=org.robolectric.annotation.Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ClockRefresh220Test {
    private Application app;
    private static final int DATA=WallpaperExport.DATA_CHANGED, PREFS=WallpaperExport.PREFS_CHANGED;
    private static final long START=LocalDate.now(ZoneOffset.ofHours(7)).atTime(10,59,40).toInstant(ZoneOffset.ofHours(7)).toEpochMilli();
    @Before public void setup() throws Exception {
        app=RuntimeEnvironment.getApplication();
        ShadowSystemClock.advanceBy(START-SystemClock.uptimeMillis(),TimeUnit.MILLISECONDS);
        var f=WeatherUiTest.class.getDeclaredMethod("setup");
        f.setAccessible(true); f.invoke(new WeatherUiTest());
        fresh(); assertEquals(START,Weather.cached(app).fetched);
        assertEquals(20080,WallpaperExport.nextTick(WallpaperExport.MINUTE));
    }
    private int count(int reason){
        return (int)Shadows.shadowOf(app).getBroadcastIntents().stream()
                .filter(i -> Weather.LAUNCHER.equals(i.getPackage()))
                .filter(i -> "tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED".equals(i.getAction()))
                .filter(i -> i.getIntExtra("tv.projectivy.plugin.extra.UPDATE_REASON",0)==reason).count();
    }
    private void flush() throws Exception {
        var f=WallpaperExport.class.getDeclaredField("WORKER");
        f.setAccessible(true);
        ((ExecutorService)f.get(null)).submit(()->{}).get(30,TimeUnit.SECONDS);
    }
    private String read() throws Exception {
        String key=WallpaperExport.ensure(app);
        assertTrue(WallpaperExport.current(app,key));
        return key;
    }
    private byte[] frame() throws Exception {return Files.readAllBytes(Weather.image(app).toPath());}
    private String init(int layout,int content) throws Exception {
        assertTrue(app.getSharedPreferences("appearance",0).edit().putInt("layout",layout)
                .putInt("content",content).commit());
        return read();
    }
    private void request() throws Exception { WallpaperExport.request(app,DATA); flush(); }
    private void advance(long ms){
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }
    private void fresh(){
        assertTrue(Weather.prefs(app).edit().putLong("fetched",SystemClock.uptimeMillis()).commit());
    }
    @Test public void restartAndPullBeforeWorker() throws Exception {
        String key=init(Appearance.FIRST_WIDGET+3,0);
        byte[] original=frame();
        flush();
        for (String field : new String[]{"readyRevision","readyKey","deliveredKey"}) {
            var v=WallpaperExport.class.getDeclaredField(field);
            v.setAccessible(true);
            v.set(null,null);
        }
        advance(1000); fresh(); request();
        assertEquals(key,read()); assertArrayEquals(original,frame());
        assertEquals(0,count(DATA));
        assertTrue(Weather.prefs(app).edit().putInt("temperature",Float.floatToIntBits(31f)).commit());
        String pulled=read();
        assertNotEquals(key,pulled);
        request();
        assertEquals(pulled,read());
        assertEquals(0,count(DATA));
    }
    @Test public void pendingHourlySlot() throws Exception {
        String key=init(Appearance.FIRST_WIDGET+2,0);
        byte[] old=frame();
        advance(21000);
        fresh(); request();
        assertEquals(1,count(DATA));
        assertNotEquals(key,read()); assertFalse(Arrays.equals(old,frame()));
        System.out.println("Hour boundary plus refresh: changed JPEG, one update");
    }
    @Test public void staleRecovery() throws Exception {
        String key=init(Appearance.HORIZONTAL,0);
        byte[] original=frame();
        advance(Weather.MAX_AGE+1000);
        assertTrue(Weather.cached(app).stale());
        request();
        String stale=read(); assertNotEquals(key,stale);
        assertFalse(Arrays.equals(original,frame()));
        fresh(); request();
        assertFalse(Weather.cached(app).stale());
        assertNotEquals(stale,read()); assertArrayEquals(original,frame());
        assertEquals(2,count(DATA));
        System.out.println("Expired and recovered: two updates, restored original JPEG");
    }
    @Test public void calendarOnlyAndExplicitPreferences() throws Exception {
        String key=init(Appearance.HORIZONTAL,1);
        byte[] old=frame();
        advance(1000); fresh(); request();
        assertEquals(key,read()); assertArrayEquals(old,frame());
        assertEquals(0,count(DATA));
        Appearance style=Config.read(app);
        style.set(Appearance.Item.SCALE,95);
        Config.save(app,style); flush();
        assertEquals(1,count(PREFS));
        assertNotEquals(key,read()); assertFalse(Arrays.equals(old,frame()));
        System.out.println("Calendar-only forecast reports="+count(DATA)+", actual preferences updates="+count(PREFS));
    }
    @Test public void invisibleWind() throws Exception {
        String key=init(Appearance.HORIZONTAL,0);
        byte[] old=frame();
        advance(1000); fresh();
        assertTrue(Weather.prefs(app).edit().putFloat("wind",27).putFloat("direction",120).commit());
        request();
        assertEquals(key,read()); assertArrayEquals(old,frame());
        assertEquals(0,count(DATA));
        System.out.println("Hidden wind reports="+count(DATA));
    }
    @Test public void minuteTickThenSameReadings() throws Exception {
        String key=init(Appearance.FIRST_WIDGET,0);
        byte[] old=frame();
        Shadows.shadowOf(app.getSystemService(PowerManager.class)).setIsInteractive(true);
        ImageProvider provider=Robolectric.setupContentProvider(ImageProvider.class, ImageProvider.IMAGE.getAuthority());
        Uri uri=ImageProvider.IMAGE.buildUpon().appendQueryParameter("v",key).build();
        try(ParcelFileDescriptor fd=provider.openFile(uri,"r")){assertTrue(fd.getStatSize()>0);}
        advance(21000); flush();
        assertEquals(1,count(DATA));
        String minute=read();
        assertNotEquals(key,minute); assertFalse(Arrays.equals(old,frame()));
        byte[] changed=frame();
        fresh(); request();
        assertEquals(minute,read()); assertArrayEquals(changed,frame());
        assertEquals(1,count(DATA));
        System.out.println("Clock 01 tick and identical refresh reports="+count(DATA));
    }
}
