package com.safescan.android.ui.scan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.safescan.android.R;
import com.safescan.android.util.UiMotion;

/**
 * Purely visual viewfinder overlay for the QR scanner.
 * Renders a 65% dark scrim outside a 20dp rounded frame, pulsing corner brackets,
 * and a 2000ms vertical laser sweep gradient.
 */
public class ScannerOverlayView extends View {

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint laserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frameRect = new RectF();

    private float laserProgress = 0f;
    private float bracketScale = 1f;
    private ValueAnimator laserAnimator;
    private ValueAnimator bracketAnimator;

    public ScannerOverlayView(Context context) {
        super(context);
        init(context);
    }

    public ScannerOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ScannerOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setLayerType(LAYER_TYPE_HARDWARE, null);
        float density = context.getResources().getDisplayMetrics().density;

        scrimPaint.setColor(ContextCompat.getColor(context, R.color.scrim_dark));
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        bracketPaint.setStyle(Paint.Style.STROKE);
        bracketPaint.setStrokeWidth(3f * density);
        bracketPaint.setStrokeCap(Paint.Cap.ROUND);
        bracketPaint.setStrokeJoin(Paint.Join.ROUND);
        bracketPaint.setColor(ContextCompat.getColor(context, R.color.accent_secondary));

        laserPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (UiMotion.isReducedMotion(getContext())) return;

        laserAnimator = ValueAnimator.ofFloat(0f, 1f);
        laserAnimator.setDuration(2000);
        laserAnimator.setRepeatMode(ValueAnimator.REVERSE);
        laserAnimator.setRepeatCount(ValueAnimator.INFINITE);
        laserAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        laserAnimator.addUpdateListener(anim -> {
            laserProgress = (float) anim.getAnimatedValue();
            invalidate();
        });
        laserAnimator.start();

        bracketAnimator = ValueAnimator.ofFloat(1.0f, 1.04f);
        bracketAnimator.setDuration(1100);
        bracketAnimator.setRepeatMode(ValueAnimator.REVERSE);
        bracketAnimator.setRepeatCount(ValueAnimator.INFINITE);
        bracketAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        bracketAnimator.addUpdateListener(anim -> bracketScale = (float) anim.getAnimatedValue());
        bracketAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (laserAnimator != null) laserAnimator.cancel();
        if (bracketAnimator != null) bracketAnimator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float density = getResources().getDisplayMetrics().density;
        float frameSize = Math.min(w, h) * 0.68f;
        float left = (w - frameSize) / 2f;
        float top = (h - frameSize) / 2f - 24f * density;
        float right = left + frameSize;
        float bottom = top + frameSize;
        float cornerRadius = 20f * density;

        frameRect.set(left, top, right, bottom);

        // 65% scrim + clear rounded cutout
        canvas.drawRect(0, 0, w, h, scrimPaint);
        canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, clearPaint);

        // Animated laser sweep inside frame
        float laserY = top + (frameSize * (0.08f + 0.84f * laserProgress));
        int accent = ContextCompat.getColor(getContext(), R.color.accent_primary);
        int accentBright = ContextCompat.getColor(getContext(), R.color.accent_secondary);
        laserPaint.setShader(new LinearGradient(
                left + 12f * density, laserY, right - 12f * density, laserY,
                new int[]{0x006C5CE7, accent, accentBright, accent, 0x006C5CE7},
                null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(left + 12f * density, laserY - 1.5f * density,
                right - 12f * density, laserY + 1.5f * density,
                2f * density, 2f * density, laserPaint);

        // Pulsing corner brackets
        canvas.save();
        canvas.scale(bracketScale, bracketScale, frameRect.centerX(), frameRect.centerY());
        float bLen = 28f * density;
        // Top-left
        canvas.drawLine(left, top + bLen, left, top + cornerRadius, bracketPaint);
        canvas.drawArc(left, top, left + 2 * cornerRadius, top + 2 * cornerRadius, 180, 90, false, bracketPaint);
        canvas.drawLine(left + cornerRadius, top, left + bLen, top, bracketPaint);
        // Top-right
        canvas.drawLine(right - bLen, top, right - cornerRadius, top, bracketPaint);
        canvas.drawArc(right - 2 * cornerRadius, top, right, top + 2 * cornerRadius, 270, 90, false, bracketPaint);
        canvas.drawLine(right, top + cornerRadius, right, top + bLen, bracketPaint);
        // Bottom-right
        canvas.drawLine(right, bottom - bLen, right, bottom - cornerRadius, bracketPaint);
        canvas.drawArc(right - 2 * cornerRadius, bottom - 2 * cornerRadius, right, bottom, 0, 90, false, bracketPaint);
        canvas.drawLine(right - cornerRadius, bottom, right - bLen, bottom, bracketPaint);
        // Bottom-left
        canvas.drawLine(left + bLen, bottom, left + cornerRadius, bottom, bracketPaint);
        canvas.drawArc(left, bottom - 2 * cornerRadius, left + 2 * cornerRadius, bottom, 90, 90, false, bracketPaint);
        canvas.drawLine(left, bottom - cornerRadius, left, bottom - bLen, bracketPaint);
        canvas.restore();
    }
}
