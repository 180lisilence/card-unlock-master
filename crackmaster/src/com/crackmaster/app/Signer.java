package com.crackmaster.app;

import com.android.apksig.ApkSigner;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

/**
 * APK 签名器 —— 调用 com.android.apksig（随 App 打包编译进 dex），
 * 签名参数与卡密注入器 Injector.sign 完全一致（v1+v2+v3）。
 */
public final class Signer {

    private Signer() {}

    /**
     * @param pkcs12 PKCS12 密钥库字节（assets 内嵌）
     * @param pass   密钥库口令
     */
    public static void sign(File in, File out, byte[] pkcs12, String pass) throws Exception {
        char[] pw = pass == null ? new char[0] : pass.toCharArray();
        KeyStore ks = KeyStore.getInstance(AppConfig.KEYSTORE_TYPE);
        ks.load(new ByteArrayInputStream(pkcs12), pw);
        String alias = AppConfig.KEYSTORE_ALIAS;
        if (!ks.containsAlias(alias)) {
            java.util.Enumeration<String> en = ks.aliases();
            if (!en.hasMoreElements()) throw new IllegalStateException("密钥库无可用别名");
            alias = en.nextElement();
        }
        PrivateKey privateKey = (PrivateKey) ks.getKey(alias, pw);
        X509Certificate cert = (X509Certificate) ks.getCertificate(alias);
        if (privateKey == null || cert == null) {
            throw new IllegalStateException("密钥库缺少私钥或证书: " + alias);
        }
        List<X509Certificate> certs = new ArrayList<X509Certificate>();
        certs.add(cert);

        ApkSigner.SignerConfig signerConfig =
                new ApkSigner.SignerConfig.Builder(AppConfig.SIGNER_NAME, privateKey, certs).build();
        List<ApkSigner.SignerConfig> signers = new ArrayList<ApkSigner.SignerConfig>();
        signers.add(signerConfig);

        new ApkSigner.Builder(signers)
                .setInputApk(in)
                .setOutputApk(out)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .setMinSdkVersion(AppConfig.MIN_SDK_VERSION)
                .setOtherSignersSignaturesPreserved(false)
                .setDebuggableApkPermitted(false)
                .build()
                .sign();
    }
}
