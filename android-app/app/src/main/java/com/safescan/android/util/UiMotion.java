package com.safescan.android.util;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/**
 * Purely visual animation, inset, and Light/Dark appearance helpers.
 * Contains zero business logic, networking, or state management.
 */
public final class UiMotion {

    private static final String UI_PREFS = "safescan_ui_prefs";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private UiMotion() {
    }

    public static void applySavedTheme(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        int mode = prefs.getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_YES);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void toggleTheme(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        int current = AppCompatDelegate.getDefaultNightMode();
        int next = (current == AppCompatDelegate.MODE_NIGHT_YES)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        prefs.edit().putInt(KEY_NIGHT_MODE, next).apply();
        AppCompatDelegate.setDefaultNightMode(next);
    }

    public static void applyEdgeToEdge(Activity activity, View rootView) {
        if (activity == null || rootView == null) return;
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        final int initialLeft = rootView.getPaddingLeft();
        final int initialTop = rootView.getPaddingTop();
        final int initialRight = rootView.getPaddingRight();
        final int initialBottom = rootView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    initialLeft + bars.left,
                    initialTop + bars.top,
                    initialRight + bars.right,
                    initialBottom + bars.bottom
            );
            return windowInsets;
        });
    }

    public static void animateCounter(TextView targetView, long targetValue) {
        if (targetView == null) return;
        if (isReducedMotion(targetView.getContext()) || targetValue <= 0) {
            targetView.setText(String.valueOf(targetValue));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(0, (int) Math.min(targetValue, Integer.MAX_VALUE));
        animator.setDuration(600);
        animator.setInterpolator(new FastOutSlowInInterpolator());
        animator.addUpdateListener(anim -> targetView.setText(String.valueOf(anim.getAnimatedValue())));
        animator.start();
    }

    public static void fadeInSlideUp(View view, long delayMs) {
        if (view == null) return;
        if (isReducedMotion(view.getContext())) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(16f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(280)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void startAmbientPulse(View view) {
        if (view == null || isReducedMotion(view.getContext())) return;
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 0.96f, 1.06f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.96f, 1.06f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 0.55f, 1.0f);
        for (ObjectAnimator anim : new ObjectAnimator[]{scaleX, scaleY, alpha}) {
            anim.setDuration(2200);
            anim.setRepeatMode(ValueAnimator.REVERSE);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new AccelerateDecelerateInterpolator());
            anim.start();
        }
    }

    public static void playVerdictFeedback(View targetView, String riskStatus) {
        if (targetView == null) return;
        if (isReducedMotion(targetView.getContext())) return;
        String status = riskStatus != null ? riskStatus : "NOT_ASSESSED";
        if ("DANGEROUS".equals(status) || "BLOCKED".equals(status)) {
            float dp = targetView.getResources().getDisplayMetrics().density;
            float offset = 6f * dp;
            ObjectAnimator.ofFloat(targetView, View.TRANSLATION_X,
                    0f, -offset, offset, -offset * 0.6f, offset * 0.6f, -offset * 0.25f, 0f)
                    .setDuration(360)
                    .start();
            targetView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } else if ("SAFE".equals(status)) {
            targetView.setScaleX(0.92f);
            targetView.setScaleY(0.92f);
            targetView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(350)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .start();
            targetView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    public static boolean isReducedMotion(Context context) {
        if (context == null) return false;
        try {
            float scale = Settings.Global.getFloat(
                    context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f);
            return scale == 0f;
        } catch (Exception ignored) {
            return false;
        }
    }
}
