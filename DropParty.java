package gg.dropparty;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.net.ssl.SSLSocketFactory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DropParty implements ClientModInitializer {
    static final Map<String, String> entries = new LinkedHashMap<>(); // twitch user -> ign
    static final List<String> players = new ArrayList<>();
    static final Set<String> dead = new HashSet<>();
    static final Random random = new Random();
    static String channel = "", word = "!join", status = "Twitch: not connected", winner = "", lastDeath = "";
    static boolean open, openScreen;
    static int ticks, game, theme;
    static final String[] THEMES = {"Regular", "Christmas", "Winter"};
    static int panel() { return new int[]{0xE0181430, 0xE0143A22, 0xE0183A5C}[theme]; }
    static int back() { return new int[]{0xF0100C20, 0xF00C2416, 0xF00E2038}[theme]; }
    static int accent() { return new int[]{0xFFFFC83D, 0xFFFF4444, 0xFF9FE8FF}[theme]; }

    // christmas lights or falling snow inside the given box
    static void decorate(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        long now = System.currentTimeMillis();
        if (theme == 1) {
            int[] lights = {0xFFFF3333, 0xFF33FF55, 0xFFFFDD33, 0xFF3399FF};
            for (int x = x0 + 4, i = 0; x < x1 - 4; x += 12, i++) {
                int c = lights[(int) ((i + now / 400) % 4)];
                g.fill(x, y0 + 1, x + 3, y0 + 4, c);
                g.fill(x, y1 - 4, x + 3, y1 - 1, c);
            }
        }
        if (theme != 0) {
            for (int i = 0; i < 40; i++) {
                int x = x0 + Math.floorMod(i * 97, Math.max(1, x1 - x0 - 2));
                int y = y0 + (int) ((now / (30 + i % 5 * 8) + i * 53) % Math.max(1, y1 - y0 - 2));
                g.fill(x, y, x + 2, y + 2, 0x90FFFFFF);
            }
        }
    }
    static final String[] GAMES = {"Last One Standing", "Spin the Wheel", "Ice Boat Race", "Pass the Bomb", "TNT Tag", "Dodge the Nuke", "Hide n Seek", "Spleef", "Lava Rises", "Musical Chairs"};
    static final String[] DEATHS = {"was knocked out", "", "", "blew up with the bomb", "exploded", "got nuked", "was found", "fell through the floor", "fell in the lava", "had no chair"};
    static final List<String> show = new ArrayList<>(); // names on the wheel or race
    static final Random looks = new Random();
        // floor is lava: 0 safe, 1 warning, 2 gone
    static final int[] floor = new int[100];
    static final Map<String, Integer> spot = new HashMap<>();
    static int lavaTick;

    static void lavaSetup() {
        Arrays.fill(floor, 0);
        spot.clear();
        lavaTick = 0;
        for (String p : players) spot.put(p, random.nextInt(100));
    }

    static void lavaStep() {
        lavaTick++;
        if (lavaTick % 20 != 0) return;
        // tiles that were warning now fall, and players on them die
        for (int i = 0; i < 100; i++) {
            if (floor[i] == 1) floor[i] = 2;
        }
        for (String p : new ArrayList<>(spot.keySet())) {
            if (!dead.contains(p) && floor[spot.get(p)] == 2) {
                dead.add(p);
                lastDeath = p;
            }
        }
        // pick new tiles to warn about, a few more each round
        int count = 3 + lavaTick / 100;
        for (int k = 0; k < count; k++) {
            int t = random.nextInt(100);
            if (floor[t] == 0) floor[t] = 1;
        }
        // survivors hop to a random safe neighbour tile
        for (String p : spot.keySet()) {
            if (dead.contains(p)) continue;
            int cur = spot.get(p);
            int next = cur + new int[]{-1, 1, -10, 10}[random.nextInt(4)];
            if (next >= 0 && next < 100 && floor[next] != 2 && Math.abs(next % 10 - cur % 10) <= 1) spot.put(p, next);
        }
        List<String> alive = new ArrayList<>(players);
        alive.removeAll(dead);
        if (alive.size() <= 1) {
            winner = alive.isEmpty() ? lastDeath : alive.get(0);
            ticks = 0;
            celebrate();
        }
    }
    static String pick = "", holder = "";
    static final List<String> wins = new ArrayList<>();
    private static volatile Closeable socket;
    private static volatile int session;

    @Override
    public void onInitializeClient() {
        load();
        Auction.init();
        KeyMapping openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kugi-giveaway.open", InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));
        ClientCommandRegistrationCallback.EVENT.register((d, access) ->
            d.register(ClientCommands.literal("giveaway").executes(c -> { openScreen = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) openScreen = true;
            if (openScreen) { openScreen = false; mc.gui.setScreen(new GiveawayScreen()); }
            tick();
        });
    }

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("1kugi1.properties"); }

    static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException ignored) {}
        channel = p.getProperty("channel", "");
        word = p.getProperty("word", "!join");
        try { theme = Math.floorMod(Integer.parseInt(p.getProperty("theme", "0")), THEMES.length); } catch (NumberFormatException ignored) {}
        try { game = Math.floorMod(Integer.parseInt(p.getProperty("game", "0")), GAMES.length); } catch (NumberFormatException ignored) {}
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("channel", channel);
        p.setProperty("word", word);
        p.setProperty("theme", String.valueOf(theme));
        p.setProperty("game", String.valueOf(game));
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
        String[] parts = msg.trim().split("\\s+");
        Auction.read(parts);
        if (!open || word.isBlank()) return;
        if (parts.length < 2 || !parts[0].equalsIgnoreCase(word.trim()) || !parts[1].matches("\\.?\\w{3,16}")) return;
        if (entries.values().stream().noneMatch(parts[1]::equalsIgnoreCase)) entries.putIfAbsent(user, parts[1]);
    }

    
        static void addTestPlayers() {
        String[] names = {"Steve", "Alex", "Herobrine", "Notch", "Creeper", "Zombie", "Skeleton", "Enderman", "Villager", "Pillager", "Witch", "Ghast", "Blaze", "Piglin", "Warden", "Allay", "Axolotl", "Panda", "Fox", "Wolf"};
        for (String n : names) entries.putIfAbsent("test_" + n, n);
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
        holder = "";
        pick = players.get(random.nextInt(players.size()));
        List<String> others = new ArrayList<>(players);
        others.remove(pick);
        Collections.shuffle(others, random);
        show.clear();
        show.add(pick);
        show.addAll(others.subList(0, Math.min(others.size(), game == 2 ? 9 : 15)));
        Collections.shuffle(show, random);
                spot.clear();
        lavaTick = 0;
        ticks = 1;
        
        return true;
    }

    static void tick() {
        if (ticks == 0) return;
        ticks++;
                if (game == 8) {
            if (lavaTick == 0 && spot.isEmpty()) lavaSetup();
            lavaStep();
            return;
        }
        if (game == 1 || game == 2) {
            if (ticks >= 200) { winner = pick; ticks = 0; celebrate(); }
            return;
        }
        List<String> alive = new ArrayList<>(players);
        alive.removeAll(dead);
        boolean bomb = game == 3 || game == 4;
        if (bomb && alive.size() > 1 && ticks % 3 == 0) holder = alive.get(looks.nextInt(alive.size()));
        if (ticks % (bomb ? 24 : 10) != 0 && alive.size() > 1) return;
        // bigger crowds lose more players at once
        int kill = Math.min(alive.size() - 1, Math.max(1, players.size() / (bomb ? 16 : 40)));
        for (int i = 0; i < kill; i++) {
            lastDeath = bomb && i == 0 && alive.contains(holder) ? holder : alive.get(random.nextInt(alive.size()));
            alive.remove(lastDeath);
            dead.add(lastDeath);
        }
        if (alive.size() == 1) {
            winner = alive.get(0);
            ticks = 0;
            celebrate();
        }
    }

    static void celebrate() {
        wins.add(0, winner + " - " + GAMES[game]);
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof GiveawayScreen) { mc.gui.setScreen(new ArenaScreen()); return; }
        mc.gui.setTimes(10, 100, 20);
        mc.gui.setSubtitle(net.minecraft.network.chat.Component.literal("won the giveaway!"));
        mc.gui.setTitle(net.minecraft.network.chat.Component.literal(winner));
    }

    static void announce() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !winner.isEmpty()) mc.player.connection.sendChat(winner + " won the giveaway!");
    }
}}
