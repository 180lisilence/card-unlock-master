package com.crackmaster.app;

import android.app.Activity;
import android.content.Intent;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import java.util.HashMap;
import java.util.Map;

/**
 * 相机扫码（Camera1）。识别到二维码即把文本回传 MainActivity。
 */
public class QrScanActivity extends Activity implements SurfaceHolder.Callback,
        Camera.PreviewCallback {

    public static final String EXTRA_TEXT = "text";
    private Camera camera;
    private SurfaceView surface;
    private MultiFormatReader reader;
    private boolean scanning = true;
    private int previewW, previewH;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        reader = new MultiFormatReader();
        Map<DecodeHintType, Object> hints = new HashMap<DecodeHintType, Object>();
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        reader.setHints(hints);

        FrameLayout root = new FrameLayout(this);
        surface = new SurfaceView(this);
        root.addView(surface, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        TextView tip = new TextView(this);
        tip.setText("将二维码对准取景框，自动识别");
        tip.setTextColor(0xFFFFFFFF);
        tip.setPadding(36, 36, 36, 36);
        root.addView(tip, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);

        surface.getHolder().addCallback(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder h) {
        try {
            camera = Camera.open(0);
            Camera.Parameters p = camera.getParameters();
            Camera.Size size = pickBestSize(p);
            if (size != null) {
                p.setPreviewSize(size.width, size.height);
                previewW = size.width;
                previewH = size.height;
            }
            camera.setParameters(p);
            camera.setPreviewDisplay(h);
            camera.setDisplayOrientation(90);
            camera.setPreviewCallback(this);
            camera.startPreview();
        } catch (Exception e) {
            finishWith(null);
        }
    }

    private Camera.Size pickBestSize(Camera.Parameters p) {
        if (p.getSupportedPreviewSizes() == null) return null;
        Camera.Size best = null;
        int bestArea = 0;
        for (Camera.Size s : p.getSupportedPreviewSizes()) {
            int area = s.width * s.height;
            if (area > bestArea && area <= 1280 * 720) { best = s; bestArea = area; }
        }
        return best == null ? p.getSupportedPreviewSizes().get(0) : best;
    }

    @Override
    public void surfaceChanged(SurfaceHolder h, int f, int w, int hgt) {}

    @Override
    public void surfaceDestroyed(SurfaceHolder h) {
        releaseCamera();
    }

    @Override
    public void onPreviewFrame(byte[] data, Camera cam) {
        if (!scanning || data == null || previewW == 0) return;
        try {
            PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(
                    data, previewW, previewH, 0, 0, previewW, previewH, false);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result r = reader.decode(bitmap);
            if (r != null && r.getText() != null && r.getText().length() > 0) {
                finishWith(r.getText());
            }
        } catch (Exception ignore) {
            // 单帧识别失败，继续下一帧
        } finally {
            reader.reset();
        }
    }

    private void releaseCamera() {
        scanning = false;
        if (camera != null) {
            try { camera.setPreviewCallback(null); camera.stopPreview(); camera.release(); }
            catch (Exception ignore) {}
            camera = null;
        }
    }

    private void finishWith(String text) {
        releaseCamera();
        Intent i = new Intent();
        i.putExtra(EXTRA_TEXT, text == null ? "" : text);
        setResult(text == null ? RESULT_CANCELED : RESULT_OK, i);
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        releaseCamera();
    }
}
