import cz.giveaway.core.*;
import java.net.URI;
import java.net.http.*;
import java.util.*;

public class CoreTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) throws Exception {
        check(Game.values().length == 20, "20 games");
        Lobby l = new Lobby();
        l.start("!join", 5);
        check(l.onChat("Ann", " !JOIN "), "join");
        check(!l.onChat("ann", "!join"), "no double join");
        check(!l.onChat("Bob", "hello"), "wrong word");
        check(l.participants().size() == 6, "1 viewer + 5 bots");
        l.close();
        check(!l.onChat("Late", "!join"), "closed");

        for (Game g : Game.values()) {
            for (int[] size : new int[][]{{0, 0}, {1, 0}, {0, 10}, {2, 0}, {30, 100}, {500, 0}}) {
                l.start("x", size[1]);
                for (int i = 0; i < size[0]; i++) l.onChat("v" + i, "x");
                Match m = new Match(g, l.participants(), new Random(size[0] + g.ordinal()));
                int steps = 0;
                while (!m.finished() && steps < 5000) { m.step(); steps++; }
                check(m.finished(), g + " ends " + Arrays.toString(size));
                check(m.prizeWinner().isPresent() == size[0] > 0, g + " winner");
                check(m.prizeWinner().map(p -> !p.bot()).orElse(true), "bot never wins");
                if (size[0] == 30) check(steps / 5 <= 60, g + " too long: " + steps / 5 + "s");
            }
            // Fairness: 4 viewers among 20 bots should each win about a quarter of the time.
            Map<String, Integer> wins = new HashMap<>();
            l.start("x", 20);
            for (int i = 0; i < 4; i++) l.onChat("v" + i, "x");
            Random r = new Random(7);
            for (int i = 0; i < 4000; i++) {
                Match m = new Match(g, l.participants(), r);
                while (!m.finished()) m.step();
                wins.merge(m.prizeWinner().get().name(), 1, Integer::sum);
            }
            for (int w : wins.values()) check(w > 870 && w < 1130, g + " unfair " + wins);
            check(wins.size() == 4, "all can win");
        }

        ChatServer s = new ChatServer();
        List<String> got = Collections.synchronizedList(new ArrayList<>());
        s.username = "me";
        s.start(ChatServer.PORT, (u, t) -> got.add(u + "|" + t));
        if (args.length > 0) {           // stay up so the real bridge can be tested against it
            Thread.sleep(7000);
            check(got.contains("test_viewer1|!join"), "bridge delivered " + got);
            check(s.statusLine().startsWith("TEST MODE"), s.statusLine());
            System.out.println("bridge -> mod OK, " + got.size() + " messages");
        } else {
            HttpClient c = HttpClient.newHttpClient();
            URI u = URI.create("http://127.0.0.1:" + ChatServer.PORT + "/chat");
            c.send(HttpRequest.newBuilder(u).POST(HttpRequest.BodyPublishers.ofString("Zed\n!join")).build(),
                    HttpResponse.BodyHandlers.discarding());
            int code = c.send(HttpRequest.newBuilder(u).header("Origin", "http://evil.example")
                    .POST(HttpRequest.BodyPublishers.ofString("Fake\n!join")).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
            check(code == 403 && got.equals(List.of("Zed|!join")), "server " + code + got);
            System.out.println("all core tests passed");
        }
        s.stop();
    }
}
