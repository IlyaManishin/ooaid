package app.trackfit.app.presentation;

import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import app.trackfit.domain.coach.CoachDefinition;
import app.trackfit.domain.controller.CoachController;
import app.trackfit.domain.controller.Observation;
import app.trackfit.domain.ports.TimeSource;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import javax.inject.Inject;

@HiltViewModel
public final class CoachViewModel extends ViewModel {
    public record Card(String id, String name, String character, String bio, String preview, String avatar,
                       boolean selected) {}
    public record State(List<Card> cards, Card selected, String line, boolean resultLine) {}

    private static final long REPLAY_DISPLAY_MS = 10_000L;

    private final CoachController coach;
    private final TimeSource time;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MutableLiveData<State> state = new MutableLiveData<>(
            new State(Collections.emptyList(), null, null, false));
    private final Observation.Subscription subscription;
    private final Runnable tick;
    private final Runnable expire;
    private final Runnable hideReplay;
    private CoachController.State source;
    private String lastCoachId;
    private String lastLine;
    private String replayedLine;
    private boolean homeVisible;
    private boolean cleared;

    @Inject
    public CoachViewModel(CoachController coach, TimeSource time) {
        this.coach = coach;
        this.time = time;
        tick = coach::tick;
        expire = coach::dismiss;
        hideReplay = () -> {
            replayedLine = null;
            if (source != null) update();
        };
        subscription = coach.state().subscribe(data -> main.post(() -> {
            if (cleared) return;
            source = data;
            update();
        }));
    }

    public LiveData<State> state() { return state; }

    public void homeVisible(boolean visible) {
        homeVisible = visible;
        schedule();
    }

    public void reportPresented(UUID id) { coach.reportPresented(id); }

    public void select(String id) {
        main.removeCallbacks(hideReplay);
        replayedLine = null;
        lastLine = null;
        coach.select(id);
    }

    public void setCoachEnabled(boolean enabled) {
        main.removeCallbacks(hideReplay);
        replayedLine = null;
        if (!enabled) lastLine = null;
        coach.setCoachEnabled(enabled);
    }

    public void dismiss() {
        main.removeCallbacks(hideReplay);
        boolean wasReplaying = replayedLine != null;
        replayedLine = null;
        coach.dismiss();
        if (wasReplaying && source != null) update();
    }

    public void replayLastLine() {
        State current = state.getValue();
        if (current == null || current.selected() == null || source == null) return;
        if (current.line() != null) return;
        String text = lastLine != null ? lastLine
                : (current.selected().preview().isEmpty() ? null : current.selected().preview());
        if (text == null) return;
        replayedLine = text;
        main.removeCallbacks(hideReplay);
        main.postDelayed(hideReplay, REPLAY_DISPLAY_MS);
        update();
    }

    private void update() {
        List<Card> cards = new ArrayList<>();
        Card selected = null;
        for (var item : source.coaches()) {
            Card card = map(item, item.equals(source.selected()));
            cards.add(card);
            if (card.selected()) selected = card;
        }
        String coachId = selected == null ? null : selected.id();
        if (coachId == null || !coachId.equals(lastCoachId)) {
            lastCoachId = coachId;
            lastLine = null;
            replayedLine = null;
            main.removeCallbacks(hideReplay);
        }
        String activeLine = source.line() == null || !source.line().expiresAt().isAfter(time.now())
                ? null : source.line().text();
        if (activeLine != null) {
            lastLine = activeLine;
            replayedLine = null;
            main.removeCallbacks(hideReplay);
        }
        String visibleLine = activeLine != null ? activeLine : replayedLine;
        boolean resultLine = activeLine != null
                && source.line().priority() == app.trackfit.domain.coach.CoachRule.Priority.RESULT;
        state.setValue(new State(cards, selected, visibleLine, resultLine));
        schedule();
    }

    private void schedule() {
        main.removeCallbacks(tick);
        main.removeCallbacks(expire);
        if (source == null) return;
        var now = time.now();
        if (source.line() != null) {
            main.postDelayed(expire, Math.max(1, Duration.between(now, source.line().expiresAt()).toMillis()));
        }
        if (homeVisible && source.nextMotivationAt() != null) {
            main.postDelayed(tick, Math.max(1, Duration.between(now, source.nextMotivationAt()).toMillis()));
        }
    }

    private static Card map(CoachDefinition definition, boolean selected) {
        return new Card(definition.id(), definition.displayName(), definition.character(), definition.bio(),
                definition.preview(), definition.avatar(), selected);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        subscription.close();
        main.removeCallbacksAndMessages(null);
    }
}
