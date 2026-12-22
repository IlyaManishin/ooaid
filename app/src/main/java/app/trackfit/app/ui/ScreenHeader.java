package app.trackfit.app.ui;

import android.view.LayoutInflater;
import android.widget.LinearLayout;
import app.trackfit.app.databinding.ViewScreenHeaderBinding;

final class ScreenHeader {
    private ScreenHeader() {}

    static void addTo(LinearLayout parent, CharSequence title, Runnable navigateBack) {
        var binding = ViewScreenHeaderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, true);
        binding.headerTitle.setText(title);
        binding.headerBack.setOnClickListener(view -> navigateBack.run());
    }
}
