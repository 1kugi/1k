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
    static long high;
    static boolean running, visible;

    static void init() {
        HudRenderCallback.EVENT.register((g, delta) -> {
            if (!visible) return;
            var font = Minecraft.getInstance().font;
            int x = g.guiWidth() / 2 - 90;
            g.fill(x, 4, x + 180, 74, DropParty.panel());
            DropParty.decorate(g, x, 4, x + 180, 74);
            g.drawCenteredString(font, "1kugi1", x + 90, 9, DropParty.accent());
            g.pose().pushMatrix();
            g.pose().translate(0, 12);
            g.renderItem(new ItemStack(item), x + 6, 10);
            g.drawString(font, new ItemStack(item).getHoverName().getString(), x + 28, 14, 0xFFFFFFFF);
            g.drawString(font, "Worth $" + worth + "   Min $" + min, x + 6, 30, 0xFFAAAAAA);
            g.drawString(font, bidder.isEmpty() ? "No bids yet" : "Top: " + bidder + " $" + String.format(Locale.ROOT, "%,d", high), x + 6, 40, 0xFF55FF55);
            g.drawString(font, running ? "Twitch: !bid amount IGN" : bidder.isEmpty() ? "Auction over" : "SOLD to " + bidder + "!", x + 6, 51, DropParty.accent());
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
        if (bid > high && bid >= amount(min)) { high = bid; bidder = parts[2]; }
    }
}

class AuctionScreen extends Screen {
    AuctionScreen() { super(Component.literal("Auction")); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 60;
        box(x + 50, y, Auction.min, v -> Auction.min = v);
        box(x + 50, y + 24, Auction.worth, v -> Auction.worth = v);
        add("Choose item", y + 48, b -> minecraft.setScreen(new ItemScreen()));
        add("Start auction", y + 72, b -> {
            Auction.high = 0;
            Auction.bidder = "";
            Auction.running = Auction.visible = true;
        });
        add("End auction (sold)", y + 96, b -> Auction.running = false);
        add("Hide box", y + 120, b -> Auction.running = Auction.visible = false);
        add("Back", y + 144, b -> minecraft.setScreen(new GiveawayScreen()));
    }

    private void box(int x, int y, String value, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, x, y, 150, 18, Component.empty());
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
    }

    private void add(String label, int y, Button.OnPress press) {
        addRenderableWidget(Button.builder(Component.literal(label), press).bounds(width / 2 - 100, y, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, "Min", width / 2 - 100, height / 2 - 55, 0xFFFFFFFF);
        g.drawString(font, "Worth", width / 2 - 100, height / 2 - 31, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

class ItemScreen extends Screen {
    private final List<Item> found = new ArrayList<>();
    private int page;

    ItemScreen() { super(Component.literal("Choose item")); }

    @Override
    protected void init() {
        EditBox search = new EditBox(font, width / 2 - 90, 10, 180, 18, Component.empty());
        search.setResponder(this::filter);
        addRenderableWidget(search);
        setInitialFocus(search);
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(width / 2 - 120, 9, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if ((page + 1) * size() < found.size()) page++; }).bounds(width / 2 + 96, 9, 24, 20).build());
        filter("");
    }

    private void filter(String text) {
        found.clear();
        page = 0;
        String wanted = text.toLowerCase(Locale.ROOT);
        for (Item i : BuiltInRegistries.ITEM)
            if (i != Items.AIR && new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted)) found.add(i);
    }

    private int cols() { return (width - 20) / 20; }
    private int size() { return cols() * Math.max(1, (height - 50) / 20); }

    private int at(double mx, double my) {
        if (mx < 10 || my < 36 || mx >= 10 + cols() * 20) return -1;
        int slot = (int) (my - 36) / 20 * cols() + (int) (mx - 10) / 20;
        int index = page * size() + slot;
        return slot < size() && index < found.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int i = at(event.x(), event.y());
        if (i < 0) return super.mouseClicked(event, doubled);
        Auction.item = found.get(i);
        minecraft.setScreen(new AuctionScreen());
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        for (int s = 0; s < size() && page * size() + s < found.size(); s++)
            g.renderItem(new ItemStack(found.get(page * size() + s)), 12 + s % cols() * 20, 38 + s / cols() * 20);
        int i = at(mouseX, mouseY);
        if (i >= 0) g.drawCenteredString(font, new ItemStack(found.get(i)).getHoverName().getString(), width / 2, height - 12, 0xFFFFC83D);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
