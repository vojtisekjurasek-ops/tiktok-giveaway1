package cz.giveaway;

import com.mojang.blaze3d.platform.InputConstants;
import cz.giveaway.core.*;
import java.io.IOException;
import java.util.Random;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class GiveawayClient implements ClientModInitializer {
    public enum Stage { SETUP, JOINING, PICK, PLAYING }

    public static final Lobby LOBBY = new Lobby();
    public static final ChatServer SERVER = new ChatServer();
    public static Stage stage = Stage.SETUP;
    public static Match match;
    public static int ticksLeft;
    public static String keyword = "!join";
    public static String prize = "";
    public static int joinSeconds = 60;
    public static int bots = 10;
    private static int gameTicks;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("tiktokgiveaway", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.tiktokgiveaway.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        try {
            SERVER.start(ChatServer.PORT, (user, text) ->
                    Minecraft.getInstance().execute(() -> LOBBY.onChat(user, text)));
        } catch (IOException e) {
            System.err.println("[giveaway] cannot open port " + ChatServer.PORT + ": " + e);
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) show(client);
            if (stage == Stage.JOINING && --ticksLeft <= 0) openPicker(client);
            if (stage == Stage.PLAYING && match != null && !match.finished() && ++gameTicks % 4 == 0) {
                match.step();
            }
        });
    }

    /** Opens whichever menu belongs to the current stage. */
    public static void show(Minecraft client) {
        Screen screen = switch (stage) {
            case SETUP -> new Screens.Setup();
            case JOINING -> new Screens.Joining();
            case PICK -> new Screens.Pick();
            case PLAYING -> new Screens.Play();
        };
        client.setScreen(screen);
    }

    public static void startGiveaway(Minecraft client) {
        LOBBY.start(keyword, bots);
        ticksLeft = joinSeconds * 20;
        stage = Stage.JOINING;
        show(client);
    }

    public static void openPicker(Minecraft client) {
        LOBBY.close();
        stage = Stage.PICK;
        show(client);
    }

    public static void play(Minecraft client, Game game) {
        match = new Match(game, LOBBY.participants(), new Random());
        stage = Stage.PLAYING;
        show(client);
    }

    public static void reset(Minecraft client) {
        LOBBY.close();
        match = null;
        stage = Stage.SETUP;
        show(client);
    }
}
