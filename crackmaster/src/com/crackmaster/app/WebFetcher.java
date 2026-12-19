package com.crackmaster.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 网页正文抓取：HTTP GET → 解码 → 去噪去标签 → 纯文本。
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
    }

    public static Result fetch(String link) throws Exception {
        return fetch(link, null);
    }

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
            InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) in = conn.getInputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();

            String charset = pickCharset(conn.getContentType(), bos.toString("ISO-8859-1"));
            String html = new String(bos.toByteArray(), charset);

            if (stage != null) stage.onStage("解析正文 ...");
            Result r = new Result();
            r.finalUrl = conn.getURL().toString();
            r.statusCode = code;
            r.title = extractTitle(html);
            r.text = extractText(html);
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
        // 去 class/id 含评论 / 广告 / 推荐 / 侧栏关键字的整块（保守匹配，失败不影响主流程）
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
            // 去纯符号 / 标点行（至少保留一个汉字、字母或数字）
            if (!t.matches(".*[\\p{L}0-9].*")) continue;
            // 去掉行内重复短行（如连续相同的导航词）
            if (t.equals(prev)) continue;
            prev = t;
            out.append(t).append("\n");
        }
        return out.toString().trim();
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
                m.appendReplacement(sb, String.valueOf((char) Integer.parseInt(m.group(1))));
            } catch (Exception e) {
                m.appendReplacement(sb, m.group(0));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
