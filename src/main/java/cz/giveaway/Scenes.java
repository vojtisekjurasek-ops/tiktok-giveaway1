package cz.giveaway;

import cz.giveaway.core.Game;
import cz.giveaway.core.Match;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The animated arenas shown while a minigame runs. */
final class Scenes {
    private static final String[] SKINS = {"steve", "alex", "ari", "efe", "kai", "makena", "noor", "sunny", "zuri"};
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF9AA3B2, GOLD = 0xFFFFD23F, RED = 0xFFFF4040;

    private Scenes() {}

    static void draw(GuiGraphics g, Font font, Match m, int width, int height) {
        int x = 8, y = 44, w = width - 16, h = height - 62;
        Screens.panel(g, x - 2, y - 2, x + w + 2, y + h + 2);
        if (m.game.kind == Game.Kind.RACE) race(g, font, m, x, y, w, h);
        else if (m.game == Game.RED_LIGHT) redLight(g, font, m, x, y, w, h);
        else if (m.game == Game.LUCKY_BLOCK) luckyBlock(g, font, m, x, y, w, h);
        else if (m.game == Game.KOTH) mountain(g, font, m, x, y, w, h);
        else if (m.game.kind == Game.Kind.GROUP) Games.group(g, font, m, x, y, w, h);
        else if (m.game == Game.CHAIRS || m.game == Game.HOT_POTATO || m.game == Game.WHEEL) {
            Games.circle(g, font, m, x, y, w, h);
        } else if (m.game == Game.FISHING) Games.fishing(g, font, m, x, y, w, h);
        else arena(g, font, m, x, y, w, h);
        String count = m.game.kind == Game.Kind.RACE || m.game.kind == Game.Kind.SCORE
                ? m.size() + " players" : m.aliveCount() + " / " + m.size() + " still in";
        g.drawCenteredString(font, count, width / 2, height - 12, GOLD);
    }

    static void head(GuiGraphics g, String name, int x, int y, int size) {
        String skin = SKINS[Math.floorMod(name.hashCode(), SKINS.length)];
        Identifier id = Identifier.withDefaultNamespace("textures/entity/player/wide/" + skin + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 8f, 8f, size, size, 8, 8, 64, 64);
    }

    static void item(GuiGraphics g, Item item, int x, int y) {
        g.renderItem(new ItemStack(item), x, y);
    }

    static void name(GuiGraphics g, Font font, Match.Entry e, int cx, int y, int max) {
        String text = e.player.label();
        while (text.length() > 1 && font.width(text) > max) text = text.substring(0, text.length() - 1);
        g.drawCenteredString(font, text, cx, y, !e.alive ? GRAY : e.player.bot() ? 0xFFC0C8D8 : WHITE);
    }

    private static void die(GuiGraphics g, int x, int y, int value) {
        g.fill(x, y, x + 13, y + 13, WHITE);
        int[][] pips = {{}, {4}, {0, 8}, {0, 4, 8}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};
        for (int p : pips[Math.max(0, Math.min(6, value))]) {
            int px = x + 2 + p % 3 * 4, py = y + 2 + p / 3 * 4;
            g.fill(px, py, px + 2, py + 2, 0xFF000000);
        }
    }

    /** Lanes with a moving rider and a checkered finish line. Shows the leaders. */
    private static void race(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        List<Match.Entry> leaders = m.ranking();
        int lanes = Math.min(leaders.size(), Math.max(1, h / 22));
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.retainAll(leaders.subList(0, lanes));
        int finish = x + w - 14;
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            int ly = y + i * h / lanes, lh = h / lanes - 1;
            Screens.blocks(g, Screens.floor(m.game), x, ly, w, lh, 0xFFB0B0B0);
            int px = x + 4 + (int) ((finish - x - 40) * Math.min(1, e.value / Match.FINISH));
            int bob = (int) ((System.currentTimeMillis() / 150 + i) % 2);
            int cy = ly + Math.max(0, (lh - 20) / 2);
            item(g, Screens.icon(m.game), px, cy + 5 + bob);
            head(g, e.player.name(), px + 3, cy + bob, 10);
            g.drawString(font, e.player.label(), px + 20, cy + 6, e.player.bot() ? 0xFFC0C8D8 : WHITE, true);
        }
        for (int fy = 0; fy < h; fy += 4) {
            for (int c = 0; c < 2; c++) {
                g.fill(finish + c * 4, y + fy, finish + c * 4 + 4, y + Math.min(h, fy + 4),
                        (fy / 4 + c) % 2 == 0 ? WHITE : 0xFF000000);
            }
        }
    }

    /** Players run up the field toward a lamp that switches between green and red. */
    private static void redLight(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        Screens.blocks(g, "sand", x, y, w, h, 0xFFB0B0B0);
        Screens.blocks(g, m.redLight() ? "redstone_block" : "emerald_block", x, y, w, 18, WHITE);
        g.drawCenteredString(font, m.redLight() ? "RED LIGHT" : "GREEN LIGHT", x + w / 2, y + 5, WHITE);
        List<Match.Entry> best = m.ranking();
        best = best.subList(0, Math.min(16, best.size()));
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.retainAll(best);
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            int cx = x + (2 * i + 1) * w / (2 * shown.size());
            int cy = y + h - 24 - (int) ((h - 46) * Math.min(1, e.value / Match.FINISH));
            head(g, e.player.name(), cx - 6, cy, 12);
            if (!e.alive) g.drawCenteredString(font, "X", cx, cy + 2, RED);
            name(g, font, e, cx, cy + 14, Math.max(12, w / shown.size() - 2));
        }
    }

    /** Players stand in a circle around the block while a gold light spins round. */
    private static void luckyBlock(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        Screens.blocks(g, "oak_planks", x, y, w, h, 0xFF808080);
        int mx = x + w / 2, my = y + h / 2;
        Screens.blocks(g, "gold_block", mx - 24, my - 24, 48, 48, WHITE);
        g.drawCenteredString(font, "?", mx, my - 4, WHITE);
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.sort(Comparator.comparing((Match.Entry e) -> !e.alive));
        shown = shown.subList(0, Math.min(20, shown.size()));
        int alive = (int) shown.stream().filter(e -> e.alive).count();
        int spin = (int) (System.currentTimeMillis() / 120 % Math.max(1, alive));
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            double a = 2 * Math.PI * i / shown.size();
            int cx = mx + (int) (Math.cos(a) * (w / 2 - 34));
            int cy = my + (int) (Math.sin(a) * (h / 2 - 22)) - 10;
            if (e.alive && i == spin) g.fill(cx - 10, cy - 2, cx + 10, cy + 18, GOLD);
            head(g, e.player.name(), cx - 8, cy, 16);
            if (!e.alive) g.drawCenteredString(font, "X", cx, cy + 4, RED);
            name(g, font, e, cx, cy + 18, 64);
        }
    }

    /** A stepped mountain: the higher a head is, the closer that player is to the top. */
    private static void mountain(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF78A7FF);
        int layers = 10, lh = h / layers, mid = x + w / 2;
        for (int i = 0; i < layers; i++) {          // i = 0 is the peak
            int half = w / 12 + (w / 2 - w / 12) * i / (layers - 1);
            String block = i < 3 ? "snow" : i < 7 ? "stone" : "moss_block";
            Screens.blocks(g, block, mid - half, y + i * lh, half * 2, i == layers - 1 ? h - i * lh : lh, 0xFFC0C0C0);
        }
        item(g, Items.GOLDEN_HELMET, mid - 8, y);
        List<Match.Entry> best = m.ranking();
        best = best.subList(0, Math.min(24, best.size()));
        List<Match.Entry> shown = new ArrayList<>(m.seats());
        shown.retainAll(best);
        for (int i = 0; i < shown.size(); i++) {
            Match.Entry e = shown.get(i);
            double up = Math.min(1, e.value / Match.FINISH);
            int half = w / 12 + (int) ((w / 2 - w / 12) * (1 - up));
            int cx = mid - half + 8 + (2 * half - 16) * (2 * i + 1) / (2 * shown.size());
            int cy = y + 12 + (int) ((h - 32) * (1 - up));
            head(g, e.player.name(), cx - 6, cy, 12);
            name(g, font, e, cx, cy + 13, 60);
            if (e == m.last()) g.drawCenteredString(font, "!", cx, cy - 9, RED);
        }
    }

    /** A block floor with a head for every player, plus effects for each kind of game. */
    private static void arena(GuiGraphics g, Font font, Match m, int x, int y, int w, int h) {
        Screens.blocks(g, Screens.floor(m.game), x, y, w, h, 0xFF808080);
        List<Match.Entry> seats = new ArrayList<>(m.seats());
        int room = Math.max(1, (w / 46) * (h / 34));
        if (seats.size() > room) {
            // Too many to fit: show those still in, real viewers first.
            seats.sort(Comparator.<Match.Entry, Boolean>comparing(e -> !e.alive)
                    .thenComparing(e -> e.player.bot()));
            seats = seats.subList(0, room);
        }
        int cols = Math.max(1, Math.min(seats.size(), (int) Math.ceil(Math.sqrt(seats.size() * (double) w / h))));
        cols = Math.min(cols, Math.max(1, w / 46));
        int rows = Math.max(1, (seats.size() + cols - 1) / cols);
        int cw = w / cols, ch = h / rows;
        int size = Math.max(10, Math.min(24, Math.min(cw - 16, ch - 18)));
        long now = System.currentTimeMillis();

        if (m.game == Game.DIAMOND_DIG) {
            for (int bx = 0; bx + 16 <= w; bx += 48) {
                for (int by = 0; by + 16 <= h; by += 32) Screens.blocks(g, "diamond_ore", x + bx, y + by, 16, 16, WHITE);
            }
        }
        if (m.game == Game.TNT_RUN) {
            long gone = 100 * (m.size() - m.aliveCount()) / Math.max(1, m.size());
            for (int bx = 0; bx + 16 <= w; bx += 16) {
                for (int by = 0; by + 16 <= h; by += 16) {
                    if (Math.floorMod((bx * 7919 + by * 104729 + bx * by * 31) / 16 * 37, 101) < gone * 2 / 3) {
                        g.fill(x + bx, y + by, x + bx + 16, y + by + 16, 0xFF101010);
                    }
                }
            }
        }
        if (m.game == Game.EGG_HUNT) {
            for (int i = 0; i < 18; i++) {
                item(g, Items.EGG, x + Math.floorMod(i * 89, Math.max(1, w - 16)),
                        y + Math.floorMod(i * 47, Math.max(1, h - 16)));
            }
        }

        for (int i = 0; i < seats.size(); i++) {
            Match.Entry e = seats.get(i);
            int cx = x + i % cols * cw + cw / 2, cy = y + i / cols * ch + (ch - size - 10) / 2;
            if (!e.alive) {
                Screens.blocks(g, "obsidian",
                        cx - size / 2 - 3, cy - 2, size + 6, size + 6, 0xFF606060);
                g.drawCenteredString(font, "X", cx, cy + size / 2 - 4, RED);
                name(g, font, e, cx, cy + size + 5, cw - 4);
                continue;
            }
            if (m.game == Game.EGG_HUNT) {
                cx += (int) (Math.sin(now / 600.0 + i * 2.1) * Math.max(0, cw / 2 - size));
            }
            int hop = (int) (Math.abs(Math.sin(now / 180.0 + i * 1.7)) * 3);
            head(g, e.player.name(), cx - size / 2, cy - hop, size);
            name(g, font, e, cx, cy + size + 5, cw - 4);
            if (m.game == Game.DICE) {
                die(g, cx + size / 2 + 2, cy, (int) e.value);
            } else if (m.game == Game.BALLOONS) {
                String[] colors = {"red_wool", "yellow_wool", "blue_wool"};
                for (int b = 0; b < Math.ceil(e.value / 34); b++) {
                    int bx = cx - 14 + b * 10, by = cy - hop - 13;
                    Screens.blocks(g, colors[b], bx, by, 8, 9, WHITE);
                    g.fill(bx + 3, by + 9, bx + 4, by + 13, WHITE);
                }
            } else if (m.game == Game.DIAMOND_DIG) {
                g.drawString(font, Integer.toString((int) e.value), cx + size / 2 + 2, cy + 8, GOLD, true);
                item(g, Items.DIAMOND_PICKAXE, cx - size / 2 - 14, cy + (int) ((now / 250 + i) % 2) * 4);
            } else if (m.game.kind == Game.Kind.FIGHT) {
                int bar = (int) (size * e.value / 100);
                g.fill(cx - size / 2, cy + size + 1, cx + size / 2, cy + size + 3, 0xFF400000);
                g.fill(cx - size / 2, cy + size + 1, cx - size / 2 + bar, cy + size + 3, 0xFF40E040);
            } else if (m.game.kind == Game.Kind.SCORE) {
                g.drawString(font, Integer.toString((int) e.value), cx + size / 2 + 2, cy, GOLD, true);
                // Collected items pop up above the head.
                if ((now / 300 + i * 3) % 5 == 0) item(g, Screens.icon(m.game), cx - 8, cy - 16);
            }
            if (e == m.last() && m.game != Game.BALLOONS) {
                Item effect = Screens.icon(m.game);
                g.fill(cx - size / 2 - 2, cy - hop - 2, cx + size / 2 + 2, cy - hop, GOLD);
                item(g, effect, cx + size / 2 - 6, cy - hop - 10);
            }
        }

        if (m.game.kind == Game.Kind.SURVIVE) {
            // Hazards falling from the top (decoration only).
            for (int i = 0; i < 7; i++) {
                int fx = x + 8 + Math.floorMod(i * 97 + (int) (now / 900) * 53, Math.max(1, w - 32));
                int fy = y + (int) ((now / 6 + i * 71) % Math.max(1, h - 16));
                item(g, Screens.icon(m.game), fx, fy);
            }
        }
    }
}
