package com.crackmaster.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.app.Activity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 二维码编解码封装（zxing core）。
 */
public final class QrKit {

    private QrKit() {}

    /** 识别兜底支持的码制：QR 为主，常见一维码 / 数据矩阵一并兜底。 */
    private static List<BarcodeFormat> FORMATS;
    static {
        FORMATS = new ArrayList<BarcodeFormat>();
        FORMATS.add(BarcodeFormat.QR_CODE);
        FORMATS.add(BarcodeFormat.DATA_MATRIX);
        FORMATS.add(BarcodeFormat.EAN_13);
        FORMATS.add(BarcodeFormat.EAN_8);
        FORMATS.add(BarcodeFormat.UPC_A);
        FORMATS.add(BarcodeFormat.CODE_128);
        FORMATS.add(BarcodeFormat.CODE_39);
    }

    /** 文本 → 二维码 Bitmap（高容错纠错级别 H）。 */
    public static Bitmap encode(String text, int size) throws Exception {
        Map<EncodeHintType, Object> hints = new HashMap<EncodeHintType, Object>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.ERROR_CORRECTION, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.H);
        MultiFormatWriter writer = new MultiFormatWriter();
        BitMatrix matrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size, hints);
        int w = matrix.getWidth();
        int h = matrix.getHeight();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int black = 0xFF1A1A2E;
        int white = 0xFFFFFFFF;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                bmp.setPixel(x, y, matrix.get(x, y) ? black : white);
            }
        }
        return bmp;
    }

    /** Bitmap → 解码文本；识别不到返回 null。 */
    public static String decode(Bitmap bmp) throws Exception {
        if (bmp == null) return null;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
        RGBLuminanceSource source = new RGBLuminanceSource(w, h, pixels);

        Map<DecodeHintType, Object> hints = new HashMap<DecodeHintType, Object>();
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(DecodeHintType.POSSIBLE_FORMATS, FORMATS);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

        Result r = null;
        // 先 HybridBinarizer（结构清晰的码识别率高），失败再 GlobalHistogram（低对比 / 明暗不均兜底）
        try {
            MultiFormatReader reader = new MultiFormatReader();
            r = reader.decode(new BinaryBitmap(new HybridBinarizer(source)), hints);
        } catch (Exception e) {
            try {
                MultiFormatReader reader2 = new MultiFormatReader();
                r = reader2.decode(new BinaryBitmap(new GlobalHistogramBinarizer(source)), hints);
            } catch (Exception ignore) {
                r = null;
            }
        }
        return r == null ? null : r.getText();
    }

    /** 从 content uri 读取位图，采样降尺寸避免 OOM。 */
    public static Bitmap bitmapFromUri(Activity act, Uri uri) {
        InputStream in = null;
        Bitmap bmp = null;
        try {
            in = act.getContentResolver().openInputStream(uri);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            if (in != null) in.close();

            int sample = 1;
            int max = 1000;
            while (o.outWidth / sample > max || o.outHeight / sample > max) sample *= 2;

            in = act.getContentResolver().openInputStream(uri);
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            o2.inPreferredConfig = Bitmap.Config.ARGB_8888;
            bmp = BitmapFactory.decodeStream(in, null, o2);
        } catch (Exception e) {
            bmp = null;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignore) {}
        }
        return bmp;
    }
}
