package com.room.tv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;

final class RoomUi {
    static final int INK = Color.rgb(233,242,233), MUTED = Color.rgb(168,193,177);
    static int dp(Context c, int n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
    static GradientDrawable background(int color, int radius, Context c) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c, radius)); return d; }
    static LinearLayout column(Context c) { LinearLayout v = new LinearLayout(c); v.setOrientation(LinearLayout.VERTICAL); return v; }
    static TextView text(Context c, String value, int size, boolean strong) { TextView v = new TextView(c); v.setText(value); v.setTextSize(size); v.setTextColor(strong ? INK : MUTED); v.setTypeface(Typeface.create("sans-serif", strong ? Typeface.BOLD : Typeface.NORMAL)); v.setPadding(0,dp(c,5),0,dp(c,5)); return v; }
    static Button button(Context c, String value, boolean primary) {
        Button v = new Button(c); v.setText(value); v.setTextSize(13); v.setAllCaps(false); v.setTextColor(INK);
        int normal = primary ? Color.rgb(64,109,82) : Color.rgb(32,55,46);
        v.setBackground(background(normal, 12, c)); v.setPadding(dp(c,18),dp(c,6),dp(c,18),dp(c,6));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,dp(c,44)); params.setMargins(0,dp(c,5),0,dp(c,5)); v.setLayoutParams(params);
        v.setOnFocusChangeListener((view, focused) -> { GradientDrawable d = background(focused ? Color.rgb(78,127,94) : normal,12,c); if (focused) d.setStroke(dp(c,2),Color.rgb(181,215,170)); view.setBackground(d); view.setScaleX(focused?1.015f:1f); view.setScaleY(focused?1.015f:1f); }); return v;
    }
    static LinearLayout page(Context c) { LinearLayout body = column(c); body.setPadding(dp(c,42),dp(c,22),dp(c,42),dp(c,22)); body.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(24,47,37),Color.rgb(10,24,27)})); return body; }
}
