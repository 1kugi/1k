package gg.dropparty;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.net.ssl.SSLSocketFactory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class DropParty implements ClientModInitializer {
    static final Map<String, String> entries = new LinkedHashMap<>(); // twitch user -> ign
    static final List<String> players = new ArrayList<>();
    static final Set<String> dead = new HashSet<>();
    static final Random random = new Random();
    static String channel = "", word = "!join", status = "Twitch: not connected", winner = "", lastDeath = "";
    static boolean open, openScreen;
    static int ticks;
    private static volatile Closeable socket;
    private static volatile int session;

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.kugi-giveaway.open", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientCommandRegistrationCallback.EVENT.register((d, access) ->
            d.register(ClientCommandManager.literal("giveaway").executes(c -> { openScreen = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) openScreen = true;
            if (openScreen) { openScreen = false; mc.setScreen(new GiveawayScreen()); }
            tick();
        });
    }

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("1kugi1.properties"); }

    static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException ignored) {}
        channel = p.getProperty("channel", "");
        word = p.getProperty("word", "!join");
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("channel", channel);
        p.setProperty("word", word);
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "1kugi1"); } catch (IOException ignored) {}
    }

    static void connect() {
        String name = channel.trim().toLowerCase(Locale.ROOT);
        if (!name.matches("\\w{2,25}")) { status = "Type your Twitch channel name first"; return; }
        save();
        int mine = ++session;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        status = "Twitch: connecting...";
        Thread t = new Thread(() -> {
            try (var s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
                socket = s;
                var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                var out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                out.print("NICK justinfan" + (10000 + random.nextInt(80000)) + "\r\nJOIN #" + name + "\r\n");
                out.flush();
                String line;
                while (mine == session && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) { out.print("PONG :tmi.twitch.tv\r\n"); out.flush(); }
                    else if (line.contains(" 366 ")) status("Twitch: connected to " + name, mine);
                    else if (line.contains(" PRIVMSG #")) {
                        int bang = line.indexOf('!'), text = line.indexOf(" :", line.indexOf(" PRIVMSG #"));
                        if (bang > 1 && text > 0) {
                            String user = line.substring(1, bang), msg = line.substring(text + 2);
                            Minecraft.getInstance().execute(() -> read(user, msg));
                        }
                    }
                }
                status("Twitch: disconnected, press Connect", mine);
            } catch (IOException e) {
                status("Twitch: connection failed, press Connect", mine);
            }
        }, "1kugi1-twitch");
        t.setDaemon(true);
        t.start();
    }

    static void status(String text, int mine) {
        Minecraft.getInstance().execute(() -> { if (mine == session) status = text; });
    }

    static void read(String user, String msg) {
        if (!open || word.isBlank()) return;
        String[] parts = msg.trim().split("\\s+");
        if (parts.length < 2 || !parts[0].equalsIgnoreCase(word.trim()) || !parts[1].matches("\\.?\\w{3,16}")) return;
        if (entries.values().stream().noneMatch(parts[1]::equalsIgnoreCase)) entries.putIfAbsent(user, parts[1]);
    }

    static void start() {
        entries.clear();
        players.clear();
        dead.clear();
        winner = "";
        open = true;
    }

    static boolean draw() {
        if (entries.isEmpty() || ticks > 0) return false;
        open = false;
        players.clear();
        players.addAll(entries.values());
        dead.clear();
        winner = "";
        lastDeath = "";
        ticks = 1;
        return true;
    }

    static void tick() {
        if (ticks == 0 || ++ticks % 10 != 0) return;
        List<String> alive = new ArrayList<>(players);
        alive.removeAll(dead);
        // about 20 seconds in total, however many entered
        int kill = Math.min(alive.size() - 1, Math.max(1, players.size() / 40));
        for (int i = 0; i < kill; i++) {
            lastDeath = alive.remove(random.nextInt(alive.size()));
            dead.add(lastDeath);
        }
        if (alive.size() == 1) {
            winner = alive.get(0);
            ticks = 0;
        }
    }

    static void announce() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !winner.isEmpty()) mc.player.connection.sendChat(winner + " won the giveaway!");
    }
}
