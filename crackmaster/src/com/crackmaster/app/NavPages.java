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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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
    public static final int REQ_PICK_BOOKMARK_HTML = 2003;
    public static final int REQ_PICK_QR_LOGO = 2004;
    public static final int REQ_PICK_BACKUP = 2005;

    // ---- 静态回填引用（单 Activity 单页场景）----
    static TextView qrResultView;
    static ImageView qrImageView;
    static EditText qrInputView;
    static Bitmap qrLogoBitmap;

    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static final SimpleDateFormat TS = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
    private static final SimpleDateFormat TS_FULL = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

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
        e.setTextColor(Theme.title());
        e.setHintTextColor(Theme.sub());
        e.setBackgroundDrawable(round(c, Theme.field(), dp(c, 12)));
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
        sv.setBackgroundColor(Theme.page());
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

    private static Spinner spinner(Context c, LinearLayout parent, String[] items) {
        Spinner s = new Spinner(c);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(c,
                android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 8);
        parent.addView(s, lp);
        return s;
    }

    private static void addRowButton(Context c, LinearLayout row, String text, int bg,
                                     View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundDrawable(round(c, bg, dp(c, 12)));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.rightMargin = dp(c, 6);
        row.addView(b, lp);
    }

    private static void toast(Activity act, String s) {
        Toast.makeText(act, s, Toast.LENGTH_SHORT).show();
    }

    // ==================== 1. 加密 · 卡密签发台 ====================

    private static final String[] ISSUE_TYPES = {"终身卡", "年卡", "半年卡", "季卡", "月卡", "周卡", "天卡", "小时卡", "分钟卡"};
    private static final String[] ISSUE_FORMATS = {"字母+数字(32位推荐)", "字母+数字(16位)", "纯数字(16位)", "纯数字(10位)", "纯数字(32位)"};
    private static final String[] ISSUE_LENGTHS = {"32 位", "16 位", "10 位"};
    private static final String[] ISSUE_COUNTS = {"1 张", "3 张", "5 张", "10 张", "20 张"};

    static EditText issueKey, issueDevice, issueTimes, issueVerifyCard;
    static TextView issueResult;
    static Spinner spIssueType, spIssueFormat, spIssueLength, spIssueCount;

    public static View buildEncrypt(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "加密 · 卡密签发台", 26, Theme.title(), true));
        box.addView(tv(act, "与解卡侧发卡算法逐位对齐：按密钥 + 设备指纹批量签发卡密", 13, Theme.sub(), false));

        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(round(act, Theme.card(), dp(act, 16)));
        card.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.topMargin = dp(act, 14);
        card.setLayoutParams(cp);

        issueKey = field(act, "共享密钥");
        issueDevice = field(act, "目标设备码（16 位大写字母/数字）");
        card.addView(issueKey);
        card.addView(issueDevice);

        spIssueType = spinner(act, card, ISSUE_TYPES);
        spIssueFormat = spinner(act, card, ISSUE_FORMATS);
        spIssueLength = spinner(act, card, ISSUE_LENGTHS);
        spIssueCount = spinner(act, card, ISSUE_COUNTS);

        issueTimes = field(act, "限用次数（备注，留空不限）");
        card.addView(issueTimes);

        card.addView(button(act, "生成卡密", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) { issueCards(act); }
        }));

        issueResult = tv(act, "", 13, Theme.title(), false);
        issueResult.setTextIsSelectable(true);
        issueResult.setTypeface(Typeface.MONOSPACE);
        issueResult.setBackgroundDrawable(round(act, Theme.field(), dp(act, 12)));
        issueResult.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams irp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 180));
        irp.topMargin = dp(act, 10);
        issueResult.setLayoutParams(irp);
        card.addView(issueResult);

        LinearLayout row1 = new LinearLayout(act);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(row1);
        addRowButton(act, row1, "复制全部", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (issueResult.getText().length() == 0) { toast(act, "暂无卡密"); return; }
                copyText(act, issueResult.getText().toString());
                toast(act, "已复制");
            }
        });
        addRowButton(act, row1, "导出清单", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) { exportIssueList(act); }
        });

        card.addView(tv(act, "校验单张（本地复算 HMAC + 设备指纹）", 15, Theme.title(), true));
        issueVerifyCard = field(act, "粘贴待校验卡密");
        card.addView(issueVerifyCard);
        card.addView(button(act, "本地校验", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) { verifyCard(act); }
        }));

        box.addView(card);

        LinearLayout note = new LinearLayout(act);
        note.setOrientation(LinearLayout.VERTICAL);
        note.setBackgroundDrawable(round(act, Theme.card(), dp(act, 16)));
        note.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = dp(act, 14);
        note.setLayoutParams(np);
        note.addView(tv(act, "当前边界说明", 16, Theme.accent(), true));
        note.addView(tv(act, "· 本页完成卡密签发、设备指纹绑定、类型/时长/次数备注与本地校验；"
                + "远程校验地址在「设置」页配置。\n"
                + "· 把门卫校验 dex 注入普通 APK、替换启动页并重打包出加锁包，"
                + "依赖门卫模板与二进制清单改写能力，待模板接入后落地；当前不产出未验证的加锁包。",
                12, Theme.sub(), false));
        box.addView(note);

        return pageScroll(act, box);
    }

    private static CardFactory.Format issueFormat() {
        switch (spIssueFormat.getSelectedItemPosition()) {
            case 1: return CardFactory.Format.ALPHA;
            case 2: return CardFactory.Format.DIGIT;
            case 3: return CardFactory.Format.DIGIT;
            case 4: return CardFactory.Format.DIGIT;
            default: return CardFactory.Format.ALPHA;
        }
    }

    private static CardFactory.Length issueLength() {
        switch (spIssueLength.getSelectedItemPosition()) {
            case 1: return CardFactory.Length.L16;
            case 2: return CardFactory.Length.L10;
            default: return CardFactory.Length.L32;
        }
    }

    private static int issueTypeCode() {
        switch (spIssueType.getSelectedItemPosition()) {
            case 1: return CardFactory.TYPE_YEAR;
            case 2: return CardFactory.TYPE_HALF_YEAR;
            case 3: return CardFactory.TYPE_QUARTER;
            case 4: return CardFactory.TYPE_MONTH;
            case 5: return CardFactory.TYPE_WEEK;
            case 6: return CardFactory.TYPE_DAY;
            case 7: return CardFactory.TYPE_HOUR;
            case 8: return CardFactory.TYPE_MINUTE;
            default: return CardFactory.TYPE_LIFETIME;
        }
    }

    private static int issueCount() {
        switch (spIssueCount.getSelectedItemPosition()) {
            case 1: return 3;
            case 2: return 5;
            case 3: return 10;
            case 4: return 20;
            default: return 1;
        }
    }

    private static void issueCards(final Activity act) {
        final String key = issueKey.getText().toString().trim();
        final String dev = issueDevice.getText().toString().trim().toUpperCase();
        if (key.isEmpty()) { toast(act, "请输入共享密钥"); return; }
        if (!CardFactory.isValidDeviceCode(dev)) {
            toast(act, "设备码必须为 16 位大写字母/数字"); return;
        }
        final int typeCode = issueTypeCode();
        final CardFactory.Format fmt = issueFormat();
        final CardFactory.Length len = issueLength();
        final int cnt = issueCount();
        final String times = issueTimes.getText().toString().trim();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final List<String> cards = CardFactory.generateBatch(key, dev, typeCode, fmt, len, cnt);
                    ui.post(new Runnable() {
                        @Override public void run() {
                            long dur = CardFactory.durationMillis(typeCode);
                            String durText = dur < 0 ? "永久有效" : "时长 " + CardFactory.typeName(typeCode);
                            String timesText = times.length() == 0 ? "不限次数" : "限 " + times + " 次";
                            StringBuilder sb = new StringBuilder();
                            sb.append(CardFactory.typeName(typeCode)).append("（").append(durText)
                              .append(" · ").append(timesText).append(" · 设备 ").append(AppConfig.maskSecret(dev)).append("）\n");
                            for (String c : cards) sb.append(c).append("\n");
                            issueResult.setText(sb.toString().trim());
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() {
                            issueResult.setText("生成失败: " + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private static void verifyCard(Activity act) {
        String key = issueKey.getText().toString().trim();
        String dev = issueDevice.getText().toString().trim().toUpperCase();
        String card = issueVerifyCard.getText().toString().trim();
        if (key.isEmpty() || !CardFactory.isValidDeviceCode(dev) || card.isEmpty()) {
            toast(act, "需填密钥、设备码与待校验卡密"); return;
        }
        boolean ok = CardFactory.verify(key, dev, card, issueFormat(), issueLength());
        toast(act, ok ? "校验通过：卡密与密钥/设备码匹配" : "校验失败：不匹配或已损坏");
    }

    private static void exportIssueList(Activity act) {
        if (issueResult.getText().length() == 0) { toast(act, "暂无卡密可导出"); return; }
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            String fname = "issue-cards-" + System.currentTimeMillis() + ".txt";
            File out = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(issueResult.getText().toString().getBytes("UTF-8"));
            fos.close();
            Uri u = Uri.parse("content://" + CrackProvider.AUTHORITY + "/" + fname);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, u);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(share, "导出/分享卡密清单"));
        } catch (Exception e) {
            toast(act, "导出失败: " + e.getMessage());
        }
    }

    // ==================== 2. 设置 ====================

    private static final String[] DEFAULTS = {"解卡", "加密", "链接爬取", "链接收藏", "二维码"};
    private static final int[] DEFAULT_PAGE_IDX = {0, 1, 3, 4, 5};
    static EditText remoteUrlView;

    public static View buildSettings(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "设置", 26, Theme.title(), true));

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

        // 主题切换
        LinearLayout themeRow = settingsRow(act, "主题", "深色 / 浅色，切换后自动重建界面");
        Button themeBtn = button(act, Theme.isDark() ? "切换到浅色" : "切换到深色", Theme.accent2(),
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.setDarkTheme(act, !Theme.isDark());
                act.recreate();
            }
        });
        themeRow.addView(themeBtn);
        box.addView(themeRow);

        // 远程校验地址
        LinearLayout remoteRow = settingsRow(act, "远程校验服务器", "留空则仅本地校验；填写后供联网校验预留");
        remoteUrlView = field(act, "https:// 校验接口地址（可选）");
        remoteUrlView.setText(Store.remoteUrl(act));
        remoteRow.addView(remoteUrlView);
        remoteRow.addView(button(act, "保存远程地址", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.setRemoteUrl(act, remoteUrlView.getText().toString());
                toast(act, "已保存");
            }
        }));
        box.addView(remoteRow);

        // 备份恢复
        LinearLayout backupRow = settingsRow(act, "备份 / 恢复", "导出收藏、抓取与二维码历史到备份文件，或从备份还原");
        LinearLayout br = new LinearLayout(act);
        br.setOrientation(LinearLayout.HORIZONTAL);
        backupRow.addView(br);
        addRowButton(act, br, "导出备份", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) { exportBackup(act); }
        });
        addRowButton(act, br, "导入备份", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/*");
                act.startActivityForResult(i, REQ_PICK_BACKUP);
            }
        });
        box.addView(backupRow);

        Button clearCache = button(act, "清理缓存", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                long freed = Store.clearCache(act);
                toast(act, "已清理缓存 " + formatSize(freed));
            }
        });
        box.addView(clearCache);

        LinearLayout about = new LinearLayout(act);
        about.setOrientation(LinearLayout.VERTICAL);
        about.setBackgroundDrawable(round(act, Theme.card(), dp(act, 16)));
        about.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 16));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.topMargin = dp(act, 14);
        about.setLayoutParams(ap);
        about.addView(tv(act, "关于", 16, Theme.title(), true));
        String appName = act.getPackageManager().getApplicationLabel(act.getApplicationInfo()).toString();
        about.addView(tv(act, "应用名：" + appName, 13, Theme.title(), false));
        about.addView(tv(act, "包名：" + act.getPackageName(), 13, Theme.sub(), false));
        about.addView(tv(act, "版本：" + versionText(act), 13, Theme.sub(), false));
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
        row.setBackgroundDrawable(round(act, Theme.card(), dp(act, 16)));
        row.setPadding(dp(act, 16), dp(act, 14), dp(act, 16), dp(act, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(act, 12);
        row.setLayoutParams(lp);
        row.addView(tv(act, title, 15, Theme.title(), true));
        row.addView(tv(act, desc, 12, Theme.sub(), false));
        return row;
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / 1024.0 / 1024.0);
    }

    // ==================== 备份 / 恢复 ====================

    private static void exportBackup(Activity act) {
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            StringBuilder sb = new StringBuilder();
            sb.append("# 指挥棒备份\n");
            sb.append("[settings]\n");
            sb.append("dark=").append(Store.isDarkTheme(act) ? 1 : 0).append('\n');
            sb.append("remote=").append(Store.remoteUrl(act)).append('\n');
            sb.append("[bookmarks]\n");
            for (Store.Bookmark b : Store.loadBookmarks(act)) {
                sb.append(safe(b.note)).append('\t').append(safe(b.url)).append('\t').append(safe(b.tag)).append('\n');
            }
            sb.append("[fetch]\n");
            for (Store.FetchRecord f : Store.loadFetchHistory(act)) {
                sb.append(safe(f.url)).append('\t').append(safe(f.title)).append('\t')
                  .append(safe(f.time)).append('\t').append(safe(f.text)).append('\n');
            }
            sb.append("[qr]\n");
            for (Store.QrRecord q : Store.loadQrHistory(act)) {
                sb.append(safe(q.text)).append('\t').append(safe(q.time)).append('\n');
            }
            String fname = "backup-" + System.currentTimeMillis() + ".txt";
            File out = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.close();
            Uri u = Uri.parse("content://" + CrackProvider.AUTHORITY + "/" + fname);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, u);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(share, "导出备份文件"));
        } catch (Exception e) {
            toast(act, "导出失败: " + e.getMessage());
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.replace("\t", " ").replace("\n", " ");
    }

    /** 读取备份文件并还原（MainActivity 回调）。 */
    public static void handlePickBackup(final Activity act, Uri uri) {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    String text = readAll(act, uri);
                    List<Store.Bookmark> bm = new ArrayList<Store.Bookmark>();
                    List<Store.FetchRecord> fh = new ArrayList<Store.FetchRecord>();
                    List<Store.QrRecord> qh = new ArrayList<Store.QrRecord>();
                    String section = "";
                    for (String line : text.split("\n")) {
                        if (line.startsWith("[") && line.endsWith("]")) {
                            section = line.substring(1, line.length() - 1); continue;
                        }
                        if (line.trim().length() == 0 || line.startsWith("#")) continue;
                        String[] f = line.split("\t", -1);
                        if ("bookmarks".equals(section) && f.length >= 2) {
                            bm.add(new Store.Bookmark(f[0], f[1], f.length >= 3 ? f[2] : ""));
                        } else if ("fetch".equals(section) && f.length >= 3) {
                            fh.add(new Store.FetchRecord(f[0], f[1], f[2], f.length >= 4 ? f[3] : ""));
                        } else if ("qr".equals(section) && f.length >= 2) {
                            qh.add(new Store.QrRecord(f[0], f[1]));
                        }
                    }
                    Store.saveBookmarks(act, bm);
                    for (Store.FetchRecord r : fh) Store.addFetchRecord(act, r);
                    for (Store.QrRecord r : qh) Store.addQrRecord(act, r);
                    ui.post(new Runnable() {
                        @Override public void run() { toast(act, "备份已还原"); }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() { toast(act, "还原失败: " + e.getMessage()); }
                    });
                }
            }
        }).start();
    }

    private static String readAll(Activity act, Uri uri) throws Exception {
        InputStream in = act.getContentResolver().openInputStream(uri);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }

    // ==================== 3. 链接爬取 ====================

    static TextView crawlResult, crawlLinks, crawlAssets, crawlTip;
    static EditText crawlUrl, crawlPages;
    static ProgressBar crawlBar;
    static WebFetcher.Result lastResult;

    public static View buildCrawler(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接爬取", 26, Theme.title(), true));
        box.addView(tv(act, "提取网页正文、站内链接与素材直链，可导出 TXT / JSON 并存历史", 13, Theme.sub(), false));

        crawlUrl = field(act, "https:// 网页链接");
        box.addView(crawlUrl);
        crawlPages = field(act, "抓取页数（1-5，1 仅当前页）");
        crawlPages.setText("1");
        box.addView(crawlPages);

        crawlBar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(act, 12);
        crawlBar.setLayoutParams(bp);
        crawlBar.setProgress(0);
        box.addView(crawlBar);

        crawlTip = tv(act, "等待开始 ...", 12, Theme.sub(), false);
        box.addView(crawlTip);

        crawlResult = tv(act, "", 13, Theme.title(), false);
        crawlResult.setTextIsSelectable(true);
        crawlResult.setTypeface(Typeface.MONOSPACE);
        crawlResult.setMovementMethod(new ScrollingMovementMethod());
        crawlResult.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
        crawlResult.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 200));
        rp.topMargin = dp(act, 10);
        crawlResult.setLayoutParams(rp);
        box.addView(crawlResult);

        box.addView(tv(act, "站内链接", 14, Theme.accent(), true));
        crawlLinks = tv(act, "", 12, Theme.sub(), false);
        crawlLinks.setTextIsSelectable(true);
        crawlLinks.setMovementMethod(new ScrollingMovementMethod());
        crawlLinks.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
        crawlLinks.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 100));
        lp2.topMargin = dp(act, 8);
        crawlLinks.setLayoutParams(lp2);
        box.addView(crawlLinks);

        box.addView(tv(act, "素材直链（图片 / 附件）", 14, Theme.accent2(), true));
        crawlAssets = tv(act, "", 12, Theme.sub(), false);
        crawlAssets.setTextIsSelectable(true);
        crawlAssets.setMovementMethod(new ScrollingMovementMethod());
        crawlAssets.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
        crawlAssets.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams ap2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 100));
        ap2.topMargin = dp(act, 8);
        crawlAssets.setLayoutParams(ap2);
        box.addView(crawlAssets);

        box.addView(button(act, "开始爬取", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) { startFetch(act); }
        }));

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(btns);
        addRowButton(act, btns, "复制正文", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (crawlResult.getText().length() == 0) { toast(act, "暂无结果"); return; }
                copyText(act, crawlResult.getText().toString()); toast(act, "已复制");
            }
        });
        addRowButton(act, btns, "导出 TXT", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) { exportCrawl(act, "txt"); }
        });
        addRowButton(act, btns, "导出 JSON", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) { exportCrawl(act, "json"); }
        });
        addRowButton(act, btns, "打开链接", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) { openUrl(act, crawlUrl.getText().toString().trim()); }
        });

        box.addView(tv(act, "抓取历史", 16, Theme.title(), true));
        final LinearLayout history = new LinearLayout(act);
        history.setOrientation(LinearLayout.VERTICAL);
        box.addView(history);
        renderFetchHistory(act, history);

        Button clearHist = button(act, "清除抓取历史", Theme.danger(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.clearFetchHistory(act);
                renderFetchHistory(act, history);
                toast(act, "已清除");
            }
        });
        box.addView(clearHist);

        return pageScroll(act, box);
    }

    private static void startFetch(final Activity act) {
        final String link = normalizeUrl(crawlUrl.getText().toString());
        if (link.length() == 0) { toast(act, "请先输入链接"); return; }
        int pages = 1;
        try { pages = Integer.parseInt(crawlPages.getText().toString().trim()); } catch (Exception ignore) {}
        if (pages < 1) pages = 1;
        if (pages > 5) pages = 5;
        final int maxPages = pages;

        crawlBar.setProgress(15);
        crawlTip.setText("连接中 ...");
        new Thread(new Runnable() {
            @Override public void run() {
                WebFetcher.Result r;
                String err = null;
                try {
                    r = WebFetcher.fetch(link, new WebFetcher.StageListener() {
                        @Override public void onStage(final String text) {
                            final int p = text.startsWith("下载") ? 45 : text.startsWith("解析") ? 75 : 15;
                            ui.post(new Runnable() {
                                @Override public void run() { crawlTip.setText(text); crawlBar.setProgress(p); }
                            });
                        }
                    });
                    // 跟随同站链接抓最多 maxPages 页
                    if (maxPages > 1 && !r.links.isEmpty()) {
                        List<String> visited = new ArrayList<String>();
                        visited.add(r.finalUrl);
                        List<String> mergedLinks = new ArrayList<String>(r.links);
                        List<String> mergedAssets = new ArrayList<String>(r.assets);
                        StringBuilder body = new StringBuilder(r.text == null ? "" : r.text);
                        int taken = 1;
                        for (String l : r.links) {
                            if (taken >= maxPages) break;
                            if (visited.contains(l)) continue;
                            try {
                                WebFetcher.Result sub = WebFetcher.fetch(l, null);
                                visited.add(l);
                                taken++;
                                if (sub.text != null && sub.text.length() > 0) {
                                    body.append("\n\n── ").append(sub.title.length() == 0 ? l : sub.title)
                                        .append(" ──\n").append(sub.text);
                                }
                                mergedLinks.addAll(sub.links);
                                mergedAssets.addAll(sub.assets);
                            } catch (Exception ignore) {}
                        }
                        r.text = body.toString().trim();
                        r.links = dedup(mergedLinks);
                        r.assets = dedup(mergedAssets);
                    }
                    lastResult = r;
                    String now = TS_FULL.format(new Date());
                    Store.addFetchRecord(act, new Store.FetchRecord(
                            r.finalUrl, r.title, now,
                            r.text == null ? "" : (r.text.length() > 500 ? r.text.substring(0, 500) : r.text)));
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final WebFetcher.Result rr = lastResult;
                final String er = err;
                ui.post(new Runnable() {
                    @Override public void run() {
                        if (er != null) {
                            crawlBar.setProgress(100);
                            crawlTip.setText("抓取失败");
                            crawlResult.setText("抓取失败: " + er);
                            return;
                        }
                        crawlBar.setProgress(100);
                        crawlTip.setText("完成 · " + (rr.title.length() == 0 ? rr.finalUrl : rr.title));
                        StringBuilder sb = new StringBuilder();
                        if (rr.title.length() > 0) sb.append("标题：").append(rr.title).append("\n\n");
                        sb.append(rr.text == null ? "" : rr.text);
                        crawlResult.setText(sb.toString().trim());
                        crawlLinks.setText(join(rr.links));
                        crawlAssets.setText(join(rr.assets));
                    }
                });
            }
        }).start();
    }

    private static List<String> dedup(List<String> in) {
        List<String> out = new ArrayList<String>();
        for (String s : in) if (s != null && !out.contains(s)) out.add(s);
        return out;
    }

    private static String join(List<String> list) {
        if (list == null || list.isEmpty()) return "（无）";
        StringBuilder sb = new StringBuilder();
        for (String s : list) sb.append(s).append('\n');
        return sb.toString().trim();
    }

    private static void renderFetchHistory(final Activity act, final LinearLayout history) {
        history.removeAllViews();
        List<Store.FetchRecord> list = Store.loadFetchHistory(act);
        if (list.isEmpty()) {
            history.addView(tv(act, "暂无抓取历史", 13, Theme.sub(), false));
            return;
        }
        for (final Store.FetchRecord f : list) {
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
            row.setPadding(dp(act, 14), dp(act, 10), dp(act, 12), dp(act, 10));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(act, 8);
            row.setLayoutParams(rlp);
            LinearLayout text = new LinearLayout(act);
            text.setOrientation(LinearLayout.VERTICAL);
            TextView t1 = tv(act, f.title.length() == 0 ? f.url : f.title, 14, Theme.title(), true);
            TextView t2 = tv(act, f.time + " · " + f.url, 12, Theme.sub(), false);
            text.addView(t1); text.addView(t2);
            text.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    crawlUrl.setText(f.url);
                    crawlResult.setText(f.text);
                }
            });
            row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            history.addView(row);
        }
    }

    private static void exportCrawl(Activity act, String kind) {
        if (lastResult == null || lastResult.text == null || lastResult.text.trim().length() == 0) {
            toast(act, "暂无结果可导出"); return;
        }
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            String base = "crawler-" + System.currentTimeMillis();
            FileOutputStream fos;
            if ("json".equals(kind)) {
                String[] links = lastResult.links.toArray(new String[0]);
                String[] assets = lastResult.assets.toArray(new String[0]);
                StringBuilder j = new StringBuilder();
                j.append("{\n  \"url\": ").append(JsonUtil.str(lastResult.finalUrl))
                 .append(",\n  \"title\": ").append(JsonUtil.str(lastResult.title))
                 .append(",\n  \"fetchedAt\": ").append(JsonUtil.str(TS_FULL.format(new Date())))
                 .append(",\n  \"text\": ").append(JsonUtil.str(lastResult.text))
                 .append(",\n  \"links\": ").append(JsonUtil.array(links))
                 .append(",\n  \"assets\": ").append(JsonUtil.array(assets))
                 .append("\n}");
                String fname = base + ".json";
                File out = new File(dir, fname);
                fos = new FileOutputStream(out);
                fos.write(j.toString().getBytes("UTF-8")); fos.close();
                shareFile(act, fname, "application/json");
            } else {
                String fname = base + ".txt";
                File out = new File(dir, fname);
                fos = new FileOutputStream(out);
                StringBuilder body = new StringBuilder();
                body.append("标题：").append(lastResult.title).append("\n链接：").append(lastResult.finalUrl).append("\n\n");
                body.append(lastResult.text).append("\n\n站内链接：\n").append(join(lastResult.links))
                    .append("\n\n素材直链：\n").append(join(lastResult.assets));
                fos.write(body.toString().getBytes("UTF-8")); fos.close();
                shareFile(act, fname, "text/plain");
            }
        } catch (Exception e) {
            toast(act, "导出失败: " + e.getMessage());
        }
    }

    private static void shareFile(Activity act, String fname, String mime) {
        Uri u = Uri.parse("content://" + CrackProvider.AUTHORITY + "/" + fname);
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType(mime);
        share.putExtra(Intent.EXTRA_STREAM, u);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        act.startActivity(Intent.createChooser(share, "导出/分享"));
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

    private static List<Store.Bookmark> bookmarks;
    private static EditText bmSearch;
    private static LinearLayout bmList;
    private static LinearLayout bmRows;

    public static View buildBookmarks(final Activity act) {
        bookmarks = Store.loadBookmarks(act);

        LinearLayout box = contentBox(act);
        box.addView(tv(act, "链接收藏", 26, Theme.title(), true));
        box.addView(tv(act, "分组标签、关键词搜索，支持导入 HTML 书签与备份导出", 13, Theme.sub(), false));

        bmSearch = field(act, "搜索备注 / 网址 / 标签");
        bmSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { renderBookmarkList(act); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        box.addView(bmSearch);

        final LinearLayout rows = new LinearLayout(act);
        rows.setOrientation(LinearLayout.VERTICAL);
        bmRows = rows;
        rows.addView(bookmarkInputRow(act, null, null, null));

        LinearLayout addRowWrap = new LinearLayout(act);
        addRowWrap.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(rows);
        addRowButton(act, addRowWrap, "＋ 添加一行", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                rows.addView(bookmarkInputRow(act, null, null, null));
            }
        });
        addRowButton(act, addRowWrap, "导入 HTML 书签", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/*");
                act.startActivityForResult(i, REQ_PICK_BOOKMARK_HTML);
            }
        });
        box.addView(addRowWrap);

        Button save = button(act, "保存", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                for (int i = 0; i < rows.getChildCount(); i++) {
                    View child = rows.getChildAt(i);
                    Object tag = child.getTag();
                    if (!(tag instanceof EditText[])) continue;
                    EditText[] f = (EditText[]) tag;
                    String note = f[0].getText().toString().trim();
                    String rawUrl = f[1].getText().toString().trim();
                    if (rawUrl.startsWith("mailto:") || rawUrl.startsWith("javascript:") || rawUrl.startsWith("tel:")) continue;
                    String url = normalizeUrl(rawUrl);
                    String tagVal = f[2].getText().toString().trim();
                    if (url.length() == 0) continue;
                    boolean dup = false;
                    for (Store.Bookmark b : bookmarks) if (b.url.equals(url)) { dup = true; break; }
                    if (!dup) bookmarks.add(new Store.Bookmark(note, url, tagVal));
                }
                Store.saveBookmarks(act, bookmarks);
                rows.removeAllViews();
                rows.addView(bookmarkInputRow(act, null, null, null));
                renderBookmarkList(act);
                toast(act, "已保存 " + bookmarks.size() + " 条");
            }
        });
        box.addView(save);

        Button clearAll = button(act, "清空全部收藏", Theme.danger(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (bookmarks.isEmpty()) { toast(act, "暂无收藏"); return; }
                bookmarks.clear();
                Store.saveBookmarks(act, bookmarks);
                renderBookmarkList(act);
                toast(act, "已清空全部收藏");
            }
        });
        box.addView(clearAll);

        box.addView(tv(act, "已收藏", 16, Theme.title(), true));
        bmList = new LinearLayout(act);
        bmList.setOrientation(LinearLayout.VERTICAL);
        box.addView(bmList);
        renderBookmarkList(act);

        return pageScroll(act, box);
    }

    private static LinearLayout bookmarkInputRow(final Activity act, String note, String url, String tag) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
        row.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(act, 8);
        row.setLayoutParams(rlp);

        EditText etNote = new EditText(act);
        etNote.setHint("备注（可选）");
        etNote.setTextSize(14);
        etNote.setTextColor(Theme.title());
        etNote.setHintTextColor(Theme.sub());
        etNote.setBackgroundDrawable(round(act, Theme.field(), dp(act, 10)));
        etNote.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        if (note != null) etNote.setText(note);
        row.addView(etNote);

        EditText etUrl = new EditText(act);
        etUrl.setHint("https:// 链接");
        etUrl.setTextSize(14);
        etUrl.setTextColor(Theme.title());
        etUrl.setHintTextColor(Theme.sub());
        etUrl.setBackgroundDrawable(round(act, Theme.field(), dp(act, 10)));
        etUrl.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        etUrl.setSingleLine(true);
        if (url != null) etUrl.setText(url);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(act, 8);
        etUrl.setLayoutParams(ulp);
        row.addView(etUrl);

        EditText etTag = new EditText(act);
        etTag.setHint("标签（可选，如：工作 / 学习）");
        etTag.setTextSize(14);
        etTag.setTextColor(Theme.title());
        etTag.setHintTextColor(Theme.sub());
        etTag.setBackgroundDrawable(round(act, Theme.field(), dp(act, 10)));
        etTag.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        if (tag != null) etTag.setText(tag);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(act, 8);
        etTag.setLayoutParams(tlp);
        row.addView(etTag);

        row.setTag(new EditText[]{etNote, etUrl, etTag});
        return row;
    }

    private static void renderBookmarkList(final Activity act) {
        bmList.removeAllViews();
        String kw = bmSearch == null ? "" : bmSearch.getText().toString().trim().toLowerCase();
        List<Store.Bookmark> shown = new ArrayList<Store.Bookmark>();
        for (Store.Bookmark b : bookmarks) {
            if (kw.length() == 0) { shown.add(b); continue; }
            String hay = (b.note + " " + b.url + " " + (b.tag == null ? "" : b.tag)).toLowerCase();
            if (hay.contains(kw)) shown.add(b);
        }
        if (shown.isEmpty()) {
            bmList.addView(tv(act, "无匹配收藏", 13, Theme.sub(), false));
            return;
        }
        for (final Store.Bookmark b : shown) {
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
            row.setPadding(dp(act, 14), dp(act, 12), dp(act, 12), dp(act, 12));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(act, 8);
            row.setLayoutParams(rlp);

            LinearLayout text = new LinearLayout(act);
            text.setOrientation(LinearLayout.VERTICAL);
            String label = b.note.length() == 0 ? b.url : b.note;
            if (b.tag != null && b.tag.length() > 0) label += "  #" + b.tag;
            TextView tNote = tv(act, label, 14, Theme.title(), true);
            TextView tUrl = tv(act, b.url, 12, Theme.sub(), false);
            text.addView(tNote); text.addView(tUrl);
            text.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openUrl(act, b.url); }
            });
            row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            row.addView(smallBtn(act, "打开", Theme.accent(), new View.OnClickListener() {
                @Override public void onClick(View v) { openUrl(act, b.url); }
            }));
            row.addView(smallBtn(act, "编辑", Theme.accent2(), new View.OnClickListener() {
                @Override public void onClick(View v) {
                    bmRows.removeAllViews();
                    bmRows.addView(bookmarkInputRow(act, b.note, b.url, b.tag));
                    toast(act, "已回填，修改后点保存");
                }
            }));
            row.addView(smallBtn(act, "删除", Theme.danger(), new View.OnClickListener() {
                @Override public void onClick(View v) {
                    bookmarks.remove(b);
                    Store.saveBookmarks(act, bookmarks);
                    renderBookmarkList(act);
                }
            }));
            bmList.addView(row);
        }
    }

    private static Button smallBtn(Activity act, String text, int bg, View.OnClickListener l) {
        Button b = new Button(act);
        b.setText(text);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundDrawable(round(act, bg, dp(act, 10)));
        b.setOnClickListener(l);
        return b;
    }

    /** 解析 HTML 书签文件并加入收藏（MainActivity 回调）。 */
    public static void handlePickBookmark(final Activity act, Uri uri) {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    String html = readAll(act, uri);
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                            "(?is)<a[^>]+href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>").matcher(html);
                    int added = 0;
                    while (m.find()) {
                        String href = m.group(1);
                        String title = m.group(2).replaceAll("<[^>]+>", "").trim();
                        if (href == null || href.startsWith("mailto:") || href.startsWith("javascript:")
                                || href.startsWith("tel:")) continue;
                        String url = normalizeUrl(href);
                        if (url.length() == 0) continue;
                        boolean dup = false;
                        for (Store.Bookmark b : bookmarks) if (b.url.equals(url)) { dup = true; break; }
                        if (!dup) { bookmarks.add(new Store.Bookmark(title, url, "导入")); added++; }
                    }
                    Store.saveBookmarks(act, bookmarks);
                    final int n = added;
                    ui.post(new Runnable() {
                        @Override public void run() {
                            renderBookmarkList(act);
                            toast(act, "导入 " + n + " 条书签");
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() { toast(act, "导入失败: " + e.getMessage()); }
                    });
                }
            }
        }).start();
    }

    // ==================== 5. 二维码 ====================

    private static final String[] QR_TEMPLATES = {"网址", "纯文本", "Wi-Fi", "联系人"};
    private static final String[] QR_COLORS = {"深蓝", "纯黑", "墨绿", "深红", "靛蓝"};
    private static final int[] QR_FG = {0xFF1A1A2E, 0xFF111111, 0xFF065F46, 0xFF991B1B, 0xFF3730A3};

    static Spinner spQrTemplate, spQrColor;
    static LinearLayout qrForm;
    static TextView qrHistoryBox;
    static ImageView qrBatchBox;

    public static View buildQr(final Activity act) {
        LinearLayout box = contentBox(act);
        box.addView(tv(act, "二维码工具", 26, Theme.title(), true));
        box.addView(tv(act, "生成 / 扫码 / 解析，支持模板、配色、Logo 与批量出码", 13, Theme.sub(), false));

        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(top);
        addRowButton(act, top, "相机扫码", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) { startScan(act); }
        });
        addRowButton(act, top, "从图片识别", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_PICK);
                i.setType("image/*");
                act.startActivityForResult(i, REQ_ALBUM_QR);
            }
        });

        box.addView(tv(act, "生成二维码", 16, Theme.accent(), true));
        spQrTemplate = spinner(act, box, QR_TEMPLATES);
        qrForm = new LinearLayout(act);
        qrForm.setOrientation(LinearLayout.VERTICAL);
        box.addView(qrForm);
        rebuildQrForm(act, 0);
        spQrTemplate.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { rebuildQrForm(act, pos); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        LinearLayout optRow = new LinearLayout(act);
        optRow.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(optRow);
        addRowButton(act, optRow, "选 Logo", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_PICK);
                i.setType("image/*");
                act.startActivityForResult(i, REQ_PICK_QR_LOGO);
            }
        });
        addRowButton(act, optRow, "清除 Logo", Theme.gray(), new View.OnClickListener() {
            @Override public void onClick(View v) { qrLogoBitmap = null; toast(act, "已清除 Logo"); }
        });
        spQrColor = spinner(act, box, QR_COLORS);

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
        addRowButton(act, genBtns, "生成", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) { makeQr(act, false); }
        });
        addRowButton(act, genBtns, "批量生成（每行一条）", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) { makeQr(act, true); }
        });
        addRowButton(act, genBtns, "保存图片", Theme.ok(), new View.OnClickListener() {
            @Override public void onClick(View v) { saveQrImage(act); }
        });

        qrBatchBox = new ImageView(act);
        qrBatchBox.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 160));
        bp.topMargin = dp(act, 8);
        qrBatchBox.setLayoutParams(bp);
        box.addView(qrBatchBox);

        box.addView(tv(act, "识别结果", 16, Theme.accent2(), true));
        qrResultView = tv(act, "", 13, Theme.title(), false);
        qrResultView.setTextIsSelectable(true);
        qrResultView.setTypeface(Typeface.MONOSPACE);
        qrResultView.setBackgroundDrawable(round(act, Theme.card(), dp(act, 12)));
        qrResultView.setPadding(dp(act, 12), dp(act, 12), dp(act, 12), dp(act, 12));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 120));
        rp.topMargin = dp(act, 12);
        qrResultView.setLayoutParams(rp);
        box.addView(qrResultView);

        LinearLayout btns = new LinearLayout(act);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(btns);
        addRowButton(act, btns, "打开链接", Theme.accent(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                String s = qrResultView.getText().toString().trim();
                if (s.length() == 0) { toast(act, "暂无识别结果"); return; }
                openUrl(act, s);
            }
        });
        addRowButton(act, btns, "复制内容", Theme.accent2(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (qrResultView.getText().length() == 0) { toast(act, "暂无结果"); return; }
                copyText(act, qrResultView.getText().toString().trim());
                toast(act, "已复制");
            }
        });

        box.addView(tv(act, "出码历史", 16, Theme.title(), true));
        qrHistoryBox = tv(act, "", 12, Theme.sub(), false);
        qrHistoryBox.setTextIsSelectable(true);
        box.addView(qrHistoryBox);
        renderQrHistory(act);

        return pageScroll(act, box);
    }

    /** 按模板动态重建输入表单。 */
    private static void rebuildQrForm(Activity act, int template) {
        qrForm.removeAllViews();
        if (template == 0) { // 网址
            qrInputView = field(act, "https:// 网址");
            qrForm.addView(qrInputView);
        } else if (template == 2) { // Wi-Fi
            EditText ssid = field(act, "Wi-Fi 名称（SSID）");
            ssid.setTag("ssid");
            EditText pass = field(act, "密码（开放网络留空）");
            pass.setTag("pass");
            Spinner enc = spinner(act, qrForm, new String[]{"WPA", "WEP", "nopass"});
            enc.setTag("enc");
            qrForm.addView(ssid);
            qrForm.addView(pass);
            qrInputView = null;
        } else if (template == 3) { // 联系人
            EditText name = field(act, "姓名");
            name.setTag("name");
            EditText tel = field(act, "电话");
            tel.setTag("tel");
            EditText mail = field(act, "邮箱（可选）");
            mail.setTag("email");
            qrForm.addView(name);
            qrForm.addView(tel);
            qrForm.addView(mail);
            qrInputView = null;
        } else { // 纯文本
            qrInputView = field(act, "输入文本");
            qrInputView.setSingleLine(false);
            qrForm.addView(qrInputView);
        }
    }

    /** 收集当前表单内容，按模板拼标准串。 */
    private static String collectQrText() {
        int tpl = spQrTemplate.getSelectedItemPosition();
        if (tpl == 0 || tpl == 1) {
            return qrInputView == null ? "" : qrInputView.getText().toString().trim();
        }
        String ssid = "", pass = "", enc = "WPA", name = "", tel = "", mail = "";
        for (int i = 0; i < qrForm.getChildCount(); i++) {
            View v = qrForm.getChildAt(i);
            if (v instanceof EditText) {
                String tag = (String) v.getTag();
                String val = ((EditText) v).getText().toString().trim();
                if ("ssid".equals(tag)) ssid = val;
                else if ("pass".equals(tag)) pass = val;
                else if ("name".equals(tag)) name = val;
                else if ("tel".equals(tag)) tel = val;
                else if ("email".equals(tag)) mail = val;
            } else if (v instanceof Spinner) {
                enc = (String) ((Spinner) v).getSelectedItem();
            }
        }
        if (tpl == 2) {
            String e = "nopass".equals(enc) ? "nopass" : enc;
            return "WIFI:" + (e.equals("nopass") ? "T:nopass" : "T:" + e)
                    + ";S:" + escapeWifi(ssid) + (pass.length() == 0 ? "" : ";P:" + escapeWifi(pass)) + ";;";
        }
        return "MECARD:N:" + escapeWifi(name) + ";TEL:" + escapeWifi(tel)
                + (mail.length() == 0 ? "" : ";EMAIL:" + escapeWifi(mail)) + ";;";
    }

    /** 转义 WIFI/MECARD 串中的分隔符与反斜杠，避免特殊字符破坏串结构。 */
    private static String escapeWifi(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace(":", "\\:").replace("\"", "\\\"");
    }

    private static void makeQr(final Activity act, final boolean batch) {
        final String text = collectQrText();
        if (text.length() == 0) { toast(act, "请先填写内容"); return; }
        final int fg = QR_FG[spQrColor.getSelectedItemPosition()];
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    int size = dp(act, 300);
                    if (batch) {
                        String[] lines = text.split("\n");
                        List<String> list = new ArrayList<String>();
                        for (String l : lines) if (l.trim().length() > 0) list.add(l.trim());
                        List<Bitmap> bmp = QrKit.encodeBatch(list, dp(act, 200));
                        String now = TS_FULL.format(new Date());
                        for (String l : list) Store.addQrRecord(act, new Store.QrRecord(l, now));
                        Bitmap first = bmp.isEmpty() ? null : bmp.get(0);
                        ui.post(new Runnable() {
                            @Override public void run() {
                                qrImageView.setImageBitmap(first);
                                qrBatchBox.setImageBitmap(combineThumbnails(bmp, dp(act, 120)));
                                renderQrHistory(act);
                                toast(act, "批量生成 " + list.size() + " 条");
                            }
                        });
                    } else {
                        final Bitmap bmp = QrKit.encode(text, size, fg, 0xFFFFFFFF, qrLogoBitmap);
                        Store.addQrRecord(act, new Store.QrRecord(text, TS_FULL.format(new Date())));
                        ui.post(new Runnable() {
                            @Override public void run() {
                                qrImageView.setImageBitmap(bmp);
                                renderQrHistory(act);
                            }
                        });
                    }
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() { toast(act, "生成失败: " + e.getMessage()); }
                    });
                }
            }
        }).start();
    }

    /** 缩略图横向拼接的最大条数，避免条目过多导致位图过宽 OOM。 */
    private static final int MAX_THUMB_ROWS = 12;

    /** 把多张缩略图横向拼成一张，供批量预览。 */
    private static Bitmap combineThumbnails(List<Bitmap> bmp, int thumb) {
        List<Bitmap> valid = new ArrayList<Bitmap>();
        for (Bitmap b : bmp) if (b != null) valid.add(b);
        if (valid.isEmpty()) return null;
        if (valid.size() > MAX_THUMB_ROWS) valid = new ArrayList<Bitmap>(valid.subList(0, MAX_THUMB_ROWS));
        int w = thumb, h = thumb;
        Bitmap out = Bitmap.createBitmap(w * valid.size(), h, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(out);
        for (int i = 0; i < valid.size(); i++) {
            Bitmap s = Bitmap.createScaledBitmap(valid.get(i), w, h, true);
            cv.drawBitmap(s, i * w, 0, null);
        }
        return out;
    }

    private static void renderQrHistory(Activity act) {
        List<Store.QrRecord> list = Store.loadQrHistory(act);
        if (list.isEmpty()) { qrHistoryBox.setText("暂无出码历史"); return; }
        StringBuilder sb = new StringBuilder();
        for (Store.QrRecord q : list) {
            String t = q.text.length() > 40 ? q.text.substring(0, 40) + "…" : q.text;
            sb.append(q.time).append("  ").append(t).append('\n');
        }
        qrHistoryBox.setText(sb.toString().trim());
    }

    private static void saveQrImage(Activity act) {
        android.graphics.drawable.Drawable d = qrImageView.getDrawable();
        if (!(d instanceof android.graphics.drawable.BitmapDrawable)) { toast(act, "还没有生成二维码"); return; }
        Bitmap bmp = ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
        if (bmp == null) { toast(act, "图片为空"); return; }
        try {
            File dir = act.getExternalFilesDir(null);
            if (dir == null) { toast(act, "无可用存储目录"); return; }
            String fname = "qr-" + System.currentTimeMillis() + ".png";
            File out = new File(dir, fname);
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            shareFile(act, fname, "image/png");
        } catch (Exception e) {
            toast(act, "保存失败: " + e.getMessage());
        }
    }

    /** 相册选 Logo（MainActivity 回调）。 */
    public static void handlePickLogo(final Activity act, Uri uri) {
        new Thread(new Runnable() {
            @Override public void run() {
                qrLogoBitmap = QrKit.bitmapFromUri(act, uri);
                ui.post(new Runnable() {
                    @Override public void run() {
                        toast(act, qrLogoBitmap == null ? "图片读取失败" : "Logo 已载入，生成时居中叠加");
                    }
                });
            }
        }).start();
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

    public static void launchScan(Activity act) {
        Intent i = new Intent(act, QrScanActivity.class);
        act.startActivityForResult(i, REQ_SCAN_QR);
    }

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
}
