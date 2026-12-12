package vn.mivinhphuc.weather.studio;
import java.time.Instant;
import java.time.LocalDate;
class CalendarSmoke {
    static void check(int day, int month, int year, int ld, int lm, int ly, boolean leap) {
        VietnameseDates.Lunar l = VietnameseDates.lunar(day,month,year);
        if (l == null || l.day!=ld || l.month!=lm || l.year!=ly || l.leap!=leap)
            throw new AssertionError(day+"/"+month+"/"+year+" -> "+(l==null ? "null":l.label()+"/"+l.year));
    }
    public static void main(String[] args) {
        check(10,2,2024,1,1,2024,false);
        check(29,1,2025,1,1,2025,false);
        check(25,6,2025,1,6,2025,false);
        check(25,7,2025,1,6,2025,true);
        check(23,8,2025,1,7,2025,false);
        check(17,2,2026,1,1,2026,false);
        check(6,2,2027,1,1,2027,false);
        check(26,1,2028,1,1,2028,false);
        check(17,2,2007,1,1,2007,false);
        if (VietnameseDates.local(Instant.parse("2026-12-11T16:59:59Z").toEpochMilli()).key()!=20261211
                || VietnameseDates.local(Instant.parse("2026-12-11T17:00:00Z").toEpochMilli()).key()!=20261212)
            throw new AssertionError("UTC+7 rollover");
        VietnameseDates.Lunar prev = null;
        for (LocalDate d=LocalDate.of(2000,1,1); !d.isAfter(LocalDate.of(2050,12,31)); d=d.plusDays(1)) {
            VietnameseDates.Lunar today=VietnameseDates.lunar(d.getDayOfMonth(),d.getMonthValue(),d.getYear());
            if (today==null || today.day<1 || today.day>30 || today.month<1 || today.month>12) throw new AssertionError(d);
            if (prev!=null && today.day!=prev.day+1 && !(today.day==1 && (prev.day==29 || prev.day==30)))
                throw new AssertionError("Day discontinuity "+d);
            prev=today;
        }
        System.out.println("PASS: Vietnamese Tết, leap month 6, UTC+7 rollover and 2000–2050 date continuity");
    }
}
