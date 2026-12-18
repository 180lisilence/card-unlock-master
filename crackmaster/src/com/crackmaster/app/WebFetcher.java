package com.crackmaster.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网页正文抓取：HTTP GET → 解码 → 去除脚本/样式/标签 → 纯文本。
 * 不引入第三方 HTTP 库，仅用 JDK。
 */
public final class WebFetcher {

    private WebFetcher() {}

    public static class Result {
        public String title;
        public String text;
        public String finalUrl;
    }

    public static Result fetch(String link) throws Exception {
        String u = link.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;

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
            InputStream in = conn.getInputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();

            String charset = pickCharset(conn.getContentType(), bos.toString("ISO-8859-1"));
            String html = new String(bos.toByteArray(), charset);
            Result r = new Result();
            r.finalUrl = conn.getURL().toString();
            r.title = extractTitle(html);
            r.text = extractText(html);
            if (code < 200 || code >= 300) {
                // 非 2xx 仍给出正文，但标注状态码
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
        // 去脚本/样式/头部
        h = h.replaceAll("(?s)<script[^>]*>.*?</script>", " ");
        h = h.replaceAll("(?s)<style[^>]*>.*?</style>", " ");
        h = h.replaceAll("(?s)<head[^>]*>.*?</head>", " ");
        // 块级标签转换行
        h = h.replaceAll("(?i)<(br|/p|/div|/li|/h[1-6]|/tr|/section|/article|/blockquote)[^>]*>", "\n");
        h = h.replaceAll("(?i)<p[^>]*>|<div[^>]*>|<li[^>]*>", "\n");
        // 去其余标签
        h = h.replaceAll("<[^>]+>", " ");
        h = decodeEntities(h);
        // 收敛空白
        StringBuilder out = new StringBuilder();
        String[] lines = h.split("\n");
        for (String line : lines) {
            String t = line.replaceAll("[ \\t\\u00A0]+", " ").trim();
            if (t.length() == 0) continue;
            out.append(t).append("\n");
        }
        return out.toString().trim();
    }

    private static String decodeEntities(String s) {
        if (s == null) return "";
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
             .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
             .replace("&apos;", "'").replace("&hellip;", "…");
        // 数字实体 &#nnn;
        Matcher m = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                m.appendReplacement(sb, String.valueOf((char) Integer.parseInt(m.group(1))));
            } catch (Exception e) {
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
