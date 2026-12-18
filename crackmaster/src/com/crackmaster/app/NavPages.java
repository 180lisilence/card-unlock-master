package com.crackmaster.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * 指挥棒侧边导航的非解卡页面工厂。
 *
 * 解卡页由 MainActivity 承载；本类负责加密 / 设置 / 链接爬取 / 链接收藏 / 二维码五个页面的界面骨架。
 * 业务逻辑除收藏本地列表外，其余先以占位交互呈现，后续逐模块接入。
 */
public final class NavPages {

    private NavPages() {}

    // ---- 配色（与 MainActivity 一致）----
    static final int C_TITLE = Color.parseColor("#1A1A2E");
    static final int C_SUB = Color.parseColor("#6B7280");
    static final int C_ACCENT = Color.parseColor("#4F46E5");
    static final int C_ACCENT2 = Color.parseColor("#7C3AED");
    static final int C_OK = Color.parseColor("#059669");
    static final int C_CARD = Color.parseColor("#FFFFFF");
    static final int C_PAGE = Color.parseColor("#F3F4F6");
    static final int C_FIELD = Color.parseColor("#EEF0F4");
    static final int C_GRAY = Color.parseColor("#9CA3AF");

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static GradientDrawable round(Context c, int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    static TextView tv(Context c, String text, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return t;
    }

    static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextSize(15);
        e.setTextColor(C_TITLE);
        e.setHintTextColor(C_SUB);
        e.setBackgroundDrawable(round(c, C_FIELD, dp(c, 12)));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        e.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 8);
        e.setLayoutParams(lp);
        return e;
    }

    static Button button(Context c, String text, int bg, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.WHITE);
        b.setBackgroundDrawable(round(c, bg, dp(c, 14)));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 10);
        b.setLayoutParams(lp);
        return b;
    }

    /** 包一层纵向内容容器，统一边距。 */
    static LinearLayout contentBox(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 18);
        box.setPadding(p, dp(c, 18), p, dp(c, 28));
        return box;
    }

    static ScrollView pageScroll(Context c, LinearLayout box) {
        ScrollView sv = new ScrollView(c);
        sv.setBackgroundColor(C_PAGE);
        sv.addView(box, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    static void copyText(Context c, String s) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("文本", s));
    }

    private static void todo(final Activity act, String what) {
        Toast.makeText(act, what + "（待接入）", Toast.LENGTH_SHORT).show();
    }

    // ==================== 1. 加密（占位）====================

    public static View buildEncrypt(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "加密", 26, C_TITLE, true));
        TextView sub = tv(act, "解卡的正向链路 · 给普通 APK 注入卡密校验并输出加锁安装包", 13, C_SUB, false);
        box.addView(sub);

        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(round(act, C_CARD, dp(act, 16)));
        card.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.topMargin = dp(act, 14);
        card.setLayoutParams(cp);

        card.addView(tv(act, "模块待开发", 16, C_ACCENT, true));
        card.addView(tv(act, "本页将实现：选择普通 APK → 写入共享密钥与门卫校验 → 重打包重签名，"
                + "输出需要正确卡密才能进入的加锁 APK。卡密规则与解卡侧发卡算法逐位对齐。", 13, C_SUB, false));

        Button stub = button(act, "生成加密 APK（开发中）", C_GRAY, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "加密打包"); }
        });
        stub.setEnabled(false);
        card.addView(stub);
        box.addView(card);
        return pageScroll(act, box);
    }

    // ==================== 2. 设置 ====================

    public static View buildSettings(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "设置", 26, C_TITLE, true));

        // 默认启动模块
        LinearLayout row1 = settingsRow(act, "默认启动模块", "进入 App 时打开的页面");
        Spinner sp = new Spinner(act);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(act,
                android.R.layout.simple_spinner_item,
                new String[]{"解卡", "加密", "链接爬取", "链接收藏", "二维码"});
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        row1.addView(sp);
        box.addView(row1);

        Button clearCache = button(act, "清理缓存", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "清理缓存"); }
        });
        box.addView(clearCache);

        // 关于
        LinearLayout about = new LinearLayout(act);
        about.setOrientation(LinearLayout.VERTICAL);
        about.setBackgroundDrawable(round(act, C_CARD, dp(act, 16)));
        about.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.topMargin = dp(act, 14);
        about.setLayoutParams(ap);
        about.addView(tv(act, "关于", 16, C_TITLE, true));
        about.addView(tv(act, "应用名：指挥棒", 13, C_TITLE, false));
        about.addView(tv(act, "包名：" + act.getPackageName(), 13, C_SUB, false));
        about.addView(tv(act, "版本：1.4.2 (versionCode 9)", 13, C_SUB, false));
        box.addView(about);

        return pageScroll(act, box);
    }

    private static LinearLayout settingsRow(Activity act, String title, String desc) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundDrawable(round(act, C_CARD, dp(act, 16)));
        row.setPadding(dp(act, 16), dp(act, 14), dp(act, 16), dp(act, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(act, 12);
        row.setLayoutParams(lp);
        row.addView(tv(act, title, 15, C_TITLE, true));
        row.addView(tv(act, desc, 12, C_SUB, false));
        return row;
    }

    // ==================== 3. 链接爬取 ====================

    public static View buildCrawler(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接爬取", 26, C_TITLE, true));
        box.addView(tv(act, "输入网页链接，提取正文文字，结果可复制、导出或打开原链接", 13, C_SUB, false));

        final EditText etUrl = field(act, "https:// 网页链接");
        box.addView(etUrl);

        Button go = button(act, "开始爬取", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "网页正文爬取"); }
        });
        box.addView(go);

        final ProgressBar bar = new ProgressBar(act, null,
                android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(act, 12);
        bar.setLayoutParams(bp);
        bar.setProgress(0);
        box.addView(bar);

        final TextView tip = tv(act, "等待开始 ...", 12, C_SUB, false);
        box.addView(tip);

        final TextView result = tv(act, "", 13, C_TITLE, false);
        result.setTextIsSelectable(true);
        result.setTypeface(Typeface.MONOSPACE);
        result.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        result.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 180));
        rp.topMargin = dp(act, 10);
        result.setLayoutParams(rp);
        box.addView(result);

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setWeightSum(3);
        box.addView(btns);
        addRowButton(act, btns, "复制", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (result.getText().length() == 0) { Toast.makeText(act, "暂无结果", Toast.LENGTH_SHORT).show(); return; }
                copyText(act, result.getText().toString());
                Toast.makeText(act, "已复制", Toast.LENGTH_SHORT).show();
            }
        });
        addRowButton(act, btns, "导出", C_OK, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "导出正文文本"); }
        });
        addRowButton(act, btns, "打开链接", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String u = etUrl.getText().toString().trim();
                if (u.length() == 0) { Toast.makeText(act, "请先输入链接", Toast.LENGTH_SHORT).show(); return; }
                try {
                    act.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(u)));
                } catch (Exception e) { Toast.makeText(act, "无法打开: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            }
        });

        return pageScroll(act, box);
    }

    private static void addRowButton(Activity act, LinearLayout row, String text, int bg,
                                     View.OnClickListener l) {
        Button b = new Button(act);
        b.setText(text);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundDrawable(round(act, bg, dp(act, 12)));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.rightMargin = dp(act, 6);
        row.addView(b, lp);
    }

    // ==================== 4. 链接收藏 ====================

    static final class Bookmark {
        String url;
        String note;
    }

    public static View buildBookmarks(final Activity act) {
        final List<Bookmark> bookmarks = new ArrayList<Bookmark>();
        final LinearLayout rows = new LinearLayout(act);
        rows.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);

        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接收藏", 26, C_TITLE, true));
        box.addView(tv(act, "保存常用链接，可填备注；点加号新增一行输入", 13, C_SUB, false));

        // 固定一组输入
        rows.addView(bookmarkInputRow(act, null, null));

        Button addRow = button(act, "＋ 添加一行", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                rows.addView(bookmarkInputRow(act, null, null));
            }
        });
        box.addView(rows);
        box.addView(addRow);

        Button save = button(act, "保存", C_OK, new View.OnClickListener() {
            @Override public void onClick(View v) {
                saveRows(act, rows, bookmarks, list);
            }
        });
        box.addView(save);

        box.addView(tv(act, "已收藏", 16, C_TITLE, true));
        list.addView(tv(act, "暂无收藏链接", 13, C_SUB, false));
        box.addView(list);

        return pageScroll(act, box);
    }

    /** 一行输入：备注 + 链接。 */
    private static LinearLayout bookmarkInputRow(final Activity act, String note, String url) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        row.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(act, 8);
        row.setLayoutParams(rlp);

        EditText etNote = new EditText(act);
        etNote.setHint("备注（可选）");
        etNote.setTextSize(14);
        etNote.setTextColor(C_TITLE);
        etNote.setHintTextColor(C_SUB);
        if (note != null) etNote.setText(note);
        row.addView(etNote);

        EditText etUrl = new EditText(act);
        etUrl.setHint("https:// 链接");
        etUrl.setTextSize(14);
        etUrl.setTextColor(C_TITLE);
        etUrl.setHintTextColor(C_SUB);
        etUrl.setBackgroundDrawable(round(act, C_FIELD, dp(act, 10)));
        etUrl.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        etUrl.setSingleLine(true);
        if (url != null) etUrl.setText(url);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(act, 8);
        etUrl.setLayoutParams(ulp);
        row.addView(etUrl);

        row.setTag(new EditText[]{etNote, etUrl});
        return row;
    }

    @SuppressWarnings("unchecked")
    private static void saveRows(Activity act, LinearLayout rows, List<Bookmark> bookmarks,
                                 LinearLayout list) {
        list.removeAllViews();
        boolean any = false;
        for (int i = 0; i < rows.getChildCount(); i++) {
            View child = rows.getChildAt(i);
            Object tag = child.getTag();
            if (!(tag instanceof EditText[])) continue;
            EditText[] fields = (EditText[]) tag;
            String note = fields[0].getText().toString().trim();
            String url = fields[1].getText().toString().trim();
            if (url.length() == 0) continue;
            Bookmark b = new Bookmark();
            b.note = note;
            b.url = url;
            bookmarks.add(b);
            any = true;
        }
        if (!any) {
            list.addView(tv(act, "未填写有效链接", 13, C_SUB, false));
            Toast.makeText(act, "请至少填写一个链接", Toast.LENGTH_SHORT).show();
            return;
        }
        for (int i = 0; i < bookmarks.size(); i++) {
            list.addView(bookmarkEntry(act, bookmarks.get(i), i, bookmarks, list));
        }
        Toast.makeText(act, "已保存 " + bookmarks.size() + " 条", Toast.LENGTH_SHORT).show();
    }

    private static LinearLayout bookmarkEntry(final Activity act, final Bookmark b, final int index,
                                              final List<Bookmark> bookmarks, final LinearLayout list) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        row.setPadding(dp(act, 14), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(act, 8);
        row.setLayoutParams(rlp);

        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView tNote = tv(act, b.note.length() == 0 ? b.url : b.note, 14, C_TITLE, true);
        TextView tUrl = tv(act, b.url, 12, C_SUB, false);
        text.addView(tNote);
        text.addView(tUrl);
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button del = new Button(act);
        del.setText("删除");
        del.setTextSize(13);
        del.setAllCaps(false);
        del.setTextColor(Color.WHITE);
        del.setBackgroundDrawable(round(act, Color.parseColor("#DC2626"), dp(act, 10)));
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                bookmarks.remove(index);
                renderList(act, bookmarks, list);
            }
        });
        row.addView(del);
        return row;
    }

    private static void renderList(Activity act, List<Bookmark> bookmarks, LinearLayout list) {
        list.removeAllViews();
        if (bookmarks.isEmpty()) {
            list.addView(tv(act, "暂无收藏链接", 13, C_SUB, false));
            return;
        }
        for (int i = 0; i < bookmarks.size(); i++) {
            list.addView(bookmarkEntry(act, bookmarks.get(i), i, bookmarks, list));
        }
    }

    // ==================== 5. 二维码 ====================

    public static View buildQr(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "二维码工具", 26, C_TITLE, true));
        box.addView(tv(act, "扫码识别链接，支持打开与复制", 13, C_SUB, false));

        Button scan = button(act, "扫码", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "相机扫码"); }
        });
        box.addView(scan);

        Button parse = button(act, "从图片识别", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) { todo(act, "图片二维码解析"); }
        });
        box.addView(parse);

        final TextView result = tv(act, "", 13, C_TITLE, false);
        result.setTextIsSelectable(true);
        result.setTypeface(Typeface.MONOSPACE);
        result.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        result.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 120));
        rp.topMargin = dp(act, 12);
        result.setLayoutParams(rp);
        box.addView(result);

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(btns);
        addRowButton(act, btns, "打开链接", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String s = result.getText().toString().trim();
                if (s.length() == 0) { Toast.makeText(act, "暂无识别结果", Toast.LENGTH_SHORT).show(); return; }
                String u = s.startsWith("http") ? s : "https://" + s;
                try {
                    act.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(u)));
                } catch (Exception e) { Toast.makeText(act, "无法打开: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            }
        });
        addRowButton(act, btns, "复制链接", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (result.getText().length() == 0) { Toast.makeText(act, "暂无结果", Toast.LENGTH_SHORT).show(); return; }
                copyText(act, result.getText().toString().trim());
                Toast.makeText(act, "已复制", Toast.LENGTH_SHORT).show();
            }
        });

        return pageScroll(act, box);
    }
}
