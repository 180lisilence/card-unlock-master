package com.crackmaster.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * 指挥棒侧边导航的非解卡页面工厂。
 * 解卡页由 MainActivity 承载；本类负责加密 / 设置 / 链接爬取 / 链接收藏 / 二维码五个页面。
 */
public final class NavPages {

    private NavPages() {}

    // ---- 请求码（与 MainActivity.onActivityResult 对齐）----
    public static final int REQ_ALBUM_QR = 2001;
    public static final int REQ_SCAN_QR = 2002;
    public static final int REQ_CAMERA_PERM = 3001;

    // ---- 静态回填引用（单 Activity 单页场景）----
    static TextView qrResultView;
    static ImageView qrImageView;
    static EditText qrInputView;

    private static final int C_TITLE = Color.parseColor("#1A1A2E");
    private static final int C_SUB = Color.parseColor("#6B7280");
    private static final int C_ACCENT = Color.parseColor("#4F46E5");
    private static final int C_ACCENT2 = Color.parseColor("#7C3AED");
    private static final int C_OK = Color.parseColor("#059669");
    private static final int C_CARD = Color.parseColor("#FFFFFF");
    private static final int C_PAGE = Color.parseColor("#F3F4F6");
    private static final int C_FIELD = Color.parseColor("#EEF0F4");
    private static final int C_GRAY = Color.parseColor("#9CA3AF");
    private static final int C_DANGER = Color.parseColor("#DC2626");

    private static final Handler ui = new Handler(Looper.getMainLooper());

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static GradientDrawable round(Context c, int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private static TextView tv(Context c, String text, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return t;
    }

    private static EditText field(Context c, String hint) {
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

    private static Button button(Context c, String text, int bg, View.OnClickListener l) {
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

    private static LinearLayout contentBox(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 18);
        box.setPadding(p, dp(c, 18), p, dp(c, 28));
        return box;
    }

    private static ScrollView pageScroll(Context c, LinearLayout box) {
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

    /** 链接规范化：去空白，缺协议补 https://；非法返回空串。 */
    static String normalizeUrl(String raw) {
        if (raw == null) return "";
        String u = raw.trim().replaceAll("\\s+", "");
        if (u.length() == 0) return "";
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        return u;
    }

    // ==================== 1. 加密（占位）====================

    public static View buildEncrypt(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "加密", 26, C_TITLE, true));
        box.addView(tv(act, "解卡的正向链路 · 给普通 APK 注入卡密校验并输出加锁安装包", 13, C_SUB, false));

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

        Button stub = button(act, "生成加密 APK（开发中）", C_GRAY, null);
        stub.setEnabled(false);
        card.addView(stub);
        box.addView(card);
        return pageScroll(act, box);
    }

    // ==================== 2. 设置 ====================

    // 下拉选项 ↔ 真实页码（设置页不作为默认启动项）
    private static final String[] DEFAULTS = {"解卡", "加密", "链接爬取", "链接收藏", "二维码"};
    private static final int[] DEFAULT_PAGE_IDX = {0, 1, 3, 4, 5};

    public static View buildSettings(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "设置", 26, C_TITLE, true));

        LinearLayout row1 = settingsRow(act, "默认启动模块", "进入 App 时直接打开的页面");
        final Spinner sp = new Spinner(act);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(act,
                android.R.layout.simple_spinner_item, DEFAULTS);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        int cur = Store.defaultPage(act);
        int sel = 0;
        for (int i = 0; i < DEFAULT_PAGE_IDX.length; i++) {
            if (DEFAULT_PAGE_IDX[i] == cur) { sel = i; break; }
        }
        sp.setSelection(sel);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                Store.setDefaultPage(act, DEFAULT_PAGE_IDX[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        row1.addView(sp);
        box.addView(row1);

        Button clearCache = button(act, "清理缓存", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                long freed = Store.clearCache(act);
                Toast.makeText(act, "已清理缓存 " + formatSize(freed), Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(clearCache);

        LinearLayout about = new LinearLayout(act);
        about.setOrientation(LinearLayout.VERTICAL);
        about.setBackgroundDrawable(round(act, C_CARD, dp(act, 16)));
        about.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.topMargin = dp(act, 14);
        about.setLayoutParams(ap);
        about.addView(tv(act, "关于", 16, C_TITLE, true));
        String appName = act.getPackageManager().getApplicationLabel(act.getApplicationInfo()).toString();
        about.addView(tv(act, "应用名：" + appName, 13, C_TITLE, false));
        about.addView(tv(act, "包名：" + act.getPackageName(), 13, C_SUB, false));
        about.addView(tv(act, "版本：" + versionText(act), 13, C_SUB, false));
        box.addView(about);

        return pageScroll(act, box);
    }

    private static String versionText(Activity act) {
        try {
            android.content.pm.PackageInfo pi = act.getPackageManager()
                    .getPackageInfo(act.getPackageName(), 0);
            return pi.versionName + " (versionCode " + pi.versionCode + ")";
        } catch (Exception e) {
            return "未知";
        }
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

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
    }

    // ==================== 3. 链接爬取 ====================

    public static View buildCrawler(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接爬取", 26, C_TITLE, true));
        box.addView(tv(act, "输入网页链接，提取正文文字，结果可复制、导出或打开原链接", 13, C_SUB, false));

        final EditText etUrl = field(act, "https:// 网页链接");
        box.addView(etUrl);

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
        result.setMovementMethod(new ScrollingMovementMethod());
        result.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        result.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 200));
        rp.topMargin = dp(act, 10);
        result.setLayoutParams(rp);
        box.addView(result);

        Button go = button(act, "开始爬取", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { startFetch(act, etUrl, bar, tip, result, (Button) v); }
        });
        box.addView(go);

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(btns);
        addRowButton(act, btns, "复制", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (result.getText().length() == 0) { toast(act, "暂无结果"); return; }
                copyText(act, result.getText().toString());
                toast(act, "已复制");
            }
        });
        addRowButton(act, btns, "导出", C_OK, new View.OnClickListener() {
            @Override public void onClick(View v) { exportText(act, result.getText().toString()); }
        });
        addRowButton(act, btns, "打开链接", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { openUrl(act, etUrl.getText().toString().trim()); }
        });

        return pageScroll(act, box);
    }

    private static void startFetch(final Activity act, final EditText etUrl, final ProgressBar bar,
                                   final TextView tip, final TextView result, final Button go) {
        final String link = etUrl.getText().toString().trim();
        if (link.length() == 0) { toast(act, "请先输入链接"); return; }
        go.setEnabled(false);
        tip.setText("连接中 ...");
        bar.setProgress(15);

        new Thread(new Runnable() {
            @Override public void run() {
                WebFetcher.Result r = null;
                String err = null;
                try {
                    r = WebFetcher.fetch(link, new WebFetcher.StageListener() {
                        @Override public void onStage(final String text) {
                            final int p = text.startsWith("下载") ? 45 : text.startsWith("解析") ? 75 : 15;
                            ui.post(new Runnable() {
                                @Override public void run() {
                                    tip.setText(text);
                                    bar.setProgress(p);
                                }
                            });
                        }
                    });
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final WebFetcher.Result rr = r;
                final String er = err;
                ui.post(new Runnable() {
                    @Override public void run() {
                        go.setEnabled(true);
                        if (er != null) {
                            bar.setProgress(100);
                            tip.setText("抓取失败");
                            result.setText("抓取失败: " + er);
                            return;
                        }
                        bar.setProgress(100);
                        tip.setText("完成 · " + (rr.title.length() == 0 ? rr.finalUrl : rr.title));
                        StringBuilder sb = new StringBuilder();
                        if (rr.title.length() > 0) sb.append("标题：").append(rr.title).append("\n\n");
                        sb.append(rr.text == null ? "" : rr.text);
                        result.setText(sb.toString().trim());
                    }
                });
            }
        }).start();
    }

    private static void exportText(Activity act, String text) {
        if (text == null || text.trim().length() == 0) { toast(act, "暂无结果可导出"); return; }
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            String fname = "crawler-" + System.currentTimeMillis() + ".txt";
            File out = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(text.getBytes("UTF-8"));
            fos.close();
            Uri u = Uri.parse("content://" + CrackProvider.AUTHORITY + "/" + fname);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, u);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(share, "导出/分享正文文本"));
        } catch (Exception e) {
            toast(act, "导出失败: " + e.getMessage());
        }
    }

    private static void openUrl(Activity act, String url) {
        String u = normalizeUrl(url);
        if (u.length() == 0) { toast(act, "请先输入链接"); return; }
        try {
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
        } catch (Exception e) {
            toast(act, "无法打开: " + e.getMessage());
        }
    }

    // ==================== 4. 链接收藏 ====================

    public static View buildBookmarks(final Activity act) {
        final List<Store.Bookmark> bookmarks = Store.loadBookmarks(act);

        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接收藏", 26, C_TITLE, true));
        box.addView(tv(act, "保存常用链接，可填备注；点加号新增一行输入", 13, C_SUB, false));

        final LinearLayout rows = new LinearLayout(act);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.addView(bookmarkInputRow(act, null, null));

        Button addRow = button(act, "＋ 添加一行", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                rows.addView(bookmarkInputRow(act, null, null));
            }
        });
        box.addView(rows);
        box.addView(addRow);

        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);

        Button save = button(act, "保存", C_OK, new View.OnClickListener() {
            @Override public void onClick(View v) {
                for (int i = 0; i < rows.getChildCount(); i++) {
                    View child = rows.getChildAt(i);
                    Object tag = child.getTag();
                    if (!(tag instanceof EditText[])) continue;
                    EditText[] f = (EditText[]) tag;
                    String note = f[0].getText().toString().trim();
                    String url = normalizeUrl(f[1].getText().toString());
                    if (url.length() == 0) continue;
                    boolean dup = false;
                    for (Store.Bookmark b : bookmarks) {
                        if (b.url.equals(url)) { dup = true; break; }
                    }
                    if (!dup) bookmarks.add(new Store.Bookmark(note, url));
                }
                Store.saveBookmarks(act, bookmarks);
                rows.removeAllViews();
                rows.addView(bookmarkInputRow(act, null, null));
                renderBookmarkList(act, bookmarks, list, rows);
                toast(act, "已保存 " + bookmarks.size() + " 条");
            }
        });
        box.addView(save);

        Button clearAll = button(act, "清空全部收藏", C_DANGER, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (bookmarks.isEmpty()) { toast(act, "暂无收藏"); return; }
                bookmarks.clear();
                Store.saveBookmarks(act, bookmarks);
                renderBookmarkList(act, bookmarks, list, rows);
                toast(act, "已清空全部收藏");
            }
        });
        box.addView(clearAll);

        box.addView(tv(act, "已收藏", 16, C_TITLE, true));
        box.addView(list);
        renderBookmarkList(act, bookmarks, list, rows);

        return pageScroll(act, box);
    }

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
        etNote.setBackgroundDrawable(round(act, C_FIELD, dp(act, 10)));
        etNote.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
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

    private static void renderBookmarkList(final Activity act, final List<Store.Bookmark> bookmarks,
                                           final LinearLayout list, final LinearLayout rows) {
        list.removeAllViews();
        if (bookmarks.isEmpty()) {
            list.addView(tv(act, "暂无收藏链接", 13, C_SUB, false));
            return;
        }
        for (int i = 0; i < bookmarks.size(); i++) {
            final Store.Bookmark b = bookmarks.get(i);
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
            text.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openUrl(act, b.url); }
            });
            row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            Button open = new Button(act);
            open.setText("打开");
            open.setTextSize(13);
            open.setAllCaps(false);
            open.setTextColor(Color.WHITE);
            open.setBackgroundDrawable(round(act, C_ACCENT, dp(act, 10)));
            open.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openUrl(act, b.url); }
            });
            row.addView(open);

            Button edit = new Button(act);
            edit.setText("编辑");
            edit.setTextSize(13);
            edit.setAllCaps(false);
            edit.setTextColor(Color.WHITE);
            edit.setBackgroundDrawable(round(act, C_ACCENT2, dp(act, 10)));
            edit.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    rows.removeAllViews();
                    rows.addView(bookmarkInputRow(act, b.note, b.url));
                    toast(act, "已回填到输入行，修改后点保存");
                }
            });
            row.addView(edit);

            Button del = new Button(act);
            del.setText("删除");
            del.setTextSize(13);
            del.setAllCaps(false);
            del.setTextColor(Color.WHITE);
            del.setBackgroundDrawable(round(act, C_DANGER, dp(act, 10)));
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    bookmarks.remove(b);
                    Store.saveBookmarks(act, bookmarks);
                    renderBookmarkList(act, bookmarks, list, rows);
                }
            });
            row.addView(del);
            list.addView(row);
        }
    }

    // ==================== 5. 二维码 ====================

    public static View buildQr(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "二维码工具", 26, C_TITLE, true));
        box.addView(tv(act, "生成二维码、扫码识别、解析图片中的二维码", 13, C_SUB, false));

        box.addView(tv(act, "生成二维码", 16, C_ACCENT, true));
        qrInputView = field(act, "输入文本或链接");
        box.addView(qrInputView);

        qrImageView = new ImageView(act);
        qrImageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        qrImageView.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams qip = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 220));
        qip.topMargin = dp(act, 10);
        qrImageView.setLayoutParams(qip);
        box.addView(qrImageView);

        LinearLayout genBtns = new LinearLayout(act);
        genBtns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(genBtns);
        addRowButton(act, genBtns, "生成", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { makeQr(act); }
        });
        addRowButton(act, genBtns, "保存图片", C_OK, new View.OnClickListener() {
            @Override public void onClick(View v) { saveQrImage(act); }
        });

        box.addView(tv(act, "识别二维码", 16, C_ACCENT2, true));
        LinearLayout decBtns = new LinearLayout(act);
        decBtns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(decBtns);
        addRowButton(act, decBtns, "相机扫码", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) { startScan(act); }
        });
        addRowButton(act, decBtns, "从图片识别", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_PICK);
                i.setType("image/*");
                act.startActivityForResult(i, REQ_ALBUM_QR);
            }
        });

        qrResultView = tv(act, "", 13, C_TITLE, false);
        qrResultView.setTextIsSelectable(true);
        qrResultView.setTypeface(Typeface.MONOSPACE);
        qrResultView.setBackgroundDrawable(round(act, C_CARD, dp(act, 12)));
        qrResultView.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 120));
        rp.topMargin = dp(act, 12);
        qrResultView.setLayoutParams(rp);
        box.addView(qrResultView);

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(btns);
        addRowButton(act, btns, "打开链接", C_ACCENT, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String s = qrResultView.getText().toString().trim();
                if (s.length() == 0) { toast(act, "暂无识别结果"); return; }
                openUrl(act, s);
            }
        });
        addRowButton(act, btns, "复制链接", C_ACCENT2, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (qrResultView.getText().length() == 0) { toast(act, "暂无结果"); return; }
                copyText(act, qrResultView.getText().toString().trim());
                toast(act, "已复制");
            }
        });

        return pageScroll(act, box);
    }

    private static void makeQr(final Activity act) {
        final String text = qrInputView.getText().toString().trim();
        if (text.length() == 0) { toast(act, "请先输入文本"); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    int size = dp(act, 300);
                    final Bitmap bmp = QrKit.encode(text, size);
                    ui.post(new Runnable() {
                        @Override public void run() { qrImageView.setImageBitmap(bmp); }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() { toast(act, "生成失败: " + e.getMessage()); }
                    });
                }
            }
        }).start();
    }

    private static void saveQrImage(Activity act) {
        if (qrImageView.getDrawable() == null) { toast(act, "还没有生成二维码"); return; }
        Bitmap bmp = ((android.graphics.drawable.BitmapDrawable) qrImageView.getDrawable()).getBitmap();
        if (bmp == null) { toast(act, "图片为空"); return; }
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            String fname = "qr-" + System.currentTimeMillis() + ".png";
            File out = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            Uri u = Uri.parse("content://" + CrackProvider.AUTHORITY + "/" + fname);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, u);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(share, "保存/分享二维码图片"));
        } catch (Exception e) {
            toast(act, "保存失败: " + e.getMessage());
        }
    }

    private static void startScan(Activity act) {
        String perm = android.Manifest.permission.CAMERA;
        if (act.checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{perm}, REQ_CAMERA_PERM);
            return;
        }
        Intent i = new Intent(act, QrScanActivity.class);
        act.startActivityForResult(i, REQ_SCAN_QR);
    }

    /** 相机权限授权后由 MainActivity 回调。 */
    public static void launchScan(Activity act) {
        Intent i = new Intent(act, QrScanActivity.class);
        act.startActivityForResult(i, REQ_SCAN_QR);
    }

    /** 相册图片解码（MainActivity.onActivityResult 调用）。 */
    public static void handleAlbumImage(final Activity act, Uri uri) {
        new Thread(new Runnable() {
            @Override public void run() {
                Bitmap bmp = QrKit.bitmapFromUri(act, uri);
                String text = null;
                try { text = bmp == null ? null : QrKit.decode(bmp); } catch (Exception e) { text = null; }
                final String t = text;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (t != null && t.length() > 0) fillQrResult(t);
                        else toast(act, "图片中未识别到二维码");
                    }
                });
            }
        }).start();
    }

    public static void fillQrResult(String text) {
        if (qrResultView != null) qrResultView.setText(text);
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

    private static void toast(Activity act, String s) {
        Toast.makeText(act, s, Toast.LENGTH_SHORT).show();
    }
}
