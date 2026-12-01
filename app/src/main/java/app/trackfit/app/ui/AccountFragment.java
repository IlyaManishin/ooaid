package app.trackfit.app.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import app.trackfit.app.MainActivity;
import app.trackfit.app.R;
import app.trackfit.app.databinding.FragmentTrainingBinding;
import app.trackfit.app.presentation.AccountViewModel;
import app.trackfit.app.presentation.CoachViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AccountFragment extends Fragment {
    private static final String RECORD_ID = "recordId";
    private static final String OPEN_PHOTO = "openPhoto";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);
    private AccountViewModel account;
    private CoachViewModel coach;
    private LinearLayout content;
    private LinearLayout footer;
    private LinearLayout coachBar;
    private TextView coachName;
    private TextView photoStatus;
    private ImageView editorAvatar;
    private MaterialSwitch coachToggle;
    private MaterialSwitch pushToggle;
    private boolean syncingSettings;
    private Uri photo;
    private LocalDate birthday;
    private String page;
    private boolean editing;
    private boolean recordDialogOpen;
    private boolean openPhotoOnEditor;

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;
        photo = uri;
        if (photoStatus != null) photoStatus.setText(R.string.profile_photo_selected);
        displayPickedPhoto(uri);
    }

    public AccountFragment() {
        super(R.layout.fragment_training);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle saved) {
        FragmentTrainingBinding binding = FragmentTrainingBinding.bind(view);
        content = binding.trainingContent;
        footer = binding.screenFooter;
        openPhotoOnEditor = saved == null && requireArguments().getBoolean(OPEN_PHOTO);
        page = requireArguments().getString("page");
        account = new ViewModelProvider(requireActivity()).get(AccountViewModel.class);
        coach = new ViewModelProvider(requireActivity()).get(CoachViewModel.class);
        coach.state().observe(getViewLifecycleOwner(), this::renderCoach);
        account.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        account.refresh();
    }

    @Override
    public void onDestroyView() {
        content = null;
        footer = null;
        coachBar = null;
        coachName = null;
        photoStatus = null;
        editorAvatar = null;
        coachToggle = null;
        pushToggle = null;
        editing = false;
        super.onDestroyView();
    }

    private void render(AccountViewModel.State state) {
        if ("profile_editor".equals(page) && (editing || !state.loaded())) return;
        if ("settings".equals(page) && pushToggle != null) {
            syncToggle(pushToggle, state.pushEnabled());
            return;
        }
        content.removeAllViews();
        footer.removeAllViews();
        coachBar = null;
        coachName = null;
        switch (page) {
            case "profile" -> showProfile(state.profile());
            case "profile_editor" -> editProfile(state.profile());
            case "settings" -> showSettings(state.pushEnabled());
            case "records" -> showRecords(state.records());
            case "record" -> showRecord(state.records());
            default -> throw new IllegalStateException("Unknown account screen");
        }
        renderCoach(coach.state().getValue());
    }

    private void showProfile(AccountViewModel.ProfileCard profile) {
        Context context = requireContext();
        Runnable openEditor = () -> navigate(R.id.profile_editor_screen);
        Runnable openSettings = () -> navigate(R.id.settings_screen);
        Ui.brand(content, null);

        LinearLayout identity = Ui.row(context);
        identity.setGravity(Gravity.TOP);
        Ui.pad(identity, 12, 12);
        Ui.paper(identity, R.color.ui_card, 18, R.color.ui_border);

        ImageView avatar = avatar(profile);
        avatar.setContentDescription(getString(R.string.profile_choose_photo));
        var avatarParams = new LinearLayout.LayoutParams(dp(94), dp(104));
        avatarParams.setMarginEnd(dp(10));
        Ui.tap(avatar, R.color.ui_neutral, 14, 0, () -> {
            Bundle args = new Bundle();
            args.putBoolean(OPEN_PHOTO, true);
            if (isResumed()) NavHostFragment.findNavController(this).navigate(R.id.profile_editor_screen, args);
        });
        identity.addView(avatar, avatarParams);

        LinearLayout details = Ui.column(context);
        String displayName = profile.name().isEmpty() ? getString(R.string.profile_default_name) : profile.name();
        TextView title = Ui.text(context, displayName, 23, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(title, true);
        Ui.block(details, title, 8);
        String gender = getString(R.string.profile_sex_value, sexOptions()[profile.sex()]);
        profileDetail(details, R.drawable.ic_ui_person, gender, openEditor);
        String age = getString(R.string.profile_age_value, profile.age() == null
                ? getString(R.string.profile_unspecified) : Integer.toString(profile.age()));
        profileDetail(details, R.drawable.ic_ui_calendar, age, openEditor);
        coachName = profileDetail(details, R.drawable.ic_tab_coach, getString(R.string.ui_profile_no_coach),
                this::openCoachSelection);
        Ui.weight(identity, details, 0);
        Ui.block(content, identity, 12);

        LinearLayout shortcuts = Ui.row(context);
        shortcuts.setGravity(Gravity.TOP);
        Ui.weight(shortcuts, profileShortcut(R.string.profile_records, R.string.ui_profile_records_hint,
                R.drawable.ic_ui_trophy, R.color.ui_mint, R.color.ui_green, () -> navigate(R.id.records_screen)), 8);
        Ui.weight(shortcuts, profileShortcut(R.string.profile_settings, R.string.ui_profile_settings_hint,
                R.drawable.ic_ui_settings, R.color.ui_neutral, R.color.ui_gray_action, openSettings), 0);
        Ui.block(content, shortcuts, 12);

        LinearLayout edit = Ui.row(context);
        edit.setMinimumHeight(dp(52));
        Ui.pad(edit, 12, 8);
        Ui.tap(edit, R.color.ui_lilac, 14, R.color.ui_border, openEditor);
        edit.addView(Ui.icon(context, R.drawable.ic_ui_edit, R.color.ui_violet, 22));
        TextView label = Ui.text(context, getString(R.string.profile_edit), 14, R.color.ui_violet, true);
        Ui.pad(label, 10, 0);
        Ui.weight(edit, label, 0);
        edit.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_violet, 20));
        Ui.block(content, edit, 0);
    }

    private TextView profileDetail(LinearLayout parent, int icon, String label, Runnable open) {
        Context context = parent.getContext();
        LinearLayout row = Ui.row(context);
        row.setMinimumHeight(dp(48));
        Ui.pad(row, 6, 4);
        Ui.tap(row, R.color.ui_neutral, 10, 0, open);
        row.addView(Ui.icon(context, icon, R.color.ui_muted, 18));
        TextView value = Ui.text(context, label, 13, R.color.ui_text, false);
        Ui.pad(value, 6, 0);
        Ui.weight(row, value, 0);
        row.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 16));
        Ui.block(parent, row, 4);
        return value;
    }

    private LinearLayout profileShortcut(int title, int hint, int icon, int fill, int ink, Runnable action) {
        Context context = requireContext();
        LinearLayout shortcut = Ui.column(context);
        Ui.pad(shortcut, 12, 12);
        Ui.tap(shortcut, fill, 16, R.color.ui_border, action);
        shortcut.setMinimumHeight(dp(112));
        shortcut.addView(Ui.icon(context, icon, ink, 24));
        TextView caption = Ui.text(context, getString(title), 15, R.color.ui_text, true);
        Ui.pad(caption, 0, 4);
        LinearLayout row = Ui.row(context);
        Ui.weight(row, caption, 0);
        row.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 16));
        Ui.block(shortcut, row, 0);
        shortcut.addView(Ui.text(context, getString(hint), 12, R.color.ui_muted, false));
        return shortcut;
    }

    private void editProfile(AccountViewModel.ProfileCard profile) {
        editing = true;
        backAndTitle(R.string.profile_edit_title);
        Context context = requireContext();

        editorAvatar = avatar(profile);
        Ui.tap(editorAvatar, R.color.ui_neutral, 22, 0, this::choosePhoto);
        editorAvatar.setContentDescription(getString(R.string.profile_choose_photo));
        var avatarParams = new LinearLayout.LayoutParams(dp(120), dp(120));
        avatarParams.gravity = Gravity.CENTER_HORIZONTAL;
        avatarParams.topMargin = dp(12);
        avatarParams.bottomMargin = dp(12);
        content.addView(editorAvatar, avatarParams);
        photoStatus = Ui.text(context, getString(photo == null ? R.string.profile_avatar_hint
                : R.string.profile_photo_selected), 13, R.color.ui_muted, false);
        photoStatus.setGravity(Gravity.CENTER);
        Ui.block(content, photoStatus, 22);
        if (photo != null) displayPickedPhoto(photo);

        EditText name = field(content, R.string.profile_name, profile.name());
        name.setSingleLine(true);
        name.setMinHeight(dp(48));
        Ui.limitLength(name, AccountViewModel.MAX_PROFILE_NAME_LENGTH,
                () -> name.setError(getString(R.string.profile_name_too_long, AccountViewModel.MAX_PROFILE_NAME_LENGTH)));

        Spinner sex = new Spinner(context, Spinner.MODE_DROPDOWN);
        sex.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, sexOptions()));
        sex.setSelection(profile.sex());
        sex.setId(View.generateViewId());
        sex.setBackground(null);
        sex.setMinimumHeight(dp(48));
        sex.setPaddingRelative(dp(8), 0, dp(36), 0);
        FrameLayout sexField = new FrameLayout(context);
        Ui.paper(sexField, R.color.ui_card, 22, R.color.ui_border);
        sexField.addView(sex, new FrameLayout.LayoutParams(-1, -2));
        ImageView expand = Ui.icon(context, R.drawable.ic_ui_expand, R.color.ui_muted, 18);
        var expandParams = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.END | Gravity.CENTER_VERTICAL);
        expandParams.setMarginEnd(dp(14));
        sexField.addView(expand, expandParams);
        profileCaption(R.string.profile_sex, sex);
        Ui.block(content, sexField, 16);

        birthday = profile.birthday();
        LinearLayout dateField = Ui.column(context);
        dateField.setId(View.generateViewId());
        profileCaption(R.string.profile_birthdate_label, dateField);
        LinearLayout dateRow = Ui.row(context);
        dateRow.setMinimumHeight(dp(48));
        Ui.pad(dateRow, 14, 6);
        TextView date = Ui.text(context, dateLabel(), 15, R.color.ui_text, false);
        Ui.weight(dateRow, date, 8);
        dateRow.addView(Ui.icon(context, R.drawable.ic_ui_calendar, R.color.ui_muted, 20));
        Ui.block(dateField, dateRow, 0);
        View rule = new View(context);
        rule.setBackgroundColor(Ui.color(context, R.color.ui_border));
        var ruleParams = new LinearLayout.LayoutParams(-1, dp(1));
        ruleParams.setMargins(dp(14), 0, dp(14), 0);
        dateField.addView(rule, ruleParams);
        TextView clear = Ui.text(context, getString(R.string.profile_clear_date), 13, R.color.ui_danger_text, true);
        clear.setGravity(Gravity.CENTER);
        clear.setMinimumHeight(dp(40));
        Ui.pad(clear, 14, 4);
        Ui.tap(clear, R.color.ui_card, 14, 0, () -> {
            birthday = null;
            date.setText(dateLabel());
        });
        var clearParams = new LinearLayout.LayoutParams(-2, -2);
        clearParams.gravity = Gravity.END;
        clearParams.setMarginEnd(dp(2));
        dateField.addView(clear, clearParams);
        Ui.tap(dateField, R.color.ui_card, 22, R.color.ui_border, () -> chooseBirthday(date));
        dateField.setClipToOutline(true);
        Ui.block(content, dateField, 0);

        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.outlinedButton(context, R.string.save, 0, R.color.ui_save_black,
                R.color.ui_card, 0, () -> account.saveProfile(value(name), sex.getSelectedItemPosition(),
                        birthday, photo, this::back, this::error)), 0);
        if (openPhotoOnEditor) {
            openPhotoOnEditor = false;
            choosePhoto();
        }
    }

    private void profileCaption(int label, View field) {
        TextView caption = Ui.text(requireContext(), getString(label), 13, R.color.ui_muted, false);
        caption.setLabelFor(field.getId());
        Ui.block(content, caption, 4);
    }

    private void chooseBirthday(TextView date) {
        LocalDate today = account.today();
        LocalDate selected = birthday == null || birthday.isAfter(today) ? today : birthday;
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (view, year, month, day) -> {
            birthday = LocalDate.of(year, month + 1, day);
            date.setText(dateLabel());
        }, selected.getYear(), selected.getMonthValue() - 1, selected.getDayOfMonth());
        picker.getDatePicker().setMaxDate(today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        picker.show();
    }

    private void displayPickedPhoto(Uri uri) {
        if (editorAvatar == null) return;
        ImageView preview = editorAvatar;
        account.previewPhoto(uri, bitmap -> {
            if (editorAvatar != preview || !uri.equals(photo)) return;
            preview.setImageTintList(null);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Ui.pad(preview, 0, 0);
            preview.setImageBitmap(bitmap);
        });
    }

    private void choosePhoto() {
        photoPicker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
    }

    private void openCoachSelection() {
        ((MainActivity) requireActivity()).showCoachSelection();
    }

    private void showSettings(boolean pushEnabled) {
        backAndTitle(R.string.profile_settings);
        CoachViewModel.State coachState = coach.state().getValue();
        boolean coachEnabled = coachState == null || coachState.selected() != null;
        coachToggle = settingsSwitch(R.string.tab_coach, coachEnabled,
                (view, checked) -> coach.setCoachEnabled(checked), 10);
        pushToggle = settingsSwitch(R.string.profile_push, pushEnabled,
                (view, checked) -> account.setPushEnabled(checked, message -> {
                    if (pushToggle == view) syncToggle(pushToggle, account.state().getValue().pushEnabled());
                    error(message);
                    account.refresh();
                }), 0);
    }

    private MaterialSwitch settingsSwitch(int label, boolean checked,
                                android.widget.CompoundButton.OnCheckedChangeListener listener, int gap) {
        Context context = requireContext();
        LinearLayout row = Ui.row(context);
        row.setMinimumHeight(dp(52));
        Ui.pad(row, 14, 4);
        Ui.paper(row, R.color.ui_card, 16, R.color.ui_border);
        MaterialSwitch toggle = new MaterialSwitch(context);
        toggle.setText(label);
        toggle.setTextSize(16);
        toggle.setTextColor(Ui.color(context, R.color.ui_text));
        toggle.setMinHeight(dp(48));
        toggle.setThumbTintList(toggleColors(context, R.color.ui_switch_thumb_off, R.color.ui_switch_thumb_on));
        toggle.setTrackTintList(toggleColors(context, R.color.ui_switch_track_off, R.color.ui_switch_track_on));
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener((view, value) -> {
            if (!syncingSettings) listener.onCheckedChanged(view, value);
        });
        Ui.weight(row, toggle, 0);
        Ui.block(content, row, gap);
        return toggle;
    }

    private static ColorStateList toggleColors(Context context, int off, int on) {
        return new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{Ui.color(context, on), Ui.color(context, off)});
    }

    private void syncToggle(MaterialSwitch toggle, boolean checked) {
        if (toggle.isChecked() == checked) return;
        syncingSettings = true;
        try {
            toggle.setChecked(checked);
        } finally {
            syncingSettings = false;
        }
    }

    private void showRecords(List<AccountViewModel.Record> records) {
        Context context = requireContext();
        addCoachBar();
        backAndTitle(R.string.record_title);
        if (records.isEmpty()) {
            LinearLayout empty = Ui.column(context);
            Ui.pad(empty, 14, 14);
            Ui.paper(empty, R.color.ui_card, 16, R.color.ui_border);
            empty.addView(Ui.badge(context, R.drawable.ic_ui_trophy, R.color.ui_green, R.color.ui_mint, 44));
            TextView hint = Ui.text(context, getString(R.string.ui_records_empty), 14, R.color.ui_muted, false);
            Ui.pad(hint, 0, 8);
            empty.addView(hint);
            Ui.block(content, empty, 0);
        }
        for (var record : records) {
            LinearLayout card = Ui.row(context);
            Ui.pad(card, 14, 12);
            Ui.tap(card, R.color.ui_card, 16, R.color.ui_border, () -> {
                Bundle arguments = new Bundle();
                arguments.putString(RECORD_ID, record.id().toString());
                if (isResumed()) NavHostFragment.findNavController(this).navigate(R.id.record_screen, arguments);
            });
            LinearLayout copy = Ui.column(context);
            Ui.block(copy, Ui.text(context, record.exercise(), 17, R.color.ui_text, true), 3);
            List<String> parameters = new ArrayList<>();
            for (var parameter : record.parameters()) {
                parameters.add(getString(R.string.field_value, parameter.name(), parameter.value()));
            }
            if (!parameters.isEmpty()) {
                Ui.block(copy, Ui.text(context, String.join(getString(R.string.ui_separator), parameters), 14,
                        R.color.ui_muted, false), 4);
            }
            LinearLayout date = Ui.row(context);
            date.addView(Ui.icon(context, R.drawable.ic_ui_calendar, R.color.ui_muted, 16));
            String formattedDate = record.date().format(DATE);
            TextView dateLabel = Ui.text(context, formattedDate, 13, R.color.ui_muted, false);
            Ui.pad(dateLabel, 5, 0);
            dateLabel.setContentDescription(getString(R.string.record_date, formattedDate));
            date.addView(dateLabel);
            Ui.block(copy, date, 0);
            Ui.weight(card, copy, 8);
            card.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 22));
            Ui.block(content, card, 8);
        }
        footer.setVisibility(View.VISIBLE);
        MaterialButton add = Ui.button(context, R.string.record_add, R.drawable.ic_ui_add, R.color.ui_mint,
                R.color.ui_green, () -> editRecord(null));
        Ui.stroke(add, R.color.ui_green);
        Ui.block(footer, add, 0);
    }

    private void showRecord(List<AccountViewModel.Record> records) {
        Context context = requireContext();
        backAndTitle(R.string.record_title);
        addCoachBar();
        UUID id = UUID.fromString(requireArguments().getString(RECORD_ID));
        for (var record : records) {
            if (!record.id().equals(id)) continue;
            TextView title = Ui.text(context, record.exercise(), 22, R.color.ui_text, true);
            ViewCompat.setAccessibilityHeading(title, true);
            Ui.block(content, title, 8);
            for (var parameter : record.parameters()) {
                Ui.block(content, Ui.text(context,
                        getString(R.string.field_value, parameter.name(), parameter.value()),
                        15, R.color.ui_muted, false), 4);
            }
            Ui.block(content, Ui.text(context,
                    getString(R.string.record_date, record.date().format(DATE)),
                    15, R.color.ui_muted, false), 16);
            Ui.block(content, Ui.outlinedButton(context, R.string.record_edit, 0,
                    R.color.ui_card, R.color.ui_text, R.color.ui_gray_stroke, () -> editRecord(record)), 8);
            Ui.block(content, Ui.outlinedButton(context, R.string.record_delete, 0,
                    R.color.ui_danger_fill, R.color.ui_danger_text, R.color.ui_border,
                    () -> confirmRecordDeletion(record)), 0);
        }
    }

    private void confirmRecordDeletion(AccountViewModel.Record record) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.record_delete_confirm, record.exercise()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, button) ->
                        account.deleteRecord(record.id(), this::back, this::error))
                .show();
    }

    private record ParameterInputs(EditText name, EditText value) {}

    private void editRecord(AccountViewModel.Record record) {
        if (recordDialogOpen) return;
        recordDialogOpen = true;
        Context context = requireContext();
        LinearLayout form = Ui.column(context);
        Ui.pad(form, 16, 12);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);
        AlertDialog modal = Ui.formDialog(scroll);
        modal.setOnDismissListener(ignored -> recordDialogOpen = false);
        Ui.dialogHeader(form, record == null ? R.string.record_add : R.string.record_edit, modal::dismiss);

        EditText exercise = formField(form, R.string.record_exercise, record == null ? "" : record.exercise());
        divider(form);
        TextView heading = Ui.text(context, getString(R.string.record_parameters), 15, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(heading, true);
        Ui.block(form, heading, 8);
        LinearLayout rows = Ui.column(context);
        Ui.block(form, rows, 0);
        List<ParameterInputs> parameters = new ArrayList<>();
        if (record != null) {
            for (var param : record.parameters()) addParameter(rows, parameters, param.name(), param.value());
        }
        TextView parametersError = Ui.text(context, getString(R.string.record_need_at_least_one_parameter),
                14, R.color.ui_danger_text, false);
        parametersError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        parametersError.setVisibility(View.GONE);
        Ui.block(form, Ui.button(context, R.string.record_add_parameter, R.drawable.ic_ui_add,
                R.color.ui_card, R.color.ui_green, () -> {
                    addParameter(rows, parameters, "", "");
                    parametersError.setVisibility(View.GONE);
                }), 0);
        Ui.block(form, parametersError, 0);
        divider(form);

        LinearLayout actions = Ui.row(context);
        Ui.weight(actions, Ui.button(context, R.string.cancel, 0, R.color.ui_lilac,
                R.color.ui_text, modal::dismiss), 8);
        MaterialButton save = Ui.button(context, R.string.save, 0, R.color.ui_mint, R.color.ui_green, () -> {});
        save.setOnClickListener(view -> {
            if (parameters.isEmpty()) {
                parametersError.setVisibility(View.VISIBLE);
                return;
            }
            var values = new ArrayList<AccountViewModel.Parameter>();
            for (var input : parameters) {
                values.add(new AccountViewModel.Parameter(value(input.name()), value(input.value())));
            }
            save.setEnabled(false);
            account.saveRecord(record == null ? null : record.id(), value(exercise), values, modal::dismiss, message -> {
                save.setEnabled(true);
                error(message);
            });
        });
        Ui.weight(actions, save, 0);
        Ui.block(form, actions, 0);

        form.setFocusableInTouchMode(true);
        form.requestFocus();
        Ui.showFormDialog(modal);
    }

    private void divider(LinearLayout parent) {
        View line = new View(parent.getContext());
        line.setBackgroundColor(Ui.color(parent.getContext(), R.color.ui_border));
        var params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = dp(10);
        params.bottomMargin = dp(10);
        parent.addView(line, params);
    }

    private EditText formField(LinearLayout parent, int label, String initial) {
        Context context = parent.getContext();
        TextView caption = Ui.text(context, getString(label), 13, R.color.ui_muted, false);
        EditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        caption.setLabelFor(field.getId());
        Ui.block(parent, caption, 4);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setText(initial);
        field.setTextSize(15);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setMinHeight(dp(48));
        field.setSelectAllOnFocus(true);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused},
                Ui.surface(context, R.color.ui_neutral, 10, R.color.ui_green_border));
        background.addState(new int[]{}, Ui.surface(context, R.color.ui_neutral, 10, R.color.ui_border));
        field.setBackground(background);
        field.setBackgroundTintList(null);
        Ui.pad(field, 10, 8);
        Ui.block(parent, field, 0);
        return field;
    }

    private void addParameter(LinearLayout rows, List<ParameterInputs> inputs, String name, String value) {
        Context context = rows.getContext();
        LinearLayout pair = Ui.row(context);
        pair.setGravity(Gravity.BOTTOM);
        LinearLayout key = Ui.column(context);
        LinearLayout amount = Ui.column(context);
        var parameter = new ParameterInputs(formField(key, R.string.record_parameter_name, name),
                formField(amount, R.string.record_parameter_value, value));
        inputs.add(parameter);
        Ui.weight(pair, key, 8);
        Ui.weight(pair, amount, 4);
        pair.addView(Ui.iconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                R.color.ui_muted, R.color.ui_card, () -> {
                    inputs.remove(parameter);
                    rows.removeView(pair);
                }));
        Ui.block(rows, pair, 8);
    }

    private ImageView avatar(AccountViewModel.ProfileCard profile) {
        Context context = requireContext();
        ImageView avatar = new ImageView(context);
        avatar.setContentDescription(getString(R.string.profile_avatar));
        Ui.paper(avatar, R.color.ui_neutral, 14, 0);
        avatar.setClipToOutline(true);
        if (profile.avatar() == null) {
            avatar.setImageResource(R.drawable.ic_ui_person);
            avatar.setImageTintList(ColorStateList.valueOf(Ui.color(context, R.color.ui_muted)));
            avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Ui.pad(avatar, 20, 20);
        } else {
            avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
            avatar.setImageBitmap(profile.avatar());
        }
        return avatar;
    }

    private void addCoachBar() {
        coachBar = Ui.row(requireContext());
        Ui.block(content, coachBar, 10);
    }

    private void renderCoach(CoachViewModel.State state) {
        if (coachToggle != null && state != null && !state.cards().isEmpty()) {
            syncToggle(coachToggle, state.selected() != null);
        }
        if (coachBar != null) CoachBar.render(coachBar, state, coach::dismiss, coach::replayLastLine);
        if (coachName != null) {
            coachName.setText(state == null || state.selected() == null ? getString(R.string.ui_profile_no_coach)
                    : getString(R.string.profile_trainer, state.selected().name()));
        }
    }

    private String dateLabel() {
        return birthday == null ? getString(R.string.profile_date_unspecified) : birthday.format(DATE);
    }

    private String[] sexOptions() {
        return new String[]{getString(R.string.profile_unspecified), getString(R.string.profile_male),
                getString(R.string.profile_female)};
    }

    private void backAndTitle(int title) {
        ScreenHeader.addTo(content, getString(title), this::back);
    }

    private EditText field(LinearLayout parent, int label, String value) {
        return Ui.formField(parent, getString(label), getString(label), value,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, R.color.ui_card, 22);
    }

    private static String value(EditText input) { return input.getText() == null ? "" : input.getText().toString(); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void navigate(int id) { if (isResumed()) NavHostFragment.findNavController(this).navigate(id); }
    private void back() { if (isResumed()) NavHostFragment.findNavController(this).popBackStack(); }
    private void error(String message) {
        if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}
