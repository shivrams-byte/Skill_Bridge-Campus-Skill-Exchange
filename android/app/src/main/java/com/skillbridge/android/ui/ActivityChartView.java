package com.skillbridge.android.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Custom Canvas bar chart rendering teaching/learning minutes across categories on the Skill Passport screen.
 */
public class ActivityChartView extends View {
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint altBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final Map<String, Integer> data = new LinkedHashMap<>();

    public ActivityChartView(Context context) {
        super(context);
        init();
    }

    public ActivityChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint.setColor(0xFF1565C0);
        altBarPaint.setColor(0xFF00897B);
        textPaint.setColor(0xFF475569);
        textPaint.setTextSize(24f);
        textPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(0xFF0F172A);
        valuePaint.setTextSize(28f);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);

        axisPaint.setColor(0xFFCBD5E1);
        axisPaint.setStrokeWidth(3f);
    }

    public void setChartData(int teachingMinutes, int learningMinutes, Map<String, Integer> categoryMinutes) {
        data.clear();
        data.put("Teaching", Math.max(0, teachingMinutes));
        data.put("Learning", Math.max(0, learningMinutes));
        if (categoryMinutes != null) {
            int added = 0;
            for (Map.Entry<String, Integer> entry : categoryMinutes.entrySet()) {
                if (added >= 3) {
                    break;
                }
                String raw = entry.getKey();
                String label = "Programming".equalsIgnoreCase(raw) ? "Coding"
                        : "Web Development".equalsIgnoreCase(raw) ? "Web Dev"
                        : raw.length() > 10 ? raw.substring(0, 10) : raw;
                data.put(label, Math.max(0, entry.getValue()));
                added++;
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) {
            canvas.drawText("No completed activity yet", getWidth() / 2f, getHeight() / 2f, textPaint);
            return;
        }

        int width = getWidth() - getPaddingLeft() - getPaddingRight();
        int height = getHeight() - getPaddingTop() - getPaddingBottom();
        float bottomY = getPaddingTop() + height - 48f;
        float topY = getPaddingTop() + 42f;
        float maxBarHeight = Math.max(40f, bottomY - topY);

        canvas.drawLine(getPaddingLeft(), bottomY, getPaddingLeft() + width, bottomY, axisPaint);

        int maxVal = 1;
        for (int v : data.values()) {
            if (v > maxVal) {
                maxVal = v;
            }
        }

        int count = data.size();
        float slotWidth = width / (float) count;
        float barWidth = Math.min(96f, slotWidth * 0.55f);

        int index = 0;
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            float centerX = getPaddingLeft() + slotWidth * (index + 0.5f);
            float ratio = entry.getValue() / (float) maxVal;
            float barH = Math.max(8f, ratio * maxBarHeight);
            barRect.set(
                    centerX - barWidth / 2f,
                    bottomY - barH,
                    centerX + barWidth / 2f,
                    bottomY
            );
            canvas.drawRoundRect(barRect, 12f, 12f, (index % 2 == 0) ? barPaint : altBarPaint);
            canvas.drawText(entry.getValue() + "m", centerX, bottomY - barH - 12f, valuePaint);
            canvas.drawText(entry.getKey(), centerX, bottomY + 32f, textPaint);
            index++;
        }
    }
}
