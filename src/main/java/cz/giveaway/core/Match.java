package cz.giveaway.core;

import java.util.*;

/** One round of a minigame. Call step() until finished(). Every player has the same odds. */
public final class Match {
    public static final double FINISH = 100;
    private static final int SCORE_STEPS = 120;

    public static final class Entry {
        public final Lobby.Player player;
        public double value;      // race distance, health or score
        public boolean alive = true;
        public int choice;        // elevator, door or side in group games
        private double order;     // finishing / elimination order, bigger is better
        Entry(Lobby.Player player) { this.player = player; }
    }

    public final Game game;
    private final List<Entry> entries = new ArrayList<>();
    private final Random rng;
    private int steps;
    private boolean done;
    private String event;
    private Entry last;
    private final List<Entry> seats;

    public Match(Game game, List<Lobby.Player> players, Random rng) {
        this.game = game;
        this.rng = rng;
        for (Lobby.Player p : players) entries.add(new Entry(p));
        Collections.shuffle(entries, rng);
        seats = List.copyOf(entries);
        if (game.kind == Game.Kind.FIGHT) entries.forEach(e -> e.value = 100);
        event = "Go!";
        if (game.kind == Game.Kind.GROUP) assign();
        if (game.kind == Game.Kind.DICE) entries.forEach(e -> e.value = 1 + rng.nextInt(6));
        done = entries.size() < 2;
    }

    /** Players in a fixed order, so each keeps the same place on screen. */
    public List<Entry> seats() { return seats; }
    /** The player something just happened to (hit, knocked out or holding the hill), or null. */
    public Entry last() { return last; }
    public boolean finished() { return done; }
    public String event() { return event; }
    public int size() { return entries.size(); }
    public long aliveCount() { return entries.stream().filter(e -> e.alive).count(); }

    public void step() {
        if (done) return;
        steps++;
        switch (game.kind) {
            case RACE -> race();
            case LIGHT -> light();
            case SURVIVE -> { if (steps % 10 == 0) eliminate((int) Math.ceil(aliveCount() * 0.2)); }
            case LUCK -> { if (steps % 8 == 0) eliminate(Math.max(1, (int) aliveCount() / 10)); }
            case FIGHT -> fight();
            case SCORE -> score();
            case GROUP -> { if (steps % 10 == 5) reveal(); else if (steps % 10 == 0) assign(); }
            case DICE -> { if (steps % 10 == 5) dropLowest(); else if (steps % 10 == 0) roll(); }
        }
    }

    private void race() {
        for (Entry e : entries) e.value += rng.nextDouble() * 1.6;
        for (Entry e : entries) {
            if (e.value >= FINISH) {
                done = true;
                event = e.player.label() + " crossed the line!";
            }
        }
    }

    private boolean red;
    private int bad = -1;

    /** The losing choice while it is being shown, otherwise -1. */
    public int bad() { return bad; }

    private void assign() {
        bad = -1;
        List<Entry> a = alive();
        Collections.shuffle(a, rng);
        for (int i = 0; i < a.size(); i++) a.get(i).choice = i % game.groups();
        // Shuffle which choice is which, so uneven splits favour nobody.
        List<Integer> names = new ArrayList<>();
        for (int i = 0; i < game.groups(); i++) names.add(i);
        Collections.shuffle(names, rng);
        a.forEach(e -> e.choice = names.get(e.choice));
        event = "Choose...";
    }

    private void reveal() {
        bad = rng.nextInt(game.groups());
        List<Entry> losers = alive();
        losers.removeIf(e -> e.choice != bad);
        if (losers.size() == aliveCount()) return;   // never knock out everyone
        for (Entry e : losers) knockOut(e);
        event = losers.isEmpty() ? "Everyone is safe!" : losers.size() + " out!";
        if (aliveCount() <= 1) done = true;
    }

    private void roll() {
        alive().forEach(e -> e.value = 1 + rng.nextInt(6));
        event = "Rolling...";
    }

    private void dropLowest() {
        List<Entry> a = alive();
        double low = a.stream().mapToDouble(e -> e.value).min().orElse(0);
        List<Entry> losers = new ArrayList<>(a);
        losers.removeIf(e -> e.value != low);
        if (losers.size() == a.size()) return;
        for (Entry e : losers) knockOut(e);
        event = "Lowest roll " + (int) low + " is out!";
        if (aliveCount() <= 1) done = true;
    }
    private int phaseLeft = 12;

    public boolean redLight() { return red; }

    /** Run on green. When the light turns red, some players are caught moving. */
    private void light() {
        if (phaseLeft-- <= 0) {
            red = !red;
            phaseLeft = red ? 5 + rng.nextInt(4) : 8 + rng.nextInt(10);
            if (red) {
                event = "RED LIGHT!";
                List<Entry> a = alive();
                Collections.shuffle(a, rng);
                for (Entry e : a) if (aliveCount() > 1 && rng.nextInt(8) == 0) knockOut(e);
                if (aliveCount() <= 1) done = true;
            } else {
                event = "GREEN LIGHT!";
            }
        }
        if (red) return;
        for (Entry e : alive()) e.value += rng.nextDouble() * 2.2;
        for (Entry e : alive()) {
            if (e.value >= FINISH) {
                done = true;
                event = e.player.label() + " made it!";
            }
        }
    }

    private List<Entry> alive() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries) if (e.alive) out.add(e);
        return out;
    }

    private void knockOut(Entry e) {
        e.alive = false;
        last = e;
        e.order = steps + rng.nextDouble() * 0.5;
        event = e.player.label() + " is out!";
    }

    private void eliminate(int count) {
        List<Entry> a = alive();
        Collections.shuffle(a, rng);
        for (int i = 0; i < Math.min(count, a.size() - 1); i++) knockOut(a.get(i));
        if (aliveCount() <= 1) done = true;
    }

    private void fight() {
        int attacks = Math.max(1, (int) aliveCount() / 8);
        for (int i = 0; i < attacks; i++) {
            List<Entry> a = alive();
            if (a.size() < 2) break;
            Entry target = a.get(rng.nextInt(a.size()));
            last = target;
            target.value = Math.max(0, target.value - (game == Game.BALLOONS ? 34 : 8 + rng.nextInt(13)));
            if (target.value == 0) knockOut(target);
        }
        if (aliveCount() <= 1) done = true;
    }

    private void score() {
        if (game == Game.KOTH) {
            climb();
            return;
        } else {
            for (Entry e : entries) if (rng.nextInt(5) == 0) e.value += 1 + rng.nextInt(3);
            event = Math.max(0, (SCORE_STEPS - steps) / 5) + "s left";
        }
        if (steps >= SCORE_STEPS) done = true;
    }

    /** Everyone climbs and sometimes slips; the first to the top is King of the Hill. */
    private void climb() {
        for (Entry e : entries) {
            if (rng.nextInt(50) == 0) {
                e.value *= 0.6;
                last = e;
                event = e.player.label() + " slipped!";
            } else {
                e.value += rng.nextDouble() * 2.4;
            }
        }
        for (Entry e : entries) {
            if (e.value >= FINISH) {
                done = true;
                event = e.player.label() + " is King of the Hill!";
            }
        }
    }

    /** Best first. Ties keep the random order from the start of the round. */
    public List<Entry> ranking() {
        List<Entry> out = new ArrayList<>(entries);
        Comparator<Entry> best = Comparator.<Entry, Boolean>comparing(e -> e.alive)
                .thenComparingDouble(e -> e.alive ? e.value : e.order);
        out.sort(best.reversed());
        return out;
    }

    /** The prize goes to the best placed real viewer. Bots can never take it. */
    public Optional<Lobby.Player> prizeWinner() {
        return ranking().stream().map(e -> e.player).filter(p -> !p.bot()).findFirst();
    }
}
