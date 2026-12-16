package com.tvstyle.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Administrative groups are labels. Forecast keys always use the chosen point's coordinates. */
final class VietnamPlaces {
    static final class Province {
        final String code, name, type;
        final ArrayList<WeatherPlace> points = new ArrayList<>();
        Province(String[] row) { code=row[0]; name=row[1]; type=row[2]; }
        String hint() {
            if(points.size()==1) return "1 địa điểm  ·  "+points.get(0).name;
            String sample=points.get(0).name+", "+points.get(1).name;
            if(sample.length()>21) return points.size()+" địa điểm  ·  "+points.get(0).name+"…";
            return points.size()+" địa điểm  ·  "+sample+(points.size()>2?"…":"");
        }
    }

    static final ArrayList<Province> ALL=new ArrayList<>();
    private static final Map<String,Province> regions=new LinkedHashMap<>();
    private static final Map<String,WeatherPlace> places=new LinkedHashMap<>();
    private static final Map<String,Province> owner=new LinkedHashMap<>();
    private static final Map<String,String> former=new LinkedHashMap<>();

    static {
        for (WeatherPlace p : CityList.ALL) places.put(fold(p.name),p);
        for (String[] row : ProvinceData.ROWS) {
            Province unit=new Province(row);
            ALL.add(unit);
            for (String alias : row[3].split("\\|")) regions.put(fold(alias),unit);
            String[] points=row[4].split("\\|"), before=row[5].split("\\|");
            for(int i=0;i<points.length;i++){
                WeatherPlace p=places.get(fold(points[i]));
                unit.points.add(p);
                owner.put(p.key(),unit);
                former.put(p.key(),fold(before[i]));
            }
        }
    }
    private VietnamPlaces() {}

    static String fold(String name) {
        if(name==null) return "";
        String k=Normalizer.normalize(name.trim().toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
                .replace('đ','d').replaceAll("\\p{M}+","")
                .replaceFirst("^(?:thanh pho|tinh|tp|province of|city of)[ .]+","")
                .replaceFirst("\\s+(?:province|city|municipality)$","")
                .replaceAll("[^a-z0-9]","");
        if(k.equals("saigon") || k.equals("hcm") || k.equals("hcmc") || k.equals("tphcm")
                || k.equals("hochiminhcity")) return "hochiminh";
        if(k.equals("thuathienhue")) return "hue";
        if(k.equals("quinhon")) return "quynhon";
        if(k.equals("daclac") || k.equals("daclak") || k.equals("daklac")) return "daklak";
        if(k.equals("backan") || k.equals("baccan")) return "backan";
        if(k.equals("brvt")) return "bariavungtau";
        return k;
    }

    static Province region(String raw) { return regions.get(fold(raw)); }

    static Province province(WeatherPlace p) {
        if(p==null) return null;
        Province byPoint=owner.get(p.key());
        if(byPoint!=null) return byPoint;
        int comma=p.name.lastIndexOf(',');
        if(comma>=0) {
            Province bySuffix=region(p.name.substring(comma+1));
            if(bySuffix!=null) return bySuffix;
        }
        WeatherPlace city=nearNamed(p.name, p.lat,p.lon);
        return city!=null ? owner.get(city.key()) : region(p.name);
    }

    private static WeatherPlace nearNamed(String name,double lat,double lon) {
        WeatherPlace p=places.get(fold(name));
        if(p==null) return null;
        double y=p.lat-lat, x=p.lon-lon;
        return x*x+y*y<0.09 ? p : null;
    }

    static String regionName(String raw) {
        Province unit=region(raw);
        return unit!=null ? unit.name : raw;
    }

    // Keep namesakes in another region distinct. Do not move a network result to a catalog point.
    static String label(String local,String admin,double lat,double lon) {
        String title=local.trim();
        String raw=admin.trim();
        if(title.matches("(?iu)^(?:tỉnh|tinh) .+") && region(title)!=null &&
                (raw.isEmpty() || region(title)==region(raw))) return regionName(title);
        WeatherPlace named=nearNamed(title,lat,lon);
        Province unit=region(raw);
        if(unit==null && raw.isEmpty()) {
            unit=owner.get(WeatherPlace.key(lat,lon));
            if(unit==null && named!=null) unit=owner.get(named.key());
        }
        if(named!=null && (unit==null || owner.get(named.key())==unit)) title=named.name;
        if(unit==null && raw.isEmpty()) {
            Province byName=region(title);
            if(byName!=null) unit=byName;
        }
        String suffix=unit==null ? raw : unit.name;
        if(suffix.isEmpty()) return title;
        if(fold(title).equals(fold(suffix))) return suffix;
        if(title.length()+suffix.length()+2>80) return title;
        return title+", "+suffix;
    }

    static String display(WeatherPlace p) {
        int split=p.name.lastIndexOf(',');
        if(split>0 && split<p.name.length()-1)
            return label(p.name.substring(0,split),p.name.substring(split+1),p.lat,p.lon);
        return label(p.name,"",p.lat,p.lon);
    }

    // An old province narrows the list to its own localities. A current name expands to the entire group.
    static ArrayList<WeatherPlace> matches(String needle) {
        ArrayList<WeatherPlace> results=new ArrayList<>();
        if(needle.length()<2) return results;
        if(needle.equals("hoalu")) results.add(places.get("ninhbinh"));
        Province unit=regions.get(needle);
        if(unit!=null) {
            for(WeatherPlace p:unit.points)
                if(needle.equals(fold(unit.name)) || needle.equals(former.get(p.key()))) results.add(p);
            return results;
        }
        WeatherPlace exact=places.get(needle);
        if(exact!=null) results.add(exact);
        for(Map.Entry<String,WeatherPlace> e:places.entrySet()) {
            WeatherPlace p=e.getValue();
            if(p==exact) continue;
            String city=e.getKey(), province=fold(owner.get(p.key()).name), old=former.get(p.key());
            if(city.contains(needle) || (city+province).equals(needle) || (city+old).equals(needle)
                    || (province+city).equals(needle) || (old+city).equals(needle)) results.add(p);
        }
        for(Province u:ALL) for(WeatherPlace p:u.points)
            if(!results.contains(p) && (fold(u.name).contains(needle) || former.get(p.key()).contains(needle)))
                results.add(p);
        return results;
    }

}
