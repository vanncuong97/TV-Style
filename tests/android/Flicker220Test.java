package com.tvstyle.app;
import android.app.Application;
import android.graphics.BitmapFactory;
import android.content.Intent;
import android.os.Parcel;
import android.net.Uri;
import org.robolectric.Robolectric;
import tv.projectivy.plugin.wallpaperprovider.api.IWallpaperProviderService;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;
import static org.junit.Assert.*;

// Run in a dedicated JVM because the in-memory HTTPS fixture belongs to this process.
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk={34}, qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi",
    shadows={WeatherUiTest.Rename.class},manifest=org.robolectric.annotation.Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Flicker220Test {
    private static volatile String response;
    private static final AtomicInteger calls = new AtomicInteger();
    private Application app;
    private static class Forecast extends HttpsURLConnection {
        Forecast(URL u){ super(u); calls.incrementAndGet(); }
        public boolean usingProxy(){return false;}
        public String getCipherSuite(){return null;}
        public Certificate[] getLocalCertificates(){return null;}
        public Certificate[] getServerCertificates(){return null;}
        public void connect(){}
        public void disconnect(){}
        public int getResponseCode(){
            return response == null ? 503 : 200;
        }
        public InputStream getInputStream() {
            return new ByteArrayInputStream(response.getBytes(StandardCharsets.UTF_8));
        }
    }
    private int updates() {
        return (int)Shadows.shadowOf(app).getBroadcastIntents().stream()
                .filter(i -> Weather.LAUNCHER.equals(i.getPackage()))
                .filter(i -> "tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED".equals(i.getAction()))
                .filter(i -> i.getIntExtra("tv.projectivy.plugin.extra.UPDATE_REASON",0)==WallpaperExport.DATA_CHANGED).count();
    }
    private static String hash(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }
    private IWallpaperProviderService service;
    private ImageProvider provider;
    private String launcherUri() throws Exception {
        var list=service.getWallpapers(null);
        assertEquals(1,list.size());
        Parcel parcel=Parcel.obtain();
        try {
            list.get(0).writeToParcel(parcel,0);
            parcel.setDataPosition(0);
            String uri=parcel.readString();
            assertTrue(uri.startsWith(ImageProvider.IMAGE+"?v="));
            try (var fd=provider.openFile(Uri.parse(uri),"r")) {
                assertTrue(fd.getStatSize()>0);
            }
            return uri;
        } finally { parcel.recycle(); }
    }
    private void refresh(String label, String body, boolean changed) throws Exception {
        String oldKey=launcherUri();
        Path jpeg=Weather.image(app).toPath();
        byte[] before=Files.readAllBytes(jpeg);
        Object inode=Files.getAttribute(jpeg,"unix:ino");
        int initial=updates(), count=calls.get();
        response=body;
        long fetched=System.currentTimeMillis()-Weather.REFRESH_INTERVAL-1000;
        assertTrue(Weather.prefs(app).edit().putLong("fetched",fetched).commit());
        ShadowSystemClock.advanceBy(Weather.REFRESH_INTERVAL+1000, TimeUnit.MILLISECONDS);
        // Projectivy pulls the cached URI while the real service requests a forecast.
        assertEquals(label+" during fetch",oldKey,launcherUri());
        var active=Weather.class.getDeclaredField("active"); active.setAccessible(true);
        for(int i=0;i<1000;i++){
            synchronized(Weather.class) { if(active.get(null)==null) break; }
            Thread.sleep(5);
        }
        synchronized(Weather.class) { assertNull(label+" fetch unfinished",active.get(null)); }
        assertEquals(count+1,calls.get());
        var worker=WallpaperExport.class.getDeclaredField("WORKER"); worker.setAccessible(true);
        ((ExecutorService)worker.get(null)).submit(()->{}).get(30,TimeUnit.SECONDS);
        String key=launcherUri();
        byte[] after=Files.readAllBytes(jpeg);
        boolean replaced=!inode.equals(Files.getAttribute(jpeg,"unix:ino"));
        int sent=updates()-initial;
        System.out.printf("%s fetches=%d newerCache=%b keyChanged=%b replaced=%b jpegChanged=%b updateBroadcasts=%d bytes=%d SHA256=%s%n",
            label,calls.get()-count,Weather.cached(app).fetched>fetched,!oldKey.equals(key),replaced,
            !Arrays.equals(before,after),sent,after.length,hash(after));
        assertEquals(label+" cache timestamp",body!=null,Weather.cached(app).fetched>fetched);
        assertEquals(label+" actual JPEG",changed,!Arrays.equals(before,after));
        assertEquals(label+" replaced file",changed,replaced);
        assertEquals(count+1,calls.get());
        boolean expectUpdate=changed;
        assertEquals(label+" URI version",expectUpdate,!oldKey.equals(key));
        assertEquals(label+" DATA_CHANGED",expectUpdate?1:0,sent);
    }
    @Test public void refreshWithoutVisibleChanges() throws Exception {
        app=RuntimeEnvironment.getApplication();
        var setup=WeatherUiTest.class.getDeclaredMethod("setup"); setup.setAccessible(true); setup.invoke(new WeatherUiTest());
        assertTrue(app.getSharedPreferences("appearance",0).edit().putInt("layout",Appearance.FIRST_WIDGET+3).commit());
        URL.setURLStreamHandlerFactory(protocol -> !protocol.equals("https") ? null : new URLStreamHandler(){
            @Override protected URLConnection openConnection(URL u) throws IOException {
                if(!u.getHost().equals("api.open-meteo.com")||!u.getPath().equals("/v1/forecast")) throw new IOException("Only fixture URLs are allowed");
                return new Forecast(u);
            }
        });
        JSONObject now=new JSONObject().put("weather_code",2).put("is_day",1).put("temperature_2m",26.0)
            .put("relative_humidity_2m",72).put("wind_speed_10m",9).put("wind_direction_10m",45);
        JSONObject fixture=new JSONObject().put("current",now)
            .put("daily",new JSONObject(Weather.prefs(app).getString("daily","")))
            .put("hourly",new JSONObject(Weather.prefs(app).getString("hourly","")));
        Shadows.shadowOf(app.getPackageManager()).setPackagesForCallingUid(Weather.LAUNCHER);
        var weather=Robolectric.buildService(WeatherService.class).create().get();
        service=IWallpaperProviderService.Stub.asInterface(weather.onBind(new Intent()));
        provider=Robolectric.setupContentProvider(ImageProvider.class, ImageProvider.IMAGE.getAuthority());
        launcherUri();
        var info=new BitmapFactory.Options(); info.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(Weather.image(app).getAbsolutePath(),info);
        assertEquals(3840,info.outWidth); assertEquals(2160,info.outHeight);
        System.out.println("Original 3840x2160 SHA256="+hash(Files.readAllBytes(Weather.image(app).toPath())));
        refresh("identical-1",fixture.toString(),false);
        refresh("identical-2",fixture.toString(),false);
        refresh("HTTP-503",null,false);
        now.put("temperature_2m",26.2);
        refresh("same-rounded-degree",fixture.toString(),false);
        now.put("temperature_2m",27);
        refresh("visible-temperature",fixture.toString(),true);
        now.put("relative_humidity_2m",81);
        refresh("hidden-humidity",fixture.toString(),false);
    }
}
