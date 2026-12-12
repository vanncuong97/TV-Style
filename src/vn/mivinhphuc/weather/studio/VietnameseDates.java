package vn.mivinhphuc.weather.studio;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Vietnamese civil dates at UTC+7: lunar months begin on the local civil day
 * of conjunction; month 11 includes the winter solstice. See NOTICE.md.
 */
final class VietnameseDates {
    static final int FIRST_YEAR = 2000, LAST_YEAR = 2050;
    private static final TimeZone VN = TimeZone.getTimeZone("GMT+07:00");
    private static final Locale VI = new Locale("vi", "VN");
    private static final String[] WEEKDAY = {"", "Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"};
    private static final double ZONE_DAYS = 7d / 24;
    private static final double EPOCH = 2451550.09765;
    private static final double PERIOD = 29.530588853;

    static final class Civil {
        final int day, month, year, weekday;
        Civil(int day, int month, int year, int weekday) {
            this.day = day; this.month = month; this.year = year; this.weekday = weekday;
        }
        String weekdayLabel() { return WEEKDAY[weekday]; }
        String dateLabel() { return String.format(VI, "%02d/%02d/%04d", day, month, year); }
        String label() { return weekdayLabel() + ", " + dateLabel(); }
        int key() { return year * 10000 + month * 100 + day; }
    }
    static final class Lunar {
        final int day, month, year;
        final boolean leap;
        Lunar(int day, int month, int year, boolean leap) {
            this.day = day; this.month = month; this.year = year; this.leap = leap;
        }
        String label() { return String.format(VI, "Âm lịch: %02d/%02d%s", day, month, leap ? " nhuận" : ""); }
    }
    static Civil local(long epochMillis) {
        Calendar c = new GregorianCalendar(VN, VI);
        c.setTimeInMillis(epochMillis);
        return new Civil(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH)+1,
                c.get(Calendar.YEAR), c.get(Calendar.DAY_OF_WEEK));
    }
    static Lunar lunar(Civil date) {
        return lunar(date.day, date.month, date.year);
    }
    static Lunar lunar(int d, int m, int y) {
        if (y < FIRST_YEAR || y > LAST_YEAR) return null;
        int day = jdn(d, m, y);
        int anchorYear = y;
        int start = lunarIndex(solsticeDay(y));
        int target = lunarIndex(day);
        if (target < start) { anchorYear = y - 1; start = lunarIndex(solsticeDay(anchorYear)); }
        int end = lunarIndex(solsticeDay(anchorYear + 1));
        int number = 11, year = anchorYear;
        boolean assignedLeap = false;
        for (int k = start; k < end; k++) {
            boolean leap = k > start && end - start == 13 && !assignedLeap
                    && sector(startOf(k)) == sector(startOf(k+1));
            if (leap) assignedLeap = true;
            else if (k > start) {
                number = number % 12 + 1;
                if (number == 1) year++;
            }
            if (k == target) return new Lunar(day - startOf(k) + 1, number, year, leap);
        }
        return null;
    }

    private static int jdn(int d, int m, int y) {
        int a = (14 - m) / 12, yy = y + 4800 - a, mm = m + 12*a - 3;
        return d + (153*mm + 2)/5 + 365*yy + yy/4 - yy/100 + yy/400 - 32045;
    }
    private static int lunarIndex(int day) {
        int k = (int)Math.floor((day - EPOCH) / PERIOD);
        while (startOf(k+1) <= day) k++;
        while (startOf(k) > day) k--;
        return k;
    }
    private static int solsticeDay(int y) {
        double lo = jdn(14, 12, y) - 0.5, hi = jdn(28, 12, y) - 0.5;
        for (int i=0;i<34;i++) {
            double mid = (lo + hi) / 2d;
            if (sunLongitude(mid) < 270) lo = mid; else hi = mid;
        }
        return (int)Math.floor((lo + hi)/2 + 0.5 + ZONE_DAYS);
    }
    private static int sector(int civilDay) {
        return (int)Math.floor(sunLongitude(civilDay - 0.5 - ZONE_DAYS) / 30);
    }
    private static double sin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double norm(double d) {
        double value = d % 360d;
        return value < 0 ? value + 360 : value;
    }
    private static double sunLongitude(double jd) {
        double t = (jd - 2451545) / 36525;
        double m = 357.52911 + t*(35999.05029 - 0.0001537*t);
        double l = 280.46646 + t*(36000.76983 + 0.0003032*t)
                + (1.914602 - t*(0.004817+0.000014*t))*sin(m)
                + (0.019993-0.000101*t)*sin(2*m) + 0.000289*sin(3*m);
        return norm(l - 0.00569 - 0.00478*sin(125.04-1934.136*t));
    }
    // Meeus ch. 49, true new moon: main periodic terms, with a UTC correction.
    private static int startOf(int k) {
        double t = k / 1236.85, t2 = t*t, t3 = t2*t, t4 = t2*t2;
        double base = EPOCH + PERIOD*k + .0001337*t2 - .000000150*t3 + .00000000073*t4;
        double m = 2.5534 + 29.10535670*k - .0000014*t2 - .00000011*t3;
        double p = 201.5643 + 385.81693528*k + .0107582*t2 + .00001238*t3 - .000000058*t4;
        double f = 160.7108 + 390.67050284*k - .0016118*t2 - .00000227*t3 + .000000011*t4;
        double om = 124.7746 - 1.56375588*k + .0020672*t2 + .00000215*t3;
        double e = 1 - .002516*t - .0000074*t2;
        double c = -.40720*sin(p) + .17241*e*sin(m) + .01608*sin(2*p) + .01039*sin(2*f)
                + .00739*e*sin(p-m) - .00514*e*sin(p+m) + .00208*e*e*sin(2*m)
                - .00111*sin(p-2*f) - .00057*sin(p+2*f) + .00056*e*sin(2*p+m)
                - .00042*sin(3*p) + .00042*e*sin(m+2*f) + .00038*e*sin(m-2*f)
                - .00024*e*sin(2*p-m) - .00017*sin(om) - .00007*sin(p+2*m)
                + .00004*sin(2*p-2*f) + .00004*sin(3*m) + .00003*sin(p+m-2*f)
                + .00003*sin(2*p+2*f) - .00003*sin(p+m+2*f) + .00003*sin(p-m+2*f)
                - .00002*sin(p-m-2*f) - .00002*sin(3*p+m) + .00002*sin(4*p);
        c += .000325*sin(299.77+.107408*k-.009173*t2) + .000165*sin(251.88+.016321*k)
                + .000164*sin(251.83+26.651886*k) + .000126*sin(349.42+36.412478*k)
                + .000110*sin(84.66+18.206239*k) + .000062*sin(141.74+53.303771*k)
                + .000060*sin(207.14+2.453732*k) + .000056*sin(154.84+7.306860*k)
                + .000047*sin(34.52+27.261239*k) + .000042*sin(207.19+.121824*k)
                + .000040*sin(291.34+1.844379*k) + .000037*sin(161.72+24.198154*k)
                + .000035*sin(239.56+25.513099*k) + .000023*sin(331.55+3.592518*k);
        double y = 2000 + (base-2451545)/365.2425;
        double u = y-2000;
        double deltaT = y < 2005 ? 63.86 + .3345*u - .060374*u*u + .0017275*u*u*u
                + .000651814*Math.pow(u,4) + .00002373599*Math.pow(u,5)
                : 62.92 + .32217*u + .005589*u*u;
        return (int)Math.floor(base + c - deltaT/86400 + 0.5 + ZONE_DAYS);
    }
}
