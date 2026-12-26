package com.crackmaster.app;

import android.app.Activity;

/**
 * 轻量主题：浅色 / 深色两套配色，按 Store 主题开关取值。
 * 切换主题后由 Activity recreate() 重建页面。
 */
public final class Theme {

    private Theme() {}

    /** 各配色预解析为编译期 int 常量，避免每次取色重复 parseColor。 */
    private static final int D_TITLE = 0xFFF3F4F6, L_TITLE = 0xFF1A1A2E;
    private static final int D_SUB = 0xFF9CA3AF, L_SUB = 0xFF6B7280;
    private static final int D_ACCENT = 0xFF818CF8, L_ACCENT = 0xFF4F46E5;
    private static final int D_ACCENT2 = 0xFFA78BFA, L_ACCENT2 = 0xFF7C3AED;
    private static final int D_CARD = 0xFF1E1E2E, L_CARD = 0xFFFFFFFF;
    private static final int D_PAGE = 0xFF12121A, L_PAGE = 0xFFF3F4F6;
    private static final int D_FIELD = 0xFF2A2A38, L_FIELD = 0xFFEEF0F4;
    private static final int D_DANGER = 0xFFF87171, L_DANGER = 0xFFDC2626;
    private static final int D_OK = 0xFF34D399, L_OK = 0xFF059669;
    private static final int GRAY = 0xFF9CA3AF;

    private static boolean dark;

    public static void apply(Activity act) {
        dark = Store.isDarkTheme(act);
    }

    public static boolean isDark() { return dark; }

    public static int title()  { return dark ? D_TITLE : L_TITLE; }
    public static int sub()     { return dark ? D_SUB : L_SUB; }
    public static int accent()  { return dark ? D_ACCENT : L_ACCENT; }
    public static int accent2() { return dark ? D_ACCENT2 : L_ACCENT2; }
    public static int card()    { return dark ? D_CARD : L_CARD; }
    public static int page()    { return dark ? D_PAGE : L_PAGE; }
    public static int field()  { return dark ? D_FIELD : L_FIELD; }
    public static int danger()  { return dark ? D_DANGER : L_DANGER; }
    public static int ok()      { return dark ? D_OK : L_OK; }
    public static int gray()    { return GRAY; }
}
