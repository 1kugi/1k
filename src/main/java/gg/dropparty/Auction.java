package gg.dropparty;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class Auction {
    static Item item = Items.DIAMOND_BLOCK;
    static String min = "1m", worth = "5m", bidder = "";
    static long high, endAt, span = 60000;
    static int seconds = 60, style = 0;
    static float scale = 1.3f;
    static boolean running, visible;
    static final Map<String, Long> bids = new HashMap<>();
    static final String[] STYLES = {"Podium", "Split", "Compact", "Neon", "Card", "Leaderboard"};

    static void start() {
            static void read(String[] parts) {
        if (!running || parts.length < 2 || !parts[0].equalsIgnoreCase("!bid")) return;
        String t = parts[1].toLowerCase(Locale.ROOT);
        long mult = t.endsWith("k") ? 1_000L : t.endsWith("m") ? 1_000_000L : t.endsWith("b") ? 1_000_000_000L : 1L;
        if (mult > 1L) t = t.substring(0, t.length() - 1);
        try {
            long amount = (long) (Double.parseDouble(t) * mult);
            if (amount > high) {
                high = amount;
                bidder = "viewer";
            }
        } catch (NumberFormatException ignored) {}
    }
        high = 0;
        bidder = "";
        bids.clear();
        span = seconds * 1000L;
        endAt = System.currentTimeMillis() + span;
        running = visible = true;
    }

    static String money(long v) {
        if (v >= 1_000_000_000L) return String.format(Locale.ROOT, "$%.1fB", v / 1e9);
        if (v >= 1_000_000L) return String.format(Locale.ROOT, "$%.1fM", v / 1e6);
        if (v >= 1_000L) return String.format(Locale.ROOT, "$%.0fK", v / 1e3);
        return "$" + v;
    }

    static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("kugi-giveaway", "auction"), (g, delta) -> {
            if (!visible) return;
            if (running && System.currentTimeMillis() >= endAt) running = false;
            draw(g, style, 6, 6, scale, false);
        });
    }

    static void frame(GuiGraphicsExtractor g, int w, int h, int c) {
        g.fill(0, 0, w, h, 0xF0080808);
        g.fill(0, 0, w, 1, c);
        g.fill(0, h - 1, w, h, c);
        g.fill(0, 0, 1, h, c);
        g.fill(w - 1, 0, w, h, c);
    }

    static void bar(GuiGraphicsExtractor g, int x, int y, int w, float frac) {
        g.fill(x, y, x + w, y + 4, 0xFF1F1F2E);
        g.fill(x, y, x + (int) (w * frac), y + 4, 0xFF33DD55);
    }

    static void draw(GuiGraphicsExtractor g, int st, int px, int py, float sc, boolean demo) {
        var font = Minecraft.getInstance().font;
        List<Map.Entry<String, Long>> top = new ArrayList<>();
        long left, len;
        if (demo) {
            left = 42000;
            len = 60000;
            top.add(Map.entry("Steve", 1_300_000L));
            top.add(Map.entry("Alex", 900_000L));
            top.add(Map.entry("Herobrine", 640_000L));
            top.add(Map.entry("Notch", 410_000L));
            top.add(Map.entry("Creeper", 250_000L));
        } else {
            left = running ? Math.max(0, endAt - System.currentTimeMillis()) : 0;
            len = span;
            top.addAll(bids.entrySet());
            top.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        }
        float frac = len > 0 ? left / (float) len : 0;
        long sum = 0;
        for (var e : top) sum += e.getValue();
        String name = "1x " + new ItemStack(item).getHoverName().getString();
        long s = (left + 999) / 1000;
        String clock = String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
        String lead = top.isEmpty() ? "No bids yet" : top.get(0).getKey() + " " + money(top.get(0).getValue());
        String count = top.size() + " bidders";
        String total = "TOTAL " + money(sum);
        int gold = 0xFFFFC82A, white = 0xFFFFFFFF, green = 0xFF55FF55, grey = 0xFFAAAAAA;
        g.pose().pushMatrix();
        g.pose().translate(px, py);
        g.pose().scale(sc, sc);
        switch (st) {
            case 0 -> {
                frame(g, 170, 130, gold);
                g.centeredText(font, "LIVE AUCTION", 85, 4, gold);
                g.item(new ItemStack(item), 8, 13);
                g.text(font, name, 28, 18, white);
                g.centeredText(font, clock, 85, 30, white);
                bar(g, 6, 41, 158, frac);
                g.centeredText(font, "TOP BIDDERS", 85, 49, gold);
                int[] xs = {66, 22, 110};
                int[] hs = {20, 14, 10};
                int[] cols = {gold, 0xFFC0C0C0, 0xFFCD7F32};
                String[] label = {"1ST", "2ND", "3RD"};
                for (int i = 0; i < 3; i++) {
                    int x = xs[i], t = 98 - hs[i];
                    g.fill(x, t, x + 40, 98, 0xFF15151A);
                    g.fill(x, t, x + 40, t + 8, cols[i]);
                    g.centeredText(font, label[i], x + 20, t, 0xFF000000);
                    if (i < top.size()) {
                        g.centeredText(font, top.get(i).getKey(), x + 20, t - 20, white);
                        g.centeredText(font, money(top.get(i).getValue()), x + 20, t - 10, green);
                    } else {
                        g.centeredText(font, "-", x + 20, t - 10, 0xFF777777);
                    }
                }
                for (int r = 3; r < 5; r++) {
                    String line = r < top.size() ? top.get(r).getKey() + "  " + money(top.get(r).getValue()) : "";
                    g.text(font, "#" + (r + 1) + " " + line, 6, 101 + (r - 3) * 9, grey);
                }
                g.text(font, total, 6, 119, white);
            }
            default -> {
            }
        }
        g.pose().popMatrix();
    }
}
