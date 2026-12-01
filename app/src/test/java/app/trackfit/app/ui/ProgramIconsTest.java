package app.trackfit.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import app.trackfit.app.R;
import app.trackfit.app.presentation.TrainingViewModel.ProgramCard;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class ProgramIconsTest {
    @Test
    public void persistsColorsAndTieWinnerAcrossReopeningAndUpdatesOnlyShapeWhenExercisesChange() {
        var preferences = RuntimeEnvironment.getApplication().getSharedPreferences("program_icons_test", Context.MODE_PRIVATE);
        var icons = new ProgramIcons(preferences, new Random(2));
        var first = card("first", "existing", "CARDIO", "BALANCE");
        var middle = card("middle", "existing", "STRETCH");
        var last = card("last", "existing", "STRENGTH");
        var catalog = List.of(first, middle, last);
        var original = icons.styles(catalog);
        assertTrue(List.of(R.drawable.ic_ui_cardio, R.drawable.ic_ui_balance).contains(original.get(0).icon()));
        assertNotEquals(original.get(0).fill(), original.get(1).fill());
        assertNotEquals(original.get(1).fill(), original.get(2).fill());

        var reopened = new ProgramIcons(preferences, new Random(91));
        assertEquals(original, reopened.styles(catalog));
        var changed = reopened.styles(List.of(card("first", "edited", "STRETCH"), middle, last));
        assertEquals(R.drawable.ic_ui_stretch, changed.get(0).icon());
        assertEquals(original.get(0).fill(), changed.get(0).fill());
        assertEquals(original.get(1), changed.get(1));
        assertEquals(original.get(2), changed.get(2));
    }

    @Test
    public void repairsAdjacentColorCollisionAfterDeletionWithoutChangingEitherShape() {
        var preferences = RuntimeEnvironment.getApplication().getSharedPreferences("program_neighbor_test", Context.MODE_PRIVATE);
        preferences.edit().putInt("first.color", 0).putInt("middle.color", 1).putInt("last.color", 0).apply();
        var icons = new ProgramIcons(preferences, new Random(2));
        var first = card("first", "existing", "CARDIO");
        var middle = card("middle", "existing", "BALANCE");
        var last = card("last", "existing", "STRETCH");
        var original = icons.styles(List.of(first, middle, last));
        var remaining = icons.styles(List.of(first, last));

        assertEquals(original.get(0), remaining.get(0));
        assertEquals(original.get(2).icon(), remaining.get(1).icon());
        assertNotEquals(remaining.get(0).fill(), remaining.get(1).fill());
        assertEquals(remaining, icons.styles(List.of(first, last)));
    }

    private static ProgramCard card(String id, String signature, String... leadingTypes) {
        return new ProgramCard(id, id, true, true, List.of(leadingTypes), signature);
    }
}
