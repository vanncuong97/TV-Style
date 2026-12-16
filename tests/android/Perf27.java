package com.tvstyle.app;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetManager;
import android.graphics.BitmapFactory;
import android.os.Binder;
import android.os.Looper;
import android.os.Parcel;
import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import tv.projectivy.plugin.wallpaperprovider.api.*;

@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk=35, application=Perf27.ProbeApp.class,
        shadows={Perf27.Rename.class}, qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi",
        manifest=org.robolectric.annotation.Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Perf27 {
    // Robolectric's Linux shadow does not implement Os.rename.
    @Implements(android.system.Os.class)
    public static class Rename {
        @Implementation protected static void rename(String a,String b) throws android.system.ErrnoException {
            try { Files.move(Paths.get(a),Paths.get(b),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(IOException e) { throw new android.system.ErrnoException("rename",5,e); }
        }
    }

    static final String VERSION=System.getProperty("sample.version");
    static final int ROUNDS=5, REPEATS=3;
    static final String UPDATED="tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED";
    static String revision(File f) {
        if(!f.exists()) return "missing";
        try {
            BasicFileAttributes a=Files.readAttributes(f.toPath(),BasicFileAttributes.class);
            return a.fileKey()+"/"+a.lastModifiedTime()+"/"+a.size();
        } catch(IOException e) { throw new AssertionError(e); }
    }

    public static class ProbeApp extends Application {
        volatile long published;
        String publishedRevision;
        int reason;
        @Override public void sendBroadcast(Intent i) {
            if(UPDATED.equals(i.getAction()) && Weather.LAUNCHER.equals(i.getPackage())) {
                long at=System.nanoTime();
                publishedRevision=revision(Weather.image(this));
                reason=i.getIntExtra("tv.projectivy.plugin.extra.UPDATE_REASON",-1);
                published=at;
            }
            super.sendBroadcast(i);
        }
        void awaitNotice() throws Exception {
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
            while(published==0L) {
                assertTrue("No Projectivy notification",System.nanoTime()<deadline);
                Thread.sleep(3);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(3));
            }
        }
    }

    // A same-directory atomic rename of background.jpg creates a Linux IN_MOVED_TO event.
    // Timestamp is host observation, necessarily subject to the observer's scheduling delay.
    static class FilesReady implements AutoCloseable {
        final BlockingQueue<Long> times=new LinkedBlockingQueue<>();
        final WatchService watch;
        final Thread observer;
        FilesReady(Path file) throws IOException {
            watch=file.getFileSystem().newWatchService();
            file.getParent().register(watch,StandardWatchEventKinds.ENTRY_CREATE);
            observer=new Thread(()->{
                try {
                    while(true) {
                        WatchKey key=watch.take();
                        for(WatchEvent<?> e:key.pollEvents())
                            if(file.getFileName().equals(e.context())) times.add(System.nanoTime());
                        if(!key.reset()) break;
                    }
                } catch(ClosedWatchServiceException | InterruptedException end) { }
            },"perf27-jpeg-observer");
            observer.setDaemon(true);
            observer.start();
        }
        public void close() throws Exception { watch.close(); observer.join(1000); }
    }

    private static void mount(Context c) throws Exception {
        AssetManager a=c.getAssets();
        String asset="wallpapers/"+Appearance.wallpaperId(Appearance.FIRST_PHOTO)+".jpg";
        try(InputStream in=a.open(asset)) { assertEquals(255,in.read()); return; }
        catch(IOException missing) {}
        int cookie=(int)AssetManager.class.getMethod("addAssetPath",String.class)
                .invoke(a,System.getProperty("sample.asset"));
        assertTrue("Asset ZIP rejected",cookie>0);
        try(InputStream in=a.open(asset)) { assertEquals(255,in.read()); }
    }
    private static String uri(List<Wallpaper> images) {
        assertEquals("Authorized Projectivy request",1,images.size());
        Parcel parcel=Parcel.obtain();
        try {
            images.get(0).writeToParcel(parcel,0);
            parcel.setDataPosition(0);
            String result=parcel.readString();
            assertTrue(result.startsWith("content://com.tvstyle.app.images/"));
            return result;
        } finally { parcel.recycle(); }
    }
    private static double ms(long nanos) { return nanos/1e6; }
    private static double median(double[] a) { Arrays.sort(a); return a[a.length/2]; }
    private final Event tick=new Event(1);
    private final Appearance style=new Appearance(Collections.emptyMap());
    private ProbeApp app;
    private IWallpaperProviderService api;
    private File jpg;
    private FilesReady files;
    private byte[] previousHash;
    private String previousUri;
    private int step;

    private void batch(String name,boolean wait,int n) throws Exception {
        int readyAtNotice=0,readyBeforeRequest=0;
        double[] save=new double[n],notify=new double[n],ready=new double[n],
                first=new double[n],respond=new double[n],repeat=new double[n*REPEATS];
        for(int i=0;i<n;i++) {
            style.set(Appearance.Item.X, ((++step)*79)%1000);
            String old=revision(jpg);
            app.published=0L;
            long t0=System.nanoTime();
            Config.save(app,style);
            long t1=System.nanoTime();
            if(wait) app.awaitNotice();
            String before=revision(jpg);
            long t2=System.nanoTime();
            List<Wallpaper> reply=api.getWallpapers(tick);
            long t3=System.nanoTime();
            String firstUri=uri(reply);
            assertNotEquals(previousUri,firstUri);
            previousUri=firstUri;
            assertFalse(Config.weather(app));
            String committed=revision(jpg);
            assertNotEquals(old,committed);
            app.awaitNotice();
            Long observed=files.times.poll(2,TimeUnit.SECONDS);
            assertNotNull("Missing atomic creation of background.jpg",observed);
            assertTrue("Stale export event",observed>=t0);
            assertEquals(VERSION.equals("2.6")?2:1,app.reason);
            if(app.publishedRevision.equals(committed)) readyAtNotice++;
            if(before.equals(committed)) readyBeforeRequest++;
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(jpg.getAbsolutePath(),options);
            assertEquals("image/jpeg",options.outMimeType);
            assertEquals(3840,options.outWidth);
            assertEquals(2160,options.outHeight);
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jpg.toPath()));
            assertFalse("No rendered change",Arrays.equals(previousHash,digest));
            previousHash=digest;
            save[i]=ms(t1-t0); notify[i]=ms(app.published-t0); ready[i]=ms(observed-t0);
            first[i]=ms(t3-t2); respond[i]=ms(t3-t0);
            for(int r=0;r<REPEATS;r++) {
                long start=System.nanoTime();
                List<Wallpaper> cached=api.getWallpapers(tick);
                repeat[REPEATS*i+r]=ms(System.nanoTime()-start);
                assertEquals(firstUri,uri(cached));
                assertEquals("Cached request rewrote JPEG",committed,revision(jpg));
            }
            assertTrue("Only one atomic JPG replace per save",files.times.isEmpty());
            System.out.printf(Locale.US,"v%s %s[%d] ms save=%.2f signal=%.2f jpg=%.2f first=%.2f total=%.2f bytes=%d%n",
                    VERSION,name,i,save[i],notify[i],ready[i],first[i],respond[i],jpg.length());
        }
        System.out.printf(Locale.US,"MEDIAN v%s %s n=%d ms save=%.2f signal=%.2f jpg=%.2f first=%.2f total=%.2f repeat=%.3f readyAtSignal=%d/%d beforeRequest=%d/%d noRewrite=%d/%d reason=%d%n",
                VERSION,name,n,median(save),median(notify),median(ready),median(first),median(respond),median(repeat),
                readyAtNotice,n,readyBeforeRequest,n,repeat.length,repeat.length,app.reason);
    }

    @Test public void saveAndRequest4K() throws Exception {
        app=(ProbeApp)RuntimeEnvironment.getApplication();
        mount(app);
        style.set(Appearance.Item.CONTENT,1);
        style.set(Appearance.Item.THEME,Appearance.FIRST_PHOTO);
        assertTrue(style.calendar() && !style.weather());
        WeatherService service=Robolectric.buildService(WeatherService.class).create().get();
        mount(service);
        Shadows.shadowOf(service.getPackageManager()).setPackagesForUid(Binder.getCallingUid(),Weather.LAUNCHER);
        api=IWallpaperProviderService.Stub.asInterface(service.onBind(new Intent()));
        jpg=Weather.image(app);
        assertEquals(jpg,Weather.image(service));
        try(FilesReady observer=new FilesReady(jpg.toPath())) {
            files=observer;
            batch("warmup",true,1);
            batch("immediate",false,ROUNDS);
            batch("afterSignal",true,ROUNDS);
        }
    }
}
