package vn.mivinhphuc.weather.studio;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;
import java.io.File;
import java.util.Collections;
import java.util.List;
import tv.projectivy.plugin.wallpaperprovider.api.Event;
import tv.projectivy.plugin.wallpaperprovider.api.Wallpaper;
import tv.projectivy.plugin.wallpaperprovider.api.IWallpaperProviderService;

public final class WeatherService extends Service {
    public IBinder onBind(Intent intent) { return binder; }
    private String renderKey = "";
    private boolean launcherCaller() {
        String[] callers = getPackageManager().getPackagesForUid(Binder.getCallingUid());
        if (callers != null) for (String p : callers) if (Weather.LAUNCHER.equals(p)) return true;
        return false;
    }
    private final IWallpaperProviderService.Stub binder = new IWallpaperProviderService.Stub() {
        public synchronized List<Wallpaper> getWallpapers(Event event) {
            if (!launcherCaller() || (event != null && event.kind != 1)) return Collections.emptyList();
            long id = Binder.clearCallingIdentity();
            try {
                File f = Weather.image(WeatherService.this);
                boolean showWeather = Config.weather(WeatherService.this);
                Weather.Data d = showWeather ? Weather.cached(WeatherService.this) : null;
                String key = "v13-" + (d == null ? 0 : (d.stale() ? -d.fetched : d.fetched)) + "-" + Config.stamp(WeatherService.this)
                        + "-" + VietnameseDates.local(System.currentTimeMillis()).key();
                if (Config.read(WeatherService.this).get(Appearance.Item.THEME) == Appearance.PHONE) {
                    key += "-" + Uri.encode(PhoneAlbum.key(WeatherService.this));
                }
                if (!renderKey.equals(key) || !f.isFile()) {
                    Weather.render(WeatherService.this, d);
                    renderKey = key;
                }
                Uri uri = Uri.parse("content://vn.mivinhphuc.weather.studio.images/weather.jpg?v=" + key);
                grantUriPermission(Weather.LAUNCHER, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                if (showWeather) Weather.refresh(WeatherService.this, false, null);
                return Collections.singletonList(Wallpaper.image(uri.toString()));
            } catch (Exception e) {
                Log.w("ThoiTietVinhYen", "Không tạo được hình nền", e);
                return Collections.emptyList();
            } finally {
                Binder.restoreCallingIdentity(id);
            }
        }
        public String getPreferences() { return "{}"; }
        public void setPreferences(String ignored) { }
    };
}
