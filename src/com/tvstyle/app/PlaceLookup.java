package com.tvstyle.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One-off lookups on a worker thread. The caller decides whether to save a result. */
final class PlaceLookup {
    private static final String IP = "https://ipwho.is/?fields=success,country_code,city,region,latitude,longitude";
    private static final String SEARCH = "https://geocoding-api.open-meteo.com/v1/search"
            + "?countryCode=VN&language=vi&count=10&name=";
    private static final long MAX_AGE_MS = 24L * 60 * 60 * 1000;
    private static final int MAX_DISTANCE_M = 30000;

    private PlaceLookup() {}

    static WeatherPlace ip() throws Exception { return fromIp(get(IP)); }

    static WeatherPlace fromIp(JSONObject data) {
        if (!data.optBoolean("success") || !vietnam(data)) return null;
        double lat = data.optDouble("latitude", Double.NaN);
        double lon = data.optDouble("longitude", Double.NaN);
        if (!WeatherPlace.valid(lat, lon)) return null;
        String city = label(data, "city"), region=label(data,"region");
        if (!city.isEmpty()) return new WeatherPlace(VietnamPlaces.label(city,region,lat,lon),lat,lon);
        WeatherPlace nearby=nearest(lat,lon);
        VietnamPlaces.Province area=VietnamPlaces.region(region);
        if(nearby!=null && (area==null || area==VietnamPlaces.province(nearby))) return nearby;
        return region.isEmpty() ? null : new WeatherPlace(VietnamPlaces.regionName(region),lat,lon);
    }

    static ArrayList<WeatherPlace> search(String text) throws Exception {
        return search(text,false);
    }

    static ArrayList<WeatherPlace> search(String text, boolean online) throws Exception {
        if(text==null || text.length()>120) return new ArrayList<>();
        String query=Normalizer.normalize(text.trim(),Normalizer.Form.NFC).replaceAll("\\s+"," ");
        if(!query.matches("[\\p{L}\\p{M}0-9 .,'’()-]{2,60}")) return new ArrayList<>();
        String needle=VietnamPlaces.fold(query);
        if(needle.length()<2) return new ArrayList<>();
        ArrayList<WeatherPlace> local=VietnamPlaces.matches(needle);
        if(!online && !local.isEmpty()) return local;
        JSONObject data=get(SEARCH + URLEncoder.encode(query,"UTF-8"));
        return fromRows(data.optJSONArray("results"));
    }

    static ArrayList<WeatherPlace> fromRows(JSONArray rows) {
        ArrayList<WeatherPlace> results=new ArrayList<>();
        HashSet<String> seen=new HashSet<>();
        for (int i=0;rows!=null && i<Math.min(rows.length(),10);i++) {
            JSONObject row=rows.optJSONObject(i);
            if(row==null || !vietnam(row)) continue;
            double lat=row.optDouble("latitude",Double.NaN),lon=row.optDouble("longitude",Double.NaN);
            String name=label(row,"name");
            if(name.isEmpty() || !WeatherPlace.valid(lat,lon)) continue;
            String region=label(row,"admin1");
            // A province record is not itself a ward. Never rewrite a specific locality as the seat.
            if("ADM1".equals(row.optString("feature_code")) && VietnamPlaces.region(name)!=null) {
                VietnamPlaces.Province unit=VietnamPlaces.region(name);
                if(!VietnamPlaces.fold(unit.name).equals(VietnamPlaces.fold(name))) continue;
                name=unit.name;
            } else name=VietnamPlaces.label(name,region,lat,lon);
            WeatherPlace p=new WeatherPlace(name,lat,lon);
            if(seen.add(VietnamPlaces.fold(p.name)+"@"+p.key())) results.add(p);
        }
        return results;
    }

    private static boolean vietnam(JSONObject row) {
        return "VN".equalsIgnoreCase(row.optString("country_code", ""));
    }

    private static String label(JSONObject data, String field) {
        Object value = data.opt(field);
        if (!(value instanceof String)) return "";
        String name = ((String) value).trim();
        if (name.length() > 60 || !name.matches("[^\\p{C}\\p{Zl}\\p{Zp}]+")) return "";
        return name.replaceAll("\\s+", " ");
    }

    static WeatherPlace device(Context context) throws Exception {
        checkInterrupted();
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return null;
        LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) return null;
        try {
            if (Build.VERSION.SDK_INT >= 28 && !manager.isLocationEnabled()) return null;
            List<String> enabled = manager.getProviders(true);
            Location best = null;
            String provider = null;
            for (String source : new String[]{"fused", "network", "static", "passive"}) {
                checkInterrupted();
                if (!enabled.contains(source)) continue;
                if (provider == null && !source.equals("passive")) provider = source;
                Location fix;
                try {
                    fix = manager.getLastKnownLocation(source);
                } catch (SecurityException | IllegalArgumentException unavailable) {
                    continue;
                }
                if (usable(fix) && (best == null || age(fix) < age(best))) best = fix;
            }
            if (best == null && provider != null && Looper.myLooper() != Looper.getMainLooper()) {
                best = once(manager, provider);
            }
            checkInterrupted();
            return usable(best) ? nearest(best.getLatitude(), best.getLongitude()) : null;
        } catch (SecurityException | IllegalArgumentException unavailable) {
            return null;
        }
    }

    private static long age(Location fix) {
        long nanos = fix.getElapsedRealtimeNanos();
        return nanos > 0 ? (SystemClock.elapsedRealtimeNanos() - nanos) / 1000000L
                : System.currentTimeMillis() - fix.getTime();
    }

    private static boolean usable(Location fix) {
        if (fix == null || !WeatherPlace.valid(fix.getLatitude(), fix.getLongitude())) return false;
        long age = age(fix);
        return age >= 0 && age <= MAX_AGE_MS && (!fix.hasAccuracy()
                || (fix.getAccuracy() >= 0 && fix.getAccuracy() <= MAX_DISTANCE_M));
    }

    // One bounded foreground fix, including on API 23–29. Always unregister on timeout or interruption.
    @SuppressWarnings("deprecation")
    private static Location once(LocationManager manager, String provider) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        Location[] result = new Location[1];
        LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location fix) { result[0] = fix; done.countDown(); }
            @Override public void onProviderDisabled(String name) { done.countDown(); }
            @Override public void onProviderEnabled(String name) {}
            @Override public void onStatusChanged(String name, int status, Bundle extras) {}
        };
        try {
            manager.requestSingleUpdate(provider, listener, Looper.getMainLooper());
            return done.await(5, TimeUnit.SECONDS) ? result[0] : null;
        } finally {
            manager.removeUpdates(listener);
        }
    }

    private static WeatherPlace nearest(double lat, double lon) {
        float[] distance = new float[1];
        WeatherPlace closest = null;
        float best = MAX_DISTANCE_M;
        for (WeatherPlace city : CityList.ALL) {
            Location.distanceBetween(lat, lon, city.lat, city.lon, distance);
            if (distance[0] <= best) {
                closest = city;
                best = distance[0];
            }
        }
        return closest;
    }

    private static void checkInterrupted() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    private static JSONObject get(String endpoint) throws IOException, InterruptedException {
        checkInterrupted();
        HttpsURLConnection request = null;
        try {
            request = (HttpsURLConnection) new URL(endpoint).openConnection();
            request.setInstanceFollowRedirects(false);
            request.setUseCaches(false);
            request.setConnectTimeout(4000);
            request.setReadTimeout(5000);
            if (request.getResponseCode() != 200) throw new IOException();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
            try (InputStream in = request.getInputStream()) {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                for (int n; (n = in.read(buffer)) != -1;) {
                    checkInterrupted();
                    if (data.size() + n > 65536 || System.nanoTime() > deadline) throw new IOException();
                    data.write(buffer, 0, n);
                }
                checkInterrupted();
                return new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
            }
        } catch (JSONException | IOException failure) {
            checkInterrupted();
            throw new IOException("Không tải được thông tin địa điểm. Hãy thử lại sau.");
        } finally {
            if (request != null) request.disconnect();
        }
    }
}
