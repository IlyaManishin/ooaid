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
                state.startRawY = state.touchDownRawY;
                state.startCenterY = view.getTop() + view.getHeight() * 0.5f;
                state.stepHeight = view.getHeight() + marginOf(view);
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                view.animate().scaleX(1.02f).scaleY(1.02f).alpha(0.96f).setDuration(110).start();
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
                    float totalDy = event.getRawY() - state.startRawY;
                    view.setTranslationY(totalDy);
                    updateTargetIndex(container, state, totalDy);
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

    private static void updateTargetIndex(LinearLayout container, DragState state, float totalDy) {
        int count = container.getChildCount();
        float draggedCenterY = state.startCenterY + totalDy;
        int target = state.startIndex;

        if (totalDy > 0) {
            for (int i = state.startIndex + 1; i < count; i++) {
                View sibling = container.getChildAt(i);
                float siblingCenterY = sibling.getTop() + sibling.getHeight() * 0.5f;
                if (draggedCenterY > siblingCenterY) {
                    target = i;
                } else {
                    break;
                }
            }
        } else if (totalDy < 0) {
            for (int i = state.startIndex - 1; i >= 0; i--) {
                View sibling = container.getChildAt(i);
                float siblingCenterY = sibling.getTop() + sibling.getHeight() * 0.5f;
                if (draggedCenterY < siblingCenterY) {
                    target = i;
                } else {
                    break;
                }
            }
        }

        if (target == state.currentIndex) return;
        state.currentIndex = target;

        for (int i = 0; i < count; i++) {
            if (i == state.startIndex) continue;
            View sibling = container.getChildAt(i);
            float shift = 0f;
            if (state.startIndex < target && i > state.startIndex && i <= target) {
                shift = -state.stepHeight;
            } else if (state.startIndex > target && i >= target && i < state.startIndex) {
                shift = state.stepHeight;
            }
            sibling.animate().translationY(shift).setDuration(140).start();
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

        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            child.animate().cancel();
            child.setTranslationZ(0f);
            child.setScaleX(1f);
            child.setScaleY(1f);
            child.setAlpha(1f);
            child.setTranslationY(0f);
        }
        if (from >= 0 && to >= 0 && from != to) {
            onReorder.accept(from, to);
        }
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
        float startRawY;
        float startCenterY;
        float stepHeight;
    }
}
