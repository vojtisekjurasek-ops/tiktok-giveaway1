package cz.giveaway;

import static cz.giveaway.GiveawayClient.*;

import cz.giveaway.core.*;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Screens {
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF9AA3B2, GOLD = 0xFFFFD23F,
            PINK = 0xFFFF2D6F, CYAN = 0xFF2DE2E6;

    private Screens() {}

    static Item icon(Game g) {
        return switch (g) {
            case BOAT_RACE -> Items.OAK_BOAT;
            case RED_LIGHT -> Items.REDSTONE_TORCH;
            case TNT_RUN -> Items.TNT;
            case PVP_ARENA -> Items.DIAMOND_SWORD;
            case KOTH -> Items.GOLDEN_HELMET;
            case EGG_HUNT -> Items.EGG;
            case LUCKY_BLOCK -> Items.GOLD_BLOCK;
            case ELEVATOR -> Items.IRON_DOOR;
            case CHAIRS -> Items.OAK_STAIRS;
            case GLASS_BRIDGE -> Items.GLASS;
            case COLOR_FLOOR -> Items.PINK_WOOL;
            case DOORS -> Items.OAK_DOOR;
            case TUG -> Items.LEAD;
            case ANVIL -> Items.ANVIL;
            case HOT_POTATO -> Items.BAKED_POTATO;
            case WHEEL -> Items.CLOCK;
            case DICE -> Items.QUARTZ_BLOCK;
            case BALLOONS -> Items.SLIME_BALL;
            case FISHING -> Items.FISHING_ROD;
            case DIAMOND_DIG -> Items.DIAMOND_PICKAXE;
        };
    }

    /** Vanilla block used as the ground of each minigame. */
    static String floor(Game g) {
        return switch (g) {
            case BOAT_RACE, FISHING -> "prismarine_bricks";
            case RED_LIGHT, TNT_RUN -> "sand";
            case EGG_HUNT -> "moss_block";
            case LUCKY_BLOCK, CHAIRS, HOT_POTATO, TUG -> "oak_planks";
            case DIAMOND_DIG -> "deepslate_diamond_ore";
            default -> "stone_bricks";
        };
    }

    /** Fills an area with a repeated 16x16 block texture. */
    static void blocks(GuiGraphics g, String block, int x, int y, int w, int h, int tint) {
        Identifier id = Identifier.withDefaultNamespace("textures/block/" + block + ".png");
        for (int dx = 0; dx < w; dx += 16) {
            for (int dy = 0; dy < h; dy += 16) {
                g.blit(RenderPipelines.GUI_TEXTURED, id, x + dx, y + dy, 0f, 0f,
                        Math.min(16, w - dx), Math.min(16, h - dy), 16, 16, tint);
            }
        }
    }

    /** Dark inventory-style box with a bevelled edge. */
    static void panel(GuiGraphics g, int x, int y, int x2, int y2) {
        g.fill(x, y, x2, y2, 0xFF000000);
        g.fill(x + 1, y + 1, x2 - 1, y2 - 1, 0xFF8B8B8B);
        g.fill(x + 2, y + 2, x2 - 1, y2 - 1, 0xFF373737);
        g.fill(x + 2, y + 2, x2 - 2, y2 - 2, 0xE62B2B2B);
    }

    private abstract static class Base extends Screen {
        Base(String title) { super(Component.literal(title)); }

        @Override public boolean isPauseScreen() { return false; }

        void header(GuiGraphics g, String text, int color) {
            blocks(g, "dirt", 0, 0, width, height, 0xFF606060);
            blocks(g, "oak_planks", 0, 0, width, 24, 0xFF909090);
            g.fill(0, 24, width, 26, 0xFF000000);
            g.drawCenteredString(font, text, width / 2, 8, color);
        }

        void button(String text, int x, int y, int w, Runnable action) {
            addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                    .bounds(x, y, w, 20).build());
        }

        /** Text shrunk to fit a maximum width. */
        void fit(GuiGraphics g, String text, int x, int y, int max, int color) {
            float s = Math.min(1f, max / (float) Math.max(1, font.width(text)));
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(s, s);
            g.drawString(font, text, 0, 0, color, true);
            g.pose().popMatrix();
        }
    }

    static final class Setup extends Base {
        Setup() { super("TikTok Giveaway"); }

        @Override protected void init() {
            int x = width / 2 - 100;
            field(x, 40, "TikTok username (without @)", SERVER.username, 30, v -> SERVER.username = v.strip());
            field(x, 72, "Word viewers must type", keyword, 30, v -> keyword = v.strip());
            field(x, 104, "Prize", prize, 40, v -> prize = v);
            field(x, 136, "Join time in seconds (10-600)", Integer.toString(joinSeconds), 3,
                    v -> joinSeconds = number(v, 10, 600, 60));
            field(x, 168, "Number of bots (0-100)", Integer.toString(bots), 3,
                    v -> bots = number(v, 0, 100, 0));
            button("START GIVEAWAY", x, 196, 200, () -> {
                if (!keyword.isEmpty()) startGiveaway(minecraft);
            });
        }

        private void field(int x, int y, String label, String value, int max,
                           java.util.function.Consumer<String> onChange) {
            EditBox box = new EditBox(font, x, y, 200, 18, Component.literal(label));
            box.setMaxLength(max);
            box.setValue(value);
            box.setResponder(onChange);
            addRenderableWidget(box);
        }

        private static int number(String s, int min, int max, int fallback) {
            try { return Math.max(min, Math.min(max, Integer.parseInt(s.strip()))); }
            catch (NumberFormatException e) { return fallback; }
        }

        @Override public void render(GuiGraphics g, int mx, int my, float delta) {
            header(g, "TIKTOK GIVEAWAY", GOLD);
            String[] labels = {"TikTok username (without @)", "Word viewers must type", "Prize",
                    "Join time in seconds (10-600)", "Number of bots (0-100)"};
            for (int i = 0; i < labels.length; i++) {
                g.drawString(font, labels[i], width / 2 - 100, 30 + i * 32, GRAY, true);
            }
            g.drawCenteredString(font, SERVER.statusLine(), width / 2, height - 12, CYAN);
            super.render(g, mx, my, delta);
        }
    }

    static final class Joining extends Base {
        Joining() { super("Join now"); }

        @Override protected void init() {
            button("Pick game now", width / 2 - 154, height - 28, 150, () -> openPicker(minecraft));
            button("Cancel", width / 2 + 4, height - 28, 150, () -> reset(minecraft));
        }

        @Override public void render(GuiGraphics g, int mx, int my, float delta) {
            header(g, prize.isEmpty() ? "GIVEAWAY" : "GIVEAWAY: " + prize, GOLD);
            int mid = width / 2;
            g.drawCenteredString(font, "Type in TikTok chat:", mid / 2, 36, GRAY);
            big(g, LOBBY.keyword(), mid / 2, 50, mid - 16, 2.5f, PINK);
            int s = Math.max(0, (ticksLeft + 19) / 20);
            big(g, String.format("%d:%02d", s / 60, s % 60), mid / 2, 84, mid - 16, 4f, WHITE);
            g.drawCenteredString(font, LOBBY.viewerCount() + " viewers joined", mid / 2, 128, CYAN);
            g.drawCenteredString(font, "+ " + LOBBY.botCount() + " bots (no prize)", mid / 2, 141, GRAY);

            panel(g, mid + 4, 32, width - 8, height - 34);
            g.drawString(font, "LIVE CHAT", mid + 10, 37, GOLD, true);
            List<String> chat = LOBBY.chat();
            for (int i = 0; i < chat.size() && 50 + i * 11 < height - 44; i++) {
                fit(g, chat.get(i), mid + 10, 50 + i * 11, width - mid - 24, WHITE);
            }
            fit(g, SERVER.statusLine(), 8, height - 42, mid - 16, CYAN);
            super.render(g, mx, my, delta);
        }

        private void big(GuiGraphics g, String text, int cx, int y, int max, float scale, int color) {
            float s = Math.min(scale, max / (float) Math.max(1, font.width(text)));
            g.pose().pushMatrix();
            g.pose().translate(cx, y);
            g.pose().scale(s, s);
            g.drawCenteredString(font, text, 0, 0, color);
            g.pose().popMatrix();
        }
    }

    static final class Pick extends Base {
        Pick() { super("Pick the minigame"); }

        private int cellW() { return Math.min(96, (width - 12) / 5); }
        private int cellH() { return Math.min(42, (height - 62) / 4); }
        private int cellX(int i) { return width / 2 - cellW() * 5 / 2 + i % 5 * cellW(); }
        private int cellY(int i) { return 34 + i / 5 * cellH(); }

        @Override protected void init() {
            for (Game game : Game.values()) {
                int i = game.ordinal();
                addRenderableWidget(Button.builder(Component.empty(), b -> play(minecraft, game))
                        .bounds(cellX(i) + 1, cellY(i) + 1, cellW() - 2, cellH() - 2).build());
            }
            button("Cancel giveaway", width / 2 - 75, height - 24, 150, () -> reset(minecraft));
        }

        @Override public void render(GuiGraphics g, int mx, int my, float delta) {
            header(g, "PICK THE MINIGAME  |  " + LOBBY.viewerCount() + " viewers, "
                    + LOBBY.botCount() + " bots", GOLD);
            super.render(g, mx, my, delta);
            for (Game game : Game.values()) {
                int i = game.ordinal(), x = cellX(i), y = cellY(i);
                g.fill(x + 2, y + 2, x + 4, y + cellH() - 2, game.color);
                g.renderItem(new ItemStack(icon(game)), x + 6, y + cellH() / 2 - 8);
                fit(g, game.title, x + 25, y + cellH() / 2 - 4, cellW() - 29, WHITE);
            }
        }
    }

    static final class Play extends Base {
        private boolean finishedLayout;

        Play() { super("Minigame"); }

        @Override protected void init() {
            finishedLayout = match.finished();
            if (finishedLayout) {
                button("Play another game", width / 2 - 154, height - 28, 150, () -> {
                    stage = Stage.PICK;
                    show(minecraft);
                });
                button("New giveaway", width / 2 + 4, height - 28, 150, () -> reset(minecraft));
            }
        }

        @Override public void tick() {
            if (match != null && match.finished() && !finishedLayout) rebuildWidgets();
        }

        @Override public void render(GuiGraphics g, int mx, int my, float delta) {
            if (match == null) return;
            Game game = match.game;
            header(g, game.title.toUpperCase(), game.color);
            g.renderItem(new ItemStack(icon(game)), 8, 4);
            if (match.finished()) winner(g);
            else {
                g.drawCenteredString(font, match.event(), width / 2, 32, WHITE);
                Scenes.draw(g, font, match, width, height);
            }
            super.render(g, mx, my, delta);
        }

        private void winner(GuiGraphics g) {
            var winner = match.prizeWinner();
            panel(g, width / 2 - 140, 34, width / 2 + 140, 90);
            g.renderItem(new ItemStack(Items.NETHER_STAR), width / 2 - 8, 40);
            if (winner.isPresent()) {
                g.drawCenteredString(font, "WINNER: " + winner.get().name(), width / 2, 62, GOLD);
                g.drawCenteredString(font, prize.isEmpty() ? "Congratulations!" : "Prize: " + prize,
                        width / 2, 75, WHITE);
            } else {
                g.drawCenteredString(font, "No viewers joined", width / 2, 62, WHITE);
                g.drawCenteredString(font, "Bot demo round, no prize", width / 2, 75, GRAY);
            }
            rows(g, 96);
        }

        /** Leaderboard with a progress, health or score bar. */
        private void rows(GuiGraphics g, int top) {
            List<Match.Entry> list = match.ranking();
            int room = Math.max(1, (height - top - 44) / 14);
            double best = Match.FINISH;
            if (match.game.kind == Game.Kind.SCORE && match.game != Game.KOTH) {
                best = Math.max(1, list.stream().mapToDouble(e -> e.value).max().orElse(1));
            }
            int w = Math.min(380, width - 20), x = width / 2 - w / 2;
            for (int i = 0; i < Math.min(room, list.size()); i++) {
                Match.Entry e = list.get(i);
                int y = top + i * 14;
                int bar = (int) ((w - 150) * Math.min(1, e.value / best));
                g.fill(x, y, x + w, y + 13, 0xE62B2B2B);
                blocks(g, floor(match.game), x + 130, y, w - 150, 13, 0xFF707070);
                fit(g, (i + 1) + ". " + e.player.label(), x + 4, y + 2, 120,
                        !e.alive ? GRAY : e.player.bot() ? 0xFFB8C0D0 : WHITE);
                g.fill(x + 130, y + 3, x + 130 + bar, y + 9, match.game.color);
                if (match.game.kind == Game.Kind.RACE) {
                    g.renderItem(new ItemStack(icon(match.game)), x + 122 + bar, y - 2);
                } else {
                    g.drawString(font, Integer.toString((int) e.value), x + w - 18, y + 2, WHITE, true);
                }
            }
            if (list.size() > room) {
                g.drawCenteredString(font, "+ " + (list.size() - room) + " more", width / 2,
                        top + room * 14 + 2, GRAY);
            }
        }
    }
}
