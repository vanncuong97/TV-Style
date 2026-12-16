package com.tvstyle.app;

import java.util.HashSet;
import java.util.Locale;

/** No network access or location permissions needed. */
final class PlaceSmoke {
    private static void check(boolean valid) {
        if (!valid) throw new AssertionError();
    }
    private static void reject(String name, double lat, double lon) {
        try { new WeatherPlace(name, lat, lon); throw new AssertionError(); }
        catch (IllegalArgumentException expected) { }
    }
    public static void main(String[] args) {
        Locale.setDefault(Locale.FRANCE);
        check(CityList.ALL.length == 100);
        HashSet<String> names = new HashSet<>(), points = new HashSet<>();
        for (WeatherPlace p : CityList.ALL) {
            check(names.add(p.name) && points.add(p.key()));
            check(WeatherPlace.valid(p.lat,p.lon));
        }
        check(names.contains("Vĩnh Yên") && names.contains("Hà Nội") && names.contains("Hồ Chí Minh"));
        WeatherPlace p = new WeatherPlace(" Vĩnh Yên ", 21.3089101, 105.604898);
        check(p.key().equals("21.3089,105.6049") && points.contains(p.key()) && p.name.equals("Vĩnh Yên"));
        reject("Hà Nội", Double.NaN, 105.85);
        reject("Hà Nội", 21.03, Double.POSITIVE_INFINITY);
        reject("   ", 21, 105);
        reject("Hà\nNội", 21, 105);
        reject("Hà\u202eNội", 21, 105);
        reject("Hà Nội", 0, 0);
        System.out.println("PASS: 100 unique locations, locale-neutral keys and invalid location rejection");
    }
}

