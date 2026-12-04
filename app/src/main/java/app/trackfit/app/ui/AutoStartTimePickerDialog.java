package app.trackfit.app.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import app.trackfit.app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalTime;
import java.util.Locale;
import java.util.function.Consumer;

final class AutoStartTimePickerDialog {
    private AutoStartTimePickerDialog() {}

    static void show(Context context, LocalTime initial, Consumer<LocalTime> onSelected) {
        int[] hour = {initial.getHour()};
        int[] minute = {initial.getMinute()};
        boolean[] selectingMinutes = {false};
        boolean[] manualMode = {false};

        LinearLayout root = Ui.column(context);

        LinearLayout header = Ui.column(context);
        header.setBackground(Ui.headerWavesBackground(context, R.color.ui_mint, R.color.ui_switch_track_on, 24));
        Ui.pad(header, 22, 16);

        LinearLayout clockHeaderRow = Ui.row(context);
        clockHeaderRow.setGravity(Gravity.CENTER);
        TextView headerHour = Ui.text(context, twoDigits(hour[0]), 44, R.color.ui_green, true);
        TextView headerColon = Ui.text(context, ":", 44, R.color.ui_green, true);
        Ui.pad(headerColon, 4, 0);
        TextView headerMinute = Ui.text(context, twoDigits(minute[0]), 44, R.color.ui_text, true);
        clockHeaderRow.addView(headerHour);
        clockHeaderRow.addView(headerColon);
        clockHeaderRow.addView(headerMinute);

        TextView manualHeaderTitle = Ui.text(context, context.getString(R.string.time_picker_title),
                24, R.color.ui_green, true);
        manualHeaderTitle.setVisibility(View.GONE);

        header.addView(clockHeaderRow);
        header.addView(manualHeaderTitle);
        Ui.block(root, header, 12);

        LinearLayout dialContainer = Ui.column(context);
        dialContainer.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(dialContainer, 16, 4);
        ClockDialView dialView = new ClockDialView(context);
        int dialSize = Ui.dp(context, 252);
        dialContainer.addView(dialView, new LinearLayout.LayoutParams(dialSize, dialSize));
        Ui.block(root, dialContainer, 8);

        LinearLayout manualContainer = Ui.column(context);
        Ui.pad(manualContainer, 22, 8);
        manualContainer.setVisibility(View.GONE);
        Ui.block(manualContainer, Ui.text(context, context.getString(R.string.time_picker_enter_time),
                16, R.color.ui_text, false), 16);

        LinearLayout inputsRow = Ui.row(context);
        inputsRow.setGravity(Gravity.CENTER);

        EditText hourInput = manualNumberField(context, R.string.time_picker_hours_label);
        EditText minuteInput = manualNumberField(context, R.string.time_picker_minutes_label);
        TextView errorLabel = Ui.text(context, context.getString(R.string.time_picker_invalid),
                13, R.color.ui_danger_text, false);
        errorLabel.setGravity(Gravity.CENTER_HORIZONTAL);
        errorLabel.setVisibility(View.GONE);

        inputsRow.addView(labeledInputColumn(context, hourInput, R.string.time_picker_hours_short));
        TextView inputColon = Ui.text(context, ":", 30, R.color.ui_text, true);
        inputColon.setGravity(Gravity.CENTER);
        var colonParams = new LinearLayout.LayoutParams(Ui.dp(context, 24), Ui.dp(context, 56));
        colonParams.gravity = Gravity.TOP;
        inputsRow.addView(inputColon, colonParams);
        inputsRow.addView(labeledInputColumn(context, minuteInput, R.string.time_picker_minutes_short));
        Ui.block(manualContainer, inputsRow, 10);
        Ui.block(manualContainer, errorLabel, 8);
        Ui.block(root, manualContainer, 8);

        View divider = new View(context);
        divider.setBackgroundColor(Ui.color(context, R.color.ui_border));
        root.addView(divider, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(context, 1)));

        AlertDialog dialog = new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                .setBackground(Ui.surface(context, R.color.ui_card, 24, R.color.ui_border))
                .setView(root)
                .create();

        LinearLayout footer = Ui.row(context);
        Ui.pad(footer, 16, 12);
        ImageButton modeBtn = new ImageButton(context);
        modeBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 48)));
        modeBtn.setBackground(null);
        modeBtn.setImageTintList(ColorStateList.valueOf(Ui.color(context, R.color.ui_muted)));
        footer.addView(modeBtn);

        View spacer = new View(context);
        footer.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView cancelBtn = Ui.text(context, context.getString(R.string.cancel), 15, R.color.ui_green, true);
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setMinimumHeight(Ui.dp(context, 44));
        Ui.pad(cancelBtn, 16, 8);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        Ui.inline(footer, cancelBtn, 8);

        var okBtn = Ui.outlinedButton(context, R.string.ok, 0, R.color.ui_green, R.color.ui_card, 0, () -> {});
        okBtn.setMinimumWidth(Ui.dp(context, 92));
        footer.addView(okBtn);
        Ui.block(root, footer, 0);

        Runnable syncUi = () -> {
            clockHeaderRow.setVisibility(manualMode[0] ? View.GONE : View.VISIBLE);
            manualHeaderTitle.setVisibility(manualMode[0] ? View.VISIBLE : View.GONE);
            dialContainer.setVisibility(manualMode[0] ? View.GONE : View.VISIBLE);
            manualContainer.setVisibility(manualMode[0] ? View.VISIBLE : View.GONE);

            modeBtn.setImageResource(manualMode[0] ? R.drawable.ic_ui_clock : R.drawable.ic_ui_keyboard);
            modeBtn.setContentDescription(context.getString(
                    manualMode[0] ? R.string.time_picker_switch_to_clock : R.string.time_picker_switch_to_keyboard));

            headerHour.setText(twoDigits(hour[0]));
            headerMinute.setText(twoDigits(minute[0]));
            headerHour.setTextColor(Ui.color(context, selectingMinutes[0] ? R.color.ui_muted : R.color.ui_green));
            headerMinute.setTextColor(Ui.color(context, selectingMinutes[0] ? R.color.ui_green : R.color.ui_muted));
            dialView.setState(hour[0], minute[0], selectingMinutes[0]);
        };

        dialView.setListener(new ClockDialView.Listener() {
            @Override
            public void onValueChanged(int value, boolean isMinute) {
                if (isMinute) {
                    minute[0] = value;
                } else {
                    hour[0] = value;
                }
                headerHour.setText(twoDigits(hour[0]));
                headerMinute.setText(twoDigits(minute[0]));
            }

            @Override
            public void onInteractionFinished(boolean isMinute) {
                if (!isMinute) {
                    selectingMinutes[0] = true;
                    syncUi.run();
                }
            }
        });

        headerHour.setOnClickListener(v -> {
            selectingMinutes[0] = false;
            syncUi.run();
        });
        headerMinute.setOnClickListener(v -> {
            selectingMinutes[0] = true;
            syncUi.run();
        });

        modeBtn.setOnClickListener(v -> {
            if (!manualMode[0]) {
                hourInput.setText(twoDigits(hour[0]));
                minuteInput.setText(twoDigits(minute[0]));
                errorLabel.setVisibility(View.GONE);
                manualMode[0] = true;
                syncUi.run();
            } else {
                Integer parsedHour = parseInRange(hourInput, 23);
                Integer parsedMinute = parseInRange(minuteInput, 59);
                if (parsedHour == null || parsedMinute == null) {
                    errorLabel.setVisibility(View.VISIBLE);
                    return;
                }
                hour[0] = parsedHour;
                minute[0] = parsedMinute;
                errorLabel.setVisibility(View.GONE);
                manualMode[0] = false;
                syncUi.run();
            }
        });

        okBtn.setOnClickListener(v -> {
            if (manualMode[0]) {
                Integer parsedHour = parseInRange(hourInput, 23);
                Integer parsedMinute = parseInRange(minuteInput, 59);
                if (parsedHour == null || parsedMinute == null) {
                    errorLabel.setVisibility(View.VISIBLE);
                    return;
                }
                hour[0] = parsedHour;
                minute[0] = parsedMinute;
            }
            dialog.dismiss();
            onSelected.accept(LocalTime.of(hour[0], minute[0]));
        });

        syncUi.run();
        Ui.showFormDialog(dialog);
    }

    private static EditText manualNumberField(Context context, int contentDescRes) {
        EditText field = new EditText(context);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        field.setGravity(Gravity.CENTER);
        field.setTextSize(32);
        field.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setContentDescription(context.getString(contentDescRes));
        field.setBackground(null);
        field.setBackgroundTintList(null);
        field.setSelectAllOnFocus(true);
        field.setSingleLine(true);
        Ui.pad(field, 4, 4);
        return field;
    }

    private static LinearLayout labeledInputColumn(Context context, EditText field, int unitRes) {
        LinearLayout col = Ui.column(context);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(field, new LinearLayout.LayoutParams(Ui.dp(context, 78), Ui.dp(context, 52)));
        View underline = new View(context);
        underline.setBackgroundColor(Ui.color(context, R.color.ui_green));
        var lineParams = new LinearLayout.LayoutParams(Ui.dp(context, 78), Ui.dp(context, 2));
        lineParams.bottomMargin = Ui.dp(context, 6);
        col.addView(underline, lineParams);
        TextView unit = Ui.text(context, context.getString(unitRes), 14, R.color.ui_muted, false);
        col.addView(unit);
        return col;
    }

    private static Integer parseInRange(EditText input, int max) {
        String raw = input.getText() == null ? "" : input.getText().toString().trim();
        if (raw.isEmpty()) return null;
        try {
            int val = Integer.parseInt(raw);
            return val >= 0 && val <= max ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String twoDigits(int value) {
        return String.format(Locale.US, "%02d", value);
    }

    @SuppressLint("ViewConstructor")
    private static final class ClockDialView extends View {
        interface Listener {
            void onValueChanged(int value, boolean isMinute);
            void onInteractionFinished(boolean isMinute);
        }

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint handPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint selectorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint selectedTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private int hour;
        private int minute;
        private boolean minuteMode;
        private Listener listener;

        ClockDialView(Context context) {
            super(context);
            bgPaint.setColor(0xFFF1F9F4);
            int green = Ui.color(context, R.color.ui_green);
            handPaint.setColor(green);
            handPaint.setStrokeWidth(Ui.dp(context, 2));
            selectorPaint.setColor(green);

            textPaint.setColor(Ui.color(context, R.color.ui_text));
            textPaint.setTextAlign(Paint.Align.CENTER);

            selectedTextPaint.setColor(0xFFFFFFFF);
            selectedTextPaint.setTextAlign(Paint.Align.CENTER);
            selectedTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        }

        void setListener(Listener listener) {
            this.listener = listener;
        }

        void setState(int hour, int minute, boolean minuteMode) {
            this.hour = hour;
            this.minute = minute;
            this.minuteMode = minuteMode;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(cx, cy);
            canvas.drawCircle(cx, cy, radius, bgPaint);

            float outerR = radius * 0.78f;
            float innerR = radius * 0.50f;
            float selectorR = Ui.dp(getContext(), 18);

            int selectedVal = minuteMode ? minute : hour;
            boolean isInner = !minuteMode && (hour == 0 || hour >= 13);
            float activeR = isInner ? innerR : outerR;
            double activeAngle = minuteMode
                    ? Math.toRadians(minute * 6f - 90f)
                    : Math.toRadians((hour % 12) * 30f - 90f);

            float sx = cx + (float) (activeR * Math.cos(activeAngle));
            float sy = cy + (float) (activeR * Math.sin(activeAngle));

            canvas.drawCircle(cx, cy, Ui.dp(getContext(), 4), selectorPaint);
            canvas.drawLine(cx, cy, sx, sy, handPaint);
            canvas.drawCircle(sx, sy, selectorR, selectorPaint);

            if (minuteMode) {
                textPaint.setTextSize(Ui.dp(getContext(), 15));
                selectedTextPaint.setTextSize(Ui.dp(getContext(), 15));
                for (int i = 0; i < 12; i++) {
                    int m = i * 5;
                    double a = Math.toRadians(i * 30f - 90f);
                    float tx = cx + (float) (outerR * Math.cos(a));
                    float ty = cy + (float) (outerR * Math.sin(a));
                    Paint p = (m == selectedVal) ? selectedTextPaint : textPaint;
                    drawCenteredText(canvas, twoDigits(m), tx, ty, p);
                }
                if (selectedVal % 5 != 0) {
                    Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                    dot.setColor(0xFFFFFFFF);
                    canvas.drawCircle(sx, sy, Ui.dp(getContext(), 3), dot);
                }
            } else {
                textPaint.setTextSize(Ui.dp(getContext(), 16));
                selectedTextPaint.setTextSize(Ui.dp(getContext(), 16));
                for (int i = 0; i < 12; i++) {
                    int h = (i == 0) ? 12 : i;
                    double a = Math.toRadians(i * 30f - 90f);
                    float tx = cx + (float) (outerR * Math.cos(a));
                    float ty = cy + (float) (outerR * Math.sin(a));
                    Paint p = (h == selectedVal) ? selectedTextPaint : textPaint;
                    drawCenteredText(canvas, Integer.toString(h), tx, ty, p);
                }
                textPaint.setTextSize(Ui.dp(getContext(), 13));
                selectedTextPaint.setTextSize(Ui.dp(getContext(), 13));
                for (int i = 0; i < 12; i++) {
                    int h = (i == 0) ? 0 : i + 12;
                    double a = Math.toRadians(i * 30f - 90f);
                    float tx = cx + (float) (innerR * Math.cos(a));
                    float ty = cy + (float) (innerR * Math.sin(a));
                    Paint p = (h == selectedVal) ? selectedTextPaint : textPaint;
                    drawCenteredText(canvas, h == 0 ? "00" : Integer.toString(h), tx, ty, p);
                }
            }
        }

        private static void drawCenteredText(Canvas canvas, String text, float x, float y, Paint paint) {
            Paint.FontMetrics fm = paint.getFontMetrics();
            float baseline = y - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(text, x, baseline, paint);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action != MotionEvent.ACTION_DOWN
                    && action != MotionEvent.ACTION_MOVE
                    && action != MotionEvent.ACTION_UP) {
                return super.onTouchEvent(event);
            }
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float dx = event.getX() - cx;
            float dy = event.getY() - cy;
            double deg = Math.toDegrees(Math.atan2(dy, dx)) + 90.0;
            if (deg < 0) deg += 360.0;

            if (minuteMode) {
                int nextMin = ((int) Math.round(deg / 6.0)) % 60;
                if (nextMin != minute) {
                    minute = nextMin;
                    invalidate();
                    if (listener != null) listener.onValueChanged(minute, true);
                }
            } else {
                float dist = (float) Math.hypot(dx, dy);
                float radius = Math.min(cx, cy);
                float threshold = radius * 0.64f;
                int sector = ((int) Math.round(deg / 30.0)) % 12;
                int nextHour = dist < threshold
                        ? (sector == 0 ? 0 : sector + 12)
                        : (sector == 0 ? 12 : sector);
                if (nextHour != hour) {
                    hour = nextHour;
                    invalidate();
                    if (listener != null) listener.onValueChanged(hour, false);
                }
            }
            if (action == MotionEvent.ACTION_UP && listener != null) {
                listener.onInteractionFinished(minuteMode);
            }
            return true;
        }
    }
}
