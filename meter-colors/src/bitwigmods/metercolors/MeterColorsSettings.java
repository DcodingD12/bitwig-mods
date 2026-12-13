package bitwigmods.metercolors;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;
import java.util.Arrays;

/** The mod's controls under Settings > Mods. */
public final class MeterColorsSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods"); // the page every mod shares: this exact ID
        Section section = preferences.section(mods, "meter-colors", "Meter Colors");

        String[] options = Arrays.copyOf(MeterModel.NAMES, MeterModel.OWN + 1);
        options[MeterModel.OWN] = "Eigene";
        String[] zones = {"Oben", "Mitte", "Unten"};
        String[] parts = {"Farbton", "Sättigung", "Helligkeit"};
        for (int z = 0; z < 3; z++) {
            int zone = z;
            preferences.dropdown("color_" + zone, zones[zone] + ": Farbe", options).in(section)
                    .value(() -> MeterState.choice(zone), v -> MeterState.put("color_" + zone, v));
            for (int p = 0; p < 3; p++) {
                int part = p;
                preferences.slider("own_" + zone + "_" + part, zones[zone] + ": eigene " + parts[part],
                                0, part == 0 ? 360 : 100).wholeNumbers().in(section)
                        .value(() -> MeterState.own(zone, part),
                                v -> MeterState.put("own_" + zone + "_" + part, (int) Math.round(v)));
            }
        }
        preferences.slider("red_db", "Rot ab", -39, 0).wholeNumbers().decibels().in(section)
                .value(MeterState::redDb, v -> MeterState.put("red_db", (int) Math.round(v)));
        preferences.slider("orange_db", "Orange ab", -40, -1).wholeNumbers().decibels().in(section)
                .value(MeterState::orangeDb, v -> MeterState.put("orange_db", (int) Math.round(v)));
        preferences.slider("blend", "Verlauf (%)", 0, 100).wholeNumbers().in(section)
                .value(MeterState::blend, v -> MeterState.put("blend", (int) Math.round(v)));
    }
}
