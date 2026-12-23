package gg.dropparty;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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
    static int posX = 6, posY = 6, snipeAt = 10;
    static boolean podium = true, snipeOn = true;
    static long snipeStart;

    static int baseW() {
        return switch (style) { case 1 -> 190; case 2 -> 130; case 3 -> 170; case 4 -> 110; case 5 -> 170; default -> 170; };
    }

    static int baseH() {
        return switch (style) { case 1 -> 70; case 2 -> 36; case 3 -> 80; case 4 -> 100; case 5 -> 110; default -> 130; };
    }
    static final Map<String, Long> bids = new HashMap<>();
    static final String[] STYLES = {"Podium", "Split", "Compact", "Neon", "Card", "Leaderboard"};

    static void start() {
        high = 0;
        bidder = "";
        bids.clear();
        span = seconds * 1000L;
        endAt = System.currentTimeMillis() + span;
        running = visible = true;
        snipeStart = 0;
    }

    static String money(long v) {
        if (v >= 1_000_000_000L) return String.format(Locale.ROOT, "$%.1fB", v / 1e9);
        if (v >= 1_000_000L) return String.format(Locale.ROOT, "$%.1fM", v / 1e6);
        if (v >= 1_000L) return String.format(Locale.ROOT, "$%.0fK", v / 1e3);
        return "$" + v;
    }

    static void init() {
        HudRenderCallback.EVENT.register((g, delta) -> {
            if (!visible) return;
            long now = System.currentTimeMillis();
            if (running && now >= endAt) running = false;
            draw(g, style, posX, posY, scale, false);
            if (running && snipeOn && snipeStart == 0 && endAt - now <= snipeAt * 1000L) snipeStart = now;
            if (snipeStart > 0 && now - snipeStart < 2000) {
                var font = Minecraft.getInstance().font;
                int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
                int shakeX = (int) (Math.random() * 7 - 3), shakeY = (int) (Math.random() * 7 - 3);
                g.pose().pushMatrix();
                g.pose().translate(sw / 2f + shakeX, 50 + shakeY);
                g.pose().scale(5f, 5f);
                g.drawCenteredString(font, "SNIPE NOW", 0, 0, 0xFFFF2020);
                g.pose().popMatrix();
            }
        });
    }

    static void frame(GuiGraphics g, int w, int h, int c) {
        g.fill(0, 0, w, h, 0xF0080808);
        g.fill(0, 0, w, 1, c);
        g.fill(0, h - 1, w, h, c);
        g.fill(0, 0, 1, h, c);
        g.fill(w - 1, 0, w, h, c);
    }

    static void bar(GuiGraphics g, int x, int y, int w, float frac) {
        g.fill(x, y, x + w, y + 4, 0xFF1F1F2E);
        g.fill(x, y, x + (int) (w * frac), y + 4, 0xFF33DD55);
    }

    static void draw(GuiGraphics g, int st, int px, int py, float sc, boolean demo) {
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
                g.drawCenteredString(font, "LIVE AUCTION", 85, 4, gold);
                g.renderItem(new ItemStack(item), 8, 13);
                g.drawString(font, name, 28, 18, white);
                g.drawCenteredString(font, clock, 85, 30, white);
                bar(g, 6, 41, 158, frac);
                g.drawCenteredString(font, "TOP BIDDERS", 85, 49, gold);
                int[] xs = {66, 22, 110};
                int[] hs = {20, 14, 10};
                int[] cols = {gold, 0xFFC0C0C0, 0xFFCD7F32};
                String[] label = {"1ST", "2ND", "3RD"};
                for (int i = 0; i < 3; i++) {
                    int x = xs[i], t = 98 - hs[i];
                    g.fill(x, t, x + 40, 98, 0xFF15151A);
                    g.fill(x, t, x + 40, t + 8, cols[i]);
                    g.drawCenteredString(font, label[i], x + 20, t, 0xFF000000);
                    if (i < top.size()) {
                        g.drawCenteredString(font, top.get(i).getKey(), x + 20, t - 20, white);
                        g.drawCenteredString(font, money(top.get(i).getValue()), x + 20, t - 10, green);
                    } else {
                        g.drawCenteredString(font, "-", x + 20, t - 10, 0xFF777777);
                    }
                }
                for (int r = 3; r < 5; r++) {
                    String line = r < top.size() ? top.get(r).getKey() + "  " + money(top.get(r).getValue()) : "";
                    g.drawString(font, "#" + (r + 1) + " " + line, 6, 101 + (r - 3) * 9, grey);
                }
                g.drawString(font, total, 6, 119, gold);
                g.drawString(font, count, 164 - font.width(count), 119, grey);
            }
            case 1 -> {
                frame(g, 170, 46, gold);
                g.fill(2, 2, 44, 44, 0xFF2A1A05);
                g.drawCenteredString(font, "LIVE", 23, 8, gold);
                g.drawCenteredString(font, clock, 23, 20, white);
                bar(g, 6, 34, 34, frac);
                g.drawString(font, name, 50, 6, white);
                g.drawString(font, lead, 50, 18, green);
                g.drawString(font, total, 50, 31, gold);
                g.drawString(font, count, 164 - font.width(count), 31, grey);
            }
            case 2 -> {
                frame(g, 150, 44, gold);
                g.drawString(font, "LIVE AUCTION", 6, 5, gold);
                g.drawString(font, clock, 144 - font.width(clock), 5, white);
                g.drawString(font, name, 6, 16, white);
                g.drawString(font, lead, 6, 26, green);
                g.drawString(font, count, 144 - font.width(count), 26, grey);
                bar(g, 6, 37, 138, frac);
            }
            case 3 -> {
                frame(g, 150, 66, gold);
                g.drawCenteredString(font, "LIVE AUCTION", 75, 5, gold);
                g.pose().pushMatrix();
                g.pose().translate(75, 15);
                g.pose().scale(2f, 2f);
                g.drawCenteredString(font, clock, 0, 0, white);
                g.pose().popMatrix();
                bar(g, 10, 34, 130, frac);
                g.drawCenteredString(font, name, 75, 42, white);
                g.drawCenteredString(font, lead, 75, 53, green);
            }
            case 4 -> {
                frame(g, 150, 70, gold);
                g.fill(0, 0, 150, 12, gold);
                g.drawCenteredString(font, "LIVE AUCTION", 75, 2, 0xFF000000);
                g.drawCenteredString(font, clock, 75, 17, white);
                g.drawCenteredString(font, name, 75, 28, white);
                bar(g, 8, 39, 134, frac);
                g.drawString(font, lead, 8, 48, green);
                g.drawString(font, total, 8, 58, gold);
                g.drawString(font, count, 142 - font.width(count), 58, grey);
            }
            default -> {
                frame(g, 150, 98, gold);
                g.drawString(font, "LIVE AUCTION", 6, 4, gold);
                g.drawString(font, clock, 144 - font.width(clock), 4, white);
                g.drawString(font, name, 6, 15, white);
                bar(g, 6, 26, 138, frac);
                int[] rc = {gold, 0xFFC0C0C0, 0xFFCD7F32, grey, grey};
                for (int r = 0; r < 5; r++) {
                    int y = 34 + r * 10;
                    String who = r < top.size() ? top.get(r).getKey() : "-";
                    String amt = r < top.size() ? money(top.get(r).getValue()) : "";
                    g.drawString(font, "#" + (r + 1) + " " + who, 6, y, rc[r]);
                    g.drawString(font, amt, 144 - font.width(amt), y, rc[r]);
                }
                g.drawString(font, total, 6, 87, gold);
                g.drawString(font, count, 144 - font.width(count), 87, grey);
            }
        }
        if (!demo) {
            int[] bws = {170, 170, 150, 150, 150, 150};
            int[] bhs = {130, 46, 44, 66, 70, 98};
            int bw = bws[Math.min(st, 5)], bh = bhs[Math.min(st, 5)];
            long hi = top.isEmpty() ? 0 : top.get(0).getValue();
            long wv = amount(worth);
            g.fill(0, bh + 2, bw, bh + 24, 0xF0080808);
            g.drawString(font, "HIGH BID " + money(hi), 6, bh + 6, green);
            g.drawString(font, "WORTH " + (wv > 0 ? money(wv) : "-"), 6, bh + 15, gold);
            int ix = bw / 2 - 8, iy = bh + 32;
            if (podium) {
                g.fill(ix - 12, iy + 16, ix + 28, iy + 22, gold);
                g.fill(ix - 8, iy + 22, ix + 24, iy + 32, 0xFF15151A);
                g.renderItem(new ItemStack(item), ix, iy);
            } else {
                int bob = (int) (Math.sin(System.currentTimeMillis() / 300.0) * 3);
                g.renderItem(new ItemStack(item), ix, iy + bob);
            }
        }
        g.pose().popMatrix();
    }

    // 500k, 2.5m, 1b; returns 0 if it is not an amount
    static long amount(String s) {
        var m = java.util.regex.Pattern.compile("\\$?(\\d{1,12}(?:\\.\\d{1,3})?)([kmb]?)").matcher(s.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return 0;
        long unit = switch (m.group(2)) { case "k" -> 1_000L; case "m" -> 1_000_000L; case "b" -> 1_000_000_000L; default -> 1L; };
        return (long) (Double.parseDouble(m.group(1)) * unit);
    }

    static void read(String[] parts) {
        if (!running || parts.length < 3 || !parts[0].equalsIgnoreCase("!bid") || !parts[2].matches("\\.?\\w{3,16}")) return;
        long bid = amount(parts[1]);
        if (bid > high && bid >= amount(min)) {
            high = bid;
            bidder = parts[2];
            bids.merge(parts[2], bid, Math::max);
        }
    }
}
class StyleScreen extends Screen {
    private int sx, sy;

    StyleScreen() { super(Component.literal("Style")); }

    @Override
    protected void init() {
        sx = width / 2 - 195;
        sy = Math.max(6, (height - 260) / 2);
        for (int i = 0; i < 6; i++) {
            final int n = i;
            addRenderableWidget(Button.builder(Component.literal(Auction.STYLES[i]), b -> Auction.style = n)
                .bounds(sx + i % 3 * 130 + 5, sy + i / 3 * 110 + 86, 120, 18).build());
        }
        int y = sy + 228;
        addRenderableWidget(Button.builder(Component.literal("-"), b -> Auction.scale = Math.max(0.6f, Auction.scale - 0.1f)).bounds(width / 2 - 100, y, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(new AuctionScreen())).bounds(width / 2 - 40, y, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> Auction.scale = Math.min(3f, Auction.scale + 0.1f)).bounds(width / 2 + 70, y, 30, 20).build());
        int y2 = sy + 252;
        addRenderableWidget(Button.builder(Component.literal("Item: " + (Auction.podium ? "Podium" : "Hover")), b -> {
            Auction.podium = !Auction.podium;
            b.setMessage(Component.literal("Item: " + (Auction.podium ? "Podium" : "Hover")));
        }).bounds(width / 2 - 160, y2, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> Auction.posX = Math.max(0, Auction.posX - 10)).bounds(width / 2 - 50, y2, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> Auction.posX += 10).bounds(width / 2 - 22, y2, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("^"), b -> Auction.posY = Math.max(0, Auction.posY - 10)).bounds(width / 2 + 6, y2, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("v"), b -> Auction.posY += 10).bounds(width / 2 + 34, y2, 24, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        for (int i = 0; i < 6; i++)
            Auction.draw(g, i, sx + i % 3 * 130 + 5, sy + i / 3 * 110 + 4, 0.6f, true);
        String info = "Style: " + Auction.STYLES[Auction.style] + "   Size: " + String.format(Locale.ROOT, "%.1fx", Auction.scale);
        g.drawCenteredString(font, info, width / 2, sy + 214, 0xFFFFC82A);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
class AuctionScreen extends Screen {
    private final List<Item> found = new ArrayList<>();
    private int page, left, top, pw, ph, gx, gy, cols, rows;
    private EditBox search;

    AuctionScreen() { super(Component.literal("Auction")); }

    @Override
    protected void init() {
        pw = Math.min(480, width - 20);
        ph = Math.min(280, height - 20);
        left = (width - pw) / 2;
        top = (height - ph) / 2;
        int lx = left + 12, lw = pw / 2 - 24;
        box(lx, top + 44, lw, Auction.min, v -> Auction.min = v);
        box(lx, top + 76, lw, Auction.worth, v -> Auction.worth = v);
        box(lx, top + 108, lw, "" + Auction.seconds, v -> {
            try { Auction.seconds = Math.max(5, Integer.parseInt(v.trim())); } catch (Exception e) { }
        });
        box(lx, top + 140, lw, "" + Auction.snipeAt, v -> {
            try { Auction.snipeAt = Math.max(0, Integer.parseInt(v.trim())); Auction.snipeOn = Auction.snipeAt > 0; } catch (Exception e) { }
        });
        add(lx, top + 164, lw, "START", b -> Auction.start());
        add(lx, top + 186, lw, "STOP (sold)", b -> Auction.running = false);
        add(lx, top + 208, lw, "Hide box", b -> Auction.running = Auction.visible = false);
        add(lx, top + 230, lw, "Back", b -> minecraft.setScreen(new GiveawayScreen()));

        gx = left + pw / 2 + 4;
        gy = top + 56;
        cols = Math.max(1, (pw / 2 - 16) / 20);
        rows = Math.max(1, (ph - 100) / 20);
        search = new EditBox(font, gx, top + 30, pw / 2 - 16, 18, Component.empty());
        search.setResponder(this::filter);
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(gx, top + ph - 28, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if ((page + 1) * size() < found.size()) page++; }).bounds(gx + 28, top + ph - 28, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Style / Size"), b -> minecraft.setScreen(new StyleScreen())).bounds(left + pw - 92, top + ph - 28, 80, 20).build());
        filter("");
    }

    private int size() { return cols * rows; }

    private void filter(String text) {
        found.clear();
        page = 0;
        String wanted = text.toLowerCase(Locale.ROOT);
        for (Item i : BuiltInRegistries.ITEM)
            if (i != Items.AIR && new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted)) found.add(i);
    }

    private void box(int x, int y, int w, String value, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, x, y, w, 18, Component.empty());
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
    }

    private void add(int x, int y, int w, String label, Button.OnPress press) {
        addRenderableWidget(Button.builder(Component.literal(label), press).bounds(x, y, w, 20).build());
    }

    private int at(double mx, double my) {
        if (mx < gx || my < gy || mx >= gx + cols * 20 || my >= gy + rows * 20) return -1;
        int index = page * size() + (int) (my - gy) / 20 * cols + (int) (mx - gx) / 20;
        return index < found.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int i = at(event.x(), event.y());
        if (i < 0) return super.mouseClicked(event, doubled);
        Auction.item = found.get(i);
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(left, top, left + pw, top + ph, DropParty.panel());
        DropParty.decorate(g, left, top, left + pw, top + ph);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int lx = left + 12;
        g.drawString(font, "AUCTION", lx, top + 10, DropParty.accent());
        g.drawString(font, "MIN BID", lx, top + 34, 0xFF8FD8FF);
        g.drawString(font, "WORTH (opt.)", lx, top + 66, 0xFF8FD8FF);
        g.drawString(font, "TIME (seconds)", lx, top + 98, 0xFF8FD8FF);
        g.drawString(font, "SNIPE WARNING (seconds, 0 = off)", lx, top + 130, 0xFF8FD8FF);
        g.renderItem(new ItemStack(Auction.item), lx, top + 256);
        g.drawString(font, new ItemStack(Auction.item).getHoverName().getString(), lx + 22, top + 260, 0xFFFFFFFF);
        for (int s = 0; s < size() && page * size() + s < found.size(); s++) {
            Item it = found.get(page * size() + s);
            int cx = gx + 2 + s % cols * 20, cy = gy + 2 + s / cols * 20;
            if (it == Auction.item) g.fill(cx - 2, cy - 2, cx + 18, cy + 18, 0x88FFC82A);
            g.renderItem(new ItemStack(it), cx, cy);
        }
        int i = at(mouseX, mouseY);
        if (i >= 0) g.drawString(font, new ItemStack(found.get(i)).getHoverName().getString(), gx + 60, top + ph - 22, 0xFFFFC83D);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
