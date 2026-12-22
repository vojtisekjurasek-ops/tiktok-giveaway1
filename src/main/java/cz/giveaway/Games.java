package cz.giveaway;

import cz.giveaway.core.Game;
import cz.giveaway.core.Match;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Items;

/** Arenas for the elevator, door, bridge, chair, potato, wheel and fishing games. */
final class Games {
    private static final int WHITE = 0xFFFFFFFF, GOLD = 0xFFFFD23F, RED = 0xFFFF4040, BLACK = 0xFF101010;
    private static final String[] WOOL = {"red_wool", "blue_wool", "lime_wool", "yellow_wool"};

    private Games() {}

    /** Games where everyone picks an elevator, door or side and one of them loses. */
    static void group(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        int n = m.game.groups(), cw = w / n, bad = m.bad();
        String sky = switch (m.game) {
            case ELEVATOR -> "deepslate_bricks";
            case GLASS_BRIDGE -> "obsidian";
            case COLOR_FLOOR -> "quartz_block_side";
            case TUG -> "moss_block";
            default -> "stone_bricks";
        };
        Screens.blocks(g, sky, x, y, w, h, 0xFF707070);
        for (int c = 0; c < n; c++) {
            int left = x + c * cw + 6, width = cw - 12, floor = y + h - 22;
            boolean lost = c == bad;
            int drop = 0;
            switch (m.game) {
                case ELEVATOR -> {
                    drop = lost ? 16 : (int) (Math.sin(System.currentTimeMillis() / 400.0 + c) * 3);
                    g.fill(left + width / 2 - 1, y, left + width / 2 + 1, y + 22 + drop, lost ? RED : 0xFFB0B8C4);
                    g.fill(left, y + 22 + drop, left + width, floor + drop, 0xFF2A2E36);
                    Screens.blocks(g, "iron_block", left, y + 22 + drop, width, 6, WHITE);
                    Screens.blocks(g, "iron_block", left, floor + drop - 6, width, 6, WHITE);
                }
                case GLASS_BRIDGE -> {
                    if (!lost) Screens.blocks(g, "glass", left, floor - 60, width, 60, WHITE);
                    else g.drawCenteredString(font, "CRACK!", left + width / 2, floor - 30, RED);
                }
                case COLOR_FLOOR -> {
                    if (!lost) Screens.blocks(g, WOOL[c], left, floor - 20, width, 34, WHITE);
                    else g.fill(left, floor - 20, left + width, floor + 14, BLACK);
                }
                case DOORS -> {
                    Screens.blocks(g, "oak_planks", left + width / 2 - 20, y + 8, 40, 56, WHITE);
                    g.fill(left + width / 2 + 10, y + 36, left + width / 2 + 14, y + 40, GOLD);
                    if (lost) {
                        g.fill(left + width / 2 - 16, y + 12, left + width / 2 + 16, y + 60, BLACK);
                        int fx = left + width / 2 - 12;
                        Screens.blocks(g, "lime_wool", fx, y + 24, 24, 24, WHITE);
                        g.fill(fx + 3, y + 30, fx + 9, y + 36, BLACK);
                        g.fill(fx + 15, y + 30, fx + 21, y + 36, BLACK);
                        g.fill(fx + 9, y + 36, fx + 15, y + 46, BLACK);
                    }
                }
                case TUG -> {
                    Screens.blocks(g, lost ? "magma" : "oak_planks", left, floor, width, 14, WHITE);
                }
                default -> {                       // anvil
                    int ay = lost ? floor - 40 : y + 4;
                    Scenes.item(g, Items.ANVIL, left + width / 2 - 8, ay);
                    g.fill(left, floor, left + width, floor + 10, lost ? RED : 0xFF555555);
                }
            }
            String label = switch (m.game) {
                case ELEVATOR -> "LIFT " + (c + 1);
                case DOORS -> "DOOR " + (c + 1);
                case TUG -> c == 0 ? "RED TEAM" : "BLUE TEAM";
                case GLASS_BRIDGE -> c == 0 ? "LEFT" : "RIGHT";
                case COLOR_FLOOR -> new String[]{"RED", "BLUE", "GREEN", "YELLOW"}[c];
                default -> "SPOT " + (c + 1);
            };
            g.drawCenteredString(font, label, left + width / 2, y + h - 10, lost ? RED : WHITE);

            // Everyone still in, plus the players who just lost on the losing spot.
            List<Match.Entry> here = new ArrayList<>();
            for (Match.Entry e : m.seats()) if (e.choice == c && (e.alive || lost)) here.add(e);
            here.sort(Comparator.comparing((Match.Entry e) -> !e.alive));
            int per = Math.max(1, width / 42), rows = Math.max(1, (h - 90) / 24);
            int shown = Math.min(here.size(), per * rows);
            for (int i = 0; i < shown; i++) {
                Match.Entry e = here.get(i);
                int px = left + (i % per) * (width / per) + width / per / 2;
                int py = floor - 34 - (i / per) * 24 + (m.game == Game.ELEVATOR ? drop : 0);
                Scenes.head(g, e.player.name(), px - 6, py, 12);
                if (!e.alive) g.drawCenteredString(font, "X", px, py + 2, RED);
                Scenes.name(g, font, e, px, py + 13, Math.max(16, width / per - 2));
            }
            if (here.size() > shown) {
                g.drawCenteredString(font, "+" + (here.size() - shown), left + width / 2, floor - 2, GOLD);
            }
        }
        if (m.game == Game.TUG) {
            g.fill(x + w / 4, y + h - 34, x + 3 * w / 4, y + h - 31, 0xFFD9A066);
            g.fill(x + w / 2 - 2, y + h - 40, x + w / 2 + 2, y + h - 26, RED);
        }
    }

    /** Musical Chairs, Hot Potato and Wheel of Fortune. */
    static void circle(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        Screens.blocks(g, Screens.floor(m.game), x, y, w, h, 0xFF808080);
        int mx = x + w / 2, my = y + h / 2;
        long now = System.currentTimeMillis();
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.sort(Comparator.comparing((Match.Entry e) -> !e.alive));
        shown = shown.subList(0, Math.min(18, shown.size()));
        int alive = (int) shown.stream().filter(e -> e.alive).count();

        if (m.game == Game.CHAIRS) {
            // One chair too few, always.
            int chairs = Math.max(1, alive - Math.max(1, alive / 10));
            for (int i = 0; i < chairs; i++) {
                double a = 2 * Math.PI * i / chairs;
                chair(g, mx + (int) (Math.cos(a) * w / 5) - 8, my + (int) (Math.sin(a) * h / 5) - 8);
            }
            Scenes.item(g, Items.JUKEBOX, mx - 8, my - 8);
        } else if (m.game == Game.WHEEL) {
            wheel(g, mx, my, Math.min(w, h) / 4, now);
        }

        int spin = (int) (now / 150 % Math.max(1, alive));
        double walk = m.game == Game.CHAIRS ? now / 1500.0 : 0;
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            double a = 2 * Math.PI * i / shown.size() + walk;
            int cx = mx + (int) (Math.cos(a) * (w / 2 - 34));
            int cy = my + (int) (Math.sin(a) * (h / 2 - 22)) - 10;
            head(g, e, cx, cy);
            if (!e.alive) g.drawCenteredString(font, "X", cx, cy + 4, RED);
            Scenes.name(g, font, e, cx, cy + 18, 60);
            if (m.game == Game.HOT_POTATO && e.alive && i == spin) Scenes.item(g, Items.BAKED_POTATO, cx + 6, cy - 8);
        }
        if (m.game == Game.HOT_POTATO) Scenes.item(g, Items.TNT, mx - 8, my - 8);
    }

    private static void head(GuiGraphics g, Match.Entry e, int cx, int cy) {
        Scenes.head(g, e.player.name(), cx - 8, cy, 16);
    }

    private static void chair(GuiGraphics g, int x, int y) {
        g.fill(x + 2, y, x + 5, y + 16, 0xFF6B4423);
        g.fill(x + 2, y + 8, x + 14, y + 11, 0xFFB98A55);
        g.fill(x + 11, y + 11, x + 14, y + 16, 0xFF6B4423);
    }

    private static void wheel(GuiGraphics g, int mx, int my, int r, long now) {
        int[] colors = {0xFFE03C3C, 0xFFFFC21A, 0xFF3AA7FF, 0xFF52D053};
        double turn = now % 62832 / 500.0;
        for (int dx = -r; dx < r; dx += 3) {
            for (int dy = -r; dy < r; dy += 3) {
                if (dx * dx + dy * dy > r * r) continue;
                int slice = Math.floorMod((int) Math.floor((Math.atan2(dy, dx) + turn) / (Math.PI / 4)), 4);
                g.fill(mx + dx, my + dy, mx + dx + 3, my + dy + 3, colors[slice]);
            }
        }
        g.fill(mx - 3, my - 3, mx + 3, my + 3, WHITE);
        g.fill(mx - 2, my - r - 10, mx + 2, my - r + 4, WHITE);
    }

    /** A dock over water, with rods, fish and each player's catch. */
    static void fishing(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        int dock = h / 2;
        g.fill(x, y, x + w, y + dock, 0xFF78A7FF);
        g.fill(x, y + dock, x + w, y + h, 0xFF2455B8);
        Screens.blocks(g, "oak_planks", x, y + dock - 8, w, 10, WHITE);
        long now = System.currentTimeMillis();
        for (int i = 0; i < 9; i++) {
            int fx = x + (int) ((now / 30 + i * 61) % Math.max(1, w - 16));
            Scenes.item(g, i % 3 == 0 ? Items.SALMON : Items.COD, fx, y + dock + 34 + i % 3 * 20);
        }
        List<Match.Entry> best = m.ranking();
        best = best.subList(0, Math.min(10, best.size()));
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.retainAll(best);
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            int cx = x + (2 * i + 1) * w / (2 * shown.size());
            Scenes.head(g, e.player.name(), cx - 8, y + dock - 24, 16);
            Scenes.name(g, font, e, cx, y + dock - 36, w / shown.size() - 2);
            g.drawCenteredString(font, Integer.toString((int) e.value), cx, y + dock - 47, GOLD);
            g.fill(cx + 10, y + dock - 16, cx + 11, y + dock + 24, WHITE);
            g.fill(cx + 9, y + dock + 24, cx + 13, y + dock + 28, RED);
        }
    }
}
