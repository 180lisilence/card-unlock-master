package com.crackmaster.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 二维码编解码封装（zxing core）。
 */
public final class QrKit {

    private QrKit() {}

    /** 识别兜底支持的码制：QR 为主，常见一维码 / 数据矩阵一并兜底。 */
    private static final List<BarcodeFormat> FORMATS;
    static {
        List<BarcodeFormat> f = new ArrayList<BarcodeFormat>();
        f.add(BarcodeFormat.QR_CODE);
        f.add(BarcodeFormat.DATA_MATRIX);
        f.add(BarcodeFormat.EAN_13);
        f.add(BarcodeFormat.EAN_8);
        f.add(BarcodeFormat.UPC_A);
        f.add(BarcodeFormat.CODE_128);
        f.add(BarcodeFormat.CODE_39);
        FORMATS = Collections.unmodifiableList(f);
    }

    /** 文本 → 二维码 Bitmap（高容错纠错 H，默认配色）。 */
    public static Bitmap encode(String text, int size) throws Exception {
        return encode(text, size, 0xFF1A1A2E, 0xFFFFFFFF, null);
    }

    /**
     * 文本 → 二维码 Bitmap。
     * @param fg   前景色 ARGB
     * @param bg   背景色 ARGB
     * @param logo 居中叠加的小图（可空）
     */
    public static Bitmap encode(String text, int size, int fg, int bg, Bitmap logo) throws Exception {
        Map<EncodeHintType, Object> hints = new HashMap<EncodeHintType, Object>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.ERROR_CORRECTION, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.H);
        MultiFormatWriter writer = new MultiFormatWriter();
        BitMatrix matrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size, hints);
        int w = matrix.getWidth();
        int h = matrix.getHeight();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                px[row + x] = matrix.get(x, y) ? fg : bg;
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
        if (logo != null) {
            // 在 w/5 × h/5 的框内等比缩放，保持 Logo 宽高比
            int maxLw = Math.max(1, w / 5);
            int maxLh = Math.max(1, h / 5);
            int lw, lh;
            int lwRaw = logo.getWidth();
            int lhRaw = logo.getHeight();
            if (lwRaw <= 0 || lhRaw <= 0) {
                lw = maxLw;
                lh = maxLh;
            } else {
                double ratio = Math.min((double) maxLw / lwRaw, (double) maxLh / lhRaw);
                lw = Math.max(1, (int) Math.round(lwRaw * ratio));
                lh = Math.max(1, (int) Math.round(lhRaw * ratio));
            }
            Bitmap scaled = Bitmap.createScaledBitmap(logo, lw, lh, true);
            Canvas cv = new Canvas(bmp);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.WHITE);
            int lx = (w - lw) / 2;
            int ly = (h - lh) / 2;
            // 白色衬底，避免 Logo 压在码点上降低识别率
            cv.drawRect(new Rect(lx - 4, ly - 4, lx + lw + 4, ly + lh + 4), p);
            cv.drawBitmap(scaled, lx, ly, null);
        }
        return bmp;
    }

    /** 批量生成：逐条出码，失败条目跳过（null 占位）。 */
    public static List<Bitmap> encodeBatch(List<String> texts, int size) {
        List<Bitmap> out = new ArrayList<Bitmap>();
        for (String t : texts) {
            try {
                out.add(encode(t, size));
            } catch (Exception e) {
                out.add(null);
            }
        }
        return out;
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
