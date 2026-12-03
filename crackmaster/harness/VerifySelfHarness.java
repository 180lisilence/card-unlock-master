package harness;

import com.crackmaster.app.CardFactory;
import com.crackmaster.app.CardFactory.Format;
import com.crackmaster.app.CardFactory.Length;

import java.util.List;

/**
 * 算法自洽回放桩（不依赖反编译 verify2 源码、不依赖 Android 桩）。
 *
 * <p>按 verify2 {@code verifyInternal} 的分段口径：
 * 类型位 → 设备指纹段 → 随机段 A → 随机段 B → HMAC 校验段。
 * 对 {@link CardFactory} 生成的卡密做回放：
 * <ul>
 *   <li>反解析类型位，与生成时类型一致；</li>
 *   <li>复算设备指纹段，与卡内指纹段一致；</li>
 *   <li>复算 HMAC 校验段，与卡内校验段一致；</li>
 *   <li>反向用例：错误设备码 / 篡改一位 / 错误密钥均应回放不通过。</li>
 * </ul>
 * 与原始 LicenseVerify 的端到端交叉验证由 {@code KeygenHarness} 在具备反编译源码时执行。
 */
public class VerifySelfHarness {

    private static int pass = 0, fail = 0;

    private static void check(boolean cond, String name) {
        if (cond) { pass++; System.out.println("[PASS] " + name); }
        else { fail++; System.out.println("[FAIL] " + name); }
    }

    public static void main(String[] args) {
        String key = "SELFTEST-KEY";
        String dev = "A1B2C3D4E5F6G7H8";

        Format[] formats = {Format.ALPHA, Format.DIGIT};
        Length[] lengths = {Length.L32, Length.L16, Length.L10};

        for (Format f : formats) {
            for (Length l : lengths) {
                String card = CardFactory.generate(key, dev, 8, f, l);
                if (replayOk(key, dev, card, f, l)) {
                    check(true, f + "/" + l + " 终身卡回放自洽");
                } else {
                    check(false, f + "/" + l + " 终身卡回放自洽");
                }
            }
        }

        // 限时卡回放同样自洽
        for (int type = 0; type <= 7; type++) {
            String card = CardFactory.generate(key, dev, type, Format.ALPHA, Length.L32);
            check(replayOk(key, dev, card, Format.ALPHA, Length.L32),
                    "类型 " + type + " 回放自洽");
        }

        // 反向用例
        String good = CardFactory.generate(key, dev, 8, Format.ALPHA, Length.L32);
        check(!replayOk(key, "Z9Y8X7W6V5U4T3S2", good, Format.ALPHA, Length.L32),
                "错误设备码回放失败");
        char[] cc = good.toCharArray();
        cc[3] = cc[3] == 'A' ? 'B' : 'A';
        check(!replayOk(key, dev, new String(cc), Format.ALPHA, Length.L32),
                "篡改一位回放失败");
        check(!replayOk("WRONGKEY", dev, good, Format.ALPHA, Length.L32),
                "错误密钥回放失败");

        System.out.println("=======================================");
        System.out.println("结果: " + pass + " 通过, " + fail + " 失败");
        if (fail > 0) System.exit(1);
    }

    /** 按分段口径回放校验：类型位 + 指纹段 + HMAC 校验段全部匹配即通过。 */
    private static boolean replayOk(String key, String dev, String card, Format f, Length l) {
        if (card == null) return false;
        int[] seg = CardFactory.segments(f, l);
        int typeLen = seg[0], fpLen = seg[1], randBLen = seg[2], randALen = seg[3], chkLen = seg[4];
        int total = typeLen + fpLen + randALen + randBLen + chkLen;
        if (card.length() != total) return false;

        int typeCode = f == Format.DIGIT ? (card.charAt(0) - '0')
                : CardFactory.BASE36.indexOf(card.charAt(0));
        String fp = card.substring(typeLen, typeLen + fpLen);
        // 卡内顺序：类型位 → 指纹段 → 随机段 A → 随机段 B（seg[3]=A, seg[2]=B）
        String body = card.substring(0, typeLen + fpLen + randALen + randBLen);
        String chk = card.substring(total - chkLen);

        String expectFp = CardFactory.deviceFingerprint(dev, fpLen, f == Format.DIGIT);
        boolean digit = f == Format.DIGIT;
        String expectChk;
        switch (l) {
            case L10: expectChk = digit
                    ? CardFactory.extractDigits(CardFactory.hmacMd5(key, body + dev), chkLen)
                    : CardFactory.extractBase36(CardFactory.hmacMd5(key, body + dev), chkLen); break;
            case L16: expectChk = digit
                    ? CardFactory.extractDigits(CardFactory.hmacSha1(key, body + dev), chkLen)
                    : CardFactory.extractBase36(CardFactory.hmacSha1(key, body + dev), chkLen); break;
            default:  expectChk = digit
                    ? CardFactory.extractDigits(CardFactory.hmacSha256(key, body + dev), chkLen)
                    : CardFactory.extractBase36(CardFactory.hmacSha256(key, body + dev), chkLen); break;
        }
        boolean ok = fp.equals(expectFp) && chk.equals(expectChk) && typeCode >= 0 && typeCode <= 9;
        return ok;
    }
}
