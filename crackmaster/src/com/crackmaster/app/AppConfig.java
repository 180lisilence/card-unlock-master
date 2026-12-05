package com.crackmaster.app;

/**
 * 全局配置常量 —— 集中管理签名凭据标识、APK 内条目名、协议类/方法名与 MIME 类型，
 * 避免这些字面量散落在各业务类中形成硬编码。
 *
 * <p>说明（已知限制）：本工具为自签名内部工具，运行期需在本地持有 PKCS12 口令才能给产物重签名，
 * 因此口令仍随包内置；服务端签名 / 口令外置派生属路线图低优评估项（见 docs/后期方向展望.md L2）。
 */
public final class AppConfig {

    private AppConfig() {}

    // ---- 签名凭据与标识 ----

    /** assets 内嵌 PKCS12 密钥库文件名。 */
    public static final String KEYSTORE_ASSET = "crack.keystore";
    /** 密钥库别名。 */
    public static final String KEYSTORE_ALIAS = "crackmaster";
    /** 密钥库 / 私钥口令（自签名工具内置，见类注释限制说明）。 */
    public static final String KEYSTORE_PASS = "S4b3aSgSKLY8tVGFGjGECd6B";
    /** 密钥库类型。 */
    public static final String KEYSTORE_TYPE = "PKCS12";
    /** apksigner 签名者名。 */
    public static final String SIGNER_NAME = "CRACKMASTER";
    /** 最低 SDK 版本。 */
    public static final int MIN_SDK_VERSION = 24;

    // ---- APK 内条目名 ----

    /** 注入配置条目（共享密钥 / 原启动页）。 */
    public static final String CFG_ENTRY = "assets/license_cfg.txt";
    /** 编译期资源表条目，R+(API30+) 要求未压缩存储。 */
    public static final String ARSC_ENTRY = "resources.arsc";
    /** 二进制清单条目。 */
    public static final String MANIFEST_ENTRY = "AndroidManifest.xml";
    /** dex 条目名前缀（classes.dex / classes2.dex ...）。 */
    public static final String DEX_PREFIX = "classes";
    /** dex 条目名后缀。 */
    public static final String DEX_SUFFIX = ".dex";

    // ---- verify2 协议契约 ----

    /** 门卫启动页类（用于二进制 manifest 针点匹配）。 */
    public static final String GATE_ACTIVITY = "com.license.verify2.VerifyActivity";
    /** 配置项：共享密钥键名。 */
    public static final String CFG_KEY = "key";
    /** 配置项：原启动页类名键名。 */
    public static final String CFG_TARGET = "target";
    /** 探测的其他 verify 版本包名段（用于版本不匹配提示）。 */
    public static final String[] PROBE_VERSIONS = {"verify1", "verify3", "verify4"};
    /** LicenseVerify 类描述符前缀（拼接探测串用）。 */
    public static final String LICENSE_DESC_PREFIX = "Lcom/license/";
    /** LicenseVerify 类描述符后缀（拼接探测串用）。 */
    public static final String LICENSE_DESC_SUFFIX = "/LicenseVerify;";
    /** 候选验证类描述符，按顺序探测命中。 */
    public static final String[] CANDIDATE_CLASSES = {
        "Lcom/license/verify2/LicenseVerify;",
        "Lcom/license/verify1/LicenseVerify;",
        "Lcom/license/verify3/LicenseVerify;",
    };
    /** 需覆写为恒真的方法名。 */
    public static final String[] PATCH_METHODS = {"isValid", "verifyInternal", "isExpired"};

    // ---- MIME ----

    /** APK 安装包 MIME 类型。 */
    public static final String PACKAGE_MIME = "application/vnd.android.package-archive";

    /**
     * 敏感信息脱敏：日志/导出场景只保留首尾各 2 位，中间打星，避免共享日志时泄露完整密钥。
     */
    public static String maskSecret(String s) {
        if (s == null) return "(无)";
        int n = s.length();
        if (n == 0) return "(空)";
        if (n <= 4) return "****";
        return s.substring(0, 2) + "****" + s.substring(n - 2);
    }
}

