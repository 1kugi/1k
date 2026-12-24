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
    static String min = "500k", worth = "9m", bidder = "";
    static long high, endAt, span = 60000;
    static int seconds = 60, amountItems = 1, style = 0, theme = 0;
    static float scale = 1.3f;
    static boolean running, visible;
    static boolean hover = true, holder = true, bidBox = false, snipe = true, blacklist = false;
    static int snipeAt = 12, boxX = 6, boxY = 6, boxColour = 0xFFFFAA33;
    static long snipeShownAt = 0;
    static boolean snipeFired = false;
    static final Map<String, Long> bids = new HashMap<>();
    static final Set<String> blocked = new HashSet<>();
    static final String[] STYLES = {"Podium", "Split", "Compact", "Neon", "Card", "Leaderboard"};
    static final String[] THEMES = {"Regular", "Christmas", "Winter", "Autumn", "Summer"};
    static final int[] ACCENTS = {0xFFFFC82A, 0xFFE63946, 0xFF8FD8FF, 0xFFE07B22, 0xFFFFD23F};
    static final int[] PANELS = {0xF0101010, 0xF0102A18, 0xF0101C2E, 0xF02A1A0C, 0xF0102A30};
    static int accent() { return ACCENTS[theme]; }

    static void start() {
        high = 0;
        bidder = "";
        bids.clear();
        span = seconds * 1000L;
        endAt = System.currentTimeMillis() + span;
        snipeFired = false;
        snipeShownAt = 0;
        running = visible = true;
    }

    static void stop() { running = false; }

    static String money(long v) {
        if (v >= 1_000_000_000L) return String.format(Locale.ROOT, "$%.1fB", v / 1e9);
        if (v >= 1_000_000L) return String.format(Locale.ROOT, "$%.1fM", v / 1e6);
        if (v >= 1_000L) return String.format(Locale.ROOT, "$%.0fK", v / 1e3);
        return "$" + v;
    }

    static int intOf(String s, int fallback) {
        try { return Math.max(1, Integer.parseInt(s.trim())); } catch (Exception e) { return fallback; }
    }

    static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("kugi-giveaway", "auction"), (g, delta) -> {
            if (!visible) return;
            long now = System.currentTimeMillis();
            if (running && now >= endAt) running = false;
            if (running && snipe && !snipeFired && endAt - now <= snipeAt * 1000L) {
                snipeFired = true;
                snipeShownAt = now;
            }
            draw(g, style, boxX, boxY, scale, false);
            drawSnipe(g);
        });
    }

    static void drawSnipe(GuiGraphicsExtractor g) {
        if (snipeShownAt == 0) return;
        long age = System.currentTimeMillis() - snipeShownAt;
        if (age > 2000) { snipeShownAt = 0; return; }
        var mc = Minecraft.getInstance();
        var font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        double t = age / 60.0;
        int shakeX = (int) (Math.sin(t * 3.1) * 4);
        int shakeY = (int) (Math.cos(t * 2.7) * 4);
        float pulse = 5f + (float) Math.sin(t) * 0.4f;
        g.pose().pushMatrix();
        g.pose().translate(w / 2f + shakeX, h / 3f + shakeY);
        g.pose().scale(pulse, pulse);
        g.centeredText(font, "SNIPE NOW", 0, -4, 0xFFFF2222);
        g.pose().popMatrix();
    }

    static void frame(GuiGraphicsExtractor g, int w, int h, int c) {
        g.fill(0, 0, w, h, PANELS[theme]);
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
        String name = amountItems + "x " + new ItemStack(item).getHoverName().getString();
        long s = (left + 999) / 1000;
        String clock = String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
        String lead = top.isEmpty() ? "No bids yet" : top.get(0).getKey() + " " + money(top.get(0).getValue());
        String count = top.size() + " bidders";
        String total = "TOTAL " + money(sum);
        int gold = demo ? 0xFFFFC82A : boxColour, white = 0xFFFFFFFF, green = 0xFF55FF55, grey = 0xFFAAAAAA;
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
                g.text(font, total, 6, 119, gold);
                g.text(font, count, 164 - font.width(count), 119, grey);
            }
            case 1 -> {
                frame(g, 190, 70, gold);
                g.item(new ItemStack(item), 8, 8);
                g.text(font, name, 28, 8, white);
                g.text(font, clock, 28, 20, gold);
                bar(g, 6, 34, 178, frac);
                g.text(font, "LEAD " + lead, 6, 44, green);
                g.text(font, count, 6, 56, grey);
                g.text(font, total, 100, 56, white);
            }
            case 2 -> {
                frame(g, 130, 36, gold);
                g.item(new ItemStack(item), 6, 4);
                g.text(font, clock, 28, 6, white);
                g.text(font, lead, 28, 18, green);
                bar(g, 4, 30, 122, frac);
            }
            case 3 -> {
                int neon = 0xFF00FFFF, pink = 0xFFFF33CC;
                frame(g, 170, 80, neon);
                g.centeredText(font, "AUCTION", 85, 6, pink);
                g.item(new ItemStack(item), 8, 18);
                g.text(font, name, 28, 22, neon);
                g.centeredText(font, clock, 85, 38, white);
                bar(g, 6, 50, 158, frac);
                g.centeredText(font, lead, 85, 60, pink);
                g.centeredText(font, total, 85, 70, neon);
            }
            case 4 -> {
                frame(g, 110, 100, gold);
                g.item(new ItemStack(item), 47, 8);
                g.centeredText(font, name, 55, 28, white);
                g.centeredText(font, clock, 55, 42, gold);
                bar(g, 6, 56, 98, frac);
                g.centeredText(font, lead, 55, 68, green);
                g.centeredText(font, count, 55, 80, grey);
                g.centeredText(font, total, 55, 90, white);
            }
            case 5 -> {
                frame(g, 170, 110, gold);
                g.centeredText(font, "LEADERBOARD  " + clock, 85, 5, gold);
                bar(g, 6, 18, 158, frac);
                for (int i = 0; i < 5; i++) {
                    int y = 28 + i * 12;
                    if (i < top.size()) {
                        g.text(font, "#" + (i + 1) + " " + top.get(i).getKey(), 6, y, i == 0 ? gold : white);
                        g.text(font, money(top.get(i).getValue()), 110, y, green);
                    } else {
                        g.text(font, "#" + (i + 1) + " -", 6, y, grey);
                    }
                }
                g.text(font, total, 6, 94, white);
            }
            default -> {
                frame(g, 150, 98, gold);
                g.text(font, "LIVE AUCTION", 6, 4, gold);
                g.text(font, clock, 144 - font.width(clock), 4, white);
                g.text(font, name, 6, 15, white);
                bar(g, 6, 26, 138, frac);
                int[] rc = {gold, 0xFFC0C0C0, 0xFFCD7F32, grey, grey};
                for (int r = 0; r < 5; r++) {
                    int y = 34 + r * 10;
                    String who = r < top.size() ? top.get(r).getKey() : "-";
                    String amt = r < top.size() ? money(top.get(r).getValue()) : "";
                    g.text(font, "#" + (r + 1) + " " + who, 6, y, rc[r]);
                    g.text(font, amt, 144 - font.width(amt), y, rc[r]);
                }
                g.text(font, total, 6, 87, gold);
                g.text(font, count, 144 - font.width(count), 87, grey);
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
        if (blacklist && blocked.contains(parts[2].toLowerCase(Locale.ROOT))) return;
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
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> Minecraft.getInstance().gui.setScreen(new AuctionScreen())).bounds(width / 2 - 40, y, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> Auction.scale = Math.min(3f, Auction.scale + 0.1f)).bounds(width / 2 + 70, y, 30, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (int i = 0; i < 6; i++)
            Auction.draw(g, i, sx + i % 3 * 130 + 5, sy + i / 3 * 110 + 4, 0.6f, true);
        String info = "Style: " + Auction.STYLES[Auction.style] + "   Size: " + String.format(Locale.ROOT, "%.1fx", Auction.scale);
        g.centeredText(font, info, width / 2, sy + 214, 0xFFFFC82A);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
class AuctionScreen extends Screen {
    static final String[] TABS = {"Main", "Bidding", "Tracking", "On Screen", "Logs", "Live Chat", "Custom", "Hotkeys", "Giveaway"};
    static int tab = 1;
    private final List<Item> found = new ArrayList<>();
    private int page, left, top, pw, ph, gx, gy, cols, rows, tw, oy;
    private EditBox search;
    private Button bidBoxBtn, hoverBtn, holderBtn, snipeBtn, blacklistBtn;
    private EditBox snipeBox, colourBox;

    AuctionScreen() { super(Component.literal("Auction")); }

    @Override
    protected void init() {
        pw = Math.min(520, width - 20);
        ph = Math.min(300, height - 20);
        left = (width - pw) / 2;
        top = (height - ph) / 2;
        oy = top + 28;
        tw = (pw - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            addRenderableWidget(Button.builder(Component.literal(TABS[i]), b -> pick(n))
                .bounds(left + 8 + i * tw, top + 6, tw - 2, 18).build());
        }
        if (tab == 1) bidding();
    }

    private void pick(int n) {
        if (n == 8) {
            Minecraft.getInstance().gui.setScreen(new GiveawayScreen());
        } else {
            tab = n;
            rebuildWidgets();
        }
    }

    private String onOff(String label, boolean v) { return label + ": " + (v ? "ON" : "OFF"); }

    private void bidding() {
        int lx = left + 12, lw = pw / 2 - 24, half = (lw - 4) / 2;

        // row 1: AMOUNT / TIME
        box(lx, oy + 24, half, String.valueOf(Auction.amountItems), v -> Auction.amountItems = Auction.intOf(v, 1));
        box(lx + half + 4, oy + 24, half, String.valueOf(Auction.seconds), v -> Auction.seconds = Auction.intOf(v, 60));
        // row 2: MIN BID / WORTH
        box(lx, oy + 62, half, Auction.min, v -> Auction.min = v);
        box(lx + half + 4, oy + 62, half, Auction.worth, v -> Auction.worth = v);
        // row 3: START / STOP
        add(lx, oy + 88, half, "START", b -> Auction.start());
        add(lx + half + 4, oy + 88, half, "STOP", b -> Auction.stop());
        // row 4: Hover / Holder
        hoverBtn = add(lx, oy + 126, half, onOff("Hover", Auction.hover), b -> { Auction.hover = !Auction.hover; b.setMessage(Component.literal(onOff("Hover", Auction.hover))); });
        holderBtn = add(lx + half + 4, oy + 126, half, onOff("Holder", Auction.holder), b -> { Auction.holder = !Auction.holder; b.setMessage(Component.literal(onOff("Holder", Auction.holder))); });
        add(lx, oy + 150, lw, "Hide box", b -> Auction.running = Auction.visible = false);

        // right column: search + item grid
        gx = left + pw / 2 + 4;
        int gw = pw / 2 - 120;
        gy = oy + 56;
        cols = Math.max(1, gw / 20);
        rows = Math.max(1, (ph - 126) / 20);
        search = new EditBox(font, gx, oy + 30, gw, 18, Component.empty());
        search.setResponder(this::filter);
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(gx, top + ph - 28, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if ((page + 1) * size() < found.size()) page++; }).bounds(gx + 28, top + ph - 28, 24, 20).build());

        // far right column: bidding box controls
        int rx = left + pw - 108, rw = 96;
        bidBoxBtn = add(rx, oy + 24, rw, onOff("Bid Box", Auction.bidBox), b -> { Auction.bidBox = !Auction.bidBox; Auction.visible = Auction.bidBox || Auction.running; b.setMessage(Component.literal(onOff("Bid Box", Auction.bidBox))); });
        add(rx, oy + 48, rw, "Customise Box", b -> Minecraft.getInstance().gui.setScreen(new StyleScreen()));
        add(rx, oy + 72, rw, "Move box", b -> Minecraft.getInstance().gui.setScreen(new MoveScreen()));
        addRenderableWidget(Button.builder(Component.literal("-"), b -> Auction.scale = Math.max(0.6f, Auction.scale - 0.1f)).bounds(rx, oy + 100, 24, 20).build());
        add(rx + 26, oy + 100, 44, "Size", b -> Auction.scale = 1.3f);
        addRenderableWidget(Button.builder(Component.literal("+"), b -> Auction.scale = Math.min(3f, Auction.scale + 0.1f)).bounds(rx + 72, oy + 100, 24, 20).build());
        colourBox = new EditBox(font, rx, oy + 140, rw, 18, Component.empty());
        colourBox.setValue(String.format("#%06X", Auction.boxColour & 0xFFFFFF));
        colourBox.setResponder(v -> {
            try { Auction.boxColour = 0xFF000000 | Integer.parseInt(v.replace("#", "").trim(), 16); } catch (Exception ignored) {}
        });
        addRenderableWidget(colourBox);
        blacklistBtn = add(rx, oy + 164, 46, "Blacklist", b -> { Auction.blacklist = !Auction.blacklist; });
        snipeBtn = add(rx + 50, oy + 164, 46, onOff("Snipe", Auction.snipe).replace(": ", " "), b -> { Auction.snipe = !Auction.snipe; b.setMessage(Component.literal(onOff("Snipe", Auction.snipe).replace(": ", " "))); });
        snipeBox = new EditBox(font, rx, oy + 204, rw, 18, Component.empty());
        snipeBox.setValue(String.valueOf(Auction.snipeAt));
        snipeBox.setResponder(v -> Auction.snipeAt = Auction.intOf(v, 12));
        addRenderableWidget(snipeBox);
        add(rx, oy + 226, rw, "Test snipe", b -> Auction.snipeShownAt = System.currentTimeMillis());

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

    private Button add(int x, int y, int w, String label, Button.OnPress press) {
        Button b = Button.builder(Component.literal(label), press).bounds(x, y, w, 20).build();
        addRenderableWidget(b);
        return b;
    }

    private int at(double mx, double my) {
        if (tab != 1) return -1;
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
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        g.fill(left, top, left + pw, top + ph, DropParty.panel());
        DropParty.decorate(g, left, top, left + pw, top + ph);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.fill(left + 8 + tab * tw, top + 25, left + 8 + tab * tw + tw - 2, top + 27, DropParty.accent());
        if (tab != 1) {
            g.centeredText(font, TABS[tab], left + pw / 2, top + ph / 2 - 10, DropParty.accent());
            g.centeredText(font, "Coming soon", left + pw / 2, top + ph / 2 + 4, 0xFFAAAAAA);
            return;
        }
        int lx = left + 12, lw = pw / 2 - 24, half = (lw - 4) / 2, blue = 0xFF8FD8FF;
        g.text(font, "BIDDING", lx, oy + 4, blue);
        g.text(font, "AMOUNT", lx, oy + 14, blue);
        g.text(font, "TIME", lx + half + 4, oy + 14, blue);
        g.text(font, "MIN BID", lx, oy + 52, blue);
        g.text(font, "WORTH (opt.)", lx + half + 4, oy + 52, blue);
        g.text(font, "ON SCREEN", lx, oy + 116, blue);
        g.text(font, "Hover: item floats in front of you.", lx, oy + 176, 0xFF888888);
        g.text(font, "Holder: a stand under it (needs Hover).", lx, oy + 186, 0xFF888888);
        g.item(new ItemStack(Auction.item), lx, oy + 204);
        g.text(font, Auction.amountItems + "x " + new ItemStack(Auction.item).getHoverName().getString(), lx + 22, oy + 208, 0xFFFFFFFF);

        int rx = left + pw - 108;
        g.text(font, "BIDDING BOX", rx, oy + 14, blue);
        g.text(font, String.format(Locale.ROOT, "Size: %.1fx", Auction.scale), rx + 14, oy + 124, 0xFFFFFFFF);
        g.text(font, "COLOUR", rx, oy + 130, blue);
        g.fill(rx + 70, oy + 162 - 18 + 0, rx + 96, oy + 162 - 4, Auction.boxColour);
        g.text(font, "SNIPE ALERT (secs left)", rx - 20, oy + 194, blue);

        for (int s = 0; s < size() && page * size() + s < found.size(); s++) {
            Item it = found.get(page * size() + s);
            int cx = gx + 2 + s % cols * 20, cy = gy + 2 + s / cols * 20;
            if (it == Auction.item) g.fill(cx - 2, cy - 2, cx + 18, cy + 18, 0x88FFC82A);
            g.item(new ItemStack(it), cx, cy);
        }
        int i = at(mouseX, mouseY);
        if (i >= 0) g.text(font, new ItemStack(found.get(i)).getHoverName().getString(), gx + 60, top + ph - 22, 0xFFFFC83D);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

// Drag the box where you want it, click to lock it in.
class MoveScreen extends Screen {
    MoveScreen() { super(Component.literal("Move box")); }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        Auction.boxX = (int) Math.max(0, Math.min(width - 20, event.x()));
        Auction.boxY = (int) Math.max(0, Math.min(height - 20, event.y()));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        Auction.boxX = (int) Math.max(0, Math.min(width - 20, event.x()));
        Auction.boxY = (int) Math.max(0, Math.min(height - 20, event.y()));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Auction.draw(g, Auction.style, Auction.boxX, Auction.boxY, Auction.scale, true);
        g.centeredText(font, "Drag the box, press Esc when done", width / 2, height - 20, 0xFFFFC82A);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(new AuctionScreen());
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
