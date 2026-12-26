package com.crackmaster.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地持久化：链接收藏、抓取历史、二维码历史、默认启动模块、主题、远程校验地址、缓存清理。
 * 不依赖外部 JSON 库：字段用 URLEncoder 编码后以控制符分隔。
 */
public final class Store {

    private Store() {}

    private static final String SP_BOOKMARKS = "bookmarks";
    private static final String SP_FETCH = "fetch_history";
    private static final String SP_QR = "qr_history";
    private static final String SP_SETTINGS = "settings";

    private static final String KEY_LIST = "list";
    private static final String KEY_DEFAULT_PAGE = "default_page";
    private static final String KEY_DARK = "dark_theme";
    private static final String KEY_REMOTE = "remote_url";

    private static final int MAX_HISTORY = 50;
    /** 抓取历史正文落库截断长度，避免长正文撑大 SharedPreferences。 */
    private static final int MAX_TEXT_LEN = 500;
    /** 写操作串行锁：读-改-写非原子会丢记录，统一加锁。 */
    private static final Object WRITE_LOCK = new Object();

    // ==================== 收藏 ====================

    public static final class Bookmark {
        public String note;
        public String url;
        public String tag;
        public Bookmark() {}
        public Bookmark(String note, String url, String tag) {
            this.note = note; this.url = url; this.tag = tag == null ? "" : tag;
        }
        public Bookmark(String note, String url) { this(note, url, ""); }
    }

    private static SharedPreferences sp(Context c, String name) {
        return c.getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    public static List<Bookmark> loadBookmarks(Context c) {
        String raw = sp(c, SP_BOOKMARKS).getString(KEY_LIST, "");
        List<Bookmark> out = new ArrayList<Bookmark>();
        if (raw == null || raw.length() == 0) return out;
        String[] entries = raw.split("\u0002");
        for (String e : entries) {
            if (e == null) continue;
            String[] kv = e.split("\u0001");
            if (kv.length < 2) continue;
            try {
                String note = URLDecoder.decode(kv[0], "UTF-8");
                String url = URLDecoder.decode(kv[1], "UTF-8");
                String tag = kv.length >= 3 ? URLDecoder.decode(kv[2], "UTF-8") : "";
                if (url.trim().length() > 0) out.add(new Bookmark(note, url, tag));
            } catch (Exception ignore) {
                // 单条损坏跳过，不影响其余
            }
        }
        return out;
    }

    public static void saveBookmarks(Context c, List<Bookmark> list) {
        synchronized (WRITE_LOCK) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Bookmark b = list.get(i);
            if (b == null || b.url == null || b.url.trim().length() == 0) continue;
            try {
                if (sb.length() > 0) sb.append("\u0002");
                sb.append(URLEncoder.encode(b.note == null ? "" : b.note, "UTF-8"))
                  .append("\u0001")
                  .append(URLEncoder.encode(b.url.trim(), "UTF-8"))
                  .append("\u0001")
                  .append(URLEncoder.encode(b.tag == null ? "" : b.tag, "UTF-8"));
            } catch (Exception ignore) {}
        }
        sp(c, SP_BOOKMARKS).edit().putString(KEY_LIST, sb.toString()).apply();
        }
    }

    // ==================== 抓取历史 ====================

    public static final class FetchRecord {
        public String url;
        public String title;
        public String time;
        public String text;
        public FetchRecord() {}
        public FetchRecord(String url, String title, String time, String text) {
            this.url = url; this.title = title; this.time = time; this.text = text;
        }
    }

    public static List<FetchRecord> loadFetchHistory(Context c) {
        String raw = sp(c, SP_FETCH).getString(KEY_LIST, "");
        List<FetchRecord> out = new ArrayList<FetchRecord>();
        if (raw == null || raw.length() == 0) return out;
        String[] entries = raw.split("\u0002");
        for (String e : entries) {
            if (e == null) continue;
            String[] kv = e.split("\u0001");
            if (kv.length < 3) continue;
            try {
                String url = URLDecoder.decode(kv[0], "UTF-8");
                String title = URLDecoder.decode(kv[1], "UTF-8");
                String time = URLDecoder.decode(kv[2], "UTF-8");
                String text = kv.length >= 4 ? URLDecoder.decode(kv[3], "UTF-8") : "";
                if (url.trim().length() > 0) out.add(new FetchRecord(url, title, time, text));
            } catch (Exception ignore) {}
        }
        return out;
    }

    public static void addFetchRecord(Context c, FetchRecord r) {
        if (r.text != null && r.text.length() > MAX_TEXT_LEN) r.text = r.text.substring(0, MAX_TEXT_LEN);
        synchronized (WRITE_LOCK) {
        List<FetchRecord> list = loadFetchHistory(c);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (r.url != null && r.url.equals(list.get(i).url)) { list.remove(i); }
        }
        list.add(0, r);
        while (list.size() > MAX_HISTORY) list.remove(list.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (FetchRecord x : list) {
            try {
                if (sb.length() > 0) sb.append("\u0002");
                sb.append(URLEncoder.encode(x.url == null ? "" : x.url, "UTF-8"))
                  .append("\u0001").append(URLEncoder.encode(x.title == null ? "" : x.title, "UTF-8"))
                  .append("\u0001").append(URLEncoder.encode(x.time == null ? "" : x.time, "UTF-8"))
                  .append("\u0001").append(URLEncoder.encode(x.text == null ? "" : x.text, "UTF-8"));
            } catch (Exception ignore) {}
        }
        sp(c, SP_FETCH).edit().putString(KEY_LIST, sb.toString()).apply();
        }
    }

    public static void clearFetchHistory(Context c) {
        sp(c, SP_FETCH).edit().remove(KEY_LIST).apply();
    }

    // ==================== 二维码历史 ====================

    public static final class QrRecord {
        public String text;
        public String time;
        public QrRecord() {}
        public QrRecord(String text, String time) { this.text = text; this.time = time; }
    }

    public static List<QrRecord> loadQrHistory(Context c) {
        String raw = sp(c, SP_QR).getString(KEY_LIST, "");
        List<QrRecord> out = new ArrayList<QrRecord>();
        if (raw == null || raw.length() == 0) return out;
        String[] entries = raw.split("\u0002");
        for (String e : entries) {
            if (e == null) continue;
            String[] kv = e.split("\u0001");
            if (kv.length < 2) continue;
            try {
                String text = URLDecoder.decode(kv[0], "UTF-8");
                String time = URLDecoder.decode(kv[1], "UTF-8");
                if (text.trim().length() > 0) out.add(new QrRecord(text, time));
            } catch (Exception ignore) {}
        }
        return out;
    }

    public static void addQrRecord(Context c, QrRecord r) {
        synchronized (WRITE_LOCK) {
        List<QrRecord> list = loadQrHistory(c);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (r.text != null && r.text.equals(list.get(i).text)) list.remove(i);
        }
        list.add(0, r);
        while (list.size() > MAX_HISTORY) list.remove(list.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (QrRecord x : list) {
            try {
                if (sb.length() > 0) sb.append("\u0002");
                sb.append(URLEncoder.encode(x.text == null ? "" : x.text, "UTF-8"))
                  .append("\u0001").append(URLEncoder.encode(x.time == null ? "" : x.time, "UTF-8"));
            } catch (Exception ignore) {}
        }
        sp(c, SP_QR).edit().putString(KEY_LIST, sb.toString()).apply();
        }
    }

    public static void clearQrHistory(Context c) {
        sp(c, SP_QR).edit().remove(KEY_LIST).apply();
    }

    // ==================== 设置项 ====================

    public static int defaultPage(Context c) {
        return sp(c, SP_SETTINGS).getInt(KEY_DEFAULT_PAGE, 0);
    }

    public static void setDefaultPage(Context c, int idx) {
        sp(c, SP_SETTINGS).edit().putInt(KEY_DEFAULT_PAGE, idx).apply();
    }

    public static boolean isDarkTheme(Context c) {
        return sp(c, SP_SETTINGS).getInt(KEY_DARK, 0) == 1;
    }

    public static void setDarkTheme(Context c, boolean dark) {
        sp(c, SP_SETTINGS).edit().putInt(KEY_DARK, dark ? 1 : 0).apply();
    }

    public static String remoteUrl(Context c) {
        return sp(c, SP_SETTINGS).getString(KEY_REMOTE, "");
    }

    public static void setRemoteUrl(Context c, String u) {
        sp(c, SP_SETTINGS).edit().putString(KEY_REMOTE, u == null ? "" : u.trim()).apply();
    }

    // ---- 缓存清理：清应用内部缓存目录，返回释放字节 ----

    public static long clearCache(Context c) {
        long freed = 0;
        File dir = c.getCacheDir();
        freed += deleteRecursive(dir);
        File ext = c.getExternalCacheDir();
        if (ext != null) freed += deleteRecursive(ext);
        return freed;
    }

    private static long deleteRecursive(File f) {
        long bytes = 0;
        if (f == null || !f.exists()) return 0;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) bytes += deleteRecursive(k);
        }
        bytes += f.length();
        f.delete();
        return bytes;
    }
}
