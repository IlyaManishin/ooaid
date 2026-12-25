package app.trackfit.app.ui;

import android.content.Context;
import android.content.SharedPreferences;
import app.trackfit.app.R;
import app.trackfit.app.presentation.TrainingViewModel.ProgramCard;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class ProgramIcons {
    record Style(int icon, int fill, int ink) {}
    private record Accent(int fill, int ink) {}

    private static final List<Accent> PALETTE = List.of(
            new Accent(R.color.ui_mint, R.color.ui_green),
            new Accent(R.color.ui_lilac, R.color.ui_violet),
            new Accent(R.color.ui_blue, R.color.ui_ocean),
            new Accent(R.color.ui_pink, R.color.ui_rose),
            new Accent(R.color.ui_sand, R.color.ui_amber),
            new Accent(R.color.ui_aqua, R.color.ui_teal),
            new Accent(R.color.ui_peach, R.color.ui_terracotta));

    private final SharedPreferences preferences;
    private final Random random;

    ProgramIcons(Context context) {
        this(context.getSharedPreferences("program_icons", Context.MODE_PRIVATE), new Random());
    }

    ProgramIcons(SharedPreferences preferences, Random random) {
        this.preferences = preferences;
        this.random = random;
    }

    List<Style> styles(List<ProgramCard> programs) {
        var styles = new ArrayList<Style>(programs.size());
        var changes = preferences.edit();
        int previousColor = -1;
        for (int i = 0; i < programs.size(); i++) {
            ProgramCard program = programs.get(i);
            String key = program.id();
            String shape = preferences.getString(key + ".shape", "");
            if (!program.exerciseSignature().equals(preferences.getString(key + ".exercises", ""))
                    || (!program.leadingTypes().isEmpty() && !program.leadingTypes().contains(shape))) {
                var candidates = program.leadingTypes();
                shape = candidates.isEmpty() ? "STRENGTH" : candidates.get(random.nextInt(candidates.size()));
                changes.putString(key + ".shape", shape).putString(key + ".exercises", program.exerciseSignature());
            }
            int color = preferences.getInt(key + ".color", -1);
            if (color < 0 || color >= PALETTE.size() || color == previousColor) {
                int nextColor = i + 1 == programs.size() ? -1
                        : preferences.getInt(programs.get(i + 1).id() + ".color", -1);
                var available = new ArrayList<Integer>();
                for (int candidate = 0; candidate < PALETTE.size(); candidate++) {
                    if (candidate != previousColor && candidate != nextColor) available.add(candidate);
                }
                color = available.get(random.nextInt(available.size()));
                changes.putInt(key + ".color", color);
            }
            previousColor = color;
            Accent accent = PALETTE.get(color);
            styles.add(new Style(icon(shape), accent.fill(), accent.ink()));
        }
        changes.apply();
        return styles;
    }

    List<Style> dayStyles(List<app.trackfit.app.presentation.TrainingViewModel.DayCard> days) {
        var styles = new ArrayList<Style>(days.size());
        var changes = preferences.edit();
        int previousColor = -1;
        for (int i = 0; i < days.size(); i++) {
            var day = days.get(i);
            String key = "day." + day.id();
            if (!day.work()) {
                styles.add(new Style(R.drawable.ic_rest_day_bed, R.color.ui_neutral, R.color.ui_muted));
                continue;
            }
            String shape = preferences.getString(key + ".shape", "");
            if (!day.exerciseSignature().equals(preferences.getString(key + ".exercises", ""))
                    || (!day.leadingTypes().isEmpty() && !day.leadingTypes().contains(shape))) {
                var candidates = day.leadingTypes();
                shape = candidates.isEmpty() ? "STRENGTH" : candidates.get(random.nextInt(candidates.size()));
                changes.putString(key + ".shape", shape).putString(key + ".exercises", day.exerciseSignature());
            }
            int color = preferences.getInt(key + ".color", -1);
            if (color < 0 || color >= PALETTE.size() || color == previousColor) {
                int nextColor = -1;
                for (int next = i + 1; next < days.size(); next++) {
                    if (days.get(next).work()) {
                        nextColor = preferences.getInt("day." + days.get(next).id() + ".color", -1);
                        break;
                    }
                }
                var available = new ArrayList<Integer>();
                for (int candidate = 0; candidate < PALETTE.size(); candidate++) {
                    if (candidate != previousColor && candidate != nextColor) available.add(candidate);
                }
                color = available.get(random.nextInt(available.size()));
                changes.putInt(key + ".color", color);
            }
            previousColor = color;
            Accent accent = PALETTE.get(color);
            styles.add(new Style(icon(shape), accent.fill(), accent.ink()));
        }
        changes.apply();
        return styles;
    }

    Style dayStyle(app.trackfit.app.presentation.TrainingViewModel.DayCard day) {
        return dayStyles(List.of(day)).get(0);
    }

    static Style exerciseStyle(String typeKey) {
        return switch (typeKey) {
            case "BALANCE" -> new Style(R.drawable.ic_ui_balance, R.color.ui_lilac, R.color.ui_violet);
            case "STRETCH" -> new Style(R.drawable.ic_ui_stretch, R.color.ui_pink, R.color.ui_rose);
            case "CARDIO" -> new Style(R.drawable.ic_ui_cardio, R.color.ui_blue, R.color.ui_ocean);
            default -> new Style(R.drawable.ic_ui_strength, R.color.ui_mint, R.color.ui_green);
        };
    }

    void remove(String id) {
        preferences.edit().remove(id + ".shape").remove(id + ".exercises").remove(id + ".color").apply();
    }

    private static int icon(String type) {
        return switch (type) {
            case "REST" -> R.drawable.ic_rest_day_bed;
            case "BALANCE" -> R.drawable.ic_ui_balance;
            case "CARDIO" -> R.drawable.ic_ui_cardio;
            case "STRETCH" -> R.drawable.ic_ui_stretch;
            default -> R.drawable.ic_ui_strength;
        };
    }
}
