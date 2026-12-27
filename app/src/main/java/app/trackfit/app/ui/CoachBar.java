package app.trackfit.app.ui;

import android.content.Context;
import android.text.TextUtils;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.trackfit.app.R;
import app.trackfit.app.presentation.CoachViewModel;

final class CoachBar {
    private CoachBar() {}

    private static final class Holder {
        final String coachId;
        final LinearLayout card;
        final TextView line;
        final LinearLayout profileBlock;

        Holder(String coachId, LinearLayout card, TextView line, LinearLayout profileBlock) {
            this.coachId = coachId;
            this.card = card;
            this.line = line;
            this.profileBlock = profileBlock;
        }
    }

    static void render(FrameLayout overlay, CoachViewModel.State state, Runnable dismiss, Runnable replay) {
        boolean selected = state != null && state.selected() != null;
        if (!selected) {
            overlay.setVisibility(View.GONE);
            overlay.removeAllViews();
            overlay.setTag(null);
            return;
        }
        overlay.setVisibility(View.VISIBLE);

        Context context = overlay.getContext();
        boolean hasLine = state.line() != null && !state.line().isEmpty();
        Holder holder = overlay.getTag() instanceof Holder existing
                && existing.coachId.equals(state.selected().id())
                ? existing : null;

        if (holder == null) {
            overlay.removeAllViews();
            LinearLayout card = Ui.row(context);
            card.setGravity(Gravity.TOP);
            Ui.pad(card, 8, 8);
            card.setElevation(Ui.dp(context, 4));

            TextView lineView = Ui.text(context, "", 14, R.color.ui_muted, false);
            lineView.setLineSpacing(0f, 1.15f);
            var lineParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lineParams.setMarginStart(Ui.dp(context, 6));
            lineParams.setMarginEnd(Ui.dp(context, 10));
            lineParams.topMargin = Ui.dp(context, 4);
            lineParams.bottomMargin = Ui.dp(context, 4);
            lineView.setVisibility(View.GONE);
            card.addView(lineView, lineParams);

            LinearLayout profileBlock = Ui.column(context);
            profileBlock.setGravity(Gravity.CENTER_HORIZONTAL);
            profileBlock.addView(CoachAvatar.create(context, state.selected(), 44,
                    R.color.ui_violet, R.color.ui_lilac));
            TextView nameView = Ui.text(context, state.selected().name(), 12, R.color.ui_text, true);
            nameView.setSingleLine(true);
            nameView.setEllipsize(TextUtils.TruncateAt.END);
            nameView.setMaxWidth(Ui.dp(context, 60));
            nameView.setGravity(Gravity.CENTER_HORIZONTAL);
            var nameParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nameParams.topMargin = Ui.dp(context, 4);
            profileBlock.addView(nameView, nameParams);

            var profileParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            profileParams.gravity = Gravity.TOP;
            card.addView(profileBlock, profileParams);

            overlay.addView(card, widgetLayoutParams(context, false));
            holder = new Holder(state.selected().id(), card, lineView, profileBlock);
            overlay.setTag(holder);
        } else if (holder.card.isLaidOut()) {
            boolean wasExpanded = holder.line.getVisibility() == View.VISIBLE;
            if (wasExpanded != hasLine) {
                TransitionSet transition = new TransitionSet()
                        .setOrdering(TransitionSet.ORDERING_TOGETHER)
                        .addTransition(new ChangeBounds().setDuration(240))
                        .addTransition(new Fade(Fade.OUT).setDuration(140))
                        .addTransition(new Fade(Fade.IN).setDuration(200));
                TransitionManager.beginDelayedTransition(overlay, transition);
            }
        }

        holder.line.setText(hasLine ? state.line() : "");
        holder.line.setVisibility(hasLine ? View.VISIBLE : View.GONE);
        holder.card.setLayoutParams(widgetLayoutParams(context, hasLine));
        Ui.tap(holder.card, R.color.ui_card, 16, R.color.ui_border, hasLine ? dismiss : replay);
    }

    private static FrameLayout.LayoutParams widgetLayoutParams(Context context, boolean expanded) {
        int marginH = Ui.dp(context, 16);
        int marginBottom = Ui.dp(context, 104);
        int width = expanded ? FrameLayout.LayoutParams.MATCH_PARENT : FrameLayout.LayoutParams.WRAP_CONTENT;
        var params = new FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        params.setMarginStart(marginH);
        params.setMarginEnd(marginH);
        params.bottomMargin = marginBottom;
        return params;
    }
}
