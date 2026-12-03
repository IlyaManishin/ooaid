package app.trackfit.app.ui;

import android.view.LayoutInflater;
import android.widget.LinearLayout;
import app.trackfit.app.databinding.ViewScreenHeaderBinding;

final class ScreenHeader {
    private ScreenHeader() {}

    static void addTo(LinearLayout parent, CharSequence title, Runnable navigateBack) {
        var header = ViewScreenHeaderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, true).getRoot();
        header.setTitle(title);
        header.setNavigationOnClickListener(view -> navigateBack.run());
        for (int i = 0; i < header.getChildCount(); i++) {
            var child = header.getChildAt(i);
            if (child instanceof android.widget.TextView label) {
                label.setIncludeFontPadding(false);
                label.setGravity(android.view.Gravity.CENTER_VERTICAL);
                if (label.getLayoutParams() instanceof androidx.appcompat.widget.Toolbar.LayoutParams params) {
                    params.gravity = android.view.Gravity.CENTER_VERTICAL;
                }
            }
        }
    }
}
