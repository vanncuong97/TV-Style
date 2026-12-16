package com.tvstyle.app;

import android.app.Application;
import android.content.SharedPreferences;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Local fixtures only. No IP, location, geocoder or forecast requests. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk={34,35},manifest=Config.NONE,qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi")
public class ProvinceData217Test {
    private static Set<String> names(List<WeatherPlace> points) {
        Set<String> result=new HashSet<>();
        for(WeatherPlace p:points) assertTrue(p.name,result.add(p.name));
        return result;
    }

    private static Set<String> offline(String query) throws Exception {
        assertFalse(query,VietnamPlaces.matches(VietnamPlaces.fold(query)).isEmpty());
        return names(PlaceLookup.search(query));
    }

    @Test public void allHistoricAreasAndForecastPointsRemainReachable() {
        assertEquals(34,VietnamPlaces.ALL.size());
        Set<String> current=new HashSet<>(), former=new HashSet<>(), codes=new HashSet<>();
        Set<String> cities=new HashSet<>(), coordinates=new HashSet<>();
        for(String[] row:ProvinceData.ROWS) {
            VietnamPlaces.Province group=VietnamPlaces.region(row[1]);
            assertNotNull(row[1],group);
            assertEquals(row[1],group.name);
            assertTrue(current.add(group.name));
            assertTrue(group.code.matches("[0-9]{2}") && codes.add(group.code));
            if("TP.".equals(group.type)) cities.add(group.code);
            else assertEquals("Tỉnh",group.type);
            String[] places=row[4].split("\\|"), old=row[5].split("\\|");
            assertEquals(places.length,old.length);
            assertEquals(places.length,group.points.size());
            assertEquals(group.points,VietnamPlaces.matches(VietnamPlaces.fold(group.name)));
            Set<String> aliases=new HashSet<>(Arrays.asList(row[3].split("\\|")));
            assertEquals(aliases,new HashSet<>(Arrays.asList(old)));
            for(String alias:aliases) {
                assertTrue(alias,former.add(alias));
                assertSame(alias,group,VietnamPlaces.region(alias));
                List<WeatherPlace> results=VietnamPlaces.matches(VietnamPlaces.fold(alias));
                assertFalse(alias,results.isEmpty());
                for(int i=0;i<places.length;i++) {
                    assertEquals(alias+" / "+places[i],alias.equals(group.name)||alias.equals(old[i]),
                            results.contains(group.points.get(i)));
                }
            }
            for(int i=0;i<places.length;i++) {
                WeatherPlace p=group.points.get(i);
                assertEquals(places[i],p.name);
                assertTrue(p.name,coordinates.add(p.key()));
                assertSame(group,VietnamPlaces.province(p));
                assertEquals(p.name.equals(group.name)?p.name:p.name+", "+group.name,p.fullName());
            }
        }
        assertEquals(new HashSet<>(Arrays.asList("01","22","24","31","46","48","75","79","92")),cities);
        assertEquals(34,current.size());
        assertEquals(63,former.size());
        assertEquals(100,coordinates.size());
        for(WeatherPlace p:CityList.ALL) assertTrue(p.name,coordinates.contains(p.key()));
    }

    @Test public void oldNamesNarrowTheNewGroupAndKeyboardCanOmitAccents() throws Exception {
        assertEquals(new HashSet<>(Arrays.asList("Vĩnh Yên","Phúc Yên","Tam Đảo")),offline("  TINH Vinh   Phuc "));
        assertEquals(new HashSet<>(Arrays.asList("Việt Trì","Vĩnh Yên","Phúc Yên","Hòa Bình","Tam Đảo")),offline("Phú Thọ"));
        assertEquals(offline("Vĩnh Phúc"),offline("Vinh Phuc Province"));
        assertEquals(offline("Vinh Yen, Phu Tho"),offline("Vinh Yen, Vinh Phuc"));
        assertEquals(new HashSet<>(Arrays.asList("Vĩnh Yên")),offline("Vinh Yen, Phu Tho"));
        assertEquals(offline("Thừa Thiên Huế"),offline("Hue"));
        assertEquals(offline("Sài Gòn"),offline("TP. HCM"));
        assertTrue(offline("brvt").contains("Côn Đảo"));
        assertEquals("Đà Nẵng",VietnamPlaces.regionName("Quang Nam"));
        assertEquals("Hồ Chí Minh",VietnamPlaces.regionName("Binh Duong"));
        assertEquals("An Giang",VietnamPlaces.regionName("Kien Giang"));
        assertEquals("Đắk Lắk",VietnamPlaces.regionName("Phu Yen"));
        assertEquals("Tây Ninh",VietnamPlaces.regionName("Long An"));
        assertEquals("Lâm Đồng",VietnamPlaces.regionName("Binh Thuan"));
    }

    private static JSONObject point(String name,String province,double lat,double lon) throws Exception {
        return new JSONObject().put("country_code","VN").put("latitude",lat).put("longitude",lon)
                .put("name",name).put("admin1",province).put("feature_code","PPL");
    }

    @Test public void geocodingKeepsWardsAndNamesakesButNotObsoleteProvinceRows() throws Exception {
        JSONObject ward=point("Vĩnh Phúc","Phú Thọ",21.3191,105.6253);
        JSONObject other=point("Vĩnh Phúc","Hà Nội",21.0377,105.813);
        JSONArray rows=new JSONArray().put(ward).put(ward).put(other)
                .put(point("Vĩnh Phúc","Vĩnh Phúc",21.301,105.61).put("feature_code","ADM1"))
                .put(point("Hoi An","Quang Nam",15.8795,108.3367))
                .put(point("Huế","Thừa Thiên Huế",16.4619,107.5955))
                .put(point("Quy Nhơn","Bình Định",13.773,109.221))
                .put(point("A","B",21,105).put("country_code","LA"))
                .put(point("Nơi sai","Hà Nội",91,106))
                .put(point("Nơi\nsai","Phú Thọ",21,105));
        List<WeatherPlace> out=PlaceLookup.fromRows(rows);
        assertEquals(5,out.size());
        assertEquals("Vĩnh Phúc, Phú Thọ",out.get(0).fullName());
        assertEquals("Vĩnh Phúc, Hà Nội",out.get(1).fullName());
        assertEquals("Hội An, Đà Nẵng",out.get(2).fullName());
        assertEquals("15.8795,108.3367",out.get(2).key());
        assertEquals("Huế",out.get(3).fullName());
        assertEquals("Quy Nhơn, Gia Lai",out.get(4).fullName());
        assertTrue(PlaceLookup.fromRows(null).isEmpty());
    }

    @Test public void ipLabelsUseCurrentProvinceWithoutMovingItsPoint() throws Exception {
        JSONObject ip=new JSONObject().put("success",true).put("country_code","VN")
                .put("city","Vinh Yen").put("region","Vinh Phuc Province")
                .put("latitude",21.3148).put("longitude",105.6201);
        WeatherPlace p=PlaceLookup.fromIp(ip);
        assertEquals("Vĩnh Yên, Phú Thọ",p.fullName());
        assertEquals("21.3148,105.6201",p.key());
        assertEquals("25",VietnamPlaces.province(p).code);
        assertNull(PlaceLookup.fromIp(ip.put("country_code","CN")));
        assertNull(PlaceLookup.fromIp(ip.put("country_code","VN").put("success",false)));
        assertNull(PlaceLookup.fromIp(ip.put("success",true).put("latitude",-12)));
    }

    @Test public void readingLegacyNameDoesNotRewriteOrInvalidateForecast() {
        Application app=RuntimeEnvironment.getApplication();
        SharedPreferences saved=app.getSharedPreferences("weather_place",0), cache=Weather.prefs(app);
        for(String old:new String[]{"Vĩnh Yên","Vĩnh Yên, Vĩnh Phúc","Vinh Yen, Tinh Vinh Phuc"}) {
            saved.edit().clear().putString("name",old).putString("lat","21.3089")
                    .putString("lon","105.6049").putLong("revision",17L).commit();
            cache.edit().clear().putString("place","21.3089,105.6049").putInt("code",1)
                    .putLong("fetched",System.currentTimeMillis())
                    .putInt("temperature",Float.floatToIntBits(25f)).commit();
            var before=new HashMap<>(saved.getAll());
            var forecast=new HashMap<>(cache.getAll());
            WeatherPlace p=WeatherPlace.read(app);
            assertEquals("Vĩnh Yên, Phú Thọ",p.fullName());
            assertEquals("21.3089,105.6049",p.key());
            assertEquals("Phú Thọ",VietnamPlaces.province(p).name);
            assertEquals(17L,WeatherPlace.stamp(app));
            assertNotNull(Weather.cached(app));
            assertEquals(p.key(),Weather.cached(app).placeKey);
            assertEquals(before,saved.getAll());
            assertEquals(forecast,cache.getAll());
        }
    }
}

