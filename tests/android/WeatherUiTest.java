package com.tvstyle.app;
import android.content.Context;
import android.app.Activity;
import android.app.AlertDialog;
import android.widget.*;
import org.robolectric.shadows.ShadowAlertDialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import java.io.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.nio.file.Files;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.android.controller.ActivityController;
import static android.view.KeyEvent.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk={34,35}, qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi",
    shadows={WeatherUiTest.Rename.class}, manifest=org.robolectric.annotation.Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WeatherUiTest {
    @org.robolectric.annotation.Implements(android.system.Os.class)
    public static class Rename {
        @org.robolectric.annotation.Implementation
        protected static void rename(String a,String b) throws android.system.ErrnoException {
            try { Files.move(java.nio.file.Paths.get(a), java.nio.file.Paths.get(b),
                         java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            catch(IOException ex) { throw new android.system.ErrnoException("rename",5,ex); }
        }
    }

    static final String[] LEGACY={"Ngang","Dọc","Tối giản","Đầy đủ","Thanh gọn","Lịch lớn","Căn giữa","Dự báo dọc"};
    static final int UP=KEYCODE_DPAD_UP, DOWN=KEYCODE_DPAD_DOWN, LEFT=KEYCODE_DPAD_LEFT,
            RIGHT=KEYCODE_DPAD_RIGHT, OK=KEYCODE_DPAD_CENTER, BACK=KEYCODE_BACK;
    private Context app;
    private SharedPreferences prefs;
    private Activity act;
    private static void mount(Context context) throws Exception {
        var manager = context.getAssets();
        String loc = new File("tmp-ui221/fixture.zip").getCanonicalPath();
        int cookie=(int)android.content.res.AssetManager.class.getMethod("addAssetPath", String.class).invoke(manager,loc);
        assertTrue("wallpaper fixture",cookie>0);
        try(InputStream in=manager.open("wallpapers/5y6m35-preview.jpg")) { assertEquals(255,in.read()); }
    }
    private static String day(long time) {
        VietnameseDates.Civil date=VietnameseDates.local(time);
        return String.format(Locale.US,"%04d-%02d-%02d",date.year,date.month,date.day);
    }
    private void setup() throws Exception {
        app=RuntimeEnvironment.getApplication();
        mount(app);
        prefs=app.getSharedPreferences("appearance",0);
        prefs.edit().putInt("layout",0).putInt("theme",7).putInt("scale",130).putInt("content",0)
                .putInt("x",500).putInt("y",500).putInt("iconSet",2).putInt("opacity",65).commit();
        WeatherPlace.save(app,new WeatherPlace("Vĩnh Yên",21.3089,105.6049));
        long now=System.currentTimeMillis();
        JSONArray date=new JSONArray(), time=new JSONArray(), daylight=new JSONArray(),
                rain=new JSONArray(), temp=new JSONArray(), codes=new JSONArray();
        for(int d=0;d<6;d++) date.put(day(now+d*86400000L));
        for(int h=0;h<48;h++){
            time.put(date.getString(h/24)+String.format(Locale.US,"T%02d:00",h%24));
            daylight.put((h%24>=6&&h%24<=17)?1:0);
            temp.put((int)(26+5*Math.cos((h%24-14)*Math.PI/12)));
            codes.put(new int[]{1,2,3,2,0,1,61,3,0,1}[h%10]);
            rain.put((h%10==6)?80:10*(h%3));
        }
        JSONObject daily=new JSONObject().put("time",date).put("temperature_2m_min",new JSONArray("[20,20,23,24,17,18]"))
                .put("temperature_2m_max",new JSONArray("[30,29,30,31,25,28]"))
                .put("weather_code",new JSONArray("[2,1,2,3,61,0]"))
                .put("precipitation_probability_max",new JSONArray("[30,20,10,35,75,0]"));
        JSONObject hourly=new JSONObject().put("time",time).put("weather_code",codes).put("temperature_2m",temp)
                .put("precipitation_probability",rain).put("is_day",daylight);
        app.getSharedPreferences("current",0).edit().putString("place",WeatherPlace.read(app).key())
                .putInt("temperature",Float.floatToIntBits(26f)).putInt("code",2).putBoolean("day",true)
                .putFloat("humidity",72f).putLong("fetched",now).putString("daily",daily.toString())
                .putString("hourly",hourly.toString()).putFloat("wind",9f).putFloat("direction",45f).commit();
        assertEquals(5,Weather.cached(app).days.length);
        assertEquals(24,Weather.cached(app).hours.length);
        // Simulate a forecast refreshed an instant ago so opening settings is fully offline.
        setLast("lastStamp",WeatherPlace.stamp(app));
        setLast("lastAttempt",SystemClock.elapsedRealtime());
    }
    private static void setLast(String field,long n) throws Exception {
        var f=Weather.class.getDeclaredField(field);
        f.setAccessible(true); f.setLong(null,n);
    }
    private static void settle() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(310));
    }
    private ActivityController<Preview> launch() throws Exception {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        var controller=Robolectric.buildActivity(Preview.class);
        act=controller.get(); act.setTheme(android.R.style.Theme_Material_NoActionBar);
        mount(act);
        controller.setup(); settle(); return controller;
    }
    private View decor(){return act.getWindow().getDecorView();}
    private void tap(int key){
        Shadows.shadowOf(act).setCurrentFocus(decor().findFocus());
        act.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
        act.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
        settle();
        Shadows.shadowOf(act).setCurrentFocus(decor().findFocus());
        assertFalse("Unexpected close via "+key,act.isFinishing());
    }
    private void focus(String name){
        View selected=decor().findFocus();
        assertTrue("No focus for "+name,selected instanceof MenuRow);
        assertEquals(name,((MenuRow)selected).name);
        assertTrue(name+" not visible",selected.isEnabled()&&selected.isShown()&&selected.isFocused());
        Rect box=new Rect();
        assertTrue(selected.getGlobalVisibleRect(box));
        assertTrue("Clipped option "+name+" "+box, box.height()>=selected.getHeight()*.9 && box.width()>=selected.getWidth()*.9);
    }
    private void expect(int id){
        focus(Appearance.LAYOUTS[id]);
        assertEquals("Selection marker "+id, id==prefs.getInt("layout",-1),decor().findFocus().isSelected());
    }
    private void shot(String tag) throws Exception {
        View root=decor();
        assertEquals(1920,root.getWidth()); assertEquals(1080,root.getHeight());
        Bitmap frame=Bitmap.createBitmap(1920,1080,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(frame));
        try(FileOutputStream out=new FileOutputStream("shots-ui221/"+tag+".png")) {
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG,100,out));
        } finally {frame.recycle();}
    }
    private static WallpaperView wallpaper(View root){
        if(root instanceof WallpaperView) return (WallpaperView) root;
        if(root instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                WallpaperView v=wallpaper(group.getChildAt(i)); if(v!=null) return v;
            }
        }
        return null;
    }
    private int digest() {
        WallpaperView target=wallpaper(decor()); assertNotNull(target);
        int w=target.getWidth(),h=target.getHeight();
        Bitmap frame=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        target.draw(new Canvas(frame)); int[] pixels=new int[w*h];
        frame.getPixels(pixels,0,w,0,0,w,h);
        frame.recycle(); return Arrays.hashCode(pixels);
    }
    private void export() throws Exception {
        var f=WallpaperExport.class.getDeclaredField("WORKER"); f.setAccessible(true);
        ((ExecutorService)f.get(null)).submit(()->{}).get(20,TimeUnit.SECONDS);
        BitmapFactory.Options opts=new BitmapFactory.Options(); opts.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(Weather.image(app).getAbsolutePath(),opts);
        assertEquals(3840,opts.outWidth);assertEquals(2160,opts.outHeight);
        assertTrue(WallpaperExport.current(app,WallpaperExport.ensure(app)));
    }

    private static final String[] HOME = {
        "Chọn hình nền có sẵn", "Nhận ảnh từ điện thoại", "Ảnh có trên TV",
        "Vị trí", "Nội dung thẻ", "Kiểu thẻ"
    };
    private static final String STYLE_LIST="Mẫu thẻ";
    private void go(int key,int homeIndex){tap(key);focus(HOME[homeIndex]);}
    private void style(){
        focus(HOME[0]); go(DOWN,3); go(RIGHT,4); go(RIGHT,5);
        tap(OK);focus(STYLE_LIST);
    }
    private void photo(int index) {
        focus(Appearance.themeName(Appearance.FIRST_PHOTO+index));
    }
    private void unchanged(long version,int id,int photo){
        assertEquals("Trial writes are not allowed",version, Config.stamp(app));
        assertEquals(id,prefs.getInt("layout",-1));
        assertEquals(photo,prefs.getInt("theme",-1));
    }
    private void otherSettings(){
        assertEquals(130,prefs.getInt("scale",-1));
        assertEquals(2,prefs.getInt("iconSet",-1));
        assertEquals(500,prefs.getInt("x",-1));
        assertEquals(500,prefs.getInt("y",-1));
        assertEquals(65,prefs.getInt("opacity",-1));
        assertEquals("Vĩnh Yên",WeatherPlace.read(app).name);
    }
    @Test public void homeAndSubmenus() throws Exception {
        setup();
        try(var ctl=launch()) {
            shot("home-wall"); focus(HOME[0]);
            go(RIGHT,1); go(RIGHT,2);go(DOWN,5); shot("home-style");
            go(LEFT,4);go(UP,1);go(DOWN,4);go(LEFT,3);
            go(UP,0);go(DOWN,3);
            tap(OK);shot("position"); focus("Vị trí thẻ");
            tap(DOWN);
            focus("Địa điểm dự báo");
            tap(OK);shot("location");tap(BACK);focus("Địa điểm dự báo");
            go(BACK,3);
            go(RIGHT,4);tap(OK);shot("content"); go(BACK,4);
            go(RIGHT,5);tap(OK);shot("style");focus(STYLE_LIST);
            go(BACK,5);go(UP,2);go(LEFT,1);go(LEFT,0);
            otherSettings();
            assertFalse("Navigating menus must not export", Weather.image(app).exists());
            System.out.println("HOME 2x3 DPAD, location and style submenus, Back restored focus.");
        }
    }
    @Test public void landscapes() throws Exception {
        setup();
        assertEquals(3,Appearance.LANDSCAPES.length);
        try(var ctl=launch()){
            focus(HOME[0]); long version=Config.stamp(app);
            tap(OK);shot("wallpapers");photo(0);
            Set<Integer> seen=new HashSet<>();
            for(int i=0;i<Appearance.LANDSCAPES.length;i++){
                if(i>0)tap(RIGHT);
                photo(i);unchanged(version,0,7);
                assertTrue("Repeated wallpaper "+i,seen.add(digest()));
            }
            shot("wallpapers-last");
            for(int i=Appearance.LANDSCAPES.length-2;i>=0;i--){tap(LEFT);photo(i);}
            tap(RIGHT);photo(1);go(BACK,0);
            unchanged(version,0,7);assertFalse(Weather.image(app).exists());
            tap(OK);photo(0);tap(RIGHT);tap(RIGHT);photo(2);
            go(OK,0);unchanged(version+1,0,12);otherSettings();export();
        }
        try(var ctl=launch()){
            focus(HOME[0]);tap(OK);photo(2);tap(LEFT);photo(1);go(BACK,0);
            assertEquals(12,Config.read(app).get(Appearance.Item.THEME));
            System.out.println("Three native previews, Back cancelled, OK persisted theme 12 across reopening.");
        }
    }
    @Test public void templateShelf() throws Exception {
        setup();
        assertEquals(28,Appearance.LAYOUTS.length);
        assertEquals(28,Appearance.LAYOUT_HINTS.length);
        assertArrayEquals(LEGACY,Arrays.copyOf(Appearance.LAYOUTS,8));
        try(var ctl=launch()){
            long version=Config.stamp(app);
            style();shot("styles-page");tap(OK);shot("templates");
            Set<Integer> seen=new HashSet<>();
            for(int id=0;id<28;id++){
                if(id>0) tap(RIGHT);
                expect(id); unchanged(version,0,7);
                if(id%4==2)shot("group-"+(id/4+1)+(id==10?"-03":""));
                assertTrue("Repeated preview "+id,seen.add(digest()));
            }
            for(int id=26;id>=0;id--){tap(LEFT);expect(id);}
            tap(RIGHT);tap(RIGHT);expect(2);
            for(int g=1;g<7;g++){tap(DOWN);expect(4*g+2);}
            for(int g=5;g>=0;g--){tap(UP);expect(4*g+2);}
            tap(DOWN);tap(DOWN);expect(10);
            tap(BACK);focus(STYLE_LIST);
            unchanged(version,0,7);assertFalse(Weather.image(app).exists());
            tap(OK);expect(0);tap(DOWN);tap(DOWN);tap(RIGHT);tap(RIGHT);expect(10);
            tap(OK);focus(STYLE_LIST);
            unchanged(version+1,10,10);otherSettings();export();
            tap(OK);expect(10);shot("chosen-03");tap(BACK);focus(STYLE_LIST);
            go(BACK,5);shot("home-chosen-03");
        }
        try(var ctl=launch()){
            style();tap(OK); expect(10); tap(LEFT); expect(9);
            tap(BACK);focus(STYLE_LIST);tap(OK);expect(10);
            assertEquals(10,Config.read(app).get(Appearance.Item.LAYOUT));
            System.out.println("All 28 previews, group steps keeping columns, Back cancelled and 03 persisted.");
        }
    }
    @Test public void chooseColumnCalendarAndReopen() throws Exception {
        setup();
        int columns=Appearance.FIRST_WIDGET+3;
        assertEquals("04 · Lịch hai cột",Appearance.LAYOUTS[columns]);
        try(var ctl=launch()){
            long version=Config.stamp(app);
            style(); tap(OK); tap(DOWN); tap(DOWN); tap(RIGHT); tap(RIGHT); tap(RIGHT);
            expect(columns); shot("columns-04-preview"); unchanged(version,0,7);
            tap(OK); focus(STYLE_LIST); unchanged(version+1,columns,10);
            otherSettings(); export();
        }
        try(var ctl=launch()){
            style(); tap(OK); expect(columns); shot("columns-04-saved");
            tap(BACK); focus(STYLE_LIST); otherSettings();
        }
    }
    @Test public void footerAndAdjustments() throws Exception {
        setup();
        try(var ctl=launch()){
            long version=Config.stamp(app);
            style(); tap(DOWN);focus("Cỡ thẻ");tap(OK);tap(RIGHT);tap(BACK);
            unchanged(version,0,7);otherSettings();focus("Cỡ thẻ");
            tap(DOWN);focus("Nền thẻ");tap(OK);focus("Độ đậm nền thẻ");
            tap(DOWN);focus("Bo góc");tap(OK);tap(RIGHT);tap(BACK);tap(BACK);focus("Nền thẻ");
            tap(DOWN);focus("Màu chữ");tap(DOWN);focus("Độ nét nội dung");tap(DOWN);
            focus("Kiểu biểu tượng");tap(OK);tap(DOWN);tap(BACK);focus("Kiểu biểu tượng");
            go(BACK,5);tap(DOWN);focus("Xem toàn màn hình");tap(OK);tap(BACK);focus("Xem toàn màn hình");
            tap(RIGHT);focus("Đặt lại giao diện");tap(LEFT);focus("Xem toàn màn hình");go(UP,5);
            go(LEFT,4);go(LEFT,3);tap(OK);tap(OK);focus("Chính giữa");tap(LEFT);tap(BACK);focus("Vị trí thẻ");go(BACK,3);
            unchanged(version,0,7);otherSettings();
            System.out.println("Secondary settings, positions, icon sets, footer and full screen restored focus without saving.");
        }
    }
    @Test public void calendarOnly() throws Exception {
        setup();
        prefs.edit().putInt("content",1).commit();
        try(var ctl=launch()){
            go(DOWN,3);tap(OK);focus("Vị trí thẻ");tap(DOWN);focus("Vị trí thẻ");go(BACK,3);
            go(RIGHT,4);tap(OK);focus("Chế độ hiển thị");tap(DOWN);focus("Lịch");tap(DOWN);focus("Lịch");go(BACK,4);
            go(RIGHT,5);tap(OK);focus(STYLE_LIST);tap(OK);expect(0);tap(DOWN);expect(4);tap(BACK);tap(BACK);focus("Kiểu thẻ");
            assertEquals(1,prefs.getInt("content",-1));
            assertFalse(Weather.image(app).exists());
            System.out.println("Calendar-only mode preserves offline menu choices.");
        }
    }
    @Test public void upperEdgePreservesFocus() throws Exception {
        setup();
        try (var ctl=launch()) {
            long before=Config.stamp(app);
            for (int column=0;column<3;column++) {
                if (column!=0) go(RIGHT,column);
                go(UP,column); go(UP,column);
                go(DOWN,column+3); go(UP,column);
                assertNull(Shadows.shadowOf(act).getNextStartedActivity());
            }
            unchanged(before,0,7);
            go(LEFT,1); go(LEFT,0);
            tap(OK); photo(0); go(BACK,0);
        }
    }
    private static EditText input(View root){
        if(root instanceof EditText e) return e;
        if(root instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            EditText found=input(g.getChildAt(i));if(found!=null)return found;
        }
        return null;
    }
    private static boolean hasDetail(View v,String... parts) {
        if(v instanceof TextView t) {
            String value=t.getText().toString();
            for(String part:parts)if(!value.contains(part))return false;
            return true;
        }
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++)if(hasDetail(g.getChildAt(i),parts))return true;
        return false;
    }
    // Read the actual list used by the remote, without consulting the app's mapping table.
    private List<String> placeMenu217() {
        ViewGroup parent=(ViewGroup)decor().findFocus().getParent();
        List<String> names=new ArrayList<>();
        for(int i=0;i<parent.getChildCount();i++)
            if(parent.getChildAt(i) instanceof MenuRow row) names.add(row.name);
        return names;
    }

    @Test public void provinceAndLocalityBackPreserveForecast217() throws Exception {
        setup();
        var location=app.getSharedPreferences("weather_place",0);
        var original=new HashMap<>(location.getAll());
        var readings=new HashMap<>(app.getSharedPreferences("current",0).getAll());
        long before=Config.stamp(app);
        try(var ctl=launch()) {
            focus(HOME[0]);go(DOWN,3);tap(OK);focus("Vị trí thẻ");
            tap(DOWN);focus("Địa điểm dự báo");tap(OK);focus("Chọn tỉnh, thành");
            tap(OK);focus("Phú Thọ");
            List<String> names=placeMenu217();
            assertEquals(34,names.size());
            assertEquals(new HashSet<>(Arrays.asList(
                "An Giang","Bắc Ninh","Cà Mau","Cao Bằng","Cần Thơ","Đà Nẵng","Đắk Lắk","Điện Biên",
                "Đồng Nai","Đồng Tháp","Gia Lai","Hà Nội","Hà Tĩnh","Hải Phòng","Hồ Chí Minh","Huế",
                "Hưng Yên","Khánh Hòa","Lai Châu","Lâm Đồng","Lạng Sơn","Lào Cai","Nghệ An","Ninh Bình",
                "Phú Thọ","Quảng Ngãi","Quảng Ninh","Quảng Trị","Sơn La","Tây Ninh","Thái Nguyên",
                "Thanh Hóa","Tuyên Quang","Vĩnh Long")),new HashSet<>(names));
            shot("province-list");
            tap(OK);focus("Vĩnh Yên");
            assertTrue(placeMenu217().containsAll(Arrays.asList("Việt Trì","Vĩnh Yên","Hòa Bình","Phúc Yên","Tam Đảo")));
            shot("province-localities");
            tap(OK);focus("Dùng địa điểm này");
            assertTrue("The saved forecast must retain its locality and show the merged province",
                hasDetail(decor(),"Vĩnh Yên, Phú Thọ"));
            shot("province-confirm");
            tap(BACK);focus("Vĩnh Yên");tap(BACK);focus("Phú Thọ");
            // Go far enough to scroll from the current province to the end of the list.
            int first=names.indexOf("Phú Thọ");
            for(int i=first+1;i<names.size();i++){tap(DOWN);focus(names.get(i));}
            focus("Vĩnh Long");shot("province-last");
            tap(OK);
            List<String> local=placeMenu217();
            assertTrue(local.containsAll(Arrays.asList("Bến Tre","Trà Vinh","Vĩnh Long")));
            focus(local.get(0));
            int target=local.indexOf("Trà Vinh");
            for(int i=0;i<target;i++)tap(DOWN);
            focus("Trà Vinh");tap(OK);focus("Dùng địa điểm này");
            assertTrue(hasDetail(decor(),"Trà Vinh, Vĩnh Long"));
            assertEquals(original,location.getAll());
            tap(BACK);focus("Trà Vinh");tap(BACK);focus("Vĩnh Long");
            tap(BACK);focus("Chọn tỉnh, thành");tap(BACK);focus("Địa điểm dự báo");
            go(BACK,3);
            assertEquals(original,location.getAll());
            assertEquals(readings,app.getSharedPreferences("current",0).getAll());
            assertEquals("21.3089,105.6049",WeatherPlace.read(app).key());
            unchanged(before,0,7);
            assertFalse("Preview of a different location must not export",Weather.image(app).exists());
        }
    }

    @Test public void offlineProvinceSearchAndConfirm217() throws Exception {
        setup();
        long stamp=WeatherPlace.stamp(app);
        var active=Weather.class.getDeclaredField("active"); active.setAccessible(true);
        assertNull(active.get(null));
        try(var ctl=launch()){
            go(DOWN,3);tap(OK);tap(DOWN);tap(OK);tap(DOWN);focus("Tìm theo tên");
            tap(OK);
            AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(d.isShowing());
            input(d.getWindow().getDecorView()).setText("vinh phuc");
            d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            for(int i=0;i<100 && !hasDetail(decor(),"Phúc Yên, Phú Thọ");i++) {
                Thread.sleep(15);settle();
            }
            settle();
            focus("Vĩnh Yên, Phú Thọ");
            assertEquals(Arrays.asList("Vĩnh Yên, Phú Thọ","Phúc Yên, Phú Thọ","Tam Đảo, Phú Thọ",
                    "Tìm thêm trên mạng","Tìm lại"), placeMenu217());
            tap(DOWN);focus("Phúc Yên, Phú Thọ");shot("province-search");
            tap(OK);focus("Dùng địa điểm này");tap(BACK);focus("Phúc Yên, Phú Thọ");
            tap(OK);focus("Dùng địa điểm này");
            assertEquals(stamp,WeatherPlace.stamp(app));
            // Supply an existing in-flight request for the new revision to keep the test offline.
            var pending=Class.forName("com.tvstyle.app.Weather$Request");
            var ctor=pending.getDeclaredConstructor(Context.class,WeatherPlace.class,long.class);
            ctor.setAccessible(true);
            Object request=ctor.newInstance(app,new WeatherPlace("Phúc Yên",21.237,105.7048),stamp+1L);
            active.set(null,request);
            tap(OK);focus("Địa điểm dự báo");export();
            assertEquals(stamp+1,WeatherPlace.stamp(app));
            assertEquals("Phúc Yên, Phú Thọ",WeatherPlace.read(app).fullName());
            assertEquals("21.237,105.7048",WeatherPlace.read(app).key());
            assertNull("Do not reuse weather for Vĩnh Yên at Phúc Yên",Weather.cached(app));
            var callbacks=pending.getDeclaredField("callbacks");callbacks.setAccessible(true);
            assertFalse(((List<?>)callbacks.get(request)).isEmpty());
            tap(OK);tap(OK);focus("Phú Thọ");tap(OK);focus("Phúc Yên");
        } finally { active.set(null,null); }
    }
    // Observe the final text passes on the actual native canvas. A stroked edge is not a second label.
    private static final class CreditCanvas218 extends Canvas {
        int sources, warnings;
        final Rect source = new Rect();
        float descriptionX=Float.NaN, descriptionBottom=Float.NaN;
        boolean columns;
        String description;
        CreditCanvas218(Bitmap target) { super(target); }

        @Override public void drawText(String s, float x, float y, android.graphics.Paint p) {
            super.drawText(s, x, y, p);
            if (p.getStyle() == android.graphics.Paint.Style.STROKE) return;
            if (columns && s.equals(description)) {
                assertEquals(android.graphics.Paint.Align.LEFT,p.getTextAlign());
                descriptionX=x;
                descriptionBottom=y+p.descent();
            }
            if (s.contains("Dữ liệu cũ")) warnings++;
            if (!s.toLowerCase(Locale.ROOT).contains("open-meteo")) return;
            assertEquals("open-meteo.com",s);
            assertEquals(columns ? android.graphics.Paint.Align.LEFT :
                    android.graphics.Paint.Align.RIGHT,p.getTextAlign());
            if (columns) {
                assertEquals("Source must start directly under the weather description",descriptionX,x,.01f);
                assertTrue("Source overlaps the weather description",y+p.ascent()>descriptionBottom);
            }
            assertTrue(p.getTextSize() <= 13f);
            sources++;
            float width=p.measureText(s);
            float left=x-(p.getTextAlign()==android.graphics.Paint.Align.RIGHT ? width :
                    p.getTextAlign()==android.graphics.Paint.Align.CENTER ? width/2 : 0);
            android.graphics.RectF bounds=new android.graphics.RectF(left,y+p.ascent(),left+width,y+p.descent());
            getMatrix().mapRect(bounds);
            bounds.roundOut(source);
        }

        // Check for visible ink in the source band, including the contrasting edge on white photos.
        int toneRange(Bitmap frame) {
            int lo=255, hi=0;
            int[] row=new int[source.width()];
            for(int y=source.top; y<source.bottom; y++) {
                frame.getPixels(row,0,row.length,source.left,y,row.length,1);
                for(int pixel:row){
                    int luma=(299*((pixel>>>16)&255)+587*((pixel>>>8)&255)+114*(pixel&255))/1000;
                    lo=Math.min(lo,luma);
                    hi=Math.max(hi,luma);
                }
            }
            return hi-lo;
        }
    }

    @Test public void weatherCreditOnAllCards218() throws Exception {
        setup();
        WeatherPlace place=WeatherPlace.read(app);
        Weather.Data fresh=Weather.cached(app);
        assertNotNull(fresh);
        assertFalse(fresh.stale());
        long now=System.currentTimeMillis();
        Map<String,Object> cache=new HashMap<>(app.getSharedPreferences("current",0).getAll());
        cache.put("fetched",now-Weather.MAX_AGE-60_000L);
        Weather.Data old=Weather.fromCache(cache,place.key(),now);
        assertNotNull(old);
        assertTrue(old.stale());
        Bitmap frame=Bitmap.createBitmap(1920,1080,Bitmap.Config.ARGB_8888);
        Bitmap scene=Card.background(app,Appearance.FIRST_PHOTO);
        Bitmap glass=Card.frost(scene);
        try {
            String[] suffix={"","-stale","-calendar","-transparent","-transparent-dark","-offline","-small","-large"};
            for(int layout=0;layout<Appearance.LAYOUTS.length;layout++) {
                for(int pass=0;pass<suffix.length;pass++){
                    boolean calendarOnly=pass==2, transparent=pass==3 || pass==4;
                    boolean dataShown=!calendarOnly && pass!=5;
                    Appearance style=Config.read(app);
                    style.set(Appearance.Item.LAYOUT,layout);
                    style.set(Appearance.Item.SCALE,pass==6 ? 50 : pass==7 ? 150 : 100);
                    style.set(Appearance.Item.CONTENT,calendarOnly ? 1 : pass==4 ? 2 : 0);
                    style.set(style.opacity(),transparent ? 0 : 80);
                    if (transparent) style.set(Appearance.Item.SHARPNESS,0);
                    String tag=String.format(Locale.ROOT,"credit-%02d%s",layout,suffix[pass]);
                    CreditCanvas218 canvas=new CreditCanvas218(frame);
                    canvas.columns=style.widget()==4;
                    canvas.description=fresh.description;
                    canvas.scale(1.5f,1.5f);
                    if (transparent) canvas.drawColor(pass==3 ? 0xfffafafa : 0xff10141c);
                    else canvas.drawBitmap(scene,null,new Rect(0,0,Card.WIDTH,Card.HEIGHT),null);
                    new Card(canvas,style,calendarOnly ? null : place,
                            pass==1 || pass==6 ? old : dataShown ? fresh : null).overlay(glass);
                    assertEquals(tag+" source count",dataShown ? 1 : 0,canvas.sources);
                    assertEquals(tag+" old data warning",pass==1 || pass==6 ? 1 : 0,canvas.warnings);
                    if(dataShown) {
                        assertTrue(tag+" source outside display "+canvas.source,
                                new Rect(0,0,1920,1080).contains(canvas.source));
                        int range=canvas.toneRange(frame);
                        assertTrue(tag+" weak contrast in source band "+range,range>=38);
                    }
                    if (android.os.Build.VERSION.SDK_INT==34 && pass < 6 &&
                            (layout==0 || layout==3 || layout==4 || layout==11 || layout==16 || layout==24 ||
                                pass==0 && (layout==1 || layout==2 || layout==6))) {
                        try (FileOutputStream out=new FileOutputStream("shots-ui221/"+tag+".png")) {
                            assertTrue(frame.compress(Bitmap.CompressFormat.PNG,100,out));
                        }
                    }
                }
            }
        } finally {frame.recycle();glass.recycle();scene.recycle();}
    }

}
