package app.trackfit.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import app.trackfit.app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

final class BirthDatePickerDialog {
    private static final Locale RU = new Locale("ru");
    private static final DateTimeFormatter HEADER_DATE = DateTimeFormatter.ofPattern("EE, d MMM", RU);
    private static final int MIN_YEAR = 1900;

    private BirthDatePickerDialog() {}

    static void show(Context context, LocalDate initial, LocalDate maxDate, Consumer<LocalDate> onSelected) {
        String[] monthsNominative = context.getResources().getStringArray(R.array.picker_months);
        String[] weekdaysShort = context.getResources().getStringArray(R.array.picker_weekdays);
        LocalDate[] selected = {initial.isAfter(maxDate) ? maxDate : initial};
        YearMonth[] displayed = {YearMonth.from(selected[0])};
        YearMonth maxMonth = YearMonth.from(maxDate);
        boolean[] yearMode = {false};

        LinearLayout root = Ui.column(context);

        LinearLayout header = Ui.column(context);
        header.setBackground(Ui.headerWavesBackground(context, R.color.ui_mint, R.color.ui_switch_track_on, 24));
        Ui.pad(header, 20, 16);
        TextView yearHeader = Ui.text(context, Integer.toString(selected[0].getYear()), 17, R.color.ui_text, true);
        Ui.block(header, yearHeader, 2);
        TextView dateHeader = Ui.text(context, formatHeaderDate(selected[0]), 26, R.color.ui_text, true);
        Ui.block(header, dateHeader, 0);
        Ui.block(root, header, 8);

        LinearLayout navRow = Ui.row(context);
        Ui.pad(navRow, 12, 4);
        ImageButton prevBtn = arrowButton(context, R.string.picker_previous_month, true);
        ImageButton nextBtn = arrowButton(context, R.string.picker_next_month, false);

        LinearLayout monthSelector = Ui.row(context);
        monthSelector.setGravity(Gravity.CENTER);
        monthSelector.setMinimumHeight(Ui.dp(context, 40));
        Ui.pad(monthSelector, 10, 4);
        TextView monthLabel = Ui.text(context, "", 17, R.color.ui_text, true);
        monthSelector.addView(monthLabel);
        ImageView dropIcon = Ui.icon(context, R.drawable.ic_ui_dropdown, R.color.ui_text, 18);
        var dropParams = new LinearLayout.LayoutParams(Ui.dp(context, 18), Ui.dp(context, 18));
        dropParams.setMarginStart(Ui.dp(context, 4));
        monthSelector.addView(dropIcon, dropParams);
        monthSelector.setContentDescription(context.getString(R.string.picker_choose_year));

        navRow.addView(prevBtn);
        var monthSelectorParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        navRow.addView(monthSelector, monthSelectorParams);
        navRow.addView(nextBtn);
        Ui.block(root, navRow, 4);

        Runnable[] onSwipeNext = {null};
        Runnable[] onSwipePrev = {null};
        int touchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();
        LinearLayout calendarBox = new LinearLayout(context) {
            private float downX;
            private float downY;
            private boolean swiping;

            @Override
            public boolean onInterceptTouchEvent(android.view.MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN -> {
                        downX = ev.getX();
                        downY = ev.getY();
                        swiping = false;
                    }
                    case android.view.MotionEvent.ACTION_MOVE -> {
                        float dx = ev.getX() - downX;
                        float dy = ev.getY() - downY;
                        if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                            swiping = true;
                            return true;
                        }
                    }
                }
                return super.onInterceptTouchEvent(ev);
            }

            @Override
            public boolean onTouchEvent(android.view.MotionEvent ev) {
                if (ev.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                    float dx = ev.getX() - downX;
                    if (Math.abs(dx) > touchSlop) {
                        if (dx < 0 && onSwipeNext[0] != null) onSwipeNext[0].run();
                        else if (dx > 0 && onSwipePrev[0] != null) onSwipePrev[0].run();
                        return true;
                    }
                }
                return swiping || super.onTouchEvent(ev);
            }
        };
        calendarBox.setOrientation(LinearLayout.VERTICAL);
        Ui.pad(calendarBox, 14, 0);

        LinearLayout weekdaysRow = Ui.row(context);
        for (String day : weekdaysShort) {
            TextView tv = Ui.text(context, day, 14, R.color.ui_muted, true);
            tv.setGravity(Gravity.CENTER);
            weekdaysRow.addView(tv, new LinearLayout.LayoutParams(0, Ui.dp(context, 32), 1f));
        }
        Ui.block(calendarBox, weekdaysRow, 4);

        GridLayout daysGrid = new GridLayout(context);
        daysGrid.setColumnCount(7);
        daysGrid.setRowCount(6);
        TextView[] dayCells = new TextView[42];
        int cellHeight = Ui.dp(context, 40);
        for (int i = 0; i < 42; i++) {
            TextView cell = new TextView(context);
            cell.setGravity(Gravity.CENTER);
            cell.setIncludeFontPadding(false);
            cell.setTextSize(15);
            var params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = cellHeight;
            params.columnSpec = GridLayout.spec(i % 7, 1f);
            params.rowSpec = GridLayout.spec(i / 7);
            daysGrid.addView(cell, params);
            dayCells[i] = cell;
        }
        Ui.block(calendarBox, daysGrid, 8);

        ScrollView yearScroll = new ScrollView(context);
        LinearLayout yearList = Ui.column(context);
        Ui.pad(yearList, 24, 8);
        yearScroll.addView(yearList, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        yearScroll.setVisibility(View.GONE);

        int gridTotalHeight = Ui.dp(context, 32) + Ui.dp(context, 4) + cellHeight * 6 + Ui.dp(context, 8);
        android.widget.FrameLayout bodySlot = new android.widget.FrameLayout(context);
        bodySlot.addView(calendarBox, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT, gridTotalHeight));
        bodySlot.addView(yearScroll, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT, gridTotalHeight));
        Ui.block(root, bodySlot, 8);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                .setBackground(Ui.surface(context, R.color.ui_card, 24, R.color.ui_border))
                .setView(root)
                .create();

        LinearLayout actions = Ui.row(context);
        Ui.pad(actions, 16, 12);
        Ui.weight(actions, Ui.outlinedButton(context, R.string.cancel, 0,
                R.color.ui_mint, R.color.ui_green, R.color.ui_green, dialog::dismiss), 10);
        Ui.weight(actions, Ui.outlinedButton(context, R.string.ok, 0,
                R.color.ui_green, R.color.ui_card, 0, () -> {
                    dialog.dismiss();
                    onSelected.accept(selected[0]);
                }), 0);
        Ui.block(root, actions, 4);

        Runnable[] refresh = {null};
        refresh[0] = () -> {
            yearHeader.setText(Integer.toString(selected[0].getYear()));
            dateHeader.setText(formatHeaderDate(selected[0]));
            monthLabel.setText(context.getString(R.string.picker_month_year,
                    monthsNominative[displayed[0].getMonthValue() - 1], displayed[0].getYear()));

            boolean canGoNext = displayed[0].isBefore(maxMonth);
            nextBtn.setEnabled(canGoNext && !yearMode[0]);
            nextBtn.setAlpha(canGoNext && !yearMode[0] ? 1f : 0.3f);
            prevBtn.setEnabled(!yearMode[0] && displayed[0].getYear() > MIN_YEAR);
            prevBtn.setAlpha(!yearMode[0] && displayed[0].getYear() > MIN_YEAR ? 1f : 0.3f);
            dropIcon.setRotation(yearMode[0] ? 180f : 0f);

            calendarBox.setVisibility(yearMode[0] ? View.GONE : View.VISIBLE);
            yearScroll.setVisibility(yearMode[0] ? View.VISIBLE : View.GONE);

            if (yearMode[0]) {
                yearList.removeAllViews();
                int maxYear = maxDate.getYear();
                TextView activeYearView = null;
                for (int y = MIN_YEAR; y <= maxYear; y++) {
                    int yearVal = y;
                    boolean isCurrent = yearVal == displayed[0].getYear();
                    TextView yv = new TextView(context);
                    yv.setText(Integer.toString(yearVal));
                    yv.setGravity(Gravity.CENTER);
                    yv.setIncludeFontPadding(false);
                    yv.setTextSize(19);
                    yv.setTypeface(Typeface.DEFAULT, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
                    yv.setTextColor(Ui.color(context, isCurrent ? R.color.ui_green : R.color.ui_text));
                    if (isCurrent) {
                        yv.setBackground(Ui.surface(context, R.color.ui_mint, 22, 0));
                        activeYearView = yv;
                    } else {
                        yv.setBackground(null);
                    }
                    yv.setOnClickListener(v -> {
                        YearMonth target = YearMonth.of(yearVal, displayed[0].getMonth());
                        if (target.isAfter(maxMonth)) target = maxMonth;
                        displayed[0] = target;
                        yearMode[0] = false;
                        refresh[0].run();
                    });
                    var yp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(context, 46));
                    yp.setMargins(Ui.dp(context, 48), Ui.dp(context, 2), Ui.dp(context, 48), Ui.dp(context, 2));
                    yearList.addView(yv, yp);
                }
                if (activeYearView != null) {
                    TextView targetView = activeYearView;
                    yearScroll.post(() -> yearScroll.smoothScrollTo(0, Math.max(0, targetView.getTop() - Ui.dp(context, 80))));
                }
                return;
            }

            LocalDate firstOfMonth = displayed[0].atDay(1);
            int offset = firstOfMonth.getDayOfWeek().getValue() - 1;
            int daysInMonth = displayed[0].lengthOfMonth();
            int circleSize = Ui.dp(context, 36);

            for (int i = 0; i < 42; i++) {
                TextView cell = dayCells[i];
                int dayNum = i - offset + 1;
                if (dayNum < 1 || dayNum > daysInMonth) {
                    cell.setText("");
                    cell.setBackground(null);
                    cell.setOnClickListener(null);
                    cell.setClickable(false);
                } else {
                    LocalDate cellDate = displayed[0].atDay(dayNum);
                    boolean disabled = cellDate.isAfter(maxDate);
                    boolean isSelected = cellDate.equals(selected[0]);
                    cell.setText(Integer.toString(dayNum));
                    cell.setTypeface(Typeface.DEFAULT, isSelected ? Typeface.BOLD : Typeface.NORMAL);
                    if (isSelected) {
                        cell.setTextColor(Ui.color(context, R.color.ui_green));
                        GradientDrawable circle = new GradientDrawable();
                        circle.setShape(GradientDrawable.OVAL);
                        circle.setColor(Ui.color(context, R.color.ui_mint));
                        circle.setSize(circleSize, circleSize);
                        cell.setBackground(new android.graphics.drawable.InsetDrawable(
                                circle, Ui.dp(context, 4), Ui.dp(context, 2), Ui.dp(context, 4), Ui.dp(context, 2)));
                    } else {
                        cell.setBackground(null);
                        cell.setTextColor(Ui.color(context, disabled ? R.color.ui_muted : R.color.ui_text));
                        cell.setAlpha(disabled ? 0.35f : 1f);
                    }
                    if (disabled) {
                        cell.setOnClickListener(null);
                        cell.setClickable(false);
                    } else {
                        cell.setAlpha(1f);
                        cell.setOnClickListener(v -> {
                            selected[0] = cellDate;
                            refresh[0].run();
                        });
                    }
                }
            }
        };

        java.util.function.IntConsumer switchMonth = direction -> {
            if (yearMode[0]) return;
            if (direction < 0 && displayed[0].getYear() <= MIN_YEAR) return;
            if (direction > 0 && !displayed[0].isBefore(maxMonth)) return;
            displayed[0] = direction > 0 ? displayed[0].plusMonths(1) : displayed[0].minusMonths(1);
            float shift = daysGrid.getWidth() > 0 ? daysGrid.getWidth() * 0.25f : Ui.dp(context, 60);
            daysGrid.animate().cancel();
            daysGrid.animate()
                    .translationX(-direction * shift)
                    .alpha(0f)
                    .setDuration(110)
                    .withEndAction(() -> {
                        refresh[0].run();
                        daysGrid.setTranslationX(direction * shift);
                        daysGrid.animate()
                                .translationX(0f)
                                .alpha(1f)
                                .setDuration(150)
                                .start();
                    })
                    .start();
        };

        onSwipePrev[0] = () -> switchMonth.accept(-1);
        onSwipeNext[0] = () -> switchMonth.accept(1);

        prevBtn.setOnClickListener(v -> switchMonth.accept(-1));
        nextBtn.setOnClickListener(v -> switchMonth.accept(1));
        monthSelector.setOnClickListener(v -> {
            yearMode[0] = !yearMode[0];
            refresh[0].run();
        });
        yearHeader.setOnClickListener(v -> {
            yearMode[0] = true;
            refresh[0].run();
        });
        dateHeader.setOnClickListener(v -> {
            if (yearMode[0]) {
                yearMode[0] = false;
                refresh[0].run();
            }
        });

        refresh[0].run();
        Ui.showFormDialog(dialog);
    }

    private static ImageButton arrowButton(Context context, int contentDesc, boolean left) {
        ImageButton btn = new ImageButton(context);
        btn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));
        btn.setImageResource(R.drawable.ic_ui_chevron);
        btn.setImageTintList(ColorStateList.valueOf(Ui.color(context, R.color.ui_green)));
        btn.setBackground(null);
        btn.setContentDescription(context.getString(contentDesc));
        if (left) btn.setRotation(180f);
        return btn;
    }

    private static String formatHeaderDate(LocalDate date) {
        String raw = date.format(HEADER_DATE);
        if (raw.isEmpty()) return raw;
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }
}
