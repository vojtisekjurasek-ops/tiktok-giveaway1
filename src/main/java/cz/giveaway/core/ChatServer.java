package cz.giveaway.core;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;

/** Local link between the TikTok bridge and the mod. Listens on this computer only. */
public final class ChatServer {
    public static final int PORT = 25585;
    public volatile String username = "";
    public volatile String status = "TikTok bridge not running";
    private volatile long lastSeen;
    private HttpServer server;

    public void start(int port, BiConsumer<String, String> onChat) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/", ex -> {
            try (ex) {
                // Browsers send Origin: refuse, so a website cannot inject fake viewers.
                if (ex.getRequestHeaders().containsKey("Origin")) { reply(ex, 403, ""); return; }
                lastSeen = System.currentTimeMillis();
                String path = ex.getRequestURI().getPath();
                String body = new String(ex.getRequestBody().readNBytes(2000), StandardCharsets.UTF_8);
                if (path.equals("/config")) reply(ex, 200, username);
                else if (path.equals("/status")) { status = Lobby.clean(body, 80); reply(ex, 200, ""); }
                else if (path.equals("/chat")) {
                    int nl = body.indexOf('\n');
                    if (nl > 0) onChat.accept(body.substring(0, nl), body.substring(nl + 1));
                    reply(ex, 200, "");
                } else reply(ex, 404, "");
            }
        });
        server.start();
    }

    private static void reply(HttpExchange ex, int code, String text) throws IOException {
        byte[] b = text.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(code, b.length == 0 ? -1 : b.length);
        if (b.length > 0) ex.getResponseBody().write(b);
    }

    public String statusLine() {
        return System.currentTimeMillis() - lastSeen > 6000 ? "TikTok bridge not running" : status;
    }

    public void stop() { if (server != null) server.stop(0); }
}
