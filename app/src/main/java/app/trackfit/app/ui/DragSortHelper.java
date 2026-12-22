package app.trackfit.app.ui;

import android.annotation.SuppressLint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.LinearLayout;
import java.util.function.BiConsumer;

final class DragSortHelper {
    private DragSortHelper() {}

    static void attach(LinearLayout container, BiConsumer<Integer, Integer> onReorder) {
        if (container.getChildCount() < 2) return;
        float liftZ = Ui.dp(container.getContext(), 6);
        final DragState state = new DragState();

        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            child.setOnLongClickListener(view -> {
                int index = container.indexOfChild(view);
                if (index < 0) return false;
                state.dragging = view;
                state.startIndex = index;
                state.currentIndex = index;
                state.lastRawY = state.touchDownRawY;
                state.accumulatedShift = 0f;
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                view.animate().scaleX(1.02f).scaleY(1.02f).alpha(0.96f).setDuration(120).start();
                view.setTranslationZ(liftZ);
                setParentIntercept(container, true);
                return true;
            });
            attachTouch(container, child, state, onReorder);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void attachTouch(LinearLayout container, View child, DragState state,
                                    BiConsumer<Integer, Integer> onReorder) {
        child.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> state.touchDownRawY = event.getRawY();
                case MotionEvent.ACTION_MOVE -> {
                    if (state.dragging != view) return false;
                    float dy = event.getRawY() - state.lastRawY;
                    state.lastRawY = event.getRawY();
                    view.setTranslationY(view.getTranslationY() + dy);
                    trySwap(container, state);
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (state.dragging != view) return false;
                    finishDrag(container, view, state, onReorder);
                    return true;
                }
                default -> { }
            }
            return false;
        });
    }

    private static void trySwap(LinearLayout container, DragState state) {
        View dragged = state.dragging;
        int idx = state.currentIndex;
        float draggedCenterY = dragged.getTop() + dragged.getTranslationY() + dragged.getHeight() * 0.5f;

        if (idx > 0) {
            View prev = container.getChildAt(idx - 1);
            float prevCenterY = prev.getTop() + prev.getHeight() * 0.5f;
            if (draggedCenterY < prevCenterY) {
                int beforeTop = dragged.getTop();
                float approxShift = prev.getHeight() + marginOf(prev);
                container.removeViewAt(idx);
                container.addView(dragged, idx - 1);
                state.currentIndex = idx - 1;
                dragged.setTranslationY(dragged.getTranslationY() + approxShift);
                dragged.post(() -> {
                    if (state.dragging == dragged) {
                        float actualShift = beforeTop - dragged.getTop();
                        dragged.setTranslationY(dragged.getTranslationY() + (actualShift - approxShift));
                    }
                });
                return;
            }
        }
        if (idx + 1 < container.getChildCount()) {
            View next = container.getChildAt(idx + 1);
            float nextCenterY = next.getTop() + next.getHeight() * 0.5f;
            if (draggedCenterY > nextCenterY) {
                int beforeTop = dragged.getTop();
                float approxShift = next.getHeight() + marginOf(next);
                container.removeViewAt(idx);
                container.addView(dragged, idx + 1);
                state.currentIndex = idx + 1;
                dragged.setTranslationY(dragged.getTranslationY() - approxShift);
                dragged.post(() -> {
                    if (state.dragging == dragged) {
                        float actualShift = dragged.getTop() - beforeTop;
                        dragged.setTranslationY(dragged.getTranslationY() - (actualShift - approxShift));
                    }
                });
            }
        }
    }

    private static void finishDrag(LinearLayout container, View view, DragState state,
                                   BiConsumer<Integer, Integer> onReorder) {
        int from = state.startIndex;
        int to = state.currentIndex;
        state.dragging = null;
        state.startIndex = -1;
        state.currentIndex = -1;
        setParentIntercept(container, false);
        view.setTranslationZ(0f);
        view.animate().translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setDuration(140)
                .withEndAction(() -> {
                    if (from >= 0 && to >= 0 && from != to) {
                        onReorder.accept(from, to);
                    }
                }).start();
    }

    private static int marginOf(View view) {
        if (view.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
            return lp.topMargin + lp.bottomMargin;
        }
        return 0;
    }

    private static void setParentIntercept(View view, boolean disallow) {
        ViewParent parent = view.getParent();
        while (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow);
            parent = parent.getParent();
        }
    }

    private static final class DragState {
        View dragging;
        int startIndex = -1;
        int currentIndex = -1;
        float touchDownRawY;
        float lastRawY;
        float accumulatedShift;
    }
}
