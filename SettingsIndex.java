package datealive;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The server settings, one by one (docs/40): what the operators' screen lists and /datealive config finds. Read from the
 * server settings' own spec (their kinds, defaults, ranges, comments), so a new setting shows up with nothing else to do.
 * Values are always read fresh. Never the common file: the AI's keys live there.
 */
public final class SettingsIndex {
    private SettingsIndex() {}

    private static volatile List<ConfigEdit.Setting> ALL;
    private static volatile Map<String, ConfigEdit.Setting> BY_PATH;

    /** Every server setting, in the file's order. */
    public static List<ConfigEdit.Setting> all() {
        List<ConfigEdit.Setting> all = ALL;
        if (all == null) {
            List<ConfigEdit.Setting> out = new ArrayList<>();
            walk(DateALiveConfig.SERVER_SPEC.getValues(), new ArrayList<>(), out);
            Map<String, ConfigEdit.Setting> by = new HashMap<>();
            for (ConfigEdit.Setting s : out) by.put(s.path(), s);
            BY_PATH = by;
            ALL = all = Collections.unmodifiableList(out);
        }
        return all;
    }

    private static void walk(UnmodifiableConfig values, List<String> at, List<ConfigEdit.Setting> out) {
        for (Map.Entry<String, Object> e : values.valueMap().entrySet()) {
            List<String> path = new ArrayList<>(at);
            path.add(e.getKey());
            if (e.getValue() instanceof ModConfigSpec.ConfigValue<?> cv) out.add(setting(cv));
            else if (e.getValue() instanceof UnmodifiableConfig sub) walk(sub, path, out);
        }
    }

    private static ConfigEdit.Setting setting(ModConfigSpec.ConfigValue<?> cv) {
        Object def = cv.getDefault();
        Object spec = DateALiveConfig.SERVER_SPEC.getSpec().get(cv.getPath());
        String comment = "";
        Double min = null, max = null;
        if (spec instanceof ModConfigSpec.ValueSpec vs) {
            comment = vs.getComment() == null ? "" : vs.getComment();
            ModConfigSpec.Range<?> r = vs.getRange();
            if (r != null && r.getMin() instanceof Number lo && r.getMax() instanceof Number hi) {
                min = lo.doubleValue();
                max = hi.doubleValue();
            }
        }
        return new ConfigEdit.Setting(String.join(".", cv.getPath()), ConfigEdit.kind(def), def, min, max, ConfigEdit.choices(def), comment);
    }

    /** The setting at this path, or null. */
    public static ConfigEdit.Setting find(String path) {
        all();
        return path == null ? null : BY_PATH.get(path);
    }

    /** Its value holder. */
    public static ModConfigSpec.ConfigValue<?> value(String path) {
        Object v = DateALiveConfig.SERVER_SPEC.getValues().get(path);
        return v instanceof ModConfigSpec.ConfigValue<?> cv ? cv : null;
    }

    /** Its value now (its default before the settings load). */
    public static Object current(String path) {
        ModConfigSpec.ConfigValue<?> cv = value(path);
        if (cv == null) return null;
        try {
            return cv.get();
        } catch (IllegalStateException e) {
            return cv.getDefault();
        }
    }

    /** Sets it (no saving: SettingsService saves on the server). False if the settings aren't loaded. */
    @SuppressWarnings("unchecked")
    public static boolean set(String path, Object value) {
        ModConfigSpec.ConfigValue<Object> cv = (ModConfigSpec.ConfigValue<Object>) value(path);
        if (cv == null) return false;
        try {
            cv.set(value);
            return true;
        } catch (IllegalStateException | NullPointerException e) {  // not loaded yet (NeoForge checks that with checkNotNull)
            return false;
        }
    }

    /** Whether a setting's value is something its spec takes (a list's items, say), past what ConfigEdit checks. */
    public static boolean accepts(String path, Object value) {
        Object spec = DateALiveConfig.SERVER_SPEC.getSpec().get(SettingsIndex.split(path));
        return !(spec instanceof ModConfigSpec.ValueSpec vs) || vs.test(value);
    }

    static List<String> split(String path) {
        return List.of(path.split("\\."));
    }

    /** The settings of a section, in order. */
    public static List<ConfigEdit.Setting> section(String section) {
        List<ConfigEdit.Setting> out = new ArrayList<>();
        for (ConfigEdit.Setting s : all()) if (s.section().equals(section)) out.add(s);
        return out;
    }
}
