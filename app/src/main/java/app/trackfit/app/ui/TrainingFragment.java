package app.trackfit.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.Layout;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import app.trackfit.app.MainActivity;
import app.trackfit.app.R;
import app.trackfit.app.databinding.FragmentTrainingBinding;
import app.trackfit.app.presentation.CoachViewModel;
import app.trackfit.app.presentation.TrainingViewModel;
import app.trackfit.app.presentation.TrainingViewModel.CalendarStatus;
import app.trackfit.app.presentation.TrainingViewModel.DayCard;
import app.trackfit.app.presentation.TrainingViewModel.ExerciseType;
import app.trackfit.app.presentation.TrainingViewModel.DraftState;
import app.trackfit.app.presentation.TrainingViewModel.FieldState;
import app.trackfit.app.presentation.TrainingViewModel.HomeState;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class TrainingFragment extends Fragment implements UnsavedChangesGuard {
    private static final String PAGE = "page";
    private static final String DAY_INDEX = "dayIndex";
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tickCountdown;
    private TrainingViewModel model;
    private ProgramIcons programIcons;
    private CoachViewModel coach;
    private CalendarAnchor calendarAnchor;
    private int calendarScroll = -1;
    private FragmentTrainingBinding binding;
    private String page;
    private TextView remaining;
    private Instant deadline;
    private AlertDialog reportDialog;
    private java.util.UUID reportId;
    private EditText nameField;
    private EditText minutesField;
    private LocalTime autoStart;

    public TrainingFragment() {
        super(R.layout.fragment_training);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedState) {
        binding = FragmentTrainingBinding.bind(view);
        page = requireArguments().getString(PAGE);
        programIcons = new ProgramIcons(requireContext());
        model = new ViewModelProvider(requireActivity()).get(TrainingViewModel.class);
        if ("home".equals(page)) {
            coach = new ViewModelProvider(requireActivity()).get(CoachViewModel.class);
            coach.state().observe(getViewLifecycleOwner(), this::renderCoach);
        }
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(isEditor()) {
                    @Override public void handleOnBackPressed() { discardAndBack(); }
                });
        model.changes().observe(getViewLifecycleOwner(), ignored -> {
            if (!isEditor()) render();
        });
        render();
    }

    private boolean isEditor() { return "program_editor".equals(page) || "day_editor".equals(page); }

    @Override
    public void onResume() {
        super.onResume();
        if (coach != null) coach.homeVisible(true);
        model.refresh();
        if (!isEditor()) render();
    }

    @Override
    public void onPause() {
        if ("program_editor".equals(page) && nameField != null) saveName();
        if (coach != null) coach.homeVisible(false);
        timer.removeCallbacks(tick);
        detachReport();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        nameField = null;
        minutesField = null;
        remaining = null;
        super.onDestroyView();
    }

    private void render() {
        if (binding == null) return;
        timer.removeCallbacks(tick);
        remaining = null;
        deadline = null;
        binding.trainingContent.removeAllViews();
        binding.screenFooter.removeAllViews();
        binding.screenFooter.setVisibility(View.GONE);
        if (!"home".equals(page)) {
            binding.floatingOverlay.setVisibility(View.GONE);
        }
        switch (Objects.requireNonNull(page)) {
            case "home" -> showHome();
            case "programs" -> showPrograms();
            case "program_editor" -> showProgramEditor();
            case "day_editor" -> showDayEditor();
            case "workout" -> showWorkout();
            default -> throw new IllegalArgumentException("Unknown training page");
        }
        tickCountdown();
    }

    private void showHome() {
        HomeState home = model.home();
        LinearLayout panel = binding.trainingContent;
        boolean noProgram = home.mode() == TrainingViewModel.Mode.NO_PROGRAM;
        if (noProgram) {
            Ui.brand(panel, getString(R.string.tab_home),
                    () -> navigateFrom(R.id.home_screen, R.id.home_settings_screen));
            LinearLayout empty = Ui.column(requireContext());
            Ui.paper(empty, R.color.ui_card, 18, R.color.ui_border);
            Ui.pad(empty, 16, 16);
            LinearLayout titleRow = Ui.row(requireContext());
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.ImageView catBadge = new android.widget.ImageView(requireContext());
            catBadge.setImageResource(R.drawable.ic_cat_empty_state);
            catBadge.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            catBadge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            int initialBadge = dp(44);
            var catParams = new LinearLayout.LayoutParams(initialBadge, initialBadge);
            catParams.setMarginEnd(dp(12));
            titleRow.addView(catBadge, catParams);
            TextView emptyTitle = Ui.text(requireContext(), getString(R.string.program_no_active),
                    22, R.color.ui_text, true);
            ViewCompat.setAccessibilityHeading(emptyTitle, true);
            Ui.weight(titleRow, emptyTitle, 0);
            emptyTitle.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                int h = b - t;
                if (h > 0 && catBadge.getLayoutParams().height != h) {
                    var lp = catBadge.getLayoutParams();
                    lp.width = h;
                    lp.height = h;
                    catBadge.setLayoutParams(lp);
                }
            });
            Ui.block(empty, titleRow, 8);
            line(empty, getString(R.string.program_choose_hint));
            Ui.block(panel, empty, 12);
        } else {
            Ui.brand(panel, getString(R.string.tab_home), null);

            LinearLayout cycle = Ui.column(requireContext());
            Ui.paper(cycle, R.color.ui_card, 18, R.color.ui_border);
            Ui.pad(cycle, 12, 12);

            Context context = requireContext();
            LinearLayout scheduleHeader = Ui.row(context);
            scheduleHeader.setGravity(Gravity.TOP);

            String prefixText = getString(R.string.program_schedule_title);
            String quotedText = getString(R.string.program_schedule_quoted_name, home.program());
            String fullTitle = prefixText + " " + quotedText;

            LinearLayout titleBox = Ui.column(context);
            TextView titleLine1 = Ui.text(context, fullTitle, 18, R.color.ui_text, true);
            titleLine1.setSingleLine(true);
            titleLine1.setEllipsize(TextUtils.TruncateAt.END);
            ViewCompat.setAccessibilityHeading(titleLine1, true);
            TextView titleLine2 = Ui.text(context, quotedText, 18, R.color.ui_text, true);
            titleLine2.setMaxLines(2);
            titleLine2.setEllipsize(TextUtils.TruncateAt.END);
            titleLine2.setVisibility(View.GONE);
            titleBox.addView(titleLine1);
            var line2Params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            line2Params.topMargin = dp(2);
            titleBox.addView(titleLine2, line2Params);

            titleBox.addOnLayoutChangeListener((v, left, top, right, bottom, ol, ot, or, ob) -> {
                int available = right - left;
                if (available <= 0) return;
                boolean fitsOneLine = titleLine1.getPaint().measureText(fullTitle) <= available;
                if (fitsOneLine) {
                    if (!fullTitle.contentEquals(titleLine1.getText())) titleLine1.setText(fullTitle);
                    if (titleLine2.getVisibility() != View.GONE) titleLine2.setVisibility(View.GONE);
                } else {
                    if (!prefixText.contentEquals(titleLine1.getText())) titleLine1.setText(prefixText);
                    if (!quotedText.contentEquals(titleLine2.getText())) titleLine2.setText(quotedText);
                    if (titleLine2.getVisibility() != View.VISIBLE) titleLine2.setVisibility(View.VISIBLE);
                }
            });

            var titleBoxParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            titleBoxParams.topMargin = dp(9);
            titleBoxParams.setMarginEnd(dp(10));
            scheduleHeader.addView(titleBox, titleBoxParams);

            android.widget.ImageButton stopButton = new android.widget.ImageButton(context);
            stopButton.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            stopButton.setImageResource(R.drawable.ic_ui_stop);
            stopButton.setImageTintList(ColorStateList.valueOf(Ui.color(context, R.color.ui_rose)));
            stopButton.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            stopButton.setContentDescription(context.getText(R.string.program_stop));
            Ui.pad(stopButton, 7, 7);
            Ui.tap(stopButton, R.color.ui_pink, 12, 0, () -> confirmStopProgram(home.program()));
            scheduleHeader.addView(stopButton);

            Ui.block(cycle, scheduleHeader, 10);
            addCalendar(cycle, home.calendar(), home.program());
            Ui.block(panel, cycle, 12);

            if (home.day() == null) {
                Ui.block(panel, Ui.text(context, getString(R.string.cycle_waiting),
                        15, R.color.ui_muted, false), 0);
            } else {
                LinearLayout today = Ui.column(context);
                Ui.paper(today, R.color.ui_card, 18, R.color.ui_border);
                Ui.pad(today, 12, 12);
                renderToday(today, home);
                Ui.block(panel, today, 0);
            }
        }
        renderCoach(coach == null ? null : coach.state().getValue());
        setProgramsFooter();
        showReport();
    }

    private void renderCoach(CoachViewModel.State state) {
        if (binding != null && "home".equals(page) && coach != null) {
            CoachBar.render(binding.floatingOverlay, state, coach::dismiss, coach::replayLastLine);
        }
    }

    private void setProgramsFooter() {
        LinearLayout footer = binding.screenFooter;
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(requireContext(), R.string.programs_title,
                () -> navigateFrom(R.id.home_screen, R.id.programs_screen)), 0);
    }

    private void addCalendar(LinearLayout parent, List<TrainingViewModel.CalendarCard> days, String program) {
        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout calendar = Ui.row(requireContext());
        calendar.setGravity(Gravity.TOP);
        scroll.addView(calendar);
        int current = 0;
        java.util.ArrayList<CalendarTileViews> tileViews = new java.util.ArrayList<>(days.size());
        for (int index = 0; index < days.size(); index++) {
            var item = days.get(index);
            if (item.active()) current = index;
            CalendarTileViews views = calendarTile(item);
            tileViews.add(views);
            calendar.addView(views.root());
        }
        int firstVisibleDay = Math.max(0, current - 1);
        var anchor = new CalendarAnchor(program, days.isEmpty() ? "" : days.get(current).date());
        if (!anchor.equals(calendarAnchor)) {
            calendarAnchor = anchor;
            calendarScroll = -1;
        }
        int initialScroll = calendarScroll;
        scroll.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int viewportWidth = right - left;
            if (viewportWidth <= 0 || viewportWidth == oldRight - oldLeft) return;
            int gap = dp(6);
            int padX = dp(8);
            int iconSize = dp(14);
            int minWidth = Math.max(dp(74), (viewportWidth - gap * 3) / 4);
            int maxWidth = Math.min(dp(220), Math.max(minWidth, (viewportWidth * 62) / 100));
            int uniformWidth = minWidth;
            for (CalendarTileViews tile : tileViews) {
                int spaceWidth = Math.max(dp(3), Math.round(tile.day().getPaint().measureText(" ")));
                int horizontalChrome = padX * 2 + iconSize + spaceWidth;
                int dateWidth = (int) Math.ceil(tile.date().getPaint().measureText(tile.date().getText().toString()))
                        + padX * 2;
                int singleLineDayWidth = (int) Math.ceil(tile.day().getPaint().measureText(tile.day().getText().toString()))
                        + horizontalChrome;
                int desired = Math.max(dateWidth, singleLineDayWidth);
                uniformWidth = Math.max(uniformWidth, Math.min(maxWidth, desired));
            }
            int uniformHeight = 0;
            int widthSpec = View.MeasureSpec.makeMeasureSpec(uniformWidth, View.MeasureSpec.EXACTLY);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            for (CalendarTileViews tile : tileViews) {
                int spaceWidth = Math.max(dp(3), Math.round(tile.day().getPaint().measureText(" ")));
                int maxDayTextWidth = Math.max(0, uniformWidth - padX * 2 - iconSize - spaceWidth);
                tile.day().setMaxWidth(maxDayTextWidth);
                tile.root().measure(widthSpec, heightSpec);
                uniformHeight = Math.max(uniformHeight, tile.root().getMeasuredHeight());
            }
            for (int index = 0; index < tileViews.size(); index++) {
                View tile = tileViews.get(index).root();
                var params = new LinearLayout.LayoutParams(uniformWidth, uniformHeight);
                if (index + 1 < tileViews.size()) params.setMarginEnd(gap);
                tile.setLayoutParams(params);
            }
            int tileStep = uniformWidth + gap;
            scroll.post(() -> {
                scroll.scrollTo(initialScroll < 0 ? tileStep * firstVisibleDay : initialScroll, 0);
                scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> calendarScroll = x);
            });
        });
        Ui.block(parent, scroll, 0);
    }

    private record CalendarAnchor(String program, String date) {}
    private record CalendarAccent(int fill, int ink, int glyph) {}
    private record CalendarTileViews(LinearLayout root, TextView date, TextView day) {}

    private CalendarTileViews calendarTile(TrainingViewModel.CalendarCard item) {
        Context context = requireContext();
        CalendarStatus marker = item.marker();
        CalendarAccent accent = switch (marker) {
            case TODAY -> new CalendarAccent(R.color.ui_card, R.color.ui_muted, R.drawable.ic_ui_clock);
            case COMPLETED -> new CalendarAccent(R.color.ui_mint, R.color.ui_green, R.drawable.ic_ui_check);
            case INCOMPLETE -> new CalendarAccent(R.color.ui_lilac, R.color.ui_violet, R.drawable.ic_ui_info);
            case SKIPPED -> new CalendarAccent(R.color.ui_pink, R.color.ui_rose, R.drawable.ic_ui_close);
            case REST, REST_RUNNING -> new CalendarAccent(R.color.ui_blue, R.color.ui_ocean, R.drawable.ic_ui_rest);
            case REST_DONE -> new CalendarAccent(R.color.ui_mint, R.color.ui_green, R.drawable.ic_ui_rest);
            case RUNNING -> new CalendarAccent(R.color.ui_blue, R.color.ui_ocean, R.drawable.ic_ui_clock);
            case LOCKED -> new CalendarAccent(R.color.ui_card, R.color.ui_muted, R.drawable.ic_ui_lock);
            case PENDING -> new CalendarAccent(R.color.ui_card, R.color.ui_muted, R.drawable.ic_ui_info);
        };

        LinearLayout tile = Ui.column(context);
        tile.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        Ui.pad(tile, 8, 6);
        Ui.paper(tile, accent.fill(), 12, R.color.ui_border);

        TextView date = Ui.text(context, item.date(), 14, accent.ink(), true);
        date.setSingleLine(true);
        date.setGravity(Gravity.CENTER);
        tile.addView(date);

        LinearLayout dayRow = Ui.row(context);
        dayRow.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        TextView day = Ui.text(context, item.day(), 12, accent.ink(), false);
        day.setGravity(Gravity.TOP | Gravity.START);
        day.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        day.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        day.setMaxLines(2);
        day.setEllipsize(TextUtils.TruncateAt.END);

        int spaceWidth = Math.max(dp(3), Math.round(day.getPaint().measureText(" ")));
        var iconView = Ui.icon(context, accent.glyph(), accent.ink(), 14);
        var iconParams = new LinearLayout.LayoutParams(dp(14), dp(14));
        iconParams.gravity = Gravity.TOP;
        iconParams.topMargin = dp(1);
        iconParams.setMarginEnd(spaceWidth);
        dayRow.addView(iconView, iconParams);
        dayRow.addView(day, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        var dayRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dayRowParams.topMargin = dp(3);
        tile.addView(dayRow, dayRowParams);

        tile.setContentDescription(getString(R.string.ui_calendar_tile, item.date(), item.day(), getString(marker.label())));
        tile.setTooltipText(getString(marker.label()));
        ViewCompat.setScreenReaderFocusable(tile, true);
        date.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        day.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        dayRow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return new CalendarTileViews(tile, date, day);
    }

    private void renderToday(LinearLayout today, HomeState home) {
        if (home.day() == null) return;
        Context context = requireContext();
        var style = programIcons.dayStyle(home.day());
        LinearLayout topRow = Ui.row(context);
        topRow.setGravity(Gravity.TOP);
        var badgeView = Ui.badge(context, style.icon(), style.ink(), style.fill(), 46);
        var badgeParams = new LinearLayout.LayoutParams(dp(46), dp(46));
        badgeParams.gravity = Gravity.TOP;
        topRow.addView(badgeView, badgeParams);

        LinearLayout copy = Ui.column(context);
        copy.setPaddingRelative(dp(10), 0, 0, 0);
        var copyParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        copyParams.gravity = Gravity.TOP;
        if (!home.day().work()) {
            TextView title = Ui.text(context, home.day().name(), 18, R.color.ui_text, true);
            ViewCompat.setAccessibilityHeading(title, true);
            Ui.block(copy, title, 4);
            copy.addView(Ui.text(context, getString(R.string.day_rest_description), 14, R.color.ui_muted, false));
            topRow.addView(copy, copyParams);
            today.addView(topRow);
            return;
        }

        TextView title = Ui.text(context, home.day().name(), 18, R.color.ui_text, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        ViewCompat.setAccessibilityHeading(title, true);
        View statusBadgeView = null;
        if (home.statusMarker() != null && !home.status().isEmpty()) {
            CalendarStatus s = home.statusMarker();
            int fill = switch (s) {
                case RUNNING -> R.color.ui_blue;
                case COMPLETED -> R.color.ui_mint;
                case INCOMPLETE -> R.color.ui_lilac;
                case SKIPPED -> R.color.ui_pink;
                default -> R.color.ui_neutral;
            };
            int ink = switch (s) {
                case RUNNING -> R.color.ui_ocean;
                case COMPLETED -> R.color.ui_green;
                case INCOMPLETE -> R.color.ui_violet;
                case SKIPPED -> R.color.ui_rose;
                default -> R.color.ui_muted;
            };
            statusBadgeView = Ui.statusBadge(context, home.status(), fill, ink, 0);
        }
        Ui.block(copy, Ui.titleBadgeRow(context, title, statusBadgeView, 8), 4);
        TextView summary = Ui.text(context,
                getString(R.string.day_summary_today, home.day().exercises().size(), home.day().minutes()),
                14, R.color.ui_muted, false);
        summary.setSingleLine(true);
        summary.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(summary);
        topRow.addView(copy, copyParams);
        Ui.block(today, topRow, 10);

        if (home.mode() == TrainingViewModel.Mode.READY) {
            MaterialButton startBtn = Ui.button(context, R.string.workout_start, 0,
                    R.color.ui_mint, R.color.ui_green, () -> model.startWorkout(
                            () -> navigateFrom(R.id.home_screen, R.id.workout_screen), this::error));
            Ui.stroke(startBtn, R.color.ui_border);
            Ui.block(today, startBtn, 0);
        } else {
            Ui.block(today, Ui.text(context,
                    getString(R.string.workout_checked, home.checked(), home.day().exercises().size()),
                    14, R.color.ui_muted, false), 6);
            if (home.mode() == TrainingViewModel.Mode.RUNNING) {
                countdown(today, home.deadline());
                MaterialButton enterBtn = Ui.button(context, R.string.workout_enter, 0,
                        R.color.ui_mint, R.color.ui_green,
                        () -> navigateFrom(R.id.home_screen, R.id.workout_screen));
                Ui.stroke(enterBtn, R.color.ui_border);
                Ui.block(today, enterBtn, 0);
            }
        }
    }

    private void showPrograms() {
        Context context = requireContext();
        LinearLayout panel = binding.trainingContent;
        ScreenHeader.addTo(panel, getString(R.string.programs_title), this::back);
        var catalog = model.catalog();
        boolean hasActiveProgram = catalog.stream().anyMatch(p -> !p.startEnabled());
        Ui.block(panel, Ui.text(context,
                getString(hasActiveProgram ? R.string.ui_program_blocked : R.string.programs_description),
                15, R.color.ui_muted, false), 12);
        var icons = programIcons.styles(catalog);
        for (int index = 0; index < catalog.size(); index++) {
            var program = catalog.get(index);
            var icon = icons.get(index);
            LinearLayout surface = Ui.row(context);
            Ui.pad(surface, 8, 8);
            Ui.paper(surface, R.color.ui_card, 16, R.color.ui_border);

            LinearLayout entry = Ui.row(context);
            entry.setGravity(Gravity.TOP);
            entry.addView(Ui.badge(context, icon.icon(), icon.ink(), icon.fill(), 46), topBadgeParams());
            TextView title = Ui.text(context, program.name(), 18, R.color.ui_text, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            View activeBadge = program.editEnabled() ? null
                    : Ui.statusBadge(context, getString(R.string.programs_active_badge),
                            R.color.ui_mint, R.color.ui_green, 0);
            var nameRow = Ui.titleBadgeRow(context, title, activeBadge, 8);
            var nameParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.gravity = Gravity.TOP;
            nameParams.setMarginStart(dp(10));
            nameParams.topMargin = dp(2);
            entry.addView(nameRow, nameParams);
            if (program.startEnabled()) {
                var chevron = Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 18);
                var chevronParams = new LinearLayout.LayoutParams(dp(18), dp(18));
                chevronParams.gravity = Gravity.CENTER_VERTICAL;
                chevronParams.setMarginStart(dp(6));
                entry.addView(chevron, chevronParams);
                entry.setMinimumHeight(dp(48));
                Ui.tap(entry, R.color.ui_card, 12, 0, () -> pickStart(program.id()));
            }
            Ui.weight(surface, entry, 4);
            if (program.editEnabled()) {
                var editBtn = Ui.compactIconButton(context, R.drawable.ic_ui_edit, R.string.edit,
                        R.color.ui_muted, R.color.ui_neutral, () -> model.editProgram(program.id(),
                                () -> navigateFrom(R.id.programs_screen, R.id.program_editor_screen), this::error));
                var editParams = new LinearLayout.LayoutParams(dp(48), dp(48));
                editParams.gravity = Gravity.CENTER_VERTICAL;
                surface.addView(editBtn, editParams);
                View spacer = new View(context);
                surface.addView(spacer, new LinearLayout.LayoutParams(dp(4), 1));
                var deleteBtn = Ui.compactIconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                        R.color.ui_rose, R.color.ui_pink, () -> confirmDeleteProgram(program));
                var deleteParams = new LinearLayout.LayoutParams(dp(48), dp(48));
                deleteParams.gravity = Gravity.CENTER_VERTICAL;
                surface.addView(deleteBtn, deleteParams);
            }
            Ui.block(panel, surface, 8);
        }
        LinearLayout footer = binding.screenFooter;
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(context, R.string.programs_add, () -> {
            model.newProgram();
            navigateFrom(R.id.programs_screen, R.id.program_editor_screen);
        }), 0);
    }

    private LinearLayout.LayoutParams topBadgeParams() {
        var params = new LinearLayout.LayoutParams(dp(46), dp(46));
        params.gravity = Gravity.TOP;
        return params;
    }

    private void pickStart(String program) {
        model.startDays(program, days -> {
            if (!isResumed()) return;
            Context context = requireContext();
            int[] selected = {0};

            LinearLayout body = Ui.column(context);
            Ui.pad(body, 22, 22);

            TextView title = Ui.text(context, getString(R.string.start_day_title), 19, R.color.ui_text, true);
            title.setGravity(Gravity.CENTER_HORIZONTAL);
            ViewCompat.setAccessibilityHeading(title, true);
            Ui.block(body, title, 0);

            addReportDivider(body);

            android.widget.RadioGroup list = new android.widget.RadioGroup(context);
            list.setOrientation(LinearLayout.VERTICAL);
            ColorStateList radioTint = new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{Ui.color(context, R.color.ui_green), Ui.color(context, R.color.ui_muted)});
            for (int i = 0; i < days.size(); i++) {
                int index = i;
                android.widget.RadioButton radio = new android.widget.RadioButton(context);
                radio.setId(View.generateViewId());
                radio.setText(days.get(i));
                radio.setTextSize(16);
                radio.setTextColor(Ui.color(context, R.color.ui_text));
                radio.setButtonTintList(radioTint);
                radio.setPaddingRelative(dp(10), dp(8), dp(4), dp(8));
                radio.setMinHeight(dp(48));
                radio.setChecked(i == 0);
                radio.setOnClickListener(ignored -> selected[0] = index);
                list.addView(radio, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            ScrollView scroll = new ScrollView(context);
            scroll.addView(list);
            var scrollParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            scrollParams.bottomMargin = dp(18);
            body.addView(scroll, scrollParams);

            AlertDialog dialog = new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                    .setBackground(Ui.dialogWavesBackground(context, R.color.ui_card, R.color.ui_mint, 24))
                    .setView(body)
                    .create();

            LinearLayout actions = Ui.row(context);
            Ui.weight(actions, Ui.outlinedButton(context, R.string.cancel, 0,
                    R.color.ui_card, R.color.ui_text, R.color.ui_border, dialog::dismiss), 8);
            Ui.weight(actions, Ui.outlinedButton(context, R.string.start_day_action, 0,
                    R.color.ui_text, R.color.ui_card, 0, () -> {
                        dialog.dismiss();
                        model.startProgram(program, selected[0], () -> {
                            if (!isResumed()) return;
                            ((MainActivity) requireActivity()).offerNotificationPermission();
                            goHome();
                        }, this::error);
                    }), 0);
            Ui.block(body, actions, 0);
            Ui.showFormDialog(dialog);
        }, this::error);
    }

    private void confirmDeleteProgram(TrainingViewModel.ProgramCard program) {
        Ui.confirmDialog(requireContext(),
                getString(R.string.program_delete_confirm, program.name()),
                R.string.cancel, null,
                R.string.delete, () ->
                        model.deleteProgram(program.id(), () -> programIcons.remove(program.id()), this::error));
    }

    private void showProgramEditor() {
        DraftState draft = model.draft();
        if (draft == null) {
            binding.getRoot().post(this::back);
            return;
        }
        Context context = requireContext();
        LinearLayout panel = binding.trainingContent;
        int headerRes = model.isNewProgram() ? R.string.program_new_title : R.string.program_editor_title;
        ScreenHeader.addTo(panel, getString(headerRes), this::discardAndBack);

        nameField = notchedInputFieldWithWarning(panel, R.string.program_name, R.string.program_name_hint,
                draft.name(), InputType.TYPE_CLASS_TEXT, TrainingViewModel.MAX_PROGRAM_NAME_LENGTH,
                getString(R.string.program_name_too_long, TrainingViewModel.MAX_PROGRAM_NAME_LENGTH), 14, null);
        nameField.setSingleLine(true);

        LinearLayout daysList = Ui.column(context);
        var dayStyles = programIcons.dayStyles(draft.days());
        for (int i = 0; i < draft.days().size(); i++) {
            int index = i;
            DayCard day = draft.days().get(i);
            var style = dayStyles.get(i);
            LinearLayout card = Ui.row(context);
            Ui.pad(card, 8, 8);
            Ui.paper(card, R.color.ui_card, 16, R.color.ui_border);

            card.addView(Ui.badge(context, style.icon(), style.ink(), style.fill(), 46),
                    topBadgeParams());
            LinearLayout copy = Ui.column(context);
            Ui.pad(copy, 10, 2);
            TextView title = Ui.text(context, day.name(), 18, R.color.ui_text, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            copy.addView(title);
            if (day.work()) {
                String autoStartLabel = day.autoStart() == null
                        ? getString(R.string.day_autostart_disabled)
                        : getString(R.string.day_autostart_short, clock(day.autoStart()));
                TextView summary = Ui.text(context,
                        getString(R.string.day_summary_work, day.exercises().size(), autoStartLabel),
                        14, R.color.ui_muted, false);
                summary.setSingleLine(true);
                summary.setEllipsize(TextUtils.TruncateAt.END);
                summary.setPaddingRelative(0, dp(3), 0, 0);
                copy.addView(summary);
            }
            var copyParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            copyParams.gravity = Gravity.TOP;
            copyParams.setMarginEnd(dp(4));
            card.addView(copy, copyParams);

            if (day.work()) {
                var editBtn = Ui.compactIconButton(context, R.drawable.ic_ui_edit, R.string.edit,
                        R.color.ui_muted, R.color.ui_neutral, () -> {
                            saveName();
                            model.editDay();
                            editDay(index);
                        });
                var editParams = new LinearLayout.LayoutParams(dp(48), dp(48));
                editParams.gravity = Gravity.CENTER_VERTICAL;
                card.addView(editBtn, editParams);
                View spacer = new View(context);
                card.addView(spacer, new LinearLayout.LayoutParams(dp(4), 1));
            }
            var deleteBtn = Ui.compactIconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                    R.color.ui_rose, R.color.ui_pink, () -> confirmDeleteDay(day, index));
            var deleteParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            deleteParams.gravity = Gravity.CENTER_VERTICAL;
            card.addView(deleteBtn, deleteParams);
            Ui.block(daysList, card, 8);
        }
        Ui.block(panel, daysList, 6);
        DragSortHelper.attach(daysList, this::moveDay);

        LinearLayout addRow = Ui.row(context);
        Ui.weight(addRow, Ui.outlinedButton(context, R.string.program_add_work_short, 0,
                R.color.ui_card, R.color.ui_text, R.color.ui_border, () -> {
                    saveName();
                    editDay(model.addWork());
                }), 8);
        Ui.weight(addRow, Ui.outlinedButton(context, R.string.program_add_rest_short, 0,
                R.color.ui_card, R.color.ui_text, R.color.ui_border, () -> {
                    saveName();
                    model.addRest();
                    render();
                }), 0);
        Ui.block(panel, addRow, 4);

        LinearLayout footer = binding.screenFooter;
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(context, R.string.save, () -> {
            saveName();
            model.saveProgram(this::back, this::error);
        }), 0);
    }

    private void confirmDeleteDay(DayCard day, int index) {
        String message = day.work()
                ? getString(R.string.day_delete_confirm, day.name())
                : getString(R.string.rest_delete_confirm);
        Ui.confirmDialog(requireContext(), message, R.string.cancel, null, R.string.delete, () -> {
            saveName();
            model.removeDay(index);
            render();
        });
    }

    private void editDay(int index) {
        Bundle arguments = new Bundle();
        arguments.putInt(DAY_INDEX, index);
        if (current(R.id.program_editor_screen)) nav().navigate(R.id.day_editor_screen, arguments);
    }

    private void moveDay(int from, int to) {
        saveName();
        model.moveDay(from, to);
        render();
    }

    private void moveExercise(int dayIndex, int from, int to) {
        captureDay(dayIndex);
        model.moveExercise(dayIndex, from, to);
        render();
    }

    private void saveName() { model.renameProgram(value(nameField)); }

    private void showDayEditor() {
        DraftState draft = model.draft();
        int dayIndex = requireArguments().getInt(DAY_INDEX);
        if (draft == null || dayIndex >= draft.days().size()) {
            binding.getRoot().post(this::back);
            return;
        }
        Context context = requireContext();
        DayCard day = draft.days().get(dayIndex);
        autoStart = day.autoStart();
        LinearLayout panel = binding.trainingContent;
        int headerRes = model.isNewDay() ? R.string.day_new_title : R.string.day_editor_title;
        ScreenHeader.addTo(panel, getString(headerRes), this::discardAndBack);

        nameField = notchedInputFieldWithWarning(panel, R.string.day_name, R.string.day_name_hint,
                day.name(), InputType.TYPE_CLASS_TEXT, TrainingViewModel.MAX_PROGRAM_NAME_LENGTH,
                getString(R.string.day_name_too_long, TrainingViewModel.MAX_PROGRAM_NAME_LENGTH), 12, null);
        nameField.setSingleLine(true);
        minutesField = notchedInputField(panel, R.string.day_duration, R.string.day_duration_hint,
                day.minutes() > 0 ? Integer.toString(day.minutes()) : "", InputType.TYPE_CLASS_NUMBER, 12);
        minutesField.setSingleLine(true);

        LinearLayout autoStartRow = Ui.row(context);
        autoStartRow.setMinimumHeight(dp(48));
        autoStartRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        autoStartRow.setPaddingRelative(dp(14), 0, dp(6), 0);
        TextView autoStartValue = Ui.text(context,
                autoStart == null ? getString(R.string.day_autostart_disabled) : clock(autoStart),
                16, R.color.ui_text, false);
        autoStartValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        Ui.weight(autoStartRow, autoStartValue, 4);
        if (autoStart != null) {
            autoStartRow.addView(Ui.compactIconButton(context, R.drawable.ic_ui_close, R.string.day_clear_autostart,
                    R.color.ui_muted, 0, () -> {
                        autoStart = null;
                        captureDay(dayIndex);
                        render();
                    }));
        }
        Ui.tap(autoStartRow, 0, 14, 0, () -> {
            LocalTime initial = autoStart == null ? LocalTime.of(18, 30) : autoStart;
            AutoStartTimePickerDialog.show(requireContext(), initial, picked -> {
                autoStart = picked;
                captureDay(dayIndex);
                render();
            });
        });
        Ui.notchedContainer(panel, R.string.day_autostart_label, 14, autoStartRow, 14);

        LinearLayout exercisesList = Ui.column(context);
        for (int i = 0; i < day.exercises().size(); i++) {
            int exerciseIndex = i;
            var exercise = day.exercises().get(i);
            var style = ProgramIcons.exerciseStyle(exercise.typeKey());
            LinearLayout card = Ui.row(context);
            Ui.pad(card, 8, 8);
            Ui.paper(card, R.color.ui_card, 16, R.color.ui_border);

            card.addView(Ui.badge(context, style.icon(), style.ink(), style.fill(), 46),
                    topBadgeParams());
            LinearLayout copy = Ui.column(context);
            Ui.pad(copy, 10, 2);
            TextView title = Ui.text(context, exercise.name(), 18, R.color.ui_text, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            copy.addView(title);
            if (!exercise.parameters().isEmpty()) {
                TextView params = Ui.text(context, exercise.parameters(), 14, R.color.ui_muted, false);
                params.setPaddingRelative(0, dp(3), 0, 0);
                copy.addView(params);
            }
            var copyParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            copyParams.gravity = Gravity.TOP;
            copyParams.setMarginEnd(dp(4));
            card.addView(copy, copyParams);

            var editBtn = Ui.compactIconButton(context, R.drawable.ic_ui_edit, R.string.edit,
                    R.color.ui_muted, R.color.ui_neutral, () -> {
                        captureDay(dayIndex);
                        editExercise(model.exerciseTypeKey(dayIndex, exerciseIndex), dayIndex, exerciseIndex);
                    });
            var editParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            editParams.gravity = Gravity.CENTER_VERTICAL;
            card.addView(editBtn, editParams);
            View spacer = new View(context);
            card.addView(spacer, new LinearLayout.LayoutParams(dp(4), 1));
            var deleteBtn = Ui.compactIconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                    R.color.ui_rose, R.color.ui_pink, () -> confirmDeleteExercise(dayIndex, exerciseIndex, exercise.name()));
            var deleteParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            deleteParams.gravity = Gravity.CENTER_VERTICAL;
            card.addView(deleteBtn, deleteParams);
            Ui.block(exercisesList, card, 8);
        }
        Ui.block(panel, exercisesList, 6);
        DragSortHelper.attach(exercisesList, (from, to) -> moveExercise(dayIndex, from, to));

        Ui.block(panel, Ui.outlinedButton(context, R.string.exercise_add, 0,
                R.color.ui_card, R.color.ui_text, R.color.ui_border, () -> {
                    captureDay(dayIndex);
                    chooseExerciseType(dayIndex);
                }), 4);

        LinearLayout footer = binding.screenFooter;
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(context, R.string.done, () -> {
            captureDay(dayIndex);
            String validationError = model.dayValidationError(dayIndex);
            if (validationError != null) {
                error(validationError);
                return;
            }
            model.saveDay();
            back();
        }), 0);
    }

    private void confirmDeleteExercise(int dayIndex, int exerciseIndex, String name) {
        Ui.confirmDialog(requireContext(),
                getString(R.string.exercise_delete_confirm, name),
                R.string.cancel, null,
                R.string.delete, () -> {
                    captureDay(dayIndex);
                    model.removeExercise(dayIndex, exerciseIndex);
                    render();
                });
    }

    private EditText notchedInputField(LinearLayout parent, int labelRes, int hintRes, String initial,
                                       int inputType, int gapDp) {
        Context context = parent.getContext();
        TextInputEditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        field.setInputType(inputType);
        field.setHint(hintRes);
        field.setHintTextColor(Ui.color(context, R.color.ui_hint));
        field.setText(initial);
        field.setTextSize(16);
        field.setIncludeFontPadding(false);
        field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setMinHeight(dp(48));
        field.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        field.setBackground(null);
        field.setBackgroundTintList(null);
        Ui.pad(field, 14, 0);
        Ui.notchedContainer(parent, labelRes, 14, field, gapDp);
        return field;
    }

    private EditText notchedInputFieldWithWarning(LinearLayout parent, int labelRes, int hintRes, String initial,
                                                  int inputType, int maxLength, String warningText, int gapDp,
                                                  java.util.function.Consumer<CharSequence> onChange) {
        Context context = parent.getContext();
        LinearLayout wrapper = Ui.column(context);
        LinearLayout row = Ui.row(context);
        row.setMinimumHeight(dp(48));
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        TextInputEditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        field.setInputType(inputType);
        field.setHint(hintRes);
        field.setHintTextColor(Ui.color(context, R.color.ui_hint));
        field.setText(initial);
        field.setTextSize(16);
        field.setIncludeFontPadding(false);
        field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setMinHeight(dp(48));
        field.setBackground(null);
        field.setBackgroundTintList(null);
        Ui.pad(field, 14, 0);
        var fieldParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        fieldParams.setMarginEnd(dp(4));
        row.addView(field, fieldParams);
        TextView alertBadge = Ui.warningBadge(context);
        var badgeParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        badgeParams.setMarginEnd(dp(12));
        row.addView(alertBadge, badgeParams);
        Ui.notchedContainer(wrapper, labelRes, 14, row, 0);
        LinearLayout warningBubble = Ui.warningBubble(context, warningText);
        warningBubble.setVisibility(View.GONE);
        Ui.block(wrapper, warningBubble, 0);
        Ui.block(parent, wrapper, gapDp);
        Ui.attachLengthWarning(field, maxLength, alertBadge, warningBubble, onChange);
        return field;
    }

    private void captureDay(int day) {
        model.updateDay(day, value(nameField), value(minutesField), autoStart);
    }

    private void chooseExerciseType(int day) {
        Context context = requireContext();
        LinearLayout form = Ui.column(context);
        Ui.pad(form, 14, 14);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);
        AlertDialog modal = Ui.formDialog(scroll);
        Ui.dialogHeader(form, R.string.exercise_choose_type, modal::dismiss);
        Ui.block(form, Ui.text(context, getString(R.string.ui_exercise_explanation),
                15, R.color.ui_muted, false), 12);

        var types = model.exerciseTypes();
        for (int index = 0; index < types.size(); index += 2) {
            LinearLayout row = Ui.row(context);
            row.setGravity(Gravity.TOP);
            for (int column = 0; column < 2 && index + column < types.size(); column++) {
                var type = types.get(index + column);
                LinearLayout card = exerciseTile(type, () -> {
                    modal.dismiss();
                    editExercise(type.key(), day, -1);
                });
                Ui.weight(row, card, column == 0 ? 8 : 0);
            }
            Ui.block(form, row, index + 2 < types.size() ? 8 : 0);
        }
        Ui.showFormDialog(modal);
    }

    private record ExerciseAccent(int icon, int fill, int ink, int description) {}

    private LinearLayout exerciseTile(ExerciseType type, Runnable choose) {
        ExerciseAccent accent = switch (type.key()) {
            case "STRENGTH" -> new ExerciseAccent(R.drawable.ic_ui_strength,
                    R.color.ui_mint, R.color.ui_green, R.string.ui_exercise_strength);
            case "BALANCE" -> new ExerciseAccent(R.drawable.ic_ui_balance,
                    R.color.ui_lilac, R.color.ui_violet, R.string.ui_exercise_balance);
            case "STRETCH" -> new ExerciseAccent(R.drawable.ic_ui_stretch,
                    R.color.ui_pink, R.color.ui_rose, R.string.ui_exercise_stretch);
            case "CARDIO" -> new ExerciseAccent(R.drawable.ic_ui_cardio,
                    R.color.ui_blue, R.color.ui_ocean, R.string.ui_exercise_cardio);
            default -> throw new IllegalArgumentException("Unknown exercise type label");
        };
        Context context = requireContext();
        LinearLayout tile = Ui.column(context);
        tile.setGravity(Gravity.CENTER);
        tile.setMinimumHeight(dp(116));
        Ui.pad(tile, 8, 10);
        Ui.tap(tile, accent.fill(), 14, 0, choose);
        tile.addView(Ui.icon(context, accent.icon(), accent.ink(), 32));
        TextView title = Ui.text(context, getString(type.label()), 17, R.color.ui_text, true);
        Ui.pad(title, 0, 4);
        title.setGravity(Gravity.CENTER);
        tile.addView(title);
        TextView hint = Ui.text(context, getString(accent.description()), 13, R.color.ui_muted, false);
        hint.setGravity(Gravity.CENTER);
        tile.addView(hint);
        return tile;
    }

    private void editExercise(String type, int day, int index) {
        Context context = requireContext();
        LinearLayout form = Ui.column(context);
        Ui.pad(form, 16, 16);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);
        AlertDialog modal = Ui.formDialog(scroll);

        var style = ProgramIcons.exerciseStyle(type);
        LinearLayout header = Ui.row(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        var typeIcon = Ui.icon(context, style.icon(), style.ink(), 24);
        var typeIconParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        typeIconParams.setMarginEnd(dp(10));
        header.addView(typeIcon, typeIconParams);
        TextView headerTitle = Ui.text(context,
                getString(index < 0 ? R.string.exercise_add_title : R.string.exercise_edit_title),
                19, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(headerTitle, true);
        Ui.weight(header, headerTitle, 0);
        header.addView(Ui.iconButton(context, R.drawable.ic_ui_close, R.string.close,
                R.color.ui_muted, R.color.ui_card, modal::dismiss));
        Ui.block(form, header, 6);

        Ui.block(form, Ui.text(context, getString(R.string.exercise_editor), 15, R.color.ui_muted, false), 12);

        Map<String, Supplier<String>> inputs = new LinkedHashMap<>();
        for (FieldState field : model.exerciseFields(type, day, index)) {
            String label = getString(field.kind() == TrainingViewModel.InputKind.DURATION
                    ? R.string.exercise_duration_input : field.label());
            if (field.required()) label = getString(R.string.field_required, label);
            if (field.kind() == TrainingViewModel.InputKind.SIDE) {
                LinearLayout spinnerBox = Ui.row(context);
                spinnerBox.setMinimumHeight(dp(48));
                spinnerBox.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
                spinnerBox.setPaddingRelative(dp(10), 0, dp(6), 0);
                Spinner sides = new Spinner(context);
                String[] keys = {"", "LEFT", "RIGHT", "BOTH"};
                String[] labels = {getString(R.string.field_side_none), getString(R.string.field_side_left),
                        getString(R.string.field_side_right), getString(R.string.field_side_both)};
                ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                        android.R.layout.simple_spinner_item, labels);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                sides.setAdapter(adapter);
                GradientDrawable popupBg = Ui.surface(context, R.color.ui_card, 16, R.color.ui_border);
                sides.setPopupBackgroundDrawable(popupBg);
                for (int i = 0; i < keys.length; i++) {
                    if (keys[i].equals(field.value())) sides.setSelection(i);
                }
                sides.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
                spinnerBox.addView(sides);
                notchedContainerText(form, label, 14, spinnerBox, 10);
                inputs.put(field.key(), () -> keys[sides.getSelectedItemPosition()]);
            } else {
                int inputType = switch (field.kind()) {
                    case INTEGER -> InputType.TYPE_CLASS_NUMBER;
                    case DECIMAL -> InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
                    default -> InputType.TYPE_CLASS_TEXT;
                };
                String hint = exerciseFieldHint(type, field.key());
                EditText input = notchedExerciseField(form, label, hint, field.value(), inputType, 10);
                inputs.put(field.key(), () -> value(input));
            }
        }
        TextView error = Ui.text(context, getString(R.string.error_exercise), 14, R.color.ui_rose, false);
        error.setVisibility(View.GONE);
        Ui.block(form, error, 8);
        LinearLayout actions = Ui.row(context);
        Ui.weight(actions, Ui.button(context, R.string.cancel, 0,
                R.color.ui_lilac, R.color.ui_text, modal::dismiss), 8);
        Ui.weight(actions, Ui.button(context, R.string.save, 0,
                R.color.ui_mint, R.color.ui_green, () -> {
                    Map<String, String> values = new LinkedHashMap<>();
                    inputs.forEach((key, field) -> values.put(key, field.get()));
                    if (model.saveExercise(type, day, index, values)) {
                        modal.dismiss();
                        render();
                    } else {
                        error.setVisibility(View.VISIBLE);
                    }
                }), 0);
        Ui.block(form, actions, 0);
        Ui.showFormDialog(modal);
    }

    private String exerciseFieldHint(String type, String key) {
        return switch (key) {
            case "NAME" -> getString(R.string.exercise_hint_name);
            case "NOTE" -> getString(R.string.exercise_hint_note);
            case "SETS" -> getString(R.string.exercise_hint_sets);
            case "REPS" -> getString(R.string.exercise_hint_reps);
            case "WEIGHT_KG" -> getString(R.string.exercise_hint_weight);
            case "REST_SECONDS" -> getString(R.string.exercise_hint_rest);
            case "DURATION_SECONDS" -> getString("CARDIO".equals(type)
                    ? R.string.exercise_hint_duration_cardio : R.string.exercise_hint_duration_hold);
            case "INTENSITY" -> getString(R.string.exercise_hint_intensity);
            case "TARGET_PULSE" -> getString(R.string.exercise_hint_pulse);
            default -> "";
        };
    }

    private EditText notchedExerciseField(LinearLayout parent, CharSequence label, CharSequence hint,
                                          String initial, int inputType, int gapDp) {
        Context context = parent.getContext();
        TextInputEditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        field.setInputType(inputType);
        field.setHint(hint);
        field.setHintTextColor(Ui.color(context, R.color.ui_hint));
        field.setText(initial);
        field.setTextSize(16);
        field.setIncludeFontPadding(false);
        field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setMinHeight(dp(48));
        field.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        field.setBackground(null);
        field.setBackgroundTintList(null);
        Ui.pad(field, 14, 0);
        notchedContainerText(parent, label, 14, field, gapDp);
        return field;
    }

    private void notchedContainerText(LinearLayout parent, CharSequence labelText, int radiusDp, View child, int gap) {
        Context context = parent.getContext();
        TextView label = Ui.text(context, labelText, 13, R.color.ui_muted, false);
        int padX = Ui.dp(context, 6);
        int startMargin = Ui.dp(context, 14);
        int topOffset = Ui.dp(context, 10);
        float radiusPx = Ui.dp(context, radiusDp);
        GradientDrawable fill = Ui.surface(context, R.color.ui_card, radiusDp, 0);
        GradientDrawable stroke = new GradientDrawable();
        stroke.setColor(0);
        stroke.setCornerRadius(radiusPx);
        stroke.setStroke(Ui.dp(context, 1), Ui.color(context, R.color.ui_gray_stroke));
        android.graphics.Path clipPath = new android.graphics.Path();
        android.graphics.RectF rect = new android.graphics.RectF();

        android.widget.FrameLayout container = new android.widget.FrameLayout(context) {
            @Override
            protected void dispatchDraw(android.graphics.Canvas canvas) {
                int w = getWidth();
                int h = getHeight();
                fill.setBounds(0, topOffset, w, h);
                fill.draw(canvas);
                rect.set(0, topOffset, w, h);
                clipPath.reset();
                clipPath.addRoundRect(rect, radiusPx, radiusPx, android.graphics.Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clipPath);
                super.dispatchDraw(canvas);
                canvas.restore();
                canvas.save();
                canvas.clipOutRect(label.getLeft() - padX, 0, label.getRight() + padX, label.getBottom());
                stroke.setBounds(0, topOffset, w, h);
                stroke.draw(canvas);
                canvas.restore();
                canvas.save();
                canvas.translate(label.getLeft(), label.getTop());
                label.draw(canvas);
                canvas.restore();
            }
        };
        container.setWillNotDraw(false);
        int childHeight = child.getLayoutParams() != null && child.getLayoutParams().height > 0
                ? child.getLayoutParams().height : LinearLayout.LayoutParams.WRAP_CONTENT;
        var childParams = new android.widget.FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, childHeight);
        childParams.topMargin = topOffset;
        container.addView(child, childParams);
        var labelParams = new android.widget.FrameLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelParams.gravity = Gravity.TOP | Gravity.START;
        labelParams.setMarginStart(startMargin);
        container.addView(label, labelParams);
        Ui.block(parent, container, gap);
    }

    private void showWorkout() {
        HomeState home = model.home();
        if (home.mode() != TrainingViewModel.Mode.RUNNING || home.day() == null) {
            if (isResumed() && model.loaded()) binding.getRoot().post(this::goHome);
            return;
        }
        Context context = requireContext();
        LinearLayout panel = binding.trainingContent;
        ScreenHeader.addTo(panel, home.day().name(), this::goHome);
        Ui.block(panel, Ui.text(context, getString(R.string.workout_running, home.checked(),
                home.day().exercises().size()), 15, R.color.ui_muted, false), 4);
        countdown(panel, home.deadline());
        for (var exercise : home.day().exercises()) {
            var style = ProgramIcons.exerciseStyle(exercise.typeKey());
            LinearLayout card = Ui.row(context);
            Ui.pad(card, 8, 8);
            Ui.paper(card, R.color.ui_card, 16, R.color.ui_border);
            card.setAlpha(exercise.checked() ? 0.6f : 1f);

            card.addView(Ui.badge(context, style.icon(), style.ink(), style.fill(), 46), topBadgeParams());

            LinearLayout copy = Ui.column(context);
            Ui.pad(copy, 10, 2);
            TextView title = Ui.text(context, exercise.name(), 18, R.color.ui_text, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            copy.addView(title);
            if (!exercise.parameters().isEmpty()) {
                TextView params = Ui.text(context, exercise.parameters(), 14, R.color.ui_muted, false);
                params.setPaddingRelative(0, dp(3), 0, 0);
                copy.addView(params);
            }
            if (exercise.note() != null) {
                TextView note = Ui.text(context, getString(R.string.exercise_note_value, exercise.note()),
                        14, R.color.ui_muted, false);
                note.setPaddingRelative(0, dp(3), 0, 0);
                copy.addView(note);
            }
            var copyParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            copyParams.gravity = Gravity.TOP;
            copyParams.setMarginEnd(dp(4));
            card.addView(copy, copyParams);

            MaterialCheckBox check = new MaterialCheckBox(context);
            check.setChecked(exercise.checked());
            check.setMinWidth(dp(48));
            check.setMinHeight(dp(48));
            check.setGravity(Gravity.CENTER);
            check.setOnCheckedChangeListener((view, checked) -> {
                if (checked) {
                    model.checkExercise(exercise.id(), message -> {
                        error(message);
                        render();
                    });
                } else {
                    model.uncheckExercise(exercise.id(), message -> {
                        error(message);
                        render();
                    });
                }
            });
            var checkParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            checkParams.gravity = Gravity.CENTER_VERTICAL;
            card.addView(check, checkParams);

            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(ignored -> check.setChecked(!check.isChecked()));

            Ui.block(panel, card, 8);
        }

        LinearLayout footer = binding.screenFooter;
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(context, R.string.workout_finish,
                () -> model.finishWorkout(this::goHome, this::error)), 0);
    }

    private void showReport() {
        if (!isResumed()) return;
        var report = model.nextReport();
        if (report == null) {
            detachReport();
            return;
        }
        if (report.id().equals(reportId)) return;
        detachReport();
        reportId = report.id();

        Context context = requireContext();
        LinearLayout body = Ui.column(context);
        Ui.pad(body, 22, 22);
        AlertDialog dialog = new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                .setBackground(Ui.dialogWavesBackground(context, R.color.ui_card, R.color.ui_mint, 24))
                .setView(body)
                .create();

        if (report.cycle()) {
            dialog.setCancelable(false);
            var progStyle = report.programId() == null || report.programId().isEmpty()
                    ? ProgramIcons.exerciseStyle("STRENGTH")
                    : programIcons.styles(List.of(new TrainingViewModel.ProgramCard(
                            report.programId(), "", false, false,
                            report.leadingTypes(), report.exerciseSignature()))).get(0);
            addReportHeader(body, progStyle, getString(R.string.report_cycle_title, report.cycleNumber()));
            addReportDivider(body);

            int outcomeText = switch (report.cycleOutcome()) {
                case FULL_SUCCESS -> R.string.report_cycle_all_done;
                case PARTIAL_SUCCESS -> R.string.report_cycle_some_missed;
                case FULL_FAILURE -> R.string.report_cycle_none_done;
            };
            var statusStyle = reportStatusStyle(switch (report.cycleOutcome()) {
                case FULL_SUCCESS -> app.trackfit.domain.model.WorkState.Result.COMPLETED;
                case PARTIAL_SUCCESS -> app.trackfit.domain.model.WorkState.Result.INCOMPLETE;
                case FULL_FAILURE -> app.trackfit.domain.model.WorkState.Result.SKIPPED;
            });
            addReportStatRow(body, statusStyle.icon(), statusStyle.ink(), statusStyle.fill(),
                    getString(outcomeText), 14);
            Ui.block(body, Ui.text(context, getString(R.string.report_cycle_question),
                    15, R.color.ui_muted, false), 18);

            LinearLayout actions = Ui.row(context);
            Ui.weight(actions, Ui.outlinedButton(context, R.string.report_next_cycle, 0,
                    R.color.ui_card, R.color.ui_text, R.color.ui_border,
                    () -> model.decideCycle(true, () -> {}, this::reportError)), 8);
            Ui.weight(actions, Ui.outlinedButton(context, R.string.report_change_program, 0,
                    R.color.ui_text, R.color.ui_card, 0,
                    () -> model.decideCycle(false,
                            () -> navigateFrom(R.id.home_screen, R.id.programs_screen), this::reportError)), 0);
            Ui.block(body, actions, 0);
        } else {
            var dayCard = new DayCard(report.dayId(), report.dayName(), true, 0, null,
                    java.util.Collections.emptyList(), report.leadingTypes(), report.exerciseSignature());
            var dayStyle = report.dayId() == null || report.dayId().isEmpty()
                    ? ProgramIcons.exerciseStyle("STRENGTH")
                    : programIcons.dayStyle(dayCard);
            addReportHeader(body, dayStyle, getString(R.string.report_workout_title));
            addReportDivider(body);

            var statusStyle = reportStatusStyle(report.dayResult());
            int statusLabelRes = switch (report.dayResult()) {
                case COMPLETED -> R.string.status_completed;
                case INCOMPLETE -> R.string.status_incomplete;
                case SKIPPED -> R.string.status_skipped;
            };
            TextView workoutTitle = Ui.text(context, report.dayName(), 18, R.color.ui_text, true);
            workoutTitle.setMaxLines(2);
            workoutTitle.setEllipsize(TextUtils.TruncateAt.END);
            View statusBadge = Ui.statusBadge(context, getString(statusLabelRes),
                    statusStyle.fill(), statusStyle.ink(), 0);
            Ui.block(body, Ui.titleBadgeRow(context, workoutTitle, statusBadge, 8), 14);

            addReportStatRow(body, statusStyle.icon(), statusStyle.ink(), statusStyle.fill(),
                    getString(R.string.report_workout_exercises, report.checked(), report.total()), 10);
            long secs = Math.max(0, report.elapsedSeconds());
            String elapsed = String.format(java.util.Locale.ROOT, "%d:%02d:%02d",
                    secs / 3600, (secs % 3600) / 60, secs % 60);
            addReportStatRow(body, R.drawable.ic_ui_clock, R.color.ui_violet, R.color.ui_lilac,
                    getString(R.string.report_workout_elapsed, elapsed), 20);

            MaterialButton closeBtn = Ui.primaryActionButton(context, R.string.close,
                    () -> model.dismissReport(report.id(), this::reportError));
            closeBtn.setMinimumWidth(dp(124));
            var closeParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            closeParams.gravity = Gravity.END;
            body.addView(closeBtn, closeParams);
            dialog.setOnCancelListener(ignored -> model.dismissReport(report.id(), this::reportError));
        }

        reportDialog = dialog;
        Ui.showFormDialog(dialog);
        if (coach != null) coach.reportPresented(report.id());
    }

    private void addReportHeader(LinearLayout parent, ProgramIcons.Style style, CharSequence titleText) {
        Context context = parent.getContext();
        LinearLayout header = Ui.row(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        var badge = Ui.badge(context, style.icon(), style.ink(), style.fill(), 44);
        var badgeParams = new LinearLayout.LayoutParams(dp(44), dp(44));
        badgeParams.setMarginEnd(dp(12));
        header.addView(badge, badgeParams);
        TextView title = Ui.text(context, titleText, 20, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(title, true);
        Ui.weight(header, title, 0);
        Ui.block(parent, header, 0);
    }

    private void addReportDivider(LinearLayout parent) {
        View line = new View(parent.getContext());
        line.setBackgroundColor(Ui.color(parent.getContext(), R.color.ui_border));
        var params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = dp(14);
        params.bottomMargin = dp(14);
        parent.addView(line, params);
    }

    private void addReportStatRow(LinearLayout parent, int iconRes, int inkRes, int fillRes,
                                  CharSequence text, int bottomGapDp) {
        Context context = parent.getContext();
        LinearLayout row = Ui.row(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        var badge = Ui.badge(context, iconRes, inkRes, fillRes, 36);
        var badgeParams = new LinearLayout.LayoutParams(dp(36), dp(36));
        badgeParams.setMarginEnd(dp(12));
        row.addView(badge, badgeParams);
        TextView label = Ui.text(context, text, 15, R.color.ui_text, false);
        Ui.weight(row, label, 0);
        Ui.block(parent, row, bottomGapDp);
    }

    private static ProgramIcons.Style reportStatusStyle(app.trackfit.domain.model.WorkState.Result result) {
        return switch (result) {
            case COMPLETED -> new ProgramIcons.Style(R.drawable.ic_ui_check, R.color.ui_mint, R.color.ui_green);
            case INCOMPLETE -> new ProgramIcons.Style(R.drawable.ic_ui_info, R.color.ui_lilac, R.color.ui_violet);
            case SKIPPED -> new ProgramIcons.Style(R.drawable.ic_ui_close, R.color.ui_pink, R.color.ui_rose);
        };
    }

    private void reportError(String message) {
        error(message);
        detachReport();
        showReport();
    }

    private void detachReport() {
        if (reportDialog != null) reportDialog.dismiss();
        reportDialog = null;
        reportId = null;
    }

    private void countdown(LinearLayout parent, Instant expires) {
        if (expires == null) return;
        deadline = expires;
        remaining = line(parent, "");
    }

    private void tickCountdown() {
        if (remaining == null || deadline == null || !isResumed()) return;
        remaining.setText(getString(R.string.workout_remaining, model.countdown(deadline)));
        timer.postDelayed(tick, 1000);
    }

    private void confirmStopProgram(String programName) {
        Ui.confirmDialog(requireContext(),
                getString(R.string.program_stop_confirm, programName),
                R.string.cancel, null,
                R.string.program_stop, () -> model.stopProgram(this::error));
    }

    @Override
    public boolean handleUnsavedReselect() {
        if ("program_editor".equals(page)) {
            if (nameField != null) saveName();
            if (!model.hasUnsavedProgramChanges()) return false;
            confirmProgramExit(this::goHome);
            return true;
        }
        if ("day_editor".equals(page)) {
            int dayIndex = requireArguments().getInt(DAY_INDEX);
            captureDay(dayIndex);
            if (!model.hasUnsavedDayChanges()) {
                model.discardDay();
                if (!model.hasUnsavedProgramChanges()) return false;
                confirmProgramExit(this::goHome);
                return true;
            }
            confirmDayExit(dayIndex, () -> {
                if (model.hasUnsavedProgramChanges()) {
                    confirmProgramExit(this::goHome);
                } else {
                    goHome();
                }
            });
            return true;
        }
        return false;
    }

    private void confirmProgramExit(Runnable exit) {
        if (model.canSaveProgram()) {
            Ui.confirmExitDialog(requireContext(),
                    () -> model.saveProgram(exit, this::error),
                    () -> {
                        model.discardProgram();
                        exit.run();
                    });
        } else {
            Ui.confirmDialog(requireContext(),
                    getText(R.string.unsaved_incomplete_message),
                    R.string.unsaved_stay, null,
                    R.string.unsaved_exit_without_save, () -> {
                        model.discardProgram();
                        exit.run();
                    });
        }
    }

    private void confirmDayExit(int dayIndex, Runnable exit) {
        if (model.canSaveDay(dayIndex)) {
            Ui.confirmExitDialog(requireContext(),
                    () -> {
                        model.saveDay();
                        exit.run();
                    },
                    () -> {
                        model.discardDay();
                        exit.run();
                    });
        } else {
            Ui.confirmDialog(requireContext(),
                    getText(R.string.unsaved_incomplete_message),
                    R.string.unsaved_stay, null,
                    R.string.unsaved_exit_without_save, () -> {
                        model.discardDay();
                        exit.run();
                    });
        }
    }

    private void discardAndBack() {
        if ("program_editor".equals(page)) {
            if (nameField != null) saveName();
            if (model.hasUnsavedProgramChanges()) {
                confirmProgramExit(this::back);
                return;
            }
            model.discardProgram();
        }
        if ("day_editor".equals(page)) {
            int dayIndex = requireArguments().getInt(DAY_INDEX);
            captureDay(dayIndex);
            if (model.hasUnsavedDayChanges()) {
                confirmDayExit(dayIndex, this::back);
                return;
            }
            model.discardDay();
        }
        back();
    }

    private void navigateFrom(int source, int destination) {
        if (current(source)) nav().navigate(destination);
    }

    private boolean current(int destination) {
        if (!isResumed() || binding == null) return false;
        var current = nav().getCurrentDestination();
        return current != null && current.getId() == destination;
    }

    private void back() {
        if (binding != null && isResumed()) nav().popBackStack();
    }

    private void goHome() {
        if (binding != null && isResumed()) nav().popBackStack(R.id.home_screen, false);
    }

    private NavController nav() { return NavHostFragment.findNavController(this); }

    private void error(String message) {
        if (isAdded() && binding != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    private TextView heading(LinearLayout parent, String text) {
        TextView view = line(parent, text);
        view.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        androidx.core.view.ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    private TextView line(LinearLayout parent, String text) {
        TextView view = new TextView(requireContext());
        view.setText(text);
        view.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        view.setPadding(0, dp(4), 0, dp(4));
        parent.addView(view);
        return view;
    }

    private MaterialButton button(LinearLayout parent, int label, Runnable action) {
        MaterialButton button = new MaterialButton(requireContext());
        button.setText(label);
        button.setMinHeight(dp(48));
        button.setOnClickListener(view -> action.run());
        boolean horizontal = parent.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                horizontal ? 0 : LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
                horizontal ? 1 : 0);
        if (horizontal) params.setMarginEnd(dp(4));
        parent.addView(button, params);
        return button;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(row);
        return row;
    }

    private LinearLayout card(LinearLayout parent) {
        MaterialCardView surface = new MaterialCardView(requireContext());
        surface.setCardBackgroundColor(ColorStateList.valueOf(MaterialColors.getColor(parent,
                com.google.android.material.R.attr.colorSurfaceContainer)));
        surface.setRadius(dp(16));
        LinearLayout content = new LinearLayout(requireContext());
        content.setPadding(dp(14), dp(12), dp(14), dp(12));
        content.setOrientation(LinearLayout.VERTICAL);
        surface.addView(content);
        boolean horizontal = parent.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                horizontal ? dp(148) : LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        if (horizontal) params.setMarginEnd(dp(8));
        params.bottomMargin = dp(10);
        parent.addView(surface, params);
        return content;
    }

    private EditText field(LinearLayout parent, String label, String initial, int inputType) {
        TextInputLayout wrapper = new TextInputLayout(requireContext(), null,
                com.google.android.material.R.attr.textInputOutlinedStyle);
        wrapper.setHint(label);
        TextInputEditText field = new TextInputEditText(wrapper.getContext());
        field.setInputType(inputType);
        field.setText(initial);
        field.setMinHeight(dp(48));
        wrapper.addView(field);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        parent.addView(wrapper, params);
        return field;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private static String value(EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private static String clock(LocalTime time) { return time.format(DateTimeFormatter.ofPattern("HH:mm")); }
}
