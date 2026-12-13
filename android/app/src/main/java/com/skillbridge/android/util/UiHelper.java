package com.skillbridge.android.util;

import android.content.Context;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.skillbridge.android.R;

/**
 * Consistent dialogs, status badge styling, and user feedback utilities.
 */
public final class UiHelper {

    private UiHelper() {
    }

    public static void showToast(Context context, String msg) {
        if (context != null && msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
        }
    }

    public static void showConfirmDialog(
            Context context,
            String title,
            String message,
            String positiveLabel,
            Runnable onConfirm
    ) {
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positiveLabel, (d, which) -> onConfirm.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static void styleStatusBadge(TextView badgeView, String status) {
        Context ctx = badgeView.getContext();
        String upper = status != null ? status.toUpperCase() : "";
        badgeView.setText(upper);

        switch (upper) {
            case "ACCEPTED":
            case "COMPLETED":
            case "EARN":
            case "STARTER_BONUS":
                badgeView.setBackgroundResource(R.drawable.bg_pill_green);
                badgeView.setTextColor(ContextCompat.getColor(ctx, R.color.sb_success));
                break;
            case "PENDING":
            case "SCHEDULED":
                badgeView.setBackgroundResource(R.drawable.bg_pill_amber);
                badgeView.setTextColor(ContextCompat.getColor(ctx, R.color.sb_warning));
                break;
            case "REJECTED":
            case "CANCELLED":
            case "SPEND":
                badgeView.setBackgroundResource(R.drawable.bg_pill_red);
                badgeView.setTextColor(ContextCompat.getColor(ctx, R.color.sb_error));
                break;
            default:
                badgeView.setBackgroundResource(R.drawable.bg_chip_blue);
                badgeView.setTextColor(ContextCompat.getColor(ctx, R.color.sb_primary_dark));
                break;
        }
    }
}
