package com.crackmaster.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网页正文抓取：HTTP GET → 解码 → 去噪去标签 → 纯文本；顺带提取站内链接与素材直链。
 * 不引入第三方 HTTP / 正文库，仅用 JDK。
 */
public final class WebFetcher {

    private WebFetcher() {}

    /** 阶段回调（连接 / 下载 / 解析），可空。 */
    public interface StageListener { void onStage(String text); }

    public static class Result {
        public String title;
        public String text;
        public String finalUrl;
        public int statusCode;
        /** 同站内链（绝对化、去重）。 */
        public List<String> links = new ArrayList<String>();
        /** 图片与附件直链（绝对化、去重）。 */
        public List<String> assets = new ArrayList<String>();
    }

    public static Result fetch(String link) throws Exception {
        return fetch(link, null);
    }

    /** 单页读取上限：超过后截断，避免超大页面整页入内存 OOM。 */
    private static final int MAX_BODY = 8 * 1024 * 1024;

    public static Result fetch(String link, StageListener stage) throws Exception {
        String u = link.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;

        if (stage != null) stage.onStage("连接中 ...");
        HttpURLConnection conn = null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            URL url = new URL(u);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(15000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
            int code = conn.getResponseCode();
            if (stage != null) stage.onStage("下载页面 ...");
            InputStream in = null;
            try {
                in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                if (in == null) in = conn.getInputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                    if (bos.size() > MAX_BODY) break;
                }
            } finally {
                if (in != null) try { in.close(); } catch (Exception ignore) {}
            }

            String charset = pickCharset(conn.getContentType(), bos.toString("ISO-8859-1"));
            String html = new String(bos.toByteArray(), charset);

            if (stage != null) stage.onStage("解析正文 ...");
            Result r = new Result();
            r.finalUrl = conn.getURL().toString();
            r.statusCode = code;
            r.title = extractTitle(html);
            r.text = extractText(html);
            extractLinks(html, r.finalUrl, r);
            if (code < 200 || code >= 300) {
                r.text = "[HTTP " + code + "]\n" + r.text;
            }
            return r;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String pickCharset(String contentType, String head) {
        if (contentType != null) {
            Matcher m = Pattern.compile("charset=([^;\\s]+)", Pattern.CASE_INSENSITIVE)
                    .matcher(contentType);
            if (m.find()) return cleanCharset(m.group(1));
        }
        if (head != null) {
            Matcher m = Pattern.compile("charset=[\"']?([^\"'\\s/>]+)", Pattern.CASE_INSENSITIVE)
                    .matcher(head);
            if (m.find()) return cleanCharset(m.group(1));
        }
        return Charset.defaultCharset().name();
    }

    private static String cleanCharset(String s) {
        s = s.trim();
        try { Charset.forName(s); return s; } catch (Exception e) { return "UTF-8"; }
    }

    private static String extractTitle(String html) {
        Matcher m = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
                .matcher(html);
        if (m.find()) return decodeEntities(m.group(1).trim());
        return "";
    }

    private static String extractText(String html) {
        String h = html;
        // 去注释
        h = h.replaceAll("(?s)<!--.*?-->", " ");
        // 整块去掉：脚本 / 样式 / 头部 / 非正文控件 / 导航 / 侧栏 / 页脚 / 页眉 / 图表
        h = h.replaceAll("(?is)<script[^>]*>.*?</script>", " ");
        h = h.replaceAll("(?is)<style[^>]*>.*?</style>", " ");
        h = h.replaceAll("(?is)<head[^>]*>.*?</head>", " ");
        h = h.replaceAll("(?is)<noscript[^>]*>.*?</noscript>", " ");
        h = h.replaceAll("(?is)<iframe[^>]*>.*?</iframe>", " ");
        h = h.replaceAll("(?is)<(nav|aside|footer|header|address|figure|figcaption|form)[^>]*>.*?</\\1>", " ");
        // 去 class/id 含评论 / 广告 / 推荐 / 侧栏关键字的整块
        h = h.replaceAll("(?is)<(div|section|article|ul|li|span|p)[^>]*(class|id)\\s*=\\s*\"[^\"]*(comment|reply|disqus|advert|advertisement|ad-banner|sponsor|related|recommend|sidebar|share|social)[^\"]*\"[^>]*>.*?</\\1>", " ");

        // 块级标签转换行
        h = h.replaceAll("(?i)<(br|/p|/div|/li|/h[1-6]|/tr|/section|/article|/blockquote|/ul|/ol|/table|/figure)[^>]*>", "\n");
        h = h.replaceAll("(?i)<p[^>]*>|<div[^>]*>|<li[^>]*>|<h[1-6][^>]*>", "\n");
        // 去其余标签
        h = h.replaceAll("<[^>]+>", " ");
        h = decodeEntities(h);

        StringBuilder out = new StringBuilder();
        String[] lines = h.split("\n");
        String prev = null;
        for (String line : lines) {
            String t = line.replaceAll("[ \\t\\u00A0]+", " ").trim();
            if (t.length() == 0) continue;
            if (!t.matches(".*[\\p{L}0-9].*")) continue;
            if (t.equals(prev)) continue;
            prev = t;
            out.append(t).append("\n");
        }
        return out.toString().trim();
    }

    // ==================== 链接 / 素材提取 ====================

    private static final Pattern HREF = Pattern.compile("(?is)<a[^>]+href\\s*=\\s*[\"']([^\"'#]+)[\"']");
    private static final Pattern IMG = Pattern.compile("(?is)<img[^>]+src\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern ATTACH = Pattern.compile("(?i)\\.(pdf|zip|apk|rar|7z|doc|docx|xls|xlsx|ppt|pptx|mp4|mp3)$");

    private static void extractLinks(String html, String baseUrl, Result r) {
        String baseHost = hostOf(baseUrl);
        LinkedHashSet<String> links = new LinkedHashSet<String>();
        LinkedHashSet<String> assets = new LinkedHashSet<String>();

        Matcher hm = HREF.matcher(html);
        while (hm.find()) {
            String abs = absolutize(baseUrl, hm.group(1));
            if (abs == null) continue;
            if (ATTACH.matcher(abs).find()) { assets.add(abs); continue; }
            if (hostOf(abs) != null && hostOf(abs).equals(baseHost)) links.add(abs);
        }
        Matcher im = IMG.matcher(html);
        while (im.find()) {
            String raw = im.group(1);
            if (raw == null) continue;
            if (raw.trim().startsWith("data:")) continue;
            String abs = absolutize(baseUrl, raw);
            if (abs != null) assets.add(abs);
        }

        r.links = new ArrayList<String>(links);
        r.assets = new ArrayList<String>(assets);
    }

    private static String hostOf(String url) {
        try { return new URL(url).getHost(); } catch (Exception e) { return null; }
    }

    private static String absolutize(String base, String rel) {
        if (rel == null) return null;
        String r = rel.trim();
        if (r.startsWith("mailto:") || r.startsWith("javascript:") || r.startsWith("tel:")) return null;
        try {
            URL u = new URL(new URL(base), r);
            return u.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static String decodeEntities(String s) {
        if (s == null) return "";
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
             .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
             .replace("&apos;", "'").replace("&hellip;", "…");
        Matcher m = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                int cp = Integer.parseInt(m.group(1));
                if (cp > 0xFFFF) {
                    // 超出 BMP 的码点无法用单 char 表示，保留原实体避免截断乱码
                    m.appendReplacement(sb, m.group(0));
                } else {
                    m.appendReplacement(sb, String.valueOf((char) cp));
                }
            } catch (Exception e) {
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
