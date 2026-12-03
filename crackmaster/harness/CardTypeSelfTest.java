package harness;

import com.crackmaster.app.CardFactory;
import com.crackmaster.app.CardFactory.Format;
import com.crackmaster.app.CardFactory.Length;

import java.util.List;

/**
 * 纯 JVM 自测（不依赖 Android 桩）：
 * 校验各卡类型生成的卡密长度与分段表一致、类型位可正确解码、时长映射与 verify2 CardType 对齐。
 * 交叉验证（生成的卡能否被原始 LicenseVerify 接受）由 KeygenHarness 在具备反编译源码时执行。
 */
public class CardTypeSelfTest {

    private static int pass = 0, fail = 0;

    private static void check(boolean cond, String name) {
        if (cond) { pass++; System.out.println("[PASS] " + name); }
        else { fail++; System.out.println("[FAIL] " + name); }
    }

    public static void main(String[] args) {
        String key = "SELFTEST-KEY";
        String dev = "A1B2C3D4E5F6G7H8";

        int[] codes = {0, 1, 2, 3, 4, 5, 6, 7, 8};
        long[] durations = {
            60000, 3600000, 86400000, 604800000,
            2592000000L, 7776000000L, 15552000000L, 31536000000L, -1
        };

        Format[] formats = {Format.ALPHA, Format.DIGIT};
        Length[] lengths = {Length.L32, Length.L16, Length.L10};

        for (int ti = 0; ti < codes.length; ti++) {
            int code = codes[ti];
            long expectDur = durations[ti];
            check(CardFactory.durationMillis(code) == expectDur,
                    "类型 " + code + " 时长映射 = " + expectDur + " (实际 " + CardFactory.durationMillis(code) + ")");
            check(CardFactory.TYPE_LIFETIME == 8 && CardFactory.isLifetime(8), "终身卡判定");
            check(!"终身卡".equals(CardFactory.typeName(code)) || code == 8,
                    "类型 " + code + " 名称=" + CardFactory.typeName(code));

            for (Format f : formats) {
                for (Length l : lengths) {
                    String card = CardFactory.generate(key, dev, code, f, l);
                    int[] seg = CardFactory.segments(f, l);
                    int expectLen = seg[0] + seg[1] + seg[2] + seg[3] + seg[4];
                    check(card.length() == expectLen,
                            "类型 " + code + " " + f + "/" + l + " 长度=" + card.length() + " (期望 " + expectLen + ")");
                    // 类型位解码：纯数字取字符数值，字母+数字取 base36
                    char first = card.charAt(0);
                    int decoded = f == Format.DIGIT ? (first - '0')
                            : CardFactory.BASE36.indexOf(first);
                    check(decoded == code,
                            "类型位解码正确 code=" + code + " decoded=" + decoded);
                }
            }
        }

        // 批量生成去重与数量
        List<String> batch = CardFactory.generateBatch(key, dev, 7, Format.ALPHA, Length.L32, 5);
        check(batch.size() == 5 && batch.stream().distinct().count() == 5, "批量 5 张年卡去重");

        // ---- 边界与异常路径 ----
        check(!CardFactory.isValidDeviceCode(null), "null 设备码判定非法");
        check(!CardFactory.isValidDeviceCode("123456789012345"), "15 位设备码判定非法");
        check(!CardFactory.isValidDeviceCode("12345678901234567"), "17 位设备码判定非法");
        check(!CardFactory.isValidDeviceCode("A1B2 C3D4E5F6G7H8"), "含空格设备码判定非法");
        check(CardFactory.isValidDeviceCode(dev), "合法 16 位设备码通过");

        // 空密钥应抛异常
        check(throwsIllegalArg(() -> CardFactory.generate("", dev, 8, Format.ALPHA, Length.L32)),
                "空密钥抛 IllegalArgumentException");
        // 非法设备码应抛异常
        check(throwsIllegalArg(() -> CardFactory.generate(key, "short", 8, Format.ALPHA, Length.L32)),
                "非法设备码抛 IllegalArgumentException");
        // 类型编号越界应抛异常
        check(throwsIllegalArg(() -> CardFactory.typeCharWrap(10, Format.DIGIT)),
                "类型编号 10 越界抛异常");
        check(throwsIllegalArg(() -> CardFactory.typeCharWrap(-1, Format.DIGIT)),
                "类型编号 -1 越界抛异常");

        // 纯数字格式：类型位与随机段均为数字，不含字母
        String digitCard = CardFactory.generate(key, dev, 3, Format.DIGIT, Length.L16);
        boolean digitOnly = true;
        for (char c : digitCard.toCharArray()) if (c < '0' || c > '9') { digitOnly = false; break; }
        check(digitOnly, "纯数字格式卡密全数字");

        // 字母+数字格式：base36 可解码出类型位
        String alphaCard = CardFactory.generate(key, dev, 8, Format.ALPHA, Length.L10);
        check(CardFactory.BASE36.indexOf(alphaCard.charAt(0)) == 8, "字母格式类型位 base36 解码=8");

        System.out.println("=======================================");
        System.out.println("结果: " + pass + " 通过, " + fail + " 失败");
        if (fail > 0) System.exit(1);
    }

    private static boolean throwsIllegalArg(Runnable r) {
        try { r.run(); return false; }
        catch (IllegalArgumentException e) { return true; }
        catch (Exception e) { return false; }
    }
}
