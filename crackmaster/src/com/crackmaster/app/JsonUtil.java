package com.crackmaster.app;

/**
 * 极简 JSON 转义/拼装（无第三方库）。仅满足本工具导出 JSON 清单所需。
 */
public final class JsonUtil {

    private JsonUtil() {}

    /** 转义字符串为 JSON 字面量（含两端双引号）。 */
    public static String str(String s) {
        if (s == null) s = "";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    /** 拼装字符串数组：["a","b"]。 */
    public static String array(String[] items) {
        StringBuilder sb = new StringBuilder("[");
        if (items != null) {
            for (int i = 0; i < items.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(str(items[i]));
            }
        }
        return sb.append(']').toString();
    }
}
