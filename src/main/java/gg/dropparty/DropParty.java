package gg.dropparty;

import java.util.*;
import java.util.regex.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class DropParty implements ClientModInitializer {
    static final Pattern JOIN = Pattern.compile("!join\\s+(\\w{3,16})\\b", Pattern.CASE_INSENSITIVE);
    static final Map<String, String> entries = new LinkedHashMap<>();
    static final List<String> winners = new ArrayList<>();
    static final Random random = new Random();
    static boolean open, race, openScreen;
    static int ticks, length;
    static String winner, shown = "";
    static final int[] progress = new int[5];
    static final List<String> racers = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.kugi-giveaway.open", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, time) -> read(msg.getString()));
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) read(msg.getString()); });
        ClientCommandRegistrationCallback.EVENT.register((d, access) ->
            d.register(ClientCommandManager.literal("giveaway").executes(c -> { openScreen = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) openScreen = true;
            if (openScreen) { openScreen = false; mc.setScreen(new GiveawayScreen()); }
            tick();
        });
    }

    static void read(String text) {
        if (!open) return;
        Matcher m = JOIN.matcher(text);
        if (m.find()) entries.putIfAbsent(m.group(1).toLowerCase(Locale.ROOT), m.group(1));
    }

    static void start() {
        entries.clear();
        shown = "";
        open = true;
        say("Giveaway started! Type !join <yourname> to enter.");
    }

    static void draw() {
        if (entries.isEmpty() || ticks > 0) return;
        open = false;
        List<String> pool = new ArrayList<>(entries.values());
        Collections.shuffle(pool, random);
        winner = pool.get(random.nextInt(pool.size()));
        racers.clear();
        racers.add(winner);
        for (String p : pool) if (racers.size() < 5 && !p.equals(winner)) racers.add(p);
        Collections.shuffle(racers, random);
        Arrays.fill(progress, 0);
        length = ticks = 100;
    }

    static void tick() {
        if (ticks <= 0) return;
        ticks--;
        if (race) {
            for (int i = 0; i < racers.size(); i++) {
                int target = racers.get(i).equals(winner) ? 100 : 92;
                int base = (length - ticks) * target / length;
                progress[i] = ticks == 0 ? target : Math.max(progress[i], base - random.nextInt(8));
            }
        } else if (ticks % (1 + (length - ticks) / 20) == 0) {
            List<String> all = new ArrayList<>(entries.values());
            shown = all.get(random.nextInt(all.size()));
        }
        if (ticks == 0) {
            shown = winner;
            winners.add(0, winner);
        }
    }

    static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendChat(text);
    }
}
