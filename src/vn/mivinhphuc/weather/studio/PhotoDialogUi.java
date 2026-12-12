package vn.mivinhphuc.weather.studio;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

/** Shared colors and remote-control states for the two photo dialogs. */
final class PhotoDialogUi {
    static final int BACKDROP = 0xff141518;
    static final int PANEL = 0xff202226;
    static final int SECONDARY = 0xffb8babf;
    static final int ACCENT = 0xffffe1ac;
    private static final int INK = 0xff191a1d;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private PhotoDialogUi() {}

    static int dp(Context context, int units) {
        return Math.round(context.getResources().getDisplayMetrics().density * units);
    }

    static GradientDrawable rounded(Context context, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, 8));
        return shape;
    }

    static TextView heading(Context context, String text) {
        TextView title = new TextView(context);
        title.setText(text);
        title.setTextSize(24);
        title.setTypeface(MEDIUM);
        title.setTextColor(Color.WHITE);
        return title;
    }

    static void button(Button button) {
        Context context = button.getContext();
        button.setAllCaps(false);
        button.setFocusable(true);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(MEDIUM);
        button.setTextSize(16);
        button.setStateListAnimator(null);
        button.setBackgroundTintList(null);
        highlight(button, button, android.R.attr.state_focused);
        button.setMinHeight(dp(context, 46));
        button.setMinWidth(dp(context, 100));
        button.setPadding(dp(context, 18), dp(context, 8), dp(context, 18), dp(context, 8));
    }

    static void highlight(View surface, TextView label, int activeState) {
        Context context = surface.getContext();
        int[] disabled = {-android.R.attr.state_enabled};
        int[] pressed = {android.R.attr.state_pressed};
        int[] active = {activeState};
        int[] normal = {};
        StateListDrawable states = new StateListDrawable();
        states.addState(disabled, rounded(context, 0xff282a2f));
        states.addState(pressed, rounded(context, 0xfff4c884));
        states.addState(active, rounded(context, ACCENT));
        states.addState(normal, rounded(context, 0xff33363c));
        surface.setBackground(states);
        label.setTextColor(new ColorStateList(new int[][] {disabled, pressed, active, normal},
                new int[] {0xff92959d, INK, INK, Color.WHITE}));
    }
}
