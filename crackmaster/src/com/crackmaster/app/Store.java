package com.crackmaster.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地持久化：链接收藏列表、默认启动模块、缓存清理。
 * 不依赖外部 JSON 库：字段用 URLEncoder 编码后以控制符分隔。
 */
public final class Store {

    private Store() {}

    private static final String SP_BOOKMARKS = "bookmarks";
    private static final String KEY_LIST = "list";
    private static final String SP_SETTINGS = "settings";
    private static final String KEY_DEFAULT_PAGE = "default_page";

    public static final class Bookmark {
        public String note;
        public String url;
        public Bookmark() {}
        public Bookmark(String note, String url) { this.note = note; this.url = url; }
    }

    private static SharedPreferences sp(Context c, String name) {
        return c.getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    // ---- 收藏 ----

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
                if (url.trim().length() > 0) out.add(new Bookmark(note, url));
            } catch (Exception ignore) {
                // 单条损坏跳过，不影响其余
            }
        }
        return out;
    }

    public static void saveBookmarks(Context c, List<Bookmark> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Bookmark b = list.get(i);
            if (b == null || b.url == null || b.url.trim().length() == 0) continue;
            try {
                if (sb.length() > 0) sb.append("\u0002");
                sb.append(URLEncoder.encode(b.note == null ? "" : b.note, "UTF-8"))
                  .append("\u0001")
                  .append(URLEncoder.encode(b.url.trim(), "UTF-8"));
            } catch (Exception ignore) {}
        }
        sp(c, SP_BOOKMARKS).edit().putString(KEY_LIST, sb.toString()).apply();
    }

    // ---- 默认启动模块 ----

    public static int defaultPage(Context c) {
        return sp(c, SP_SETTINGS).getInt(KEY_DEFAULT_PAGE, 0);
    }

    public static void setDefaultPage(Context c, int idx) {
        sp(c, SP_SETTINGS).edit().putInt(KEY_DEFAULT_PAGE, idx).apply();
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
