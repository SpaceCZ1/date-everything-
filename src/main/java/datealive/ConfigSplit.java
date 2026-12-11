package datealive;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Moving the settings out of the old one-file config. Until this update, every setting was in config/datealive-common.toml.
 * Now the game's settings are in datealive-server.toml (NeoForge sends that file to every player who joins, so their windows
 * and tooltips use the server's numbers), each player's view settings in datealive-client.toml, and only the AI's settings
 * (with the API keys) stay in the common file (DateALiveConfig).
 *
 * The first time the game starts with this version, before NeoForge loads the files (it drops what a file's spec no longer
 * has, so the old values would be lost), the settings in the old file are copied into the new files that don't exist yet.
 * Only whole tables of the game's sections are copied, never the AI's ([ai] and everything under it) and never a line naming an
 * API key: the server file is sent to players. Comments are left out (NeoForge writes them back). It never throws: at worst,
 * nothing is copied and the new files start with the defaults. Plain Java, so it can be tested.
 */
public final class ConfigSplit {
    private ConfigSplit() {}

    public static final String COMMON_FILE = "datealive-common.toml", SERVER_FILE = "datealive-server.toml", CLIENT_FILE = "datealive-client.toml";

    /** The sections (by their first name) that now live in the server file. */
    public static final Set<String> SERVER = Set.of("talks", "gifts", "comments", "dates", "summon", "ast", "inverse", "fraxinus", "home", "sandalphon",
            "progression", "research", "fabricator", "wizard", "reiryoku", "fissures", "extractor", "ritual", "spacequakes", "ships", "cargo",
            "bandersnatch", "restorer", "quality", "prototypes", "power", "dem", "bunkers", "implants", "angelUses", "orbit", "customSuit", "cyberware", "uplink", "moon", "westcott", "manual", "difficulty", "compat", "tensura", "gender", "routes");
    /** ...and in the client file. ([sandalphon] is in both: twoHandedFirstPerson is the player's, breakTerrain the server's.) */
    public static final Set<String> CLIENT = Set.of("sandalphon", "weapons", "body");

    /** A table's header line: [name] or [name.sub], not an array of tables ([[...]]). */
    static final Pattern HEADER = Pattern.compile("^\\s*\\[(?!\\[)([^\\[\\]]+)\\]\\s*(#.*)?$");

    /** A header's first name ("wizard" for [wizard.heat]); null for a line that isn't a header. */
    static String section(String line) {
        Matcher m = HEADER.matcher(line);
        if (!m.matches()) return null;
        String name = m.group(1).trim();
        int dot = name.indexOf('.');
        String first = dot < 0 ? name : name.substring(0, dot);
        return first.trim().replace("\"", "").replace("'", "").toLowerCase(Locale.ROOT);
    }

    /** Whether a line could hold an API key (it's never copied anywhere). */
    static boolean secret(String line) {
        String l = line.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        return l.contains("apikey") || l.contains("secret") || l.contains("token=") || l.contains("token =");
    }

    /**
     * The tables of a TOML text (as NeoForge writes it) whose first name is in {@code sections}, with their settings; the AI's
     * tables, the settings outside any table, comments and anything that could be a key are left out. "" if nothing is kept.
     */
    public static String tables(String toml, Set<String> sections) {
        if (toml == null || sections == null) return "";
        StringBuilder out = new StringBuilder();
        boolean keep = false, any = false;
        String header = null;
        for (String line : toml.split("\\R", -1)) {
            if (line.trim().startsWith("[[")) {                              // an array of tables: none of ours, never copied
                keep = false;
                header = null;
                continue;
            }
            String first = section(line);
            if (first != null) {
                keep = !first.equals("ai") && sections.contains(first);
                Matcher m = HEADER.matcher(line);
                header = keep && m.matches() ? "[" + m.group(1).trim() + "]" : null;   // without a comment after it
                continue;
            }
            String t = line.trim();
            if (!keep || t.isEmpty() || t.startsWith("#") || secret(line)) continue;
            if (header != null) {
                out.append(out.length() == 0 ? "" : "\n").append(header).append('\n');
                header = null;
            }
            out.append(line).append('\n');
            any = true;
        }
        return any ? out.toString() : "";
    }

    /**
     * Copies the old settings into the new files that don't exist yet (the client one only where {@code client}: a dedicated
     * server has no use for it). Returns the files it wrote. Run it before the configs are registered and loaded.
     */
    public static List<String> migrate(Path configDir, boolean client) {
        List<String> wrote = new ArrayList<>();
        try {
            if (configDir == null) return wrote;
            Path old = configDir.resolve(COMMON_FILE);
            if (!Files.isRegularFile(old)) return wrote;
            String text = Files.readString(old, StandardCharsets.UTF_8);
            if (copy(configDir.resolve(SERVER_FILE), text, SERVER)) wrote.add(SERVER_FILE);
            if (client && copy(configDir.resolve(CLIENT_FILE), text, CLIENT)) wrote.add(CLIENT_FILE);
        } catch (IOException | RuntimeException e) {
            // nothing more is copied: the new files start with the defaults
        }
        return wrote;
    }

    static boolean copy(Path to, String text, Set<String> sections) throws IOException {
        if (Files.exists(to)) return false;
        String kept = tables(text, sections);
        if (kept.isEmpty()) return false;
        Files.writeString(to, kept, StandardCharsets.UTF_8);
        return true;
    }
}
