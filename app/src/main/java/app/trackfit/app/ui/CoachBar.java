package app.trackfit.app.ui;

import android.content.Context;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.trackfit.app.R;
import app.trackfit.app.presentation.CoachViewModel;

final class CoachBar {
    private CoachBar() {}

    private static final class Holder {
        final String coachId;
        final TextView line;
        final ImageButton close;
        final ImageView expand;

        Holder(String coachId, TextView line, ImageButton close, ImageView expand) {
            this.coachId = coachId;
            this.line = line;
            this.close = close;
            this.expand = expand;
        }
    }

    static void render(LinearLayout area, CoachViewModel.State state, Runnable dismiss, Runnable replay) {
        boolean selected = state != null && state.selected() != null;
        if (!selected) {
            area.setVisibility(View.GONE);
            area.removeAllViews();
            area.setTag(null);
            return;
        }
        area.setVisibility(View.VISIBLE);

        Context context = area.getContext();
        boolean hasLine = state.line() != null;
        Holder holder = area.getTag() instanceof Holder existing && existing.coachId.equals(state.selected().id())
                ? existing : null;

        if (holder == null) {
            area.removeAllViews();
            Ui.pad(area, 10, 4);
            area.addView(CoachAvatar.create(context, state.selected(), 38, R.color.ui_violet, R.color.ui_lilac));
            LinearLayout copy = Ui.column(context);
            Ui.pad(copy, 10, 4);
            copy.addView(Ui.text(context, state.selected().name(), 14, R.color.ui_text, true));
            TextView lineView = Ui.text(context, "", 13, R.color.ui_muted, false);
            copy.addView(lineView);
            Ui.weight(area, copy, 0);
            ImageButton closeButton = Ui.iconButton(context, R.drawable.ic_ui_close, R.string.close,
                    R.color.ui_muted, R.color.ui_card, dismiss);
            ImageView expandIcon = Ui.icon(context, R.drawable.ic_ui_expand, R.color.ui_muted, 22);
            area.addView(closeButton);
            area.addView(expandIcon);
            holder = new Holder(state.selected().id(), lineView, closeButton, expandIcon);
            area.setTag(holder);
        } else if (area.isLaidOut() && area.getParent() instanceof ViewGroup parent) {
            boolean wasVisible = holder.line.getVisibility() == View.VISIBLE;
            if (wasVisible != hasLine) {
                TransitionSet transition = new TransitionSet()
                        .setOrdering(TransitionSet.ORDERING_TOGETHER)
                        .addTransition(new ChangeBounds().setDuration(250))
                        .addTransition(new Fade(Fade.OUT).setDuration(180))
                        .addTransition(new Fade(Fade.IN).setDuration(220));
                TransitionManager.beginDelayedTransition(parent, transition);
            }
        }

        holder.line.setText(hasLine ? state.line() : "");
        holder.line.setVisibility(hasLine ? View.VISIBLE : View.GONE);
        holder.close.setVisibility(hasLine ? View.VISIBLE : View.GONE);
        holder.expand.setVisibility(hasLine ? View.GONE : View.VISIBLE);
        Ui.tap(area, R.color.ui_card, 18, R.color.ui_border, hasLine ? dismiss : replay);
    }
}
