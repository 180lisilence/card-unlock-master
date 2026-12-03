package com.crackmaster.app;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 运行日志存储：线程安全的环形缓冲 + 持久化落盘 + 导出能力。
 *
 * <p>同时实现 {@link DexPatcher.Log}，可直接传给破解/发卡链路；
 * 界面通过 {@link #snapshot()} 取最新文本刷新展示，通过 {@link #exportTo(File)}
 * 把完整日志写成交盘文件，便于反馈问题时附带给负责人。</p>
 */
public final class LogStore implements DexPatcher.Log {

    /** 内存保留的最大行数，超出丢弃最旧条目。 */
    private static final int MAX_LINES = 500;
    private static final SimpleDateFormat TS = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private final ArrayDeque<String> lines = new ArrayDeque<String>();
    private final StringBuilder disk = new StringBuilder();
    private final Object lock = new Object();

    public LogStore() {}

    @Override
    public void log(String s) {
        String line = TS.format(new Date()) + "  " + s;
        synchronized (lock) {
            lines.addLast(line);
            disk.append(line).append('\n');
            while (lines.size() > MAX_LINES) lines.removeFirst();
        }
    }

    /** 取当前缓冲的全部行（只读快照）。 */
    public List<String> snapshot() {
        synchronized (lock) {
            return new ArrayList<String>(lines);
        }
    }

    /** 拼接为纯文本。 */
    public String text() {
        StringBuilder sb = new StringBuilder();
        for (String l : snapshot()) sb.append(l).append('\n');
        return sb.toString();
    }

    /**
     * 把完整日志导出到指定文件（UTF-8 明文）。
     *
     * @return 写入字节数
     */
    public long exportTo(File target) throws Exception {
        String content;
        synchronized (lock) {
            content = disk.toString();
        }
        FileOutputStream fos = new FileOutputStream(target);
        try {
            OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
            try {
                w.write(content);
            } finally {
                w.close();
            }
        } finally {
            fos.close();
        }
        return target.length();
    }

    /** 清空内存与落盘缓冲（不清历史文件）。 */
    public void clear() {
        synchronized (lock) {
            lines.clear();
            disk.setLength(0);
        }
    }
}
