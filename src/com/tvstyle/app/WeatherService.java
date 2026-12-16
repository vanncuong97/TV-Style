package com.tvstyle.app;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;
import java.util.Collections;
import java.util.List;
import tv.projectivy.plugin.wallpaperprovider.api.Event;
import tv.projectivy.plugin.wallpaperprovider.api.Wallpaper;
import tv.projectivy.plugin.wallpaperprovider.api.IWallpaperProviderService;

public final class WeatherService extends Service {
    public IBinder onBind(Intent intent) { return binder; }
    private boolean launcherCaller() {
        String[] callers = getPackageManager().getPackagesForUid(Binder.getCallingUid());
        if (callers != null) for (String p : callers) if (Weather.LAUNCHER.equals(p)) return true;
        return false;
    }
    // A process restart can lose the in-memory retry throttle. Check the
    // location and age without parsing the forecast a second time. A 2.8
    // response lacked the wind key and needs the new series on first use.
    private boolean forecastDue() {
        WeatherPlace place = WeatherPlace.read(this);
        if (place == null) return false;
        java.util.Map<String, ?> cached = Weather.prefs(this).getAll();
        Object fetched = cached.get("fetched");
        if (!place.key().equals(cached.get("place")) || !cached.containsKey("wind")
                || !(fetched instanceof Long) || !(cached.get("temperature") instanceof Integer))
            return true;
        long age = System.currentTimeMillis() - (Long) fetched;
        return age < 0 || age >= Weather.REFRESH_INTERVAL;
    }
    private final IWallpaperProviderService.Stub binder = new IWallpaperProviderService.Stub() {
        public synchronized List<Wallpaper> getWallpapers(Event event) {
            if (!launcherCaller() || (event != null && event.kind != 1)) return Collections.emptyList();
            long id = Binder.clearCallingIdentity();
            try {
                String key = WallpaperExport.ensure(WeatherService.this);
                Uri uri = Uri.parse(ImageProvider.IMAGE + "?v=" + key);
                // One read grant for the sole supported path, not a new grant for
                // every minute's query string. The provider rejects all other paths.
                grantUriPermission(Weather.LAUNCHER, ImageProvider.IMAGE,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                if (Config.weather(WeatherService.this) && forecastDue())
                    Weather.refresh(WeatherService.this, false, null);
                return Collections.singletonList(Wallpaper.image(uri.toString()));
            } catch (Exception e) {
                Log.w("TVStyle", "Không tạo được hình nền", e);
                return Collections.emptyList();
            } finally {
                Binder.restoreCallingIdentity(id);
            }
        }
        public String getPreferences() { return "{}"; }
        public void setPreferences(String ignored) { }
    };
}
