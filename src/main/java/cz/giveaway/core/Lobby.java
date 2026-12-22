package cz.giveaway.core;

import java.util.*;

/** Who joined the giveaway. Viewers join by typing the keyword; bots are only filler. */
public final class Lobby {
    public record Player(String name, boolean bot) {
        public String label() { return bot ? "[BOT] " + name : name; }
    }

    private static final String[] BOT_NAMES = {"Steve", "Alex", "Creeper", "Zombie", "Skeleton",
            "Enderman", "Villager", "Piglin", "Blaze", "Slime", "Wither", "Allay", "Axolotl", "Fox"};

    private final Map<String, Player> viewers = new LinkedHashMap<>();
    private final Deque<String> chat = new ArrayDeque<>();
    private String keyword = "";
    private int bots;
    private boolean open;

    public void start(String keyword, int bots) {
        this.keyword = keyword.strip();
        this.bots = Math.max(0, Math.min(100, bots));
        viewers.clear();
        chat.clear();
        open = !this.keyword.isEmpty();
    }

    public void close() { open = false; }

    /** Returns true if this message added a new viewer. */
    public boolean onChat(String user, String message) {
        String name = clean(user, 24);
        String text = clean(message, 60);
        if (name.isEmpty()) return false;
        chat.addLast(name + ": " + text);
        while (chat.size() > 12) chat.removeFirst();
        if (!open || !text.equalsIgnoreCase(keyword)) return false;
        return viewers.putIfAbsent(name.toLowerCase(Locale.ROOT), new Player(name, false)) == null;
    }

    /** Removes colour codes and control characters from anything a viewer typed. */
    static String clean(String s, int max) {
        String out = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").strip();
        return out.length() > max ? out.substring(0, max) : out;
    }

    public int viewerCount() { return viewers.size(); }
    public int botCount() { return bots; }
    public String keyword() { return keyword; }
    public List<String> chat() { return new ArrayList<>(chat); }

    public List<Player> participants() {
        List<Player> all = new ArrayList<>(viewers.values());
        for (int i = 0; i < bots; i++) {
            all.add(new Player(BOT_NAMES[i % BOT_NAMES.length] + "_" + (i + 1), true));
        }
        return all;
    }
}
