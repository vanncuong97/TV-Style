package vn.mivinhphuc.weather.studio;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RectShape;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

import static vn.mivinhphuc.weather.studio.Appearance.Item.*;
import static vn.mivinhphuc.weather.studio.MenuRow.*;
import static vn.mivinhphuc.weather.studio.Appearance.Item.X;
import static vn.mivinhphuc.weather.studio.Appearance.Item.Y;
import vn.mivinhphuc.weather.studio.Appearance.Item;

public final class Preview extends Activity {
    private static final int PHOTO_PERMISSION = 82, DOWNLOAD_PERMISSION = 83;
    private static final Item[] WEATHER_ITEMS = {LOCATION, TEMPERATURE, SYMBOL, DESCRIPTION};
    private static final Item[] CALENDAR_ITEMS = {WEEKDAY, SOLAR, LUNAR};
    private static final Item[] DETAIL_ITEMS = {RANGE, HUMIDITY, Item.RAIN, FORECAST};
    private static final String[] COLORS = {"Trắng và xanh ngọc", "Trắng", "Vàng nhạt", "Xanh ngọc"};
    private static final int[] INKS = {COLOR.initial, 0xffffff, 0xffe3a3, 0x99f0d3};

    private enum Page {
        HOME("Cài đặt"), WALL("Hình nền"), DATA("Nội dung thẻ"), STYLE("Kiểu thẻ"),
        PLACE("Vị trí thẻ"), MODE("Nội dung"), ARRANGE("Bố cục"), COLORS_PAGE("Màu chữ"),
        WEATHER("Thời tiết"), DATES("Lịch"), FORECAST_PAGE("Dự báo"), ICONS_PAGE("Kiểu biểu tượng");
        final String title;
        Page(String s) { title=s; }
        Page parent() {
            switch (this) {
                case ARRANGE: case COLORS_PAGE: return STYLE;
                case MODE: case WEATHER: case DATES: case FORECAST_PAGE: case ICONS_PAGE: return DATA;
                default: return HOME;
            }
        }
    }

    private Appearance style, trial;
    private Item editing;
    private WallpaperView preview;
    private FrameLayout page;
    private LinearLayout row, left, panel, menu;
    private ScrollView scroll;
    private TextView heading, status, tip;
    private ShapeDrawable sharpnessBar;
    private View brand, actions, examples;
    private MenuRow expand, lastFocus, toolbarReturn, refresh;
    private TextView help;
    private final ArrayList<MenuRow> entries = new ArrayList<>();
    private final ArrayList<Runnable> bindings = new ArrayList<>();
    private final Bitmap[] thumbs = new Bitmap[Appearance.THEMES.length];
    private Page current = Page.HOME;
    private float unit;
    private boolean importing, loading, fullscreen, rebuilding;
    private Runnable pendingSave;
    private final Runnable hideStatus = () -> status.setText("");

    private int dp(float n) { return Math.round(n*unit); }
    private LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }
    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, size*unit);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    private GradientDrawable fill(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private void notifyUser(String value) {
        status.removeCallbacks(hideStatus);
        status.setText(value);
        status.postDelayed(hideStatus, 4500);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
        unit=Math.min(metrics.widthPixels/960f,metrics.heightPixels/540f);
        style=Config.read(this);
        page=new FrameLayout(this);
        page.setBackgroundColor(BASE);
        row=new LinearLayout(this);
        page.addView(row,new FrameLayout.LayoutParams(-1,-1));
        left=column();
        row.addView(left,new LinearLayout.LayoutParams(0,-1,59));
        brand=brand();
        left.addView(brand,new LinearLayout.LayoutParams(-1,dp(74)));
        preview=new WallpaperView(this);
        left.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        examples=new View(this) {
            private final int[] codes = {0, 2, 0, 3, 61, 95, 45, 71};
            @Override protected void onDraw(Canvas canvas) {
                int set=(trial==null?style:trial).get(ICON_SET);
                float spacing=getWidth()/(float)codes.length;
                for (int i=0;i<codes.length;i++)
                    WeatherIcons.draw(canvas,(i+.5f)*spacing,getHeight()*.5f,dp(39),
                            codes[i],i!=2,set,1.1f,115);
            }
        };
        examples.setContentDescription("Mẫu nắng, mây, trăng, mưa, dông, sương mù và tuyết");
        left.addView(examples,new LinearLayout.LayoutParams(-1,dp(54)));
        actions=toolbar();
        left.addView(actions,new LinearLayout.LayoutParams(-1,dp(74)));

        panel=column();
        panel.setBackgroundColor(PANEL);
        panel.setPadding(dp(20),dp(20),dp(31),dp(20));
        row.addView(panel,new LinearLayout.LayoutParams(0,-1,41));
        heading=text("",25,TEXT);
        heading.setPadding(dp(15),0,0,dp(3));
        heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.setOnClickListener(v->{ if(current!=Page.HOME) up(); });
        heading.setFocusable(false);
        panel.addView(heading,new LinearLayout.LayoutParams(-1,dp(61)));
        scroll=new ScrollView(this);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setVerticalFadingEdgeEnabled(false);
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        menu=column();
        scroll.addView(menu,new ScrollView.LayoutParams(-1,-2));
        tip=text("",16,TEXT);
        tip.setGravity(Gravity.CENTER);
        tip.setCompoundDrawablePadding(dp(6));
        sharpnessBar=new ShapeDrawable(new RectShape() {
            @Override public void draw(Canvas c, Paint paint) {
                float mid=getHeight()/2f, radius=mid*.8f;
                float start=mid, end=getWidth()-mid;
                float x=start+(end-start)*style.get(SHARPNESS)/100f;
                paint.setAntiAlias(true);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(mid*.55f);
                paint.setColor(0xff616265);
                c.drawLine(start,mid,end,mid,paint);
                paint.setColor(GOLD);
                c.drawLine(start,mid,x,mid,paint);
                c.drawCircle(x,mid,radius,paint);
            }
        });
        sharpnessBar.setBounds(0,0,dp(340),dp(13));
        tip.setPadding(dp(18),dp(10),dp(18),dp(10));
        tip.setBackground(fill(0xef191a1d,9));
        page.addView(tip,new FrameLayout.LayoutParams(-2,-2));
        showEditor(false);
        open(Page.HOME,null);
        expand.setFocusable(false);
        if(Build.VERSION.SDK_INT>=26) entries.get(0).setFocusedByDefault(true);
        setContentView(page);
        entries.get(0).requestFocus();
        page.post(()->{
            if (!fullscreen && page.findFocus()==null) entries.get(0).requestFocus();
            expand.setFocusable(true);
        });
        if (style.weather()) load(false);
    }

    private View brand() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        View logo=new View(this) {
            private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path route=new Path();
            @Override protected void onDraw(Canvas c) {
                c.save(); c.scale(getWidth()/40f,getHeight()/32f);
                p.setStyle(Paint.Style.FILL); p.setColor(0xffffba55);
                c.drawCircle(26,9,6,p);
                p.setColor(GOLD); p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.5f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
                route.reset(); route.moveTo(2,23); route.lineTo(13,9); route.lineTo(23,21);
                route.quadTo(31,15,38,22); route.moveTo(7,28); route.quadTo(20,19,34,27);
                c.drawPath(route,p); c.restore();
            }
        };
        bar.addView(logo,new LinearLayout.LayoutParams(dp(34),dp(28)));
        TextView title=text("TV Style",25,TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-.025f);
        title.setPadding(dp(10),0,0,0);
        bar.addView(title);
        return bar;
    }
    private View toolbar() {
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        expand=new MenuRow(this,unit,EXPAND,"Xem toàn màn hình",false);
        expand.setOnClickListener(v->begin(null));
        bar.addView(expand,new LinearLayout.LayoutParams(dp(201),dp(46)));
        help=text("",14,MUTED);
        bar.addView(help,new LinearLayout.LayoutParams(-2,dp(46)));
        status=text("",14,MUTED);
        status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(dp(6),0,0,0);
        bar.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        return bar;
    }
    private MenuRow add(String title,int icon,boolean arrow,int height,Runnable action) {
        MenuRow b=new MenuRow(this,unit,icon,title,arrow);
        if(action!=null) b.setOnClickListener(v->{ if(!importing) action.run(); });
        entries.add(b);
        menu.addView(b,new LinearLayout.LayoutParams(-1,dp(height)));
        return b;
    }
    private void divider() {
        View v=new View(this);
        v.setBackgroundColor(0x24ffffff);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,Math.max(1,dp(.65f)));
        params.setMargins(dp(15),dp(8),dp(15),dp(8));
        menu.addView(v,params);
    }
    private MenuRow link(Page to,int icon,String value) {
        MenuRow b=add(to.title,icon,true,value==null?52:61,()->open(to,null));
        if (value!=null) b.detail(value,true);
        return b;
    }
    private String backgroundName() {
        int i=style.get(THEME);
        return i<Appearance.THEMES.length?Appearance.THEMES[i]:"Ảnh của bạn";
    }
    private String locationName() {
        return style.anchorIndex()<0?"Tự do":Appearance.POSITIONS[style.anchorIndex()];
    }
    private void home() {
        link(Page.WALL,PHOTO,backgroundName());
        add("Nhận ảnh từ điện thoại",QR,false,49,this::receivePhotos);
        divider();
        link(Page.DATA,INFO,Appearance.MODES[style.get(CONTENT)]);
        link(Page.STYLE,PALETTE,Appearance.LAYOUTS[style.get(LAYOUT)]+"  ·  "+value(SCALE,style.get(SCALE)));
        link(Page.PLACE,POSITION,locationName());
        divider();
        if (style.weather()) refresh=add("Cập nhật thời tiết",UPDATE,false,49,()->load(true));
        add("Đặt lại giao diện",RESET,false,49,this::confirmReset);
    }
    private void components(Item[] items) {
        for (Item item:items) adjustable(item);
    }
    private void adjustable(Item item) {
        MenuRow b=add(item.title,item==SHARPNESS?CLARITY:NONE,true,52,()->begin(item));
        bindings.add(()->b.detail(value(item,style.get(item)),false));
    }
    private void cardStyle() {
        link(Page.ARRANGE,INFO,Appearance.LAYOUTS[style.get(LAYOUT)]);
        adjustable(SCALE);
        adjustable(style.opacity());
        adjustable(RADIUS);
        MenuRow colors=add("Màu chữ",NONE,true,52,()->open(Page.COLORS_PAGE,null));
        colors.detail(style.get(COLOR)==COLOR.initial?"Mặc định":rgb(),false);
        colors.swatch=0xff000000|style.get(COLOR);
    }
    private void data() {
        link(Page.MODE,INFO,Appearance.MODES[style.get(CONTENT)]);
        adjustable(SHARPNESS);
        if(style.weather()) {
            MenuRow sets=add(Page.ICONS_PAGE.title,NONE,true,52,()->open(Page.ICONS_PAGE,null));
            sets.detail(Appearance.ICONS[style.get(ICON_SET)], false);
            sets.iconSet=style.get(ICON_SET);
        }
        divider();
        TextView caption=text("Hiện, ẩn và chỉnh cỡ từng mục",14,MUTED);
        caption.setPadding(dp(15),0,0,0);
        menu.addView(caption,new LinearLayout.LayoutParams(-1,dp(38)));
        if (style.weather()) link(Page.WEATHER,SUN,null);
        if (style.calendar()) link(Page.DATES,DATE,null);
        if (style.detail()) link(Page.FORECAST_PAGE,MenuRow.RAIN,null);
    }
    private void photos() {
        MenuRow photo=add("Ảnh có trong TV",PHOTO,true,55,this::chooseTvPhoto);
        if(style.get(THEME)>=Appearance.THEMES.length) photo.detail("Đang dùng",false);
        divider();
        TextView caption=text("Nền có sẵn",14,MUTED);
        caption.setPadding(dp(15),0,0,0);
        menu.addView(caption,new LinearLayout.LayoutParams(-1,dp(36)));
        for(int i=0;i<Appearance.THEMES.length;i++) {
            if(thumbs[i]==null) thumbs[i]=Card.thumbnail(i);
            MenuRow b=option(THEME,Appearance.THEMES[i],i,62);
            b.thumbnail=thumbs[i];
        }
    }
    private void iconSets() {
        LinearLayout band=null;
        for(int i=0;i<Appearance.ICONS.length;i++) {
            if(i==0 || (i&1)==1) {
                band=new LinearLayout(this);
                menu.addView(band,new LinearLayout.LayoutParams(-1,dp(i==0?58:72)));
            }
            MenuRow cell=new MenuRow(this,unit,NONE,Appearance.ICONS[i],false);
            cell.iconSet=i;
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-1,1);
            size.setMargins(dp(3),dp(3),dp(3),dp(3));
            band.addView(cell,size);
            entries.add(cell);
            bindChoice(cell,ICON_SET,i);
        }
    }
    private void positions() {
        LinearLayout band=null;
        for(int i=0;i<9;i++) {
            if(i%3==0) {
                band=new LinearLayout(this);
                menu.addView(band,new LinearLayout.LayoutParams(-1,dp(66)));
            }
            MenuRow cell=new MenuRow(this,unit,NONE,Appearance.POSITIONS[i],false);
            cell.spot=i;
            LinearLayout.LayoutParams cellSize=new LinearLayout.LayoutParams(0,-1,1);
            cellSize.setMargins(dp(3),dp(2),dp(3),dp(2));
            band.addView(cell,cellSize);
            entries.add(cell);
            bindChoice(cell,X,i);
        }
        TextView readout=text(locationName(),16,TEXT);
        readout.setGravity(Gravity.CENTER);
        menu.addView(readout,new LinearLayout.LayoutParams(-1,dp(51)));
        for(MenuRow cell : entries) {
            View.OnFocusChangeListener f=cell.getOnFocusChangeListener();
            cell.setOnFocusChangeListener((v,on)->{
                if(on) readout.setText(cell.name);
                else readout.setText(locationName());
                f.onFocusChange(v,on);
            });
        }
        divider();
        add("Di chuyển bằng remote",MOVE,false,54,()->begin(X));
        bindings.add(()->{
            for (int i=0;i<9;i++) entries.get(i).checked(i==style.anchorIndex());
            View active=menu.findFocus();
            readout.setText(active instanceof MenuRow && ((MenuRow)active).spot>=0
                    ?((MenuRow)active).name:locationName());
        });
    }
    private void options(Item item,String[] names) {
        for(int i=0;i<names.length;i++) {
            int code=item==COLOR?INKS[i]:i;
            MenuRow b=option(item,names[i],code,54);
            if(item==COLOR) b.swatch=0xff000000|code;
            if(item==LAYOUT) {
                String[] hints={"Hai phần đặt cạnh nhau","Hai phần xếp trên dưới","Nền thẻ trong suốt mặc định","Thêm độ ẩm, mưa và dự báo 3 ngày"};
                b.detail(hints[i],true);
            }
        }
        if(item==COLOR){
            MenuRow custom=add("Mã màu tùy chỉnh",NONE,true,54,this::customColor);
            custom.detail(rgb(),false);
            custom.swatch=0xff000000|style.get(COLOR);
            boolean customSelected=true;
            for(int c:INKS) if(style.get(COLOR)==c) customSelected=false;
            custom.checked(customSelected);
        }
    }
    private MenuRow option(Item item,String label,int code,int size) {
        MenuRow b=add(label,NONE,false,size,null);
        bindChoice(b,item,code);
        return b;
    }
    private void bindChoice(MenuRow b,Item item,int code) {
        b.checked((item==X?style.anchorIndex():style.get(item))==code);
        b.setOnFocusChangeListener((v,on)->{
            if (rebuilding || fullscreen) return;
            if (on) {
                status.removeCallbacks(hideStatus);
                status.setText("");
                trial=style.copy();
                if (item==X) trial.anchor(code);
                else trial.set(item,code);
            } else trial=null;
            if (item==ICON_SET) examples.invalidate();
            if(on) preview.update(trial,false);
            else if (v.getParent()!=null) preview.post(()->{
                if(trial==null && !isDestroyed()) preview.update(style,false);
            });
        });
        b.setOnClickListener(v->{
            if (importing) return;
            boolean wasWeather=style.weather();
            if(item==X) style.anchor(code);
            else style.set(item,code);
            trial=null;
            save("Đã lưu");
            up();
            if(!wasWeather && style.weather()) load(false);
        });
    }

    // Each drill-down has a stable parent. Back restores the entry used to get here.
    private void open(Page next,String target) {
        rebuilding=true;
        current=next;
        toolbarReturn=null;
        boolean root=next==Page.HOME;
        expand.setVisibility(root ? View.VISIBLE : View.GONE);
        help.setVisibility(root ? View.GONE : View.VISIBLE);
        examples.setVisibility(next==Page.ICONS_PAGE?View.VISIBLE:View.GONE);
        help.setText(next==Page.ICONS_PAGE || next==Page.PLACE || next==Page.ARRANGE || next==Page.MODE || next==Page.COLORS_PAGE
                ? "OK  Áp dụng        Back  Quay lại" : "OK  Chọn        Back  Quay lại");
        refresh=null;
        trial=null;
        lastFocus=null;
        heading.setText((next==Page.HOME?"":"‹  ")+next.title);
        entries.clear();
        bindings.clear();
        menu.removeAllViews();
        scroll.scrollTo(0,0);
        switch(next) {
            case HOME: home(); break;
            case WALL: photos(); break;
            case STYLE: cardStyle(); break;
            case DATA: data(); break;
            case PLACE: positions(); break;
            case MODE: options(CONTENT,Appearance.MODES); break;
            case ICONS_PAGE: iconSets(); break;
            case ARRANGE: options(LAYOUT,Appearance.LAYOUTS); break;
            case COLORS_PAGE: options(COLOR,COLORS); break;
            case WEATHER: components(WEATHER_ITEMS); break;
            case DATES: components(CALENDAR_ITEMS); break;
            case FORECAST_PAGE: components(DETAIL_ITEMS); break;
        }
        rebuilding=false;
        render(false);
        MenuRow initial=entries.get(0);
        for (MenuRow item:entries) {
            if(target==null ? (next!=Page.WALL && item.isSelected()) : item.name.equals(target))
                initial=item;
        }
        if (next==Page.PLACE && style.anchorIndex()<0) initial=entries.get(9);
        initial.requestFocus();
    }
    private void up() {
        if(current!=Page.HOME) open(current.parent(),current.title);
    }
    private void render(boolean reloadPhoto) {
        preview.update(trial==null?style:trial,reloadPhoto);
        for(Runnable binding:bindings) binding.run();
        if(refresh!=null) refresh.detail(loading?"Đang cập nhật…":"",false);
    }
    private void showEditor(boolean full) {
        fullscreen=full;
        int normal=full?View.GONE:View.VISIBLE;
        brand.setVisibility(normal);
        actions.setVisibility(normal);
        panel.setVisibility(normal);
        tip.setVisibility(full && editing!=null?View.VISIBLE:View.GONE);
        int pad=full?0:dp(36);
        left.setPadding(pad,full?0:dp(11),pad,full?0:dp(11));
        preview.setFramed(!full);
    }
    private void begin(Item item) {
        if(importing) return;
        View active=page.findFocus();
        if(active instanceof MenuRow) lastFocus=(MenuRow)active;
        editing=item;
        showEditor(true);
        if(item!=null) showTip();
    }
    private void finishEdit(boolean commit) {
        Item changed=editing;
        editing=null;
        if(changed!=null) {
            if(commit) save("Đã lưu");
            else {
                style=Config.read(this);
                render(false);
                notifyUser("Đã hủy thay đổi");
            }
        }
        showEditor(false);
        if(lastFocus!=null) lastFocus.requestFocus();
        else entries.get(0).requestFocus();
    }
    private static String value(Item item,int number) {
        if(item==RADIUS) return number+" px";
        return number==0 && item.component?"Ẩn":number+"%";
    }
    private void showTip() {
        String instruction=editing==X?"Dùng phím mũi tên để di chuyển":
                editing.title+"    ‹  "+value(editing,style.get(editing))+"  ›";
        if(editing.component) instruction+="      ↑ Hiện    ↓ Ẩn";
        tip.setCompoundDrawables(null,null,null,editing==SHARPNESS ? sharpnessBar : null);
        tip.setText(instruction+"       OK  Lưu      Back  Hủy");
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)tip.getLayoutParams();
        p.gravity=Gravity.CENTER_HORIZONTAL|(style.get(Y)>500?Gravity.TOP:Gravity.BOTTOM);
        p.topMargin=p.bottomMargin=dp(18);
        tip.setLayoutParams(p);
        preview.invalidate();
    }
    private boolean navigate(KeyEvent event) {
        int code=event.getKeyCode();
        boolean press=event.getAction()==KeyEvent.ACTION_DOWN;
        if(code==KeyEvent.KEYCODE_BACK && current!=Page.HOME) {
            if(event.getAction()==KeyEvent.ACTION_UP && !event.isCanceled()) up();
            return true;
        }
        int dx=code==KeyEvent.KEYCODE_DPAD_LEFT?-1:code==KeyEvent.KEYCODE_DPAD_RIGHT?1:0;
        int dy=code==KeyEvent.KEYCODE_DPAD_UP?-1:code==KeyEvent.KEYCODE_DPAD_DOWN?1:0;
        if(dx==0 && dy==0) return super.dispatchKeyEvent(event);
        if(!press) return true;
        View focus=page.findFocus();
        if(focus==expand) {
            if(dx>0 || dy!=0) {
                MenuRow dest=entries.contains(toolbarReturn)?toolbarReturn:entries.get(0);
                dest.requestFocus();
            }
            return true;
        }
        int i=entries.indexOf(focus);
        if(i<0) { entries.get(0).requestFocus(); return true; }
        MenuRow b=entries.get(i);
        if(current==Page.ICONS_PAGE) {
            int candidate=i;
            if(dy!=0) candidate=i==0 ? (dy>0?1:0) : Math.max(0,i+dy*2);
            else if(i>0 && (i%2==1 ? dx>0 : dx<0)) candidate=i+dx;
            if(candidate!=i && candidate<entries.size()) entries.get(candidate).requestFocus();
        } else if(b.spot>=0) {
            int candidate=i+dx+dy*3;
            if(dy>0 && i>=6) candidate=9;
            if(dx!=0 && (candidate<0||candidate/3!=i/3)) return true;
            if(candidate>=0 && candidate<entries.size()) entries.get(candidate).requestFocus();
        } else if(dy!=0) {
            int candidate=i+dy;
            if(current==Page.PLACE && dy<0) candidate=7;
            if(candidate>=0 && candidate<entries.size()) entries.get(candidate).requestFocus();
        } else if(event.getRepeatCount()==0) {
            if(dx<0) {
                if(current==Page.HOME) { toolbarReturn=b; expand.requestFocus(); }
                else up();
            } else if(b.opensPage()) b.performClick();
        }
        return true;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if(!fullscreen) return navigate(event);
        int key=event.getKeyCode();
        boolean ok=key==KeyEvent.KEYCODE_DPAD_CENTER || key==KeyEvent.KEYCODE_ENTER
                || key==KeyEvent.KEYCODE_NUMPAD_ENTER;
        if(ok || key==KeyEvent.KEYCODE_BACK) {
            if(event.getAction()==KeyEvent.ACTION_UP && !event.isCanceled()) finishEdit(ok);
            return true;
        }
        if(editing==null) return super.dispatchKeyEvent(event);
        int dx = key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0;
        int dy = key == KeyEvent.KEYCODE_DPAD_UP ? -1 : key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0;
        if (dx == 0 && dy == 0) return super.dispatchKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
        if (editing == X) {
            int delta = event.getRepeatCount() < 5 ? 5 : 25;
            style.set(X, style.get(X) + dx * delta);
            style.set(Y, style.get(Y) + dy * delta);
        } else if (editing.component) {
            int previous = style.get(editing);
            if (dy != 0) style.set(editing, dy < 0 ? 100 : 0);
            else style.set(editing, previous == 0 ? 100 : Math.max(65, previous + dx * editing.step));
            if (!style.weatherVisible() || !style.calendarVisible()) {
                style.set(editing, previous);
                tip.setText("Cần giữ ít nhất một mục trong mỗi nhóm. Đổi nhóm ở Nội dung.");
                return true;
            }
        } else {
            style.set(editing, style.get(editing) + (dx - dy) * editing.step);
        }
        showTip();
        return true;
    }

    @Override protected void onDestroy() {
        status.removeCallbacks(hideStatus);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if(fullscreen) finishEdit(false);
        else if(current!=Page.HOME) up();
        else super.onBackPressed();
    }

    private EditText input(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setSingleLine(true);
        field.setSaveEnabled(false);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setPadding(dp(20), dp(12), dp(20), dp(12));
        return field;
    }

    private String rgb() { return String.format(Locale.ROOT, "#%06X", style.get(COLOR)); }

    private void customColor() {
        EditText field = input("#RRGGBB");
        field.setTextColor(TEXT);
        field.setText(rgb());
        field.selectAll();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Mã màu chữ").setView(field)
                .setPositiveButton("Lưu", null).setNegativeButton("Hủy", null).show();
        styleDialog(dialog,false);
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            String hex = field.getText().toString().trim();
            if (!hex.matches("#?[0-9a-fA-F]{6}")) {
                field.setError("Nhập 6 ký tự, ví dụ #FFE3A3");
                return;
            }
            style.set(COLOR, Integer.parseInt(hex.replace("#", ""), 16));
            dialog.dismiss();
            save("Đã lưu màu chữ");
            up();
        });
    }

    private void confirmReset() {
        if(importing) return;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Đặt lại giao diện?")
                .setMessage("Thẻ và hình nền sẽ trở về mặc định. Ảnh đã lưu vẫn có trong “Ảnh có trong TV”.")
                .setNegativeButton("Hủy", null).setPositiveButton("Đặt lại", (d, which) -> {
                    style = new Appearance(Collections.emptyMap());
                    save("Đã đặt lại giao diện");
                    open(Page.HOME,null);
                    load(false);
                }).show();
        styleDialog(dialog,true);
    }

    private void styleDialog(AlertDialog dialog, boolean preferCancel) {
        Button cancel=dialog.getButton(DialogInterface.BUTTON_NEGATIVE);
        Button apply=dialog.getButton(DialogInterface.BUTTON_POSITIVE);
        PhotoDialogUi.button(cancel);
        PhotoDialogUi.button(apply);
        if(dialog.getWindow()!=null) {
            dialog.getWindow().setBackgroundDrawable(fill(PANEL,12));
            dialog.getWindow().setLayout(dp(442),-2);
            dialog.getWindow().setDimAmount(.65f);
        }
        if(preferCancel) cancel.requestFocus();
    }

    private void receivePhotos() {
        if (!importing) ReceivePhotos.open(this, () -> {
            if (isFinishing() || isDestroyed()) return;
            notifyUser("Đã lưu vào Download/TV Style");
            open(Page.WALL, "Ảnh có trong TV");
        });
    }

    // Only a confirmed Save action on Android 6–9 can reach this permission request.
    void requestDownloadPermission(Runnable continuation) {
        pendingSave = continuation;
        try {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, DOWNLOAD_PERMISSION);
        } catch (RuntimeException unavailable) {
            pendingSave = null;
            continuation.run();
        }
    }

    private boolean has(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }
    private boolean partial() {
        return Build.VERSION.SDK_INT >= 34 && has(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                && !has(Manifest.permission.READ_MEDIA_IMAGES);
    }
    private boolean canReadPhotos() {
        return Build.VERSION.SDK_INT >= 33 ? has(Manifest.permission.READ_MEDIA_IMAGES) || partial()
                : has(Manifest.permission.READ_EXTERNAL_STORAGE);
    }
    private void askPhotoPermission() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= 34) permissions = new String[] {
                Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED};
        else if (Build.VERSION.SDK_INT >= 33) permissions = new String[] {Manifest.permission.READ_MEDIA_IMAGES};
        else permissions = new String[] {Manifest.permission.READ_EXTERNAL_STORAGE};
        requestPermissions(permissions, PHOTO_PERMISSION);
    }
    private void openTvGallery() {
        boolean library = canReadPhotos();
        boolean full = Build.VERSION.SDK_INT >= 33 ? has(Manifest.permission.READ_MEDIA_IMAGES)
                : has(Manifest.permission.READ_EXTERNAL_STORAGE);
        TvGallery.open(this, this::importPhoto, this::askPhotoPermission, library, full);
    }
    private void chooseTvPhoto() {
        if (importing || isFinishing() || isDestroyed()) return;
        openTvGallery();
    }
    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (isDestroyed() || isFinishing()) return;
        if (code == PHOTO_PERMISSION) openTvGallery();
        if (code == DOWNLOAD_PERMISSION) {
            Runnable resume = pendingSave;
            pendingSave = null;
            if (resume != null) resume.run();
        }
    }

    private void importPhoto(Uri uri) {
        if (importing || isDestroyed() || isFinishing()) return;
        if (uri.equals(Uri.fromFile(Config.photo(this))) && Config.photo(this).isFile()) {
            acceptPhoto();
            return;
        }
        importing = true;

        notifyUser("Đang mở ảnh…");
        new Thread(() -> {
            boolean written = false;
            try {
                PhotoImport.save(getApplicationContext(), uri);
                written = true;
            } catch (IOException | RuntimeException ignored) { }
            boolean ok = written;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                importing = false;

                if (ok) acceptPhoto();
                else notifyUser("Không đọc được ảnh. Hãy thử ảnh JPG hoặc PNG khác.");
            });
        }, "save-wallpaper").start();
    }

    private void acceptPhoto() {
        Appearance saved = Config.read(this);
        saved.set(THEME, Appearance.LOCAL);
        Config.save(this, saved);
        style.set(THEME, Appearance.LOCAL);
        open(Page.HOME,Page.WALL.title);
        render(true);
        notifyUser("Đã đặt ảnh làm hình nền.");
    }

    private void save(String message) {
        Config.save(this, style);
        render(false);
        notifyUser(message);
    }

    private void load(boolean manual) {
        if (loading || !style.weather()) return;
        loading = true;
        if(refresh!=null) refresh.detail("Đang cập nhật…",false);
        if (manual) notifyUser("Đang cập nhật…");
        Weather.refresh(this, manual, ok -> {
            if (isDestroyed() || isFinishing()) return;
            loading = false;
            render(false);
            if (manual && style.weather()) notifyUser(ok ? "Đã cập nhật thời tiết."
                    : "Chưa cập nhật được. Thử lại sau hoặc kiểm tra kết nối mạng.");
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (preview != null) render(false);
    }

}

