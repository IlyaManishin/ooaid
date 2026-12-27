package app.trackfit.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import app.trackfit.app.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

final class Ui {
    private Ui() {}

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static int color(Context context, int resource) {
        return ContextCompat.getColor(context, resource);
    }

    static GradientDrawable surface(Context context, int fill, int radius, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill == 0 ? 0 : color(context, fill));
        shape.setCornerRadius(dp(context, radius));
        if (stroke != 0) shape.setStroke(dp(context, 1), color(context, stroke));
        return shape;
    }

    static LinearLayout column(Context context) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    static LinearLayout row(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    static void pad(View view, int horizontal, int vertical) {
        int x = dp(view.getContext(), horizontal);
        int y = dp(view.getContext(), vertical);
        view.setPaddingRelative(x, y, x, y);
    }

    static void block(LinearLayout parent, View view, int gap) {
        var params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.bottomMargin = dp(parent.getContext(), gap);
        parent.addView(view, params);
    }

    static void weight(LinearLayout parent, View view, int gap) {
        var params = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
        params.setMarginEnd(dp(parent.getContext(), gap));
        parent.addView(view, params);
    }

    static void inline(LinearLayout parent, View view, int gap) {
        var params = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        params.setMarginEnd(dp(parent.getContext(), gap));
        parent.addView(view, params);
    }

    static void paper(View view, int fill, int radius, int stroke) {
        view.setBackground(surface(view.getContext(), fill, radius, stroke));
    }

    static void tap(View view, int fill, int radius, int stroke, Runnable action) {
        Context context = view.getContext();
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2453627B),
                surface(context, fill, radius, stroke), null));
        view.setFocusable(true);
        view.setOnClickListener(ignored -> action.run());
    }

    static TextView text(Context context, CharSequence value, int size, int ink, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color(context, ink));
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    static void heading(LinearLayout parent, CharSequence value) {
        TextView title = text(parent.getContext(), value, 24, R.color.ui_text, true);
        ViewCompat.setAccessibilityHeading(title, true);
        block(parent, title, 8);
    }

    static ImageView icon(Context context, int resource, int hue, int size) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(resource);
        icon.setImageTintList(ColorStateList.valueOf(color(context, hue)));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(context, size), dp(context, size)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    static ImageView badge(Context context, int resource, int hue, int fill, int size) {
        ImageView badge = icon(context, resource, hue, size);
        pad(badge, size / 4, size / 4);
        paper(badge, fill, 12, 0);
        return badge;
    }

    static ImageButton iconButton(Context context, int resource, int label, int hue, int fill, Runnable action) {
        ImageButton button = new ImageButton(context);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 48), dp(context, 48)));
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(color(context, hue)));
        button.setContentDescription(context.getText(label));
        tap(button, fill, 14, 0, action);
        return button;
    }

    static ImageButton compactIconButton(Context context, int resource, int label, int hue, int fill, Runnable action) {
        ImageButton button = iconButton(context, resource, label, hue, fill, action);
        button.setBackground(new android.graphics.drawable.InsetDrawable(button.getBackground(), dp(context, 6)));
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pad(button, 14, 14);
        return button;
    }

    static MaterialButton button(Context context, int label, int icon, int fill, int ink, Runnable action) {
        MaterialButton button = new MaterialButton(context);
        ColorStateList tint = new ColorStateList(new int[][] {{-android.R.attr.state_enabled}, {}},
                new int[] {color(context, R.color.ui_muted), color(context, ink)});
        button.setText(label);
        button.setTextColor(tint);
        button.setTextSize(15);
        button.setIncludeFontPadding(false);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(dp(context, 48));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setCornerRadius(dp(context, 14));
        button.setBackgroundTintList(ColorStateList.valueOf(color(context, fill)));
        if (icon != 0) {
            button.setIconResource(icon);
            button.setIconTint(tint);
            button.setIconSize(dp(context, 20));
            button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        }
        button.setOnClickListener(view -> action.run());
        return button;
    }

    static MaterialButton primaryActionButton(Context context, int label, Runnable action) {
        return button(context, label, 0, R.color.ui_text, R.color.ui_card, action);
    }

    static MaterialButton outlinedButton(Context context, int label, int icon, int fill, int ink, int stroke,
                                         Runnable action) {
        MaterialButton button = button(context, label, icon, fill, ink, action);
        button.setCornerRadius(dp(context, 24));
        if (stroke != 0) stroke(button, stroke);
        return button;
    }

    static void stroke(MaterialButton button, int color) {
        Context context = button.getContext();
        button.setStrokeColor(ColorStateList.valueOf(color(context, color)));
        button.setStrokeWidth(dp(context, 1));
    }

    static void limitLength(EditText field, int max, Runnable onLimit) {
        field.setFilters(new android.text.InputFilter[]{(source, start, end, dest, first, last) -> {
            if (start == end) return null;
            int current = Character.codePointCount(dest, 0, dest.length());
            int replaced = Character.codePointCount(dest, first, last);
            int available = Math.max(0, max - (current - replaced));
            if (Character.codePointCount(source, start, end) <= available) return null;
            field.post(() -> {
                android.text.Editable text = field.getText();
                if (field.hasFocus() && text != null
                        && Character.codePointCount(text, 0, text.length()) >= max) {
                    android.view.inputmethod.BaseInputConnection.removeComposingSpans(text);
                    var imm = (android.view.inputmethod.InputMethodManager) field.getContext()
                            .getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.restartInput(field);
                }
                if (onLimit != null) onLimit.run();
            });
            if (available == 0) return "";
            return source.subSequence(start, Character.offsetByCodePoints(source, start, available));
        }});
    }

    static EditText formField(LinearLayout parent, CharSequence label, CharSequence hint, String initial,
                              int inputType, int fill, int radius) {
        Context context = parent.getContext();
        EditText field = new TextInputEditText(context);
        field.setId(View.generateViewId());
        if (label != null) {
            TextView caption = text(context, label, 14, R.color.ui_muted, false);
            caption.setLabelFor(field.getId());
            block(parent, caption, 4);
        }
        field.setInputType(inputType);
        if (hint != null) {
            field.setHint(hint);
            field.setHintTextColor(color(context, R.color.ui_hint));
        }
        field.setText(initial);
        field.setTextSize(16);
        field.setTextColor(color(context, R.color.ui_text));
        field.setMinHeight(dp(context, 48));
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused},
                surface(context, fill, radius, R.color.ui_green_border));
        background.addState(new int[]{}, surface(context, fill, radius, R.color.ui_border));
        field.setBackground(background);
        field.setBackgroundTintList(null);
        pad(field, 14, 10);
        block(parent, field, 10);
        return field;
    }

    static void brand(LinearLayout parent, CharSequence title, Runnable settings) {
        Context context = parent.getContext();
        View action = null;
        if (settings != null) {
            ImageButton settingsButton = iconButton(context, R.drawable.ic_ui_settings, R.string.profile_settings,
                    R.color.ui_text, R.color.ui_card, settings);
            tap(settingsButton, R.color.ui_card, 14, R.color.ui_border, settings);
            action = settingsButton;
        }
        brandWithAction(parent, title, action);
    }

    static void brandWithAction(LinearLayout parent, CharSequence title, View action) {
        Context context = parent.getContext();
        LinearLayout header = row(context);
        header.setMinimumHeight(dp(context, 48));
        ImageView logo = icon(context, R.drawable.ic_ui_strength, R.color.ui_green, 28);
        logo.setRotation(-12);
        inline(header, logo, 9);
        TextView titleView = text(context, title, 24, R.color.ui_text, true);
        titleView.setGravity(Gravity.CENTER_VERTICAL);
        weight(header, titleView, 8);
        if (action != null) {
            header.addView(action);
        }
        block(parent, header, 12);
    }

    static TextView statusBadge(Context context, CharSequence label, int fillRes, int textRes, int strokeRes) {
        TextView badge = text(context, label, 13, textRes, true);
        badge.setSingleLine(true);
        badge.setMaxLines(1);
        pad(badge, 8, 3);
        paper(badge, fillRes, 8, strokeRes);
        return badge;
    }

    static android.view.ViewGroup titleBadgeRow(Context context, TextView title, View badge, int gapDp) {
        int gap = dp(context, gapDp);
        android.view.ViewGroup row = new android.view.ViewGroup(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int padStart = getPaddingStart();
                int padEnd = getPaddingEnd();
                int padTop = getPaddingTop();
                int padBottom = getPaddingBottom();
                int padH = padStart + padEnd;
                int padV = padTop + padBottom;
                int totalWidth = MeasureSpec.getSize(widthMeasureSpec);
                int widthMode = MeasureSpec.getMode(widthMeasureSpec);
                int specUnspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);

                if (badge == null) {
                    int availableW = widthMode == MeasureSpec.UNSPECIFIED
                            ? Integer.MAX_VALUE : Math.max(0, totalWidth - padH);
                    int titleWidthSpec = widthMode == MeasureSpec.UNSPECIFIED
                            ? specUnspecified
                            : MeasureSpec.makeMeasureSpec(availableW,
                                    widthMode == MeasureSpec.EXACTLY ? MeasureSpec.EXACTLY : MeasureSpec.AT_MOST);
                    title.measure(titleWidthSpec, specUnspecified);
                    int desiredW = title.getMeasuredWidth() + padH;
                    int desiredH = title.getMeasuredHeight() + padV;
                    setMeasuredDimension(
                            resolveSize(widthMode == MeasureSpec.EXACTLY ? totalWidth : desiredW, widthMeasureSpec),
                            resolveSize(desiredH, heightMeasureSpec));
                    return;
                }

                badge.measure(specUnspecified, specUnspecified);
                int badgeW = badge.getMeasuredWidth();
                int badgeH = badge.getMeasuredHeight();
                int availableForTitle = widthMode == MeasureSpec.UNSPECIFIED
                        ? Integer.MAX_VALUE
                        : Math.max(0, totalWidth - padH - gap - badgeW);
                int titleWidthSpec = widthMode == MeasureSpec.UNSPECIFIED
                        ? specUnspecified
                        : MeasureSpec.makeMeasureSpec(availableForTitle, MeasureSpec.AT_MOST);
                title.measure(titleWidthSpec, specUnspecified);
                int desiredW = padH + title.getMeasuredWidth() + gap + badgeW;
                int desiredH = padV + Math.max(title.getMeasuredHeight(), badgeH);
                setMeasuredDimension(
                        resolveSize(widthMode == MeasureSpec.EXACTLY ? totalWidth : desiredW, widthMeasureSpec),
                        resolveSize(desiredH, heightMeasureSpec));
            }

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                int padLeft = getPaddingLeft();
                int padTop = getPaddingTop();
                int titleW = title.getMeasuredWidth();
                int titleH = title.getMeasuredHeight();
                title.layout(padLeft, padTop, padLeft + titleW, padTop + titleH);
                if (badge == null) return;
                int badgeW = badge.getMeasuredWidth();
                int badgeH = badge.getMeasuredHeight();
                android.text.Layout layout = title.getLayout();
                int line1Center = layout != null && layout.getLineCount() > 0
                        ? (layout.getLineTop(0) + layout.getLineBottom(0)) / 2
                        : titleH / 2;
                int badgeTop = padTop + Math.max(0, line1Center - badgeH / 2);
                int badgeLeft = padLeft + titleW + gap;
                badge.layout(badgeLeft, badgeTop, badgeLeft + badgeW, badgeTop + badgeH);
            }
        };
        row.addView(title);
        if (badge != null) row.addView(badge);
        return row;
    }

    static LinearLayout warningBubble(Context context, CharSequence message) {
        int pointerHeight = dp(context, 8);
        int pointerHalf = dp(context, 7);
        int pointerCenterOffset = dp(context, 14 + 12);
        int corner = dp(context, 16);
        int fillColor = color(context, R.color.ui_warning_fill);
        int strokeColor = color(context, R.color.ui_warning_border);
        android.graphics.Paint fillPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        fillPaint.setStyle(android.graphics.Paint.Style.FILL);
        android.graphics.Paint strokePaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        strokePaint.setColor(strokeColor);
        strokePaint.setStyle(android.graphics.Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(context, 1));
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
        bubble.setPaddingRelative(dp(context, 16), pointerHeight + dp(context, 10), dp(context, 16), dp(context, 10));
        bubble.addView(text(context, message, 15, R.color.ui_text, false));
        return bubble;
    }

    static TextView warningBadge(Context context) {
        TextView alertBadge = new TextView(context);
        alertBadge.setText("!");
        alertBadge.setTextSize(15);
        alertBadge.setTypeface(Typeface.DEFAULT_BOLD);
        alertBadge.setTextColor(0xFFFFFFFF);
        alertBadge.setGravity(Gravity.CENTER);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        badgeBg.setColor(color(context, R.color.ui_warning_border));
        alertBadge.setBackground(badgeBg);
        alertBadge.setVisibility(View.GONE);
        return alertBadge;
    }

    static void attachLengthWarning(EditText field, int maxLength, View alertBadge, View warningBubble,
                                    java.util.function.Consumer<CharSequence> onChange) {
        final boolean[] warningShown = {false};
        Runnable show = () -> {
            if (!warningShown[0]) {
                warningShown[0] = true;
                if (alertBadge != null) alertBadge.setVisibility(View.VISIBLE);
                warningBubble.setVisibility(View.VISIBLE);
            }
        };
        Runnable hide = () -> {
            if (warningShown[0]) {
                warningShown[0] = false;
                if (alertBadge != null) alertBadge.setVisibility(View.GONE);
                warningBubble.setVisibility(View.GONE);
            }
        };
        limitLength(field, maxLength, show);
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (onChange != null) onChange.accept(s);
                if (Character.codePointCount(s, 0, s.length()) < maxLength) {
                    hide.run();
                }
            }
        });
    }

    static android.widget.FrameLayout notchedContainer(LinearLayout parent, int labelRes, int radiusDp, View child, int gap) {
        Context context = parent.getContext();
        TextView label = text(context, context.getText(labelRes), 13, R.color.ui_muted, false);
        int padX = dp(context, 6);
        int startMargin = dp(context, 14);
        int topOffset = dp(context, 10);
        float radiusPx = dp(context, radiusDp);
        GradientDrawable fill = surface(context, R.color.ui_card, radiusDp, 0);
        GradientDrawable stroke = new GradientDrawable();
        stroke.setColor(0);
        stroke.setCornerRadius(radiusPx);
        stroke.setStroke(dp(context, 1), color(context, R.color.ui_gray_stroke));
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
                ? child.getLayoutParams().height : WRAP_CONTENT;
        var childParams = new android.widget.FrameLayout.LayoutParams(MATCH_PARENT, childHeight);
        childParams.topMargin = topOffset;
        container.addView(child, childParams);
        var labelParams = new android.widget.FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        labelParams.gravity = Gravity.TOP | Gravity.START;
        labelParams.setMarginStart(startMargin);
        container.addView(label, labelParams);
        block(parent, container, gap);
        return container;
    }

    static AlertDialog confirmExitDialog(Context context, Runnable saveAndExit, Runnable exit) {
        return confirmDialog(context, context.getText(R.string.unsaved_changes_message),
                R.string.unsaved_exit, exit, R.string.unsaved_save_and_exit, saveAndExit);
    }

    static AlertDialog confirmDialog(Context context, CharSequence message,
                                     int negativeLabel, Runnable onNegative,
                                     int positiveLabel, Runnable onPositive) {
        LinearLayout body = column(context);
        pad(body, 22, 22);
        TextView textView = text(context, message, 19, R.color.ui_text, false);
        textView.setLineSpacing(0f, 1.2f);
        block(body, textView, 22);

        LinearLayout actions = row(context);
        AlertDialog dialog = new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                .setBackground(dialogWavesBackground(context, R.color.ui_card, R.color.ui_mint, 24))
                .setView(body)
                .create();
        MaterialButton negativeButton = outlinedButton(context, negativeLabel, 0,
                R.color.ui_mint, R.color.ui_green, R.color.ui_green, () -> {
                    dialog.dismiss();
                    if (onNegative != null) onNegative.run();
                });
        negativeButton.setSingleLine(true);
        MaterialButton positiveButton = outlinedButton(context, positiveLabel, 0,
                R.color.ui_green, R.color.ui_card, 0, () -> {
                    dialog.dismiss();
                    if (onPositive != null) onPositive.run();
                });
        positiveButton.setSingleLine(true);
        weight(actions, negativeButton, 10);
        weight(actions, positiveButton, 0);
        block(body, actions, 0);
        showFormDialog(dialog);
        return dialog;
    }

    static android.graphics.drawable.Drawable dialogWavesBackground(
            Context context, int baseColorRes, int waveColorRes, int radiusDp) {
        int baseColor = color(context, baseColorRes);
        int waveColor = color(context, waveColorRes);
        float radius = dp(context, radiusDp);
        return new android.graphics.drawable.Drawable() {
            private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            private final android.graphics.Path clip = new android.graphics.Path();
            private final android.graphics.RectF rect = new android.graphics.RectF();

            @Override
            public void draw(android.graphics.Canvas canvas) {
                android.graphics.Rect b = getBounds();
                rect.set(b);
                clip.reset();
                clip.addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                paint.setColor(baseColor);
                canvas.drawRect(rect, paint);
                paint.setColor(waveColor);
                paint.setAlpha(190);
                canvas.drawCircle(rect.left + rect.width() * 0.08f, rect.top - rect.height() * 0.08f,
                        Math.max(rect.width(), rect.height()) * 0.34f, paint);
                canvas.drawCircle(rect.right - rect.width() * 0.04f, rect.bottom + rect.height() * 0.08f,
                        Math.max(rect.width(), rect.height()) * 0.36f, paint);
                paint.setAlpha(255);
                canvas.restore();
            }

            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {}
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    static android.graphics.drawable.Drawable headerWavesBackground(
            Context context, int baseColorRes, int waveColorRes, int topRadiusDp) {
        int baseColor = color(context, baseColorRes);
        int waveColor = color(context, waveColorRes);
        float r = dp(context, topRadiusDp);
        float[] radii = {r, r, r, r, 0f, 0f, 0f, 0f};
        return new android.graphics.drawable.Drawable() {
            private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            private final android.graphics.Path clip = new android.graphics.Path();
            private final android.graphics.RectF rect = new android.graphics.RectF();

            @Override
            public void draw(android.graphics.Canvas canvas) {
                android.graphics.Rect b = getBounds();
                rect.set(b);
                clip.reset();
                clip.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                paint.setColor(baseColor);
                canvas.drawRect(rect, paint);
                paint.setColor(waveColor);
                paint.setAlpha(140);
                canvas.drawCircle(rect.left + rect.width() * 0.1f, rect.top - rect.height() * 0.15f,
                        rect.width() * 0.32f, paint);
                canvas.drawCircle(rect.right - rect.width() * 0.05f, rect.bottom + rect.height() * 0.1f,
                        rect.width() * 0.28f, paint);
                paint.setAlpha(255);
                canvas.restore();
            }

            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {}
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    static AlertDialog formDialog(View body) {
        Context context = body.getContext();
        return new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_TrackFit_Dialog)
                .setBackground(surface(context, R.color.ui_card, 22, R.color.ui_border))
                .setView(body)
                .create();
    }

    static void showFormDialog(AlertDialog dialog) {
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            Context context = dialog.getContext();
            window.setLayout(Math.min(context.getResources().getDisplayMetrics().widthPixels, dp(context, 460)),
                    WRAP_CONTENT);
        }
    }

    static void dialogHeader(LinearLayout parent, int title, Runnable close) {
        dialogHeader(parent, R.drawable.ic_ui_strength, R.color.ui_violet, R.color.ui_lilac, 38, title, close);
    }

    static void dialogHeader(LinearLayout parent, int icon, int iconHue, int badgeFill, int badgeSize,
                             int title, Runnable close) {
        Context context = parent.getContext();
        LinearLayout header = row(context);
        header.addView(badge(context, icon, iconHue, badgeFill, badgeSize));
        TextView label = text(context, context.getText(title), 19, R.color.ui_text, true);
        pad(label, 10, 0);
        ViewCompat.setAccessibilityHeading(label, true);
        weight(header, label, 0);
        header.addView(iconButton(context, R.drawable.ic_ui_close, R.string.close, R.color.ui_muted,
                R.color.ui_card, close));
        block(parent, header, 10);
    }
}
