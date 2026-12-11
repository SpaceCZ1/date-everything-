package datealive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The bunker designs the game knows: read from data/&lt;namespace&gt;/bunker_designs/*.json (the built-in eight, and any a
 * datapack adds or replaces), checked, and sorted smallest kit first. The server's list is sent to each player, and that's
 * their client's list (the picker and the preview). Plain Java: BunkerService loads the files and sends the list.
 */
public final class BunkerDesigns {
    private BunkerDesigns() {}

    private static volatile List<Bunker.Design> server = List.of(), client = List.of();
    private static volatile Map<String, String> serverJson = Map.of();

    /**
     * Reads designs ({id: json}). Ones that don't read or don't pass Bunker.problems are left out, and their problems returned
     * ("id: problem").
     */
    public static List<String> load(Map<String, String> json, boolean forClient) {
        List<String> problems = new ArrayList<>();
        List<Bunker.Design> ok = new ArrayList<>();
        Map<String, String> kept = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : json.entrySet()) {
            Bunker.Design d;
            try {
                d = Bunker.parse(e.getKey(), e.getValue());
            } catch (RuntimeException ex) {
                problems.add(e.getKey() + ": " + ex.getMessage());
                continue;
            }
            List<String> p = Bunker.problems(d);
            if (!p.isEmpty()) {
                for (String s : p) problems.add(e.getKey() + ": " + s);
                continue;
            }
            ok.add(d);
            kept.put(e.getKey(), e.getValue());
        }
        ok.sort(Comparator.comparingInt(Bunker.Design::tier).thenComparing(Bunker.Design::kind).thenComparing(Bunker.Design::name));
        List<Bunker.Design> list = Collections.unmodifiableList(ok);
        if (forClient) {
            client = list;
        } else {
            server = list;
            serverJson = Collections.unmodifiableMap(kept);
        }
        return problems;
    }

    public static List<Bunker.Design> all(boolean forClient) {
        return forClient ? client : server;
    }

    /** The server's designs as JSON (what's sent to players). */
    public static Map<String, String> json() {
        return serverJson;
    }

    public static Bunker.Design get(String id, boolean forClient) {
        for (Bunker.Design d : all(forClient)) if (d.id().equals(id)) return d;
        return null;
    }

    public static int indexOf(String id, boolean forClient) {
        List<Bunker.Design> l = all(forClient);
        for (int i = 0; i < l.size(); i++) if (l.get(i).id().equals(id)) return i;
        return -1;
    }

    /** Whether the server's settings switched a design off (by its id, "datealive:foxhole", or just "foxhole"). */
    public static boolean disabled(String id, List<String> off) {
        for (String s : off) {
            String t = s.trim();
            if (t.isEmpty()) continue;
            if (t.equals(id) || !t.contains(":") && id.endsWith(":" + t)) return true;
        }
        return false;
    }

    /** For tests. */
    static void clear() {
        server = List.of();
        client = List.of();
        serverJson = Map.of();
    }
}
