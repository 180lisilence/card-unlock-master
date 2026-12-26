package com.crackmaster.app;

import com.licenseinjector.app.core.ZipRewriter;

import java.io.File;

/**
 * 破解引擎：patch 验证 dex → 重打包 → 重签名。
 * 与卡密注入器（Injector.inject）走同一套 ZipRewriter + apksig 链路，方向相反。
 */
public final class CrackEngine {

    /** 日志接口（兼容 DexPatcher.Log，可直接透传）。 */
    public interface Log extends DexPatcher.Log { }

    private CrackEngine() {}

    /** 包体超过该大小(200MB)时在日志里提示重打包内存风险。 */
    private static final long MAX_APK_SIZE = 200L * 1024 * 1024;

    public static class CrackResult {
        public File outputApk;
        public java.util.List<String> patchedDexes = new java.util.ArrayList<String>();
        public java.util.List<String> patchedMethods = new java.util.ArrayList<String>();
        /** 原包是否带注入配置条目；为真时产物必须保留该条目。 */
        public boolean expectCfg;
    }

    /**
     * @param srcApk  被锁 APK
     * @param outApk  输出破解后 APK（调用方保证可写）
     * @param keystore PKCS12 字节
     * @param ksPass  密钥库口令
     */
    public static CrackResult crack(File srcApk, File outApk, byte[] keystore, String ksPass, Log log) throws Exception {
        if (outApk.exists() && !outApk.delete()) throw new IllegalStateException("无法删除已存在的输出文件");

        CrackResult result = new CrackResult();
        result.outputApk = outApk;

        // 1. 分析
        ApkAnalyzer.Report report = ApkAnalyzer.scan(srcApk);
        result.expectCfg = report.cfgKey != null;
        log.log("分析完成: " + srcApk.getName() + " (" + report.apkSize + " 字节)");
        if (report.apkSize > MAX_APK_SIZE) {
            log.log("  提示: 包体超过 200MB，重打包阶段内存占用偏高，如遇卡顿/失败请在真机低内存环境复测");
        }
        log.log("  dex 列表: " + report.allDexes);
        log.log("  含卡密模块的 dex: " + report.licenseDexes);
        log.log("  manifest 含验证页: " + report.hasGateInManifest);
        log.log("  注入配置 license_cfg.txt: key=" + AppConfig.maskSecret(report.cfgKey)
                + ", target=" + (report.cfgTarget == null ? "(无)" : report.cfgTarget));

        if (report.licenseDexes.isEmpty()) {
            throw new IllegalStateException("未检测到卡密验证模块（候选 verify1/2/3），该 APK 可能未被此工具注入过");
        }

        // 2. patch 每个含验证模块的 dex
        ZipRewriter zr = new ZipRewriter(srcApk);
        try {
            zr.removeOldSignatures();
            // R+(API30+) 要求 arsc 未压缩，强制以 STORED 写回，避免复现 -124 安装失败。
            zr.forceStored(AppConfig.ARSC_ENTRY);
            for (String dexName : report.licenseDexes) {
                byte[] data = ApkAnalyzer.readEntry(srcApk, dexName);
                DexPatcher.Result pr = DexPatcher.patch(data, log);
                if (!zr.replace(dexName, data)) {
                    throw new IllegalStateException("重打包未找到待替换 dex: " + dexName);
                }
                result.patchedDexes.add(dexName);
                result.patchedMethods.addAll(pr.patchedMethods);
                log.log("已打补丁: " + dexName + " → " + pr.patchedMethods
                        + (pr.matchedClass == null ? "" : " [命中 " + pr.matchedClass + "]"));
            }
            File unsigned = new File(outApk.getAbsolutePath() + ".unsigned");
            log.log("重打包中 ...");
            try {
                zr.writeTo(unsigned);
            } catch (Throwable t) {
                if (t instanceof Exception) throw (Exception) t;
                throw new RuntimeException(t);
            }

            // 3. 签名
            log.log("签名中 (v1+v2+v3) ...");
            Signer.sign(unsigned, outApk, keystore, ksPass);
            if (!unsigned.delete()) unsigned.deleteOnExit();
        } finally {
            zr.close();
        }

        // 4. 产物二次校验：合法 ZIP、被补丁 dex 仍在、注入配置保留
        verifyOutput(outApk, result, log);

        log.log("破解完成: " + outApk.getAbsolutePath() + " (" + outApk.length() + " 字节)");
        return result;
    }

    /** 对签名后的产物做结构完整性复核，失败即抛异常，不把坏包交给安装器。 */
    private static void verifyOutput(File outApk, CrackResult result, Log log) throws Exception {
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(outApk);
        try {
            boolean dexKept = false;
            boolean cfgKept = false;
            boolean arscKept = false;
            boolean arscStored = true;
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                String n = e.getName();
                if (result.patchedDexes.contains(n)) dexKept = true;
                if (AppConfig.CFG_ENTRY.equals(n)) cfgKept = true;
                if (AppConfig.ARSC_ENTRY.equals(n)) {
                    arscKept = true;
                    arscStored = e.getMethod() == java.util.zip.ZipEntry.STORED;
                }
            }
            if (!dexKept) throw new IllegalStateException("产物校验失败：被补丁的验证 dex 丢失");
            if (result.expectCfg && !cfgKept) {
                throw new IllegalStateException("产物校验失败：注入配置条目丢失");
            }
            if (arscKept && !arscStored) {
                throw new IllegalStateException("产物校验失败：resources.arsc 仍为压缩存储，R+ 安装会报 -124");
            }
            if (log != null) log.log("产物校验: ZIP 可读, 补丁 dex 保留=" + dexKept
                    + ", 配置保留=" + cfgKept + ", arsc 未压缩=" + (!arscKept || arscStored));
        } finally {
            zf.close();
        }
    }
}
