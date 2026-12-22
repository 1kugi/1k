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
class AuctionScreen extends Screen {
    private final List<Item> found = new ArrayList<>();
    private int page, left, top, pw, ph, gx, gy, cols, rows;
    private EditBox search;

    AuctionScreen() { super(Component.literal("Auction")); }

{    @Override
    protected void init() {
        pw = Math.min(480, width - 20);
        ph = Math.min(280, height - 20);
        left = (width - pw) / 2;
        top = (height - ph) / 2;
        int lx = left + 12, lw = pw / 2 - 24;
        box(lx, top + 44, lw, Auction.min, v -> Auction.min = v);
        box(lx, top + 82, lw, Auction.worth, v -> Auction.worth = v);
        add(lx, top + 108, lw, "START", b -> {
            Auction.start();
            
            
        });
        add(lx, top + 132, lw, "STOP (sold)", b -> Auction.running = false);
        add(lx, top + 156, lw, "Hide box", b -> Auction.running = Auction.visible = false);
        add(lx, top + 180, lw, "Back", b -> minecraft.setScreen(new GiveawayScreen()));

        gx = left + pw / 2 + 4;
        gy = top + 56;
        cols = Math.max(1, (pw / 2 - 16) / 20);
        rows = Math.max(1, (ph - 100) / 20);
        search = new EditBox(font, gx, top + 30, pw / 2 - 16, 18, Component.empty());
        search.setResponder(this::filter);
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(gx, top + ph - 28, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if ((page + 1) * size() < found.size()) page++; }).bounds(gx + 28, top + ph - 28, 24, 20).build());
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
        g.drawString(font, "WORTH (opt.)", lx, top + 72, 0xFF8FD8FF);
        g.renderItem(new ItemStack(Auction.item), lx, top + 206);
        g.drawString(font, new ItemStack(Auction.item).getHoverName().getString(), lx + 22, top + 210, 0xFFFFFFFF);
        for (int s = 0; s < size() && page * size() + s < found.size(); s++)
            g.renderItem(new ItemStack(found.get(page * size() + s)), gx + 2 + s % cols * 20, gy + 2 + s / cols * 20);
        int i = at(mouseX, mouseY);
        if (i >= 0) g.drawString(font, new ItemStack(found.get(i)).getHoverName().getString(), gx + 60, top + ph - 22, 0xFFFFC83D);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
class Auction {
    static Item item = Items.DIAMOND_BLOCK;
    static String min = "1m", worth = "5m", bidder = "";
    static long high, endAt, total = 60000;
    static int seconds = 60;
    static float scale = 1.3f;
    static boolean running, visible;
    static final Map<String, Long> bids = new HashMap<>();

    static void start() {
        high = 0;
        bidder = "";
        bids.clear();
        total = seconds * 1000L;
        endAt = System.currentTimeMillis() + total;
        running = visible = true;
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
            var font = Minecraft.getInstance().font;
            long left = running ? Math.max(0, endAt - System.currentTimeMillis()) : 0;
            if (running && left == 0) running = false;
            List<Map.Entry<String, Long>> top = new ArrayList<>(bids.entrySet());
            top.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
            int gold = 0xFFFFC82A, w = 170, h = 130;
            g.pose().pushMatrix();
            g.pose().translate(6, 6);
            g.pose().scale(scale, scale);
            g.fill(0, 0, w, h, 0xF0080808);
            g.fill(0, 0, w, 1, gold);
            g.fill(0, h - 1, w, h, gold);
            g.fill(0, 0, 1, h, gold);
            g.fill(w - 1, 0, w, h, gold);
            g.drawCenteredString(font, "LIVE AUCTION", w / 2, 4, gold);
            g.renderItem(new ItemStack(item), 8, 13);
            g.drawString(font, "1x " + new ItemStack(item).getHoverName().getString(), 28, 18, 0xFFFFFFFF);
            long s = (left + 999) / 1000;
            g.drawCenteredString(font, String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60), w / 2, 30, 0xFFFFFFFF);
            g.fill(6, 41, w - 6, 45, 0xFF1F1F2E);
            float frac = total > 0 ? left / (float) total : 0;
            g.fill(6, 41, 6 + (int) ((w - 12) * frac), 45, 0xFF33DD55);
            g.drawCenteredString(font, "TOP BIDDERS", w / 2, 49, gold);

            int[] xs = {66, 22, 110};
            int[] hs = {20, 14, 10};
            int[] cols = {0xFFFFC82A, 0xFFC0C0C0, 0xFFCD7F32};
            String[] label = {"1ST", "2ND", "3RD"};
            for (int i = 0; i < 3; i++) {
                int x = xs[i], t = 98 - hs[i];
                g.fill(x, t, x + 40, 98, 0xFF15151A);
                g.fill(x, t, x + 40, t + 8, cols[i]);
                g.drawCenteredString(font, label[i], x + 20, t, 0xFF000000);
                if (i < top.size()) {
                    g.drawCenteredString(font, top.get(i).getKey(), x + 20, t - 20, 0xFFFFFFFF);
                    g.drawCenteredString(font, money(top.get(i).getValue()), x + 20, t - 10, 0xFF55FF55);
                } else {
                    g.drawCenteredString(font, "-", x + 20, t - 10, 0xFF777777);
                }
            }
            for (int r = 3; r < 5; r++) {
                String line = r < top.size() ? top.get(r).getKey() + "  " + money(top.get(r).getValue()) : "";
                g.drawString(font, "#" + (r + 1) + " " + line, 6, 101 + (r - 3) * 9, 0xFFAAAAAA);
            }
            g.drawString(font, "BID " + money(high) + "  WORTH $" + worth, 6, 119, gold);
            String n = bids.size() + " bidders";
            g.drawString(font, n, w - 6 - font.width(n), 119, 0xFFAAAAAA);
            g.pose().popMatrix();
        });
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
