package app.trackfit.app.ui;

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

public final class AccountFragment extends Fragment implements UnsavedChangesGuard {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);
    private AccountViewModel account;
    private CoachViewModel coach;
    private LinearLayout content;
    private LinearLayout footer;
    private LinearLayout coachBar;
    private TextView coachName;
    private ImageView editorAvatar;
    private View avatarHintView;
    private View avatarActionsRow;
    private MaterialSwitch coachToggle;
    private MaterialSwitch pushToggle;
    private boolean syncingSettings;
    private Uri photo;
    private Uri sourcePhoto;
    private boolean removePhoto;
    private LocalDate birthday;
    private String draftName = "";
    private int draftSex;
    private boolean profileDraftInitialized;
    private AccountViewModel.ProfileCard initialProfile;
    private EditText profileNameField;
    private String page;
    private boolean editing;
    private boolean recordDialogOpen;

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;
        sourcePhoto = uri;
        account.validateAndLoadPhotoForCrop(uri,
                bitmap -> AvatarCropDialog.show(requireContext(), bitmap, cropped -> {
                    photo = cropped;
                    removePhoto = false;
                    displayPickedPhoto(cropped);
                    updatePhotoControls();
                }, () -> error(getString(R.string.profile_photo_error))),
                () -> new MaterialAlertDialogBuilder(requireContext())
                        .setMessage(R.string.profile_photo_too_small)
                        .setPositiveButton(R.string.done, null)
                        .show(),
                () -> error(getString(R.string.profile_photo_error)));
    }

    public AccountFragment() {
        super(R.layout.fragment_training);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle saved) {
        FragmentTrainingBinding binding = FragmentTrainingBinding.bind(view);
        content = binding.trainingContent;
        footer = binding.screenFooter;
        page = requireArguments().getString("page");
        account = new ViewModelProvider(requireActivity()).get(AccountViewModel.class);
        coach = new ViewModelProvider(requireActivity()).get(CoachViewModel.class);
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new androidx.activity.OnBackPressedCallback("profile_editor".equals(page)) {
                    @Override public void handleOnBackPressed() { requestProfileExit(); }
                });
        coach.state().observe(getViewLifecycleOwner(), this::renderCoach);
        account.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        account.refresh();
    }

    @Override
    public void onPause() {
        if ("profile_editor".equals(page) && profileNameField != null) {
            draftName = value(profileNameField);
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        content = null;
        footer = null;
        coachBar = null;
        coachName = null;
        editorAvatar = null;
        avatarHintView = null;
        avatarActionsRow = null;
        profileNameField = null;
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
            default -> throw new IllegalStateException("Unknown account screen");
        }
        renderCoach(coach.state().getValue());
    }

    private void showProfile(AccountViewModel.ProfileCard profile) {
        Context context = requireContext();
        Runnable openEditor = () -> navigate(R.id.profile_editor_screen);
        Runnable openSettings = () -> navigate(R.id.settings_screen);
        Ui.brand(content, getString(R.string.tab_profile), null);

        LinearLayout identity = Ui.column(context);
        Ui.pad(identity, 12, 12);
        Ui.paper(identity, R.color.ui_card, 18, R.color.ui_border);

        LinearLayout topRow = Ui.row(context);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        int avatarSize = dp(128);
        ImageView avatar = avatar(profile);
        var avatarParams = new LinearLayout.LayoutParams(avatarSize, avatarSize);
        avatarParams.setMarginEnd(dp(12));
        Ui.paper(avatar, R.color.ui_neutral, 16, 0);
        topRow.addView(avatar, avatarParams);

        LinearLayout details = Ui.column(context);
        boolean hasName = !profile.name().isEmpty();
        String displayName = hasName ? profile.name() : getString(R.string.profile_default_name);
        TextView title = Ui.text(context, displayName, hasName ? 22 : 17,
                hasName ? R.color.ui_text : R.color.ui_muted, hasName);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ViewCompat.setAccessibilityHeading(title, true);
        title.setPaddingRelative(dp(4), 0, 0, 0);
        Ui.block(details, title, 8);

        String gender = getString(R.string.profile_sex_value, sexOptions()[profile.sex()]);
        int sexIcon = profile.sex() == 1 ? R.drawable.ic_gender_male
                : profile.sex() == 2 ? R.drawable.ic_gender_female : R.drawable.ic_gender_symbol;
        profileBadgeRow(details, sexIcon, gender, 6);
        String age = getString(R.string.profile_age_value, profile.age() == null
                ? getString(R.string.profile_unspecified) : Integer.toString(profile.age()));
        profileBadgeRow(details, R.drawable.ic_ui_calendar, age, 6);
        coachName = profileCoachRow(details, getString(R.string.ui_profile_no_coach), this::openCoachSelection);

        var detailsParams = new LinearLayout.LayoutParams(0, -2, 1f);
        topRow.addView(details, detailsParams);
        identity.addView(topRow);
        Ui.block(content, identity, 12);

        LinearLayout shortcuts = Ui.row(context);
        shortcuts.setGravity(Gravity.CENTER_VERTICAL);
        Ui.weight(shortcuts, profileShortcut(R.string.profile_records,
                R.drawable.ic_ui_trophy, R.color.ui_yellow_fill, R.color.ui_yellow_ink,
                R.color.ui_yellow_ink, R.color.ui_yellow_ink, () -> navigate(R.id.records_screen)), 8);
        Ui.weight(shortcuts, profileShortcut(R.string.profile_settings,
                R.drawable.ic_ui_settings, R.color.ui_neutral, R.color.ui_gray_action,
                R.color.ui_text, R.color.ui_muted, openSettings), 0);
        Ui.block(content, shortcuts, 12);

        LinearLayout edit = Ui.row(context);
        edit.setMinimumHeight(dp(52));
        Ui.pad(edit, 12, 8);
        Ui.tap(edit, R.color.ui_blue, 14, R.color.ui_border, openEditor);
        edit.addView(Ui.icon(context, R.drawable.ic_ui_edit, R.color.ui_ocean, 22));
        TextView label = Ui.text(context, getString(R.string.profile_edit), 15, R.color.ui_ocean, true);
        label.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(label, 10, 0);
        Ui.weight(edit, label, 0);
        edit.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_ocean, 20));
        Ui.block(content, edit, 0);
    }

    private void profileBadgeRow(LinearLayout parent, int icon, String label, int bottomMarginDp) {
        Context context = parent.getContext();
        LinearLayout row = Ui.row(context);
        row.setMinimumHeight(dp(38));
        row.setPaddingRelative(dp(10), dp(4), dp(10), dp(4));
        Ui.paper(row, R.color.ui_neutral, 10, 0);
        row.addView(Ui.icon(context, icon, R.color.ui_muted, 18));
        TextView value = Ui.text(context, label, 14, R.color.ui_text, false);
        value.setSingleLine(true);
        value.setEllipsize(android.text.TextUtils.TruncateAt.END);
        value.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(value, 8, 0);
        Ui.weight(row, value, 0);
        Ui.block(parent, row, bottomMarginDp);
    }

    private TextView profileCoachRow(LinearLayout parent, String label, Runnable open) {
        Context context = parent.getContext();
        LinearLayout row = Ui.row(context);
        row.setMinimumHeight(dp(38));
        row.setPaddingRelative(dp(10), dp(4), dp(10), dp(4));
        Ui.tap(row, R.color.ui_neutral, 10, 0, open);
        row.addView(Ui.icon(context, R.drawable.ic_tab_coach, R.color.ui_muted, 18));
        TextView value = Ui.text(context, label, 14, R.color.ui_text, false);
        value.setSingleLine(true);
        value.setEllipsize(android.text.TextUtils.TruncateAt.END);
        value.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(value, 8, 0);
        Ui.weight(row, value, 0);
        row.addView(Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 20));
        Ui.block(parent, row, 0);
        return value;
    }

    private LinearLayout profileShortcut(int title, int icon, int fill, int ink,
                                         int titleColor, int chevronColor, Runnable action) {
        Context context = requireContext();
        LinearLayout shortcut = Ui.row(context);
        shortcut.setGravity(Gravity.CENTER_VERTICAL);
        shortcut.setMinimumHeight(dp(56));
        Ui.pad(shortcut, 12, 12);
        Ui.tap(shortcut, fill, 16, R.color.ui_border, action);
        Ui.inline(shortcut, Ui.icon(context, icon, ink, 22), 8);
        TextView caption = Ui.text(context, getString(title), 16, titleColor, true);
        caption.setGravity(Gravity.CENTER_VERTICAL);
        Ui.weight(shortcut, caption, 4);
        shortcut.addView(Ui.icon(context, R.drawable.ic_ui_chevron, chevronColor, 20));
        return shortcut;
    }

    private void editProfile(AccountViewModel.ProfileCard profile) {
        editing = true;
        initialProfile = profile;
        if (!profileDraftInitialized) {
            draftName = profile.name();
            draftSex = profile.sex();
            birthday = profile.birthday();
            removePhoto = false;
            photo = null;
            profileDraftInitialized = true;
        }
        backAndTitle(R.string.profile_edit_title);
        Context context = requireContext();

        FrameLayout avatarSlot = new FrameLayout(context);
        avatarSlot.setMinimumHeight(dp(176));
        LinearLayout avatarBox = Ui.column(context);
        avatarBox.setGravity(Gravity.CENTER_HORIZONTAL);
        editorAvatar = avatar(profile);
        if (removePhoto) resetAvatarPlaceholder();
        Ui.tap(editorAvatar, R.color.ui_neutral, 22, 0, this::choosePhoto);
        editorAvatar.setContentDescription(getString(R.string.profile_choose_photo));
        var avatarParams = new LinearLayout.LayoutParams(dp(120), dp(120));
        avatarParams.bottomMargin = dp(6);
        avatarBox.addView(editorAvatar, avatarParams);
        if (photo != null) displayPickedPhoto(photo);

        FrameLayout controlsSlot = new FrameLayout(context);
        var controlsParams = new LinearLayout.LayoutParams(-2, dp(48));
        controlsParams.gravity = Gravity.CENTER_HORIZONTAL;

        TextView tapHint = Ui.text(context, getString(R.string.profile_tap_avatar_hint), 14, R.color.ui_hint, false);
        tapHint.setSingleLine(true);
        tapHint.setGravity(Gravity.CENTER);
        Ui.pad(tapHint, 8, 4);
        tapHint.setOnClickListener(v -> choosePhoto());
        avatarHintView = tapHint;
        controlsSlot.addView(tapHint, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        LinearLayout actionsRow = Ui.row(context);
        actionsRow.setGravity(Gravity.CENTER);
        android.widget.ImageButton cropBtn = avatarControlButton(context, R.drawable.ic_ui_crop,
                R.string.profile_crop_photo_action, R.color.ui_muted, R.color.ui_neutral, this::cropCurrentPhoto);
        android.widget.ImageButton deleteBtn = avatarControlButton(context, R.drawable.ic_ui_delete,
                R.string.profile_delete_photo, R.color.ui_rose, R.color.ui_pink, this::confirmDeletePhoto);
        var cropParams = new LinearLayout.LayoutParams(dp(44), dp(44));
        cropParams.setMarginEnd(dp(16));
        actionsRow.addView(cropBtn, cropParams);
        actionsRow.addView(deleteBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        avatarActionsRow = actionsRow;
        controlsSlot.addView(actionsRow, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        avatarBox.addView(controlsSlot, controlsParams);
        updatePhotoControls();

        var slotParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        avatarSlot.addView(avatarBox, slotParams);
        Ui.block(content, avatarSlot, 16);

        LinearLayout nameBlock = Ui.column(context);
        LinearLayout nameInputRow = Ui.row(context);
        nameInputRow.setMinimumHeight(dp(48));
        TextInputEditText name = new TextInputEditText(context);
        name.setId(View.generateViewId());
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setHint(R.string.profile_name_hint);
        name.setHintTextColor(Ui.color(context, R.color.ui_hint));
        name.setText(draftName);
        name.setTextSize(16);
        name.setTextColor(Ui.color(context, R.color.ui_text));
        name.setSingleLine(true);
        name.setMinHeight(dp(48));
        name.setBackground(null);
        name.setBackgroundTintList(null);
        Ui.pad(name, 14, 10);
        Ui.weight(nameInputRow, name, 4);
        profileNameField = name;

        TextView alertBadge = new TextView(context);
        alertBadge.setText("!");
        alertBadge.setTextSize(15);
        alertBadge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        alertBadge.setTextColor(0xFFFFFFFF);
        alertBadge.setGravity(Gravity.CENTER);
        var badgeBg = new android.graphics.drawable.GradientDrawable();
        badgeBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        badgeBg.setColor(Ui.color(context, R.color.ui_warning_border));
        alertBadge.setBackground(badgeBg);
        alertBadge.setVisibility(View.GONE);
        var badgeParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        badgeParams.setMarginEnd(dp(14));
        nameInputRow.addView(alertBadge, badgeParams);
        Ui.notchedContainer(nameBlock, R.string.profile_name, 22, nameInputRow, 0);

        LinearLayout warningBubble = createNameWarningBubble(context);
        warningBubble.setVisibility(View.GONE);
        Ui.block(nameBlock, warningBubble, 0);
        Ui.block(content, nameBlock, 16);

        final boolean[] warningShown = {false};
        Ui.limitLength(name, AccountViewModel.MAX_PROFILE_NAME_LENGTH, () -> {
            if (!warningShown[0]) {
                warningShown[0] = true;
                alertBadge.setVisibility(View.VISIBLE);
                warningBubble.setVisibility(View.VISIBLE);
            }
        });
        name.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(android.text.Editable s) {
                draftName = s.toString();
                if (warningShown[0] && Character.codePointCount(s, 0, s.length()) < AccountViewModel.MAX_PROFILE_NAME_LENGTH) {
                    warningShown[0] = false;
                    alertBadge.setVisibility(View.GONE);
                    warningBubble.setVisibility(View.GONE);
                }
            }
        });

        FrameLayout sexRow = buildGenderToggle(context);
        Ui.notchedContainer(content, R.string.profile_sex, 22, sexRow, 16);

        LinearLayout dateField = Ui.column(context);
        LinearLayout dateRow = Ui.row(context);
        dateRow.setMinimumHeight(dp(48));
        Ui.pad(dateRow, 14, 6);
        TextView date = Ui.text(context, dateLabel(), 16, R.color.ui_text, false);
        Ui.weight(dateRow, date, 8);
        dateRow.addView(Ui.icon(context, R.drawable.ic_ui_calendar, R.color.ui_muted, 20));
        Ui.block(dateField, dateRow, 0);
        View rule = new View(context);
        rule.setBackgroundColor(Ui.color(context, R.color.ui_border));
        var ruleParams = new LinearLayout.LayoutParams(-1, dp(1));
        ruleParams.setMargins(dp(14), 0, dp(14), 0);
        dateField.addView(rule, ruleParams);
        TextView clear = Ui.text(context, getString(R.string.profile_clear_date), 14, R.color.ui_rose, true);
        clear.setGravity(Gravity.CENTER);
        clear.setMinimumHeight(dp(40));
        Ui.pad(clear, 14, 4);
        Ui.tap(clear, 0, 14, 0, () -> Ui.confirmDialog(requireContext(),
                getString(R.string.profile_clear_date_confirm),
                R.string.cancel, null,
                R.string.profile_clear_date_action, () -> {
                    birthday = null;
                    date.setText(dateLabel());
                }));
        var clearParams = new LinearLayout.LayoutParams(-2, -2);
        clearParams.gravity = Gravity.END;
        clearParams.setMarginEnd(dp(2));
        dateField.addView(clear, clearParams);
        Ui.tap(dateField, 0, 22, 0, () -> chooseBirthday(date));
        Ui.notchedContainer(content, R.string.profile_birthdate_label, 22, dateField, 0);

        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.primaryActionButton(context, R.string.save,
                () -> saveProfileAnd(this::back)), 0);
    }

    private void saveProfileAnd(Runnable onSaved) {
        String nameValue = profileNameField != null ? value(profileNameField) : draftName;
        account.saveProfile(nameValue, draftSex, birthday, photo, removePhoto, () -> {
            resetProfileDraft();
            onSaved.run();
        }, this::error);
    }

    private void resetProfileDraft() {
        profileDraftInitialized = false;
        photo = null;
        sourcePhoto = null;
        removePhoto = false;
        initialProfile = null;
    }

    private boolean hasUnsavedProfileChanges() {
        if (!"profile_editor".equals(page) || initialProfile == null) return false;
        String currentName = profileNameField != null ? value(profileNameField) : draftName;
        return !java.util.Objects.equals(currentName, initialProfile.name())
                || draftSex != initialProfile.sex()
                || !java.util.Objects.equals(birthday, initialProfile.birthday())
                || photo != null
                || removePhoto;
    }

    private void requestProfileExit() {
        if (!hasUnsavedProfileChanges()) {
            resetProfileDraft();
            back();
            return;
        }
        Ui.confirmExitDialog(requireContext(), () -> saveProfileAnd(this::back), () -> {
            resetProfileDraft();
            back();
        });
    }

    @Override
    public boolean handleUnsavedReselect() {
        if (!"profile_editor".equals(page) || !hasUnsavedProfileChanges()) return false;
        Runnable popProfile = () -> {
            if (isResumed()) NavHostFragment.findNavController(this).popBackStack(R.id.profile_screen, false);
        };
        Ui.confirmExitDialog(requireContext(), () -> saveProfileAnd(popProfile), () -> {
            resetProfileDraft();
            popProfile.run();
        });
        return true;
    }

    private void updatePhotoControls() {
        boolean hasPhoto = photo != null || (initialProfile != null && initialProfile.avatar() != null && !removePhoto);
        if (avatarHintView != null) avatarHintView.setVisibility(hasPhoto ? View.GONE : View.VISIBLE);
        if (avatarActionsRow != null) avatarActionsRow.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
    }

    private android.widget.ImageButton avatarControlButton(Context context, int iconRes, int labelRes,
                                                           int tintRes, int fillRes, Runnable action) {
        android.widget.ImageButton btn = new android.widget.ImageButton(context);
        btn.setImageResource(iconRes);
        btn.setImageTintList(ColorStateList.valueOf(Ui.color(context, tintRes)));
        btn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        btn.setContentDescription(getString(labelRes));
        Ui.pad(btn, 12, 12);
        Ui.tap(btn, fillRes, 14, 0, action);
        return btn;
    }

    private void cropCurrentPhoto() {
        Uri target = sourcePhoto != null ? sourcePhoto : photo;
        if (target != null) {
            onPhotoPicked(target);
            return;
        }
        if (initialProfile != null && initialProfile.avatar() != null && !removePhoto) {
            AvatarCropDialog.show(requireContext(), initialProfile.avatar(), cropped -> {
                photo = cropped;
                removePhoto = false;
                displayPickedPhoto(cropped);
                updatePhotoControls();
            }, () -> error(getString(R.string.profile_photo_error)));
        }
    }

    private void confirmDeletePhoto() {
        Ui.confirmDialog(requireContext(),
                getString(R.string.profile_delete_photo_confirm),
                R.string.cancel, null,
                R.string.delete, () -> {
                    photo = null;
                    sourcePhoto = null;
                    removePhoto = true;
                    resetAvatarPlaceholder();
                    updatePhotoControls();
                });
    }

    private void resetAvatarPlaceholder() {
        if (editorAvatar == null) return;
        editorAvatar.setImageResource(R.drawable.ic_ui_person);
        editorAvatar.setImageTintList(ColorStateList.valueOf(Ui.color(requireContext(), R.color.ui_muted)));
        editorAvatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Ui.pad(editorAvatar, 20, 20);
    }

    private FrameLayout buildGenderToggle(Context context) {
        FrameLayout container = new FrameLayout(context);
        container.setMinimumHeight(dp(48));

        int inset = dp(6);
        int minAlpha = 90;
        var pillDrawable = new android.graphics.drawable.GradientDrawable();
        pillDrawable.setCornerRadius(dp(18));
        View pill = new View(context);
        pill.setBackground(pillDrawable);
        pill.setVisibility(View.INVISIBLE);
        container.addView(pill, new FrameLayout.LayoutParams(0, dp(48) - inset * 2));

        LinearLayout row = Ui.row(context);
        FrameLayout maleSegment = new FrameLayout(context);
        maleSegment.setMinimumHeight(dp(48));
        maleSegment.setContentDescription(getString(R.string.profile_male));
        ImageView maleIcon = Ui.icon(context, R.drawable.ic_gender_male, R.color.ui_gender_male_soft, 22);
        maleSegment.addView(maleIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));

        FrameLayout femaleSegment = new FrameLayout(context);
        femaleSegment.setMinimumHeight(dp(48));
        femaleSegment.setContentDescription(getString(R.string.profile_female));
        ImageView femaleIcon = Ui.icon(context, R.drawable.ic_gender_female, R.color.ui_gender_female_soft, 22);
        femaleSegment.addView(femaleIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));

        row.addView(maleSegment, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(femaleSegment, new LinearLayout.LayoutParams(0, -2, 1));
        container.addView(row, new FrameLayout.LayoutParams(-1, -2));

        int maleFill = Ui.color(context, R.color.ui_blue);
        int femaleFill = Ui.color(context, R.color.ui_pink);
        int unselectedGray = Ui.color(context, R.color.ui_muted);
        int maleStrong = Ui.color(context, R.color.ui_ocean);
        int femaleStrong = Ui.color(context, R.color.ui_rose);
        var argb = new android.animation.ArgbEvaluator();
        android.animation.ValueAnimator[] activeAnimator = {null};

        Runnable applyStatic = () -> {
            int w = container.getWidth();
            int h = container.getHeight();
            if (w > 0 && h > 0) {
                int half = w / 2;
                var lp = (FrameLayout.LayoutParams) pill.getLayoutParams();
                lp.width = Math.max(0, half - inset * 2);
                lp.height = Math.max(0, h - inset * 2);
                lp.topMargin = inset;
                pill.setLayoutParams(lp);
                if (draftSex == 1) {
                    pill.setTranslationX(inset);
                    pillDrawable.setColor(maleFill);
                    pillDrawable.setAlpha(255);
                    pill.setVisibility(View.VISIBLE);
                } else if (draftSex == 2) {
                    pill.setTranslationX(half + inset);
                    pillDrawable.setColor(femaleFill);
                    pillDrawable.setAlpha(255);
                    pill.setVisibility(View.VISIBLE);
                } else {
                    pill.setVisibility(View.INVISIBLE);
                }
            }
            maleIcon.setImageTintList(ColorStateList.valueOf(draftSex == 1 ? maleStrong : unselectedGray));
            femaleIcon.setImageTintList(ColorStateList.valueOf(draftSex == 2 ? femaleStrong : unselectedGray));
        };

        container.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) applyStatic.run();
        });

        java.util.function.IntConsumer selectSex = nextSex -> {
            int prevSex = draftSex;
            if (prevSex == nextSex) return;
            draftSex = nextSex;
            if (activeAnimator[0] != null) activeAnimator[0].cancel();

            int w = container.getWidth();
            int h = container.getHeight();
            if (w <= 0 || h <= 0) {
                applyStatic.run();
                return;
            }
            int half = w / 2;
            var lp = (FrameLayout.LayoutParams) pill.getLayoutParams();
            lp.width = Math.max(0, half - inset * 2);
            lp.height = Math.max(0, h - inset * 2);
            lp.topMargin = inset;
            pill.setLayoutParams(lp);

            float targetX = nextSex == 1 ? inset : half + inset;
            int targetFill = nextSex == 1 ? maleFill : femaleFill;

            if (prevSex == 0) {
                pill.setTranslationX(targetX);
                pillDrawable.setColor(targetFill);
                pillDrawable.setAlpha(0);
                pill.setVisibility(View.VISIBLE);
                var animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
                animator.setDuration(220);
                animator.addUpdateListener(anim -> {
                    float f = (float) anim.getAnimatedValue();
                    pillDrawable.setAlpha(Math.round(255 * f));
                    if (nextSex == 1) {
                        maleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, unselectedGray, maleStrong)));
                    } else {
                        femaleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, unselectedGray, femaleStrong)));
                    }
                });
                activeAnimator[0] = animator;
                animator.start();
            } else {
                float startX = prevSex == 1 ? inset : half + inset;
                int startFill = prevSex == 1 ? maleFill : femaleFill;
                pill.setVisibility(View.VISIBLE);
                var animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
                animator.setDuration(280);
                animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
                animator.addUpdateListener(anim -> {
                    float f = (float) anim.getAnimatedValue();
                    pill.setTranslationX(startX + (targetX - startX) * f);
                    float distFromMid = Math.abs(f - 0.5f) * 2f;
                    int blendedFill = (int) argb.evaluate(f, startFill, targetFill);
                    pillDrawable.setColor(blendedFill);
                    pillDrawable.setAlpha(Math.round(minAlpha + (255 - minAlpha) * distFromMid));
                    if (nextSex == 1) {
                        maleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, unselectedGray, maleStrong)));
                        femaleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, femaleStrong, unselectedGray)));
                    } else {
                        femaleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, unselectedGray, femaleStrong)));
                        maleIcon.setImageTintList(ColorStateList.valueOf((int) argb.evaluate(f, maleStrong, unselectedGray)));
                    }
                });
                activeAnimator[0] = animator;
                animator.start();
            }
        };

        maleSegment.setOnClickListener(v -> selectSex.accept(1));
        femaleSegment.setOnClickListener(v -> selectSex.accept(2));
        applyStatic.run();
        return container;
    }

    private LinearLayout createNameWarningBubble(Context context) {
        int pointerHeight = dp(8);
        int pointerHalf = dp(7);
        int pointerCenterOffset = dp(14 + 12);
        int corner = dp(16);
        int fillColor = Ui.color(context, R.color.ui_warning_fill);
        int strokeColor = Ui.color(context, R.color.ui_warning_border);
        android.graphics.Paint fillPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        fillPaint.setStyle(android.graphics.Paint.Style.FILL);
        android.graphics.Paint strokePaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(strokeColor);
        strokePaint.setStyle(android.graphics.Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        android.graphics.Path path = new android.graphics.Path();

        LinearLayout bubble = new LinearLayout(context) {
            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                float top = pointerHeight;
                float strokeHalf = strokePaint.getStrokeWidth() / 2f;
                float cx = w - pointerCenterOffset;
                path.reset();
                path.moveTo(corner, top);
                path.lineTo(cx - pointerHalf, top);
                path.lineTo(cx, strokeHalf);
                path.lineTo(cx + pointerHalf, top);
                path.lineTo(w - corner, top);
                path.quadTo(w - strokeHalf, top, w - strokeHalf, top + corner);
                path.lineTo(w - strokeHalf, h - corner);
                path.quadTo(w - strokeHalf, h - strokeHalf, w - corner, h - strokeHalf);
                path.lineTo(corner, h - strokeHalf);
                path.quadTo(strokeHalf, h - strokeHalf, strokeHalf, h - corner);
                path.lineTo(strokeHalf, top + corner);
                path.quadTo(strokeHalf, top, corner, top);
                path.close();
                canvas.drawPath(path, fillPaint);
                canvas.drawPath(path, strokePaint);
            }
        };
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setWillNotDraw(false);
        bubble.setPaddingRelative(dp(16), pointerHeight + dp(10), dp(16), dp(10));
        bubble.addView(Ui.text(context, getString(R.string.profile_name_too_long,
                AccountViewModel.MAX_PROFILE_NAME_LENGTH), 15, R.color.ui_text, false));
        return bubble;
    }

    private void chooseBirthday(TextView date) {
        LocalDate today = account.today();
        LocalDate selected = birthday == null || birthday.isAfter(today) ? today : birthday;
        BirthDatePickerDialog.show(requireContext(), selected, today, picked -> {
            birthday = picked;
            date.setText(dateLabel());
        });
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
        toggle.setTextSize(17);
        toggle.setTextColor(Ui.color(context, R.color.ui_text));
        toggle.setMinHeight(dp(48));
        toggle.setTrackDecorationResource(R.drawable.ui_switch_track_decoration);
        toggle.setThumbTintList(toggleColors(context, R.color.ui_switch_thumb_off, R.color.ui_switch_thumb_on));
        toggle.setTrackTintList(toggleColors(context, R.color.ui_switch_track_off, R.color.ui_switch_track_on));
        toggle.setTrackDecorationTintList(toggleColors(context, R.color.ui_switch_thumb_off, R.color.ui_switch_thumb_on));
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
            LinearLayout empty = Ui.row(context);
            empty.setGravity(Gravity.CENTER_VERTICAL);
            Ui.pad(empty, 14, 14);
            Ui.paper(empty, R.color.ui_card, 16, R.color.ui_border);
            var badgeParams = new LinearLayout.LayoutParams(dp(44), dp(44));
            badgeParams.setMarginEnd(dp(12));
            empty.addView(Ui.badge(context, R.drawable.ic_ui_trophy, R.color.ui_yellow_ink, R.color.ui_yellow_fill, 44),
                    badgeParams);
            TextView hint = Ui.text(context, getString(R.string.ui_records_empty), 15, R.color.ui_muted, false);
            Ui.weight(empty, hint, 0);
            Ui.block(content, empty, 0);
        }
        for (var record : records) {
            LinearLayout card = Ui.row(context);
            Ui.pad(card, 14, 12);
            Ui.tap(card, R.color.ui_card, 16, R.color.ui_border, () -> editRecord(record));

            var badgeParams = new LinearLayout.LayoutParams(dp(44), dp(44));
            badgeParams.gravity = Gravity.TOP;
            badgeParams.setMarginEnd(dp(12));
            card.addView(Ui.badge(context, R.drawable.ic_ui_trophy, R.color.ui_yellow_ink, R.color.ui_yellow_fill, 44),
                    badgeParams);

            LinearLayout copy = Ui.column(context);
            Ui.block(copy, Ui.text(context, record.exercise(), 18, R.color.ui_text, true), 3);
            List<String> parameters = new ArrayList<>();
            for (var parameter : record.parameters()) {
                parameters.add(getString(R.string.field_value, parameter.name(), parameter.value()));
            }
            if (!parameters.isEmpty()) {
                Ui.block(copy, Ui.text(context, String.join(getString(R.string.ui_separator), parameters), 15,
                        R.color.ui_muted, false), 4);
            }
            LinearLayout date = Ui.row(context);
            date.addView(Ui.icon(context, R.drawable.ic_ui_calendar, R.color.ui_muted, 16));
            String formattedDate = record.date().format(DATE);
            TextView dateLabel = Ui.text(context, formattedDate, 14, R.color.ui_muted, false);
            Ui.pad(dateLabel, 5, 0);
            dateLabel.setContentDescription(getString(R.string.record_date, formattedDate));
            date.addView(dateLabel);
            Ui.block(copy, date, 0);
            var copyParams = new LinearLayout.LayoutParams(0, -2, 1f);
            copyParams.gravity = Gravity.TOP;
            copyParams.setMarginEnd(dp(8));
            card.addView(copy, copyParams);

            ImageView chevron = Ui.icon(context, R.drawable.ic_ui_chevron, R.color.ui_muted, 18);
            var chevronParams = new LinearLayout.LayoutParams(dp(18), dp(18));
            chevronParams.gravity = Gravity.CENTER_VERTICAL;
            chevronParams.setMarginEnd(dp(6));
            card.addView(chevron, chevronParams);

            var deleteBtn = Ui.compactIconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                    R.color.ui_rose, R.color.ui_pink, () -> confirmRecordDeletion(record));
            var deleteParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            deleteParams.gravity = Gravity.CENTER_VERTICAL;
            card.addView(deleteBtn, deleteParams);

            Ui.block(content, card, 8);
        }
        footer.setVisibility(View.VISIBLE);
        Ui.block(footer, Ui.button(context, R.string.record_add, 0, R.color.ui_text,
                R.color.ui_card, () -> editRecord(null)), 0);
    }

    private void confirmRecordDeletion(AccountViewModel.Record record) {
        Ui.confirmDialog(requireContext(),
                getString(R.string.record_delete_confirm, record.exercise()),
                R.string.cancel, null,
                R.string.delete, () ->
                        account.deleteRecord(record.id(), () -> {}, this::error));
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
        boolean[] reopening = {false};
        modal.setOnDismissListener(ignored -> {
            if (!reopening[0]) recordDialogOpen = false;
        });

        List<ParameterInputs> parameters = new ArrayList<>();
        EditText[] exerciseHolder = {null};
        java.util.function.BooleanSupplier hasChanges = () -> {
            String ex = value(exerciseHolder[0]);
            if (record == null) {
                if (!ex.trim().isEmpty()) return true;
                for (var p : parameters) {
                    if (!value(p.name()).trim().isEmpty() || !value(p.value()).trim().isEmpty()) return true;
                }
                return false;
            }
            if (!ex.equals(record.exercise())) return true;
            if (parameters.size() != record.parameters().size()) return true;
            for (int i = 0; i < parameters.size(); i++) {
                var input = parameters.get(i);
                var orig = record.parameters().get(i);
                if (!value(input.name()).equals(orig.name()) || !value(input.value()).equals(orig.value())) {
                    return true;
                }
            }
            return false;
        };

        Runnable attemptClose = () -> {
            if (!hasChanges.getAsBoolean()) {
                modal.dismiss();
                return;
            }
            Ui.confirmDialog(context, getString(R.string.record_discard_confirm),
                    R.string.record_discard_stay, null,
                    R.string.record_discard_close, modal::dismiss);
        };

        modal.setOnCancelListener(ignored -> {
            if (!hasChanges.getAsBoolean()) return;
            reopening[0] = true;
            Ui.confirmDialog(context, getString(R.string.record_discard_confirm),
                    R.string.record_discard_stay, () -> {
                        reopening[0] = false;
                        Ui.showFormDialog(modal);
                    },
                    R.string.record_discard_close, () -> {
                        reopening[0] = false;
                        recordDialogOpen = false;
                    });
        });

        Ui.dialogHeader(form, R.drawable.ic_ui_trophy, R.color.ui_yellow_ink, R.color.ui_yellow_fill, 44,
                record == null ? R.string.record_add : R.string.record_edit, attemptClose);

        EditText exercise = formField(form, R.string.record_exercise, record == null ? "" : record.exercise(), 40);
        exercise.setHint(R.string.record_exercise_hint);
        exercise.setHintTextColor(Ui.color(context, R.color.ui_hint));
        exerciseHolder[0] = exercise;
        divider(form);
        TextView heading = Ui.text(context, getString(R.string.record_parameters), 16, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(heading, true);
        Ui.block(form, heading, 8);
        LinearLayout rows = Ui.column(context);
        Ui.block(form, rows, 0);
        Runnable syncParametersUi = () -> {
            heading.setVisibility(parameters.isEmpty() ? View.VISIBLE : View.GONE);
            updateParameterHints(context, parameters);
        };
        if (record != null) {
            for (var param : record.parameters()) {
                addParameter(rows, parameters, param.name(), param.value(), syncParametersUi);
            }
        } else {
            addParameter(rows, parameters, "", "", syncParametersUi);
        }
        syncParametersUi.run();
        TextView formError = Ui.text(context, "", 15, R.color.ui_danger_text, false);
        formError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        formError.setVisibility(View.GONE);
        Ui.block(form, Ui.button(context, R.string.record_add_parameter, R.drawable.ic_ui_add,
                R.color.ui_card, R.color.ui_green, () -> {
                    addParameter(rows, parameters, "", "", syncParametersUi);
                    formError.setVisibility(View.GONE);
                }), 0);
        Ui.block(form, formError, 0);
        divider(form);

        LinearLayout actions = Ui.row(context);
        Ui.weight(actions, Ui.button(context, R.string.cancel, 0, R.color.ui_lilac,
                R.color.ui_text, attemptClose), 8);
        MaterialButton save = Ui.button(context, R.string.save, 0, R.color.ui_switch_track_on, R.color.ui_green, () -> {});
        save.setOnClickListener(view -> {
            formError.setVisibility(View.GONE);
            if (parameters.isEmpty()) {
                formError.setText(R.string.record_need_at_least_one_parameter);
                formError.setVisibility(View.VISIBLE);
                return;
            }
            var values = new ArrayList<AccountViewModel.Parameter>();
            for (var input : parameters) {
                values.add(new AccountViewModel.Parameter(value(input.name()), value(input.value())));
            }
            save.setEnabled(false);
            account.saveRecord(record == null ? null : record.id(), value(exercise), values, modal::dismiss, message -> {
                save.setEnabled(true);
                formError.setText(message);
                formError.setVisibility(View.VISIBLE);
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

    private EditText formField(LinearLayout parent, int label, String initial, int maxLength) {
        return formField(parent, label, initial, maxLength, getString(R.string.record_exercise_too_long, maxLength));
    }

    private EditText formField(LinearLayout parent, int label, String initial, int maxLength, String warningText) {
        Context context = parent.getContext();
        TextView caption = Ui.text(context, getString(label), 14, R.color.ui_text, false);
        LinearLayout box = Ui.row(context);
        box.setMinimumHeight(dp(48));
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused},
                Ui.surface(context, R.color.ui_neutral, 10, R.color.ui_green_border));
        background.addState(new int[]{}, Ui.surface(context, R.color.ui_neutral, 10, R.color.ui_border));
        box.setBackground(background);

        EditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        caption.setLabelFor(field.getId());
        Ui.block(parent, caption, 4);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setText(initial);
        field.setTextSize(16);
        field.setTextColor(Ui.color(context, R.color.ui_text));
        field.setMinHeight(dp(48));
        field.setSelectAllOnFocus(true);
        field.setBackground(null);
        field.setBackgroundTintList(null);
        Ui.pad(field, 10, 8);
        Ui.weight(box, field, 0);

        TextView alertBadge = Ui.warningBadge(context);
        var badgeParams = new LinearLayout.LayoutParams(dp(22), dp(22));
        badgeParams.setMarginEnd(dp(10));
        box.addView(alertBadge, badgeParams);

        Ui.block(parent, box, 0);
        LinearLayout bubble = Ui.warningBubble(context, warningText);
        bubble.setVisibility(View.GONE);
        Ui.block(parent, bubble, 0);
        Ui.attachLengthWarning(field, maxLength, alertBadge, bubble, null);
        return field;
    }

    private void addParameter(LinearLayout rows, List<ParameterInputs> inputs, String name, String value,
                              Runnable onChanged) {
        Context context = rows.getContext();
        LinearLayout pair = Ui.row(context);
        pair.setGravity(Gravity.BOTTOM);
        LinearLayout key = Ui.column(context);
        LinearLayout amount = Ui.column(context);
        var parameter = new ParameterInputs(
                formField(key, R.string.record_parameter_name, name, 20,
                        getString(R.string.record_parameter_too_long, 20)),
                formField(amount, R.string.record_parameter_value, value, 20,
                        getString(R.string.record_parameter_too_long, 20)));
        inputs.add(parameter);
        Ui.weight(pair, key, 8);
        Ui.weight(pair, amount, 4);
        pair.addView(Ui.compactIconButton(context, R.drawable.ic_ui_delete, R.string.delete,
                R.color.ui_rose, R.color.ui_pink, () -> {
                    inputs.remove(parameter);
                    rows.removeView(pair);
                    onChanged.run();
                }));
        Ui.block(rows, pair, 8);
        onChanged.run();
    }

    private static void updateParameterHints(Context context, List<ParameterInputs> inputs) {
        int hintColor = Ui.color(context, R.color.ui_hint);
        for (int i = 0; i < inputs.size(); i++) {
            ParameterInputs parameter = inputs.get(i);
            if (i == 0) {
                parameter.name().setHint(R.string.record_parameter_name_hint);
                parameter.name().setHintTextColor(hintColor);
                parameter.value().setHint(R.string.record_parameter_value_hint);
                parameter.value().setHintTextColor(hintColor);
            } else {
                parameter.name().setHint(null);
                parameter.value().setHint(null);
            }
        }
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
        ScreenHeader.addTo(content, getString(title),
                "profile_editor".equals(page) ? this::requestProfileExit : this::back);
    }

    private static String value(EditText input) { return input.getText() == null ? "" : input.getText().toString(); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void navigate(int id) { if (isResumed()) NavHostFragment.findNavController(this).navigate(id); }
    private void back() { if (isResumed()) NavHostFragment.findNavController(this).popBackStack(); }
    private void error(String message) {
        if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}
