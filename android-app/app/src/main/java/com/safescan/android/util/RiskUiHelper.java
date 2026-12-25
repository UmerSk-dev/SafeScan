package com.safescan.android.util;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.safescan.android.R;

public final class RiskUiHelper {

    private RiskUiHelper() {
    }

    public static void applyRiskBadge(Context context, TextView badge, String riskStatus) {
        String status = riskStatus != null ? riskStatus : "NOT_ASSESSED";
        String label;
        int textColor;
        int bgColor;
        switch (status) {
            case "SAFE":
                label = "● SAFE";
                textColor = ContextCompat.getColor(context, R.color.status_safe);
                bgColor = ContextCompat.getColor(context, R.color.status_safe_bg);
                break;
            case "SUSPICIOUS":
            case "CAUTION":
                label = "● CAUTION";
                textColor = ContextCompat.getColor(context, R.color.status_warning);
                bgColor = ContextCompat.getColor(context, R.color.status_warning_bg);
                break;
            case "DANGEROUS":
            case "BLOCKED":
                label = "● BLOCKED";
                textColor = ContextCompat.getColor(context, R.color.status_danger);
                bgColor = ContextCompat.getColor(context, R.color.status_danger_bg);
                break;
            default:
                label = "● " + status.replace('_', ' ');
                textColor = ContextCompat.getColor(context, R.color.status_neutral);
                bgColor = ContextCompat.getColor(context, R.color.status_neutral_bg);
                break;
        }
        badge.setText(label);
        badge.setTextColor(textColor);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(bgColor);
        pill.setCornerRadius(999f);
        pill.setStroke((int) context.getResources().getDisplayMetrics().density, textColor & 0x55FFFFFF | 0x44000000);
        badge.setBackground(pill);
    }
}
