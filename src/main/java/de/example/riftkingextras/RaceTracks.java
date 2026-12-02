package de.example.riftkingextras;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The pages of the race graph: page 0 is the race of the HUD (collection and rivals from the race settings), the
 * others are extra tracks (RaceConfig.tracks). Every update stores your amount and each rival's in the race history.
 */
final class RaceTracks {
    private RaceTracks() {}

    record Rival(String spec, String name, long amount, int rank) {}

    record PageView(String title, String boardId, long mine, int myRank, List<Rival> rivals, long updatedMs, String error) {}

    private static final Map<String, PageView> VIEWS = new ConcurrentHashMap<>();

    /** The rivals of a comma separated list ("top" if it is empty). */
    static List<String> specs(String list) {
        List<String> out = new ArrayList<>();
        if (list != null) for (String s : list.split(",")) if (!s.isBlank()) out.add(s.trim());
        if (out.isEmpty()) out.add("top");
        return out;
    }

    /** All pages: [collection, rivals]; the first is the race of the HUD. */
    static List<String[]> pages() {
        List<String[]> out = new ArrayList<>();
        out.add(new String[]{RaceConfig.collection, RaceConfig.rival});
        for (RaceConfig.Track t : RaceConfig.tracks) out.add(new String[]{t.collection, t.rivals});
        return out;
    }

    private static String key(String collection, String rivals) {
        return collection.trim().toLowerCase(java.util.Locale.ROOT) + "|" + rivals.trim().toLowerCase(java.util.Locale.ROOT);
    }

    static PageView view(String collection, String rivals) {
        return VIEWS.get(key(collection, rivals));
    }

    /** Asks Elite for every page (background thread). */
    static void refreshAll(UUID me, String myName) {
        List<String[]> pages = pages();
        for (int i = 0; i < pages.size(); i++) {
            if (i == 0 && !RaceConfig.enabled) continue;
            refresh(pages.get(i)[0], pages.get(i)[1], me, myName);
        }
    }

    private static void refresh(String collection, String rivals, UUID me, String myName) {
        String key = key(collection, rivals);
        PageView old = VIEWS.get(key);
        try {
            EliteDirectory.Board board = EliteDirectory.findCollection(collection);
            EliteDirectory.Entry mine = EliteDirectory.rankOf(board.id(), me, myName);
            List<Rival> list = new ArrayList<>();
            for (String spec : specs(rivals)) {
                try {
                    EliteDirectory.Entry r = EliteDirectory.rival(board.id(), spec);
                    if (r.ign() != null && r.ign().equalsIgnoreCase(myName)) continue; // that is you
                    list.add(new Rival(spec, r.ign(), Math.round(r.amount()), r.rank()));
                    RaceForecast.record(board.id(), r.ign(), Math.round(mine.amount()), Math.round(r.amount()));
                } catch (Exception ignored) {
                    // one rival that cannot be found does not stop the others
                }
            }
            String title = board.collection() != null ? board.collection() : board.title() != null ? board.title() : board.id();
            VIEWS.put(key, new PageView(title, board.id(), Math.round(mine.amount()), mine.rank(), list, System.currentTimeMillis(), null));
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            VIEWS.put(key, old == null ? new PageView(collection, "", -1, 0, List.of(), 0, message)
                    : new PageView(old.title(), old.boardId(), old.mine(), old.myRank(), old.rivals(), old.updatedMs(), message));
        }
    }
}
