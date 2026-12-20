package com.crackmaster.app;

import android.app.Activity;
import android.graphics.Color;

/**
 * 轻量主题：浅色 / 深色两套配色，按 Store 主题开关取值。
 * 切换主题后由 Activity recreate() 重建页面。
 */
public final class Theme {

    private Theme() {}

    private static boolean dark;

    public static void apply(Activity act) {
        dark = Store.isDarkTheme(act);
    }

    public static boolean isDark() { return dark; }

    public static int title()  { return dark ? Color.parseColor("#F3F4F6") : Color.parseColor("#1A1A2E"); }
    public static int sub()     { return dark ? Color.parseColor("#9CA3AF") : Color.parseColor("#6B7280"); }
    public static int accent()  { return dark ? Color.parseColor("#818CF8") : Color.parseColor("#4F46E5"); }
    public static int accent2() { return dark ? Color.parseColor("#A78BFA") : Color.parseColor("#7C3AED"); }
    public static int card()    { return dark ? Color.parseColor("#1E1E2E") : Color.parseColor("#FFFFFF"); }
    public static int page()    { return dark ? Color.parseColor("#12121A") : Color.parseColor("#F3F4F6"); }
    public static int field()  { return dark ? Color.parseColor("#2A2A38") : Color.parseColor("#EEF0F4"); }
    public static int danger()  { return dark ? Color.parseColor("#F87171") : Color.parseColor("#DC2626"); }
    public static int ok()      { return dark ? Color.parseColor("#34D399") : Color.parseColor("#059669"); }
    public static int gray()    { return Color.parseColor("#9CA3AF"); }
}
