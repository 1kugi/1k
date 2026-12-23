package gg.dropparty;

import java.util.*;
import java.util.function.BooleanSupplier;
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

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {
        "Live", "Twitch", "Games", "Wins", "Themes", "Bidding"
    };

    static int tab;

    private int left, top, panelWidth, panelHeight;
    private int rightX, listX, listW, listRows, scroll;
    private final List<Item> found = new ArrayList<>();
    private ThemeButton sizeBtn;

    GiveawayScreen() {
        super(Component.literal("1kugi1"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(500, width - 20);
        panelHeight = Math.min(256, height - 20);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        int tabWidth = (panelWidth - 12) / TABS.length;

        for (int i = 0; i < TABS.length; i++) {
            final int selected = i;

            addRenderableWidget(new ThemeButton(
                left + 6 + i * tabWidth,
                top + 29,
                tabWidth - 2,
                20,
                Component.literal(TABS[i]),
                b -> {
                    tab = selected;
                    rebuildWidgets();
                }
            ));
        }

        int x = left + (panelWidth - 220) / 2;
        int y = top + 75;

        if (tab == 0) {
            add("Open entries", x, y, 220,
                b -> {
                    if (DropParty.ticks == 0) DropParty.start();
                });

            add("Start battle", x, y + 28, 220,
                b -> {
                    if (DropParty.draw()) minecraft.setScreen(new ArenaScreen());
                });

            add("Big screen", x, y + 56, 220,
                b -> minecraft.setScreen(new ArenaScreen()));

        } else if (tab == 1) {
            addBox("Twitch channel", x, y, DropParty.channel, 25,
                v -> DropParty.channel = v);

            addBox("Join word", x, y + 48, DropParty.word, 20,
                v -> {
                    DropParty.word = v;
                    DropParty.save();
                });

            add("Connect", x, y + 82, 220,
                b -> DropParty.connect());

        } else if (tab == 2) {
            for (int i = 0; i < DropParty.GAMES.length; i++) {
                final int selected = i;

                add(
                    (i == DropParty.game ? "* " : "") + DropParty.GAMES[i],
                    x + (i % 2) * 112,
                    y + (i / 2) * 25,
                    108,
                    b -> {
                        if (DropParty.ticks > 0) return;

                        DropParty.game = selected;
                        DropParty.players.clear();
                        DropParty.winner = "";
                        DropParty.save();
                        rebuildWidgets();
                    }
                );
            }

        } else if (tab == 4) {
            for (int i = 0; i < DropParty.THEMES.length; i++) {
                final int selected = i;

                add(
                    (i == DropParty.theme ? "* " : "") + DropParty.THEMES[i],
                    x, y + i * 27, 220,
                    b -> {
                        DropParty.theme = selected;
                        DropParty.save();
                        rebuildWidgets();
                    }
                );
            }

        } else if (tab == 5) {
            initBidding();
        }
    }

    private void initBidding() {
        int x0 = left + 10;
        rightX = left + panelWidth - 118;
        listX = x0 + 228;
        listW = Math.max(40, rightX - 8 - listX);
        listRows = Math.max(1, (panelHeight - 80 - 34) / 18);
        scroll = 0;

        add("Held", x0 + 156, top + 68, 64, b -> {
            var p = minecraft.player;
            if (p != null && !p.getMainHandItem().isEmpty()) Auction.item = p.getMainHandItem().getItem();
        });

        field(x0, top + 108, 40, "" + Auction.qty, v -> {
            try { Auction.qty = Math.max(1, Integer.parseInt(v.trim())); } catch (Exception e) { }
        });
        field(x0 + 44, top + 108, 40, "" + Auction.seconds, v -> {
            try { Auction.seconds = Math.max(5, Integer.parseInt(v.trim())); } catch (Exception e) { }
        });
        field(x0 + 88, top + 108, 62, Auction.min, v -> Auction.min = v);
        field(x0 + 154, top + 108, 66, Auction.worth, v -> Auction.worth = v);

        add("START", x0, top + 134, 108, b -> Auction.start());
        add("STOP", x0 + 112, top + 134, 108, b -> Auction.running = false);

        addRenderableWidget(new Switch(x0, top + 188, 108, "Hover", () -> Auction.hover, b -> Auction.hover = !Auction.hover));
        addRenderableWidget(new Switch(x0 + 112, top + 188, 108, "Holder", () -> Auction.holder, b -> Auction.holder = !Auction.holder));

        EditBox search = new EditBox(font, listX, top + 58, listW, 18, Component.empty());
        search.setResponder(this::filter);
        addRenderableWidget(search);
        add("^", listX, top + panelHeight - 28, 24, b -> scroll = Math.max(0, scroll - 4));
        add("v", listX + 28, top + panelHeight - 28, 24, b -> {
            if (scroll + listRows < found.size()) scroll += 4;
        });
        filter("");

        addRenderableWidget(new Switch(rightX, top + 106, 110, "Bid Box", () -> Auction.visible, b -> Auction.visible = !Auction.visible));
        add("Customise Box", rightX, top + 128, 110, b -> minecraft.setScreen(new StyleScreen()));
        add("Move box", rightX, top + 150, 110, b -> minecraft.setScreen(new MoveScreen()));

        add("-", rightX, top + 172, 24, b -> {
            Auction.scale = Math.max(0.6f, Auction.scale - 0.1f);
            sizeBtn.setMessage(Component.literal(sizeLabel()));
        });
        sizeBtn = new ThemeButton(rightX + 26, top + 172, 58, 20, Component.literal(sizeLabel()), b -> { });
        addRenderableWidget(sizeBtn);
        add("+", rightX + 86, top + 172, 24, b -> {
            Auction.scale = Math.min(3f, Auction.scale + 0.1f);
            sizeBtn.setMessage(Component.literal(sizeLabel()));
        });

        EditBox hex = field(rightX, top + 206, 70, String.format("#%06X", Auction.color & 0xFFFFFF), v -> {
            try { Auction.color = 0xFF000000 | Integer.parseInt(v.replace("#", "").trim(), 16); } catch (Exception e) { }
        });
        hex.setMaxLength(7);

        add("Blacklist", rightX, top + 228, 54, b -> minecraft.setScreen(new BlacklistScreen()));
        addRenderableWidget(new ThemeButton(rightX + 56, top + 228, 54, 20, Component.literal(snipeLabel()), b -> {
            int[] opts = {0, 5, 10, 15, 30};
            int at = 0;
            for (int k = 0; k < opts.length; k++) if (opts[k] == Auction.snipeAt) at = k;
            Auction.snipeAt = opts[(at + 1) % opts.length];
            Auction.snipeOn = Auction.snipeAt > 0;
            b.setMessage(Component.literal(snipeLabel()));
        }));
    }

    private String sizeLabel() {
        return String.format(Locale.ROOT, "Size: %.1fx", Auction.scale);
    }

    private String snipeLabel() {
        return Auction.snipeAt > 0 ? "Snipe " + Auction.snipeAt + "s" : "Snipe off";
    }

    private void filter(String text) {
        found.clear();
        scroll = 0;
        String wanted = text.toLowerCase(Locale.ROOT);
        for (Item i : BuiltInRegistries.ITEM)
            if (i != Items.AIR && new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted)) found.add(i);
    }

    private EditBox field(int x, int y, int w, String value, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, x, y, w, 18, Component.empty());
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
        return box;
    }

    private void addBox(
        String label,
        int x,
        int y,
        String value,
        int max,
        java.util.function.Consumer<String> change
    ) {
        EditBox box = new EditBox(
            font, x, y + 17, 220, 18, Component.literal(label)
        );

        box.setMaxLength(max);
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
    }

    private void add(
        String label,
        int x,
        int y,
        int w,
        Button.OnPress press
    ) {
        addRenderableWidget(new ThemeButton(
            x, y, w, 20, Component.literal(label), press
        ));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (tab == 5 && event.x() >= listX && event.x() < listX + listW && event.y() >= top + 80) {
            int r = (int) (event.y() - (top + 80)) / 18;
            int idx = scroll + r;
            if (r < listRows && idx < found.size()) {
                Auction.item = found.get(idx);
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    private void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private void drawBidding(GuiGraphics g, int mouseX, int mouseY) {
        UiTheme th = UiTheme.get(DropParty.theme);
        int x0 = left + 10, grey = 0xFFAAAAAA, label = 0xFF8FD8FF;
        String itemName = new ItemStack(Auction.item).getHoverName().getString();

        g.drawString(font, "BIDDING", x0, top + 58, th.accent);
        g.fill(x0, top + 69, x0 + 150, top + 87, th.panel);
        outline(g, x0, top + 69, 150, 18, th.line);
        g.renderItem(new ItemStack(Auction.item), x0 + 1, top + 70);
        g.drawString(font, itemName, x0 + 22, top + 74, th.text);

        g.drawString(font, "AMOUNT", x0, top + 98, label);
        g.drawString(font, "TIME", x0 + 44, top + 98, label);
        g.drawString(font, "MIN BID", x0 + 88, top + 98, label);
        g.drawString(font, "WORTH (opt.)", x0 + 154, top + 98, label);
        g.drawString(font, Auction.running ? "Auction running..." : "Pick an item and press START.", x0, top + 160, grey);
        g.drawString(font, "ON SCREEN", x0, top + 176, th.accent);
        g.drawString(font, "Hover: the item bobs above the box.", x0, top + 214, grey);
        g.drawString(font, "Holder: a stand under it (needs Hover).", x0, top + 224, grey);

        for (int r = 0; r < listRows; r++) {
            int idx = scroll + r;
            if (idx >= found.size()) break;
            Item it = found.get(idx);
            int y = top + 80 + r * 18;
            boolean sel = it == Auction.item;
            boolean hot = mouseX >= listX && mouseX < listX + listW && mouseY >= y && mouseY < y + 18;
            g.fill(listX, y, listX + listW, y + 17, sel ? th.line : th.panel);
            if (hot || sel) outline(g, listX, y, listW, 17, th.accent);
            g.renderItem(new ItemStack(it), listX + 2, y);
            g.drawString(font, new ItemStack(it).getHoverName().getString(), listX + 22, y + 5, th.text);
        }

        String who = "--";
        long best = 0;
        for (var e : Auction.bids.entrySet()) {
            if (e.getValue() > best) {
                best = e.getValue();
                who = e.getKey();
            }
        }
        g.fill(rightX, top + 58, rightX + 110, top + 92, th.panel);
        outline(g, rightX, top + 58, 110, 34, th.line);
        g.renderItem(new ItemStack(Auction.item), rightX + 47, top + 60);
        g.drawCenteredString(font, best > 0 ? who + " " + Auction.money(best) : who, rightX + 55, top + 80, th.text);

        g.drawString(font, "BIDDING BOX", rightX, top + 96, th.accent);
        g.drawString(font, "COLOUR", rightX, top + 196, th.accent);
        g.fill(rightX + 74, top + 206, rightX + 110, top + 224, Auction.color);
        outline(g, rightX + 74, top + 206, 36, 18, th.line);
    }

    @Override
    public void render(
        GuiGraphics g,
        int mouseX,
        int mouseY,
        float delta
    ) {
        int l = left;
        int t = top;

        g.fill(l, t, l + panelWidth, t + panelHeight, DropParty.panel());
        g.fill(l, t + 53, l + panelWidth, t + 55, DropParty.accent());

        DropParty.decorate(g, l, t, l + panelWidth, t + panelHeight);

        if (tab == 5) drawBidding(g, mouseX, mouseY);

        super.render(g, mouseX, mouseY, delta);

        g.drawCenteredString(font, "1kugi1", width / 2, t + 9, DropParty.accent());

        int x = l + (panelWidth - 220) / 2;
        int y = t + 75;

        if (tab == 0) {
            g.drawString(font,
                DropParty.open ? "Entries OPEN" : "Entries closed",
                x, y - 12, 0xFFFFFFFF);

            g.drawString(font,
                DropParty.entries.size() + " entered with " + DropParty.word,
                x, y + 4, 0xFFFFFFFF);

            g.drawString(font, DropParty.status, x, y + 20, 0xFFAAAAAA);

        } else if (tab == 1) {
            g.drawString(font, "Twitch channel", x, y, 0xFFFFFFFF);
            g.drawString(font, "Join word", x, y + 48, 0xFFFFFFFF);
            g.drawString(font, DropParty.status, x, y + 110, 0xFFAAAAAA);

        } else if (tab == 3) {
            if (DropParty.wins.isEmpty()) {
                g.drawString(font, "No winners yet", x, y, 0xFFAAAAAA);
            }

            for (int i = 0; i < Math.min(12, DropParty.wins.size()); i++) {
                g.drawString(font, DropParty.wins.get(i),
                    x, y + i * 12, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}


class ArenaScreen extends Screen {
    ArenaScreen() { super(Component.literal("Battle")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Announce winner"), b -> DropParty.announce()).bounds(width / 2 - 102, height - 26, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(new GiveawayScreen())).bounds(width / 2 + 2, height - 26, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, DropParty.back());
        DropParty.decorate(g, 0, 0, width, height);
        super.render(g, mouseX, mouseY, delta);
        if (!DropParty.winner.isEmpty()) {
            big(g, "1kugi1", 10, 2, DropParty.accent());
            big(g, "WINNER", height / 2 - 50, 3, DropParty.accent());
            big(g, DropParty.winner, height / 2, 4, 0xFF55FF55);
            return;
        }
        if (DropParty.players.isEmpty()) {
            big(g, "1kugi1", 10, 2, DropParty.accent());
            big(g, "Type " + DropParty.word + " YourName", height / 2 - 20, 2, DropParty.accent());
            big(g, DropParty.entries.size() + " entered", height / 2 + 20, 2, 0xFFFFFFFF);
            return;
        }
        big(g, "1kugi1 - " + DropParty.GAMES[DropParty.game], 6, 1, 0xFF4FD1C5);
        if (DropParty.game == 1) { wheel(g); return; }
        if (DropParty.game == 2) { race(g); return; }
        int alive = DropParty.players.size() - DropParty.dead.size();
        big(g, alive + " ALIVE", 18, 2, DropParty.accent());
        if (!DropParty.lastDeath.isEmpty()) g.drawCenteredString(font, DropParty.lastDeath + " " + DropParty.DEATHS[DropParty.game], width / 2, 38, 0xFFFF5555);
        int cols = Math.max(1, width / 100), max = cols * Math.max(1, (height - 86) / 12), n = 0;
        boolean showDead = DropParty.players.size() <= max;
        for (String name : DropParty.players) {
            boolean gone = DropParty.dead.contains(name);
            if (gone && !showDead) continue;
            if (n >= max) break;
            int x = (width - cols * 100) / 2 + (n % cols) * 100 + 4, y = 52 + (n / cols) * 12;
            boolean held = name.equals(DropParty.holder) && !gone;
            if (held) g.fill(x - 2, y - 2, x + 94, y + 10, 0xFFCC2222);
            String label = DropParty.game == 6 && !gone ? "??? hiding" : name;
            g.drawString(font, label, x, y, gone ? 0xFF883333 : 0xFFFFFFFF);
            if (gone) g.fill(x, y + 4, x + font.width(label), y + 5, 0xFFFF5555);
            n++;
        }
    }

    private void wheel(GuiGraphics g) {
        int n = DropParty.show.size();
        float t = Math.min(1f, DropParty.ticks / 200f), ease = 1 - (1 - t) * (1 - t) * (1 - t);
        int at = (int) ((n * 4 + DropParty.show.indexOf(DropParty.pick)) * ease) % n;
        int r = Math.min(width / 3, height / 2 - 50);
        for (int i = 0; i < n; i++) {
            double angle = Math.PI * 2 * i / n - Math.PI / 2;
            int x = width / 2 + (int) (Math.cos(angle) * r * 1.4), y = height / 2 + (int) (Math.sin(angle) * r);
            String name = DropParty.show.get(i);
            if (i == at) g.fill(x - font.width(name) / 2 - 4, y - 3, x + font.width(name) / 2 + 4, y + 11, 0xFFCC2222);
            g.drawCenteredString(font, name, x, y, 0xFFFFFFFF);
        }
        big(g, DropParty.show.get(at), height / 2 - 6, 2, DropParty.accent());
    }

    private void race(GuiGraphics g) {
        float t = Math.min(1f, DropParty.ticks / 200f);
        int finish = width - 40;
        g.fill(finish, 26, finish + 3, height - 34, 0xFFFFFFFF);
        for (int i = 0; i < DropParty.show.size(); i++) {
            String name = DropParty.show.get(i);
            int seed = Math.floorMod(name.hashCode(), 100);
            float speed = name.equals(DropParty.pick) ? 1f : 0.72f + seed / 450f;
            float wobble = (float) Math.sin(t * 12 + seed) * 0.05f * (1 - t);
            int y = 30 + i * Math.max(12, (height - 66) / 10);
            int x = 90 + (int) ((finish - 110) * Math.max(0, t * speed + wobble));
            g.fill(0, y - 1, width, y + 9, 0x6088CCFF);
            g.drawString(font, name, 4, y, 0xFFFFFFFF);
            g.fill(x, y + 2, x + 18, y + 8, 0xFF8B5A2B);
            g.fill(x + 6, y - 1, x + 11, y + 2, 0xFFE0B080);
        }
    }

    private void big(GuiGraphics g, String text, int y, int scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
class ThemeButton extends Button {
    ThemeButton(int x, int y, int w, int h, Component label, Button.OnPress press) {
        super(x, y, w, h, label, press, DEFAULT_NARRATION);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        UiTheme th = UiTheme.get(DropParty.theme);
        boolean hot = isHoveredOrFocused();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int fill = mix(th.panel, th.line, hot ? 0.35f : 0.12f);
        int edge = hot ? th.accent : mix(th.line, th.panel, 0.35f);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        var font = net.minecraft.client.Minecraft.getInstance().font;
        g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, hot ? th.accent : th.text);
    }
}

class Switch extends Button {
    private final String label;
    private final BooleanSupplier on;

    Switch(int x, int y, int w, String label, BooleanSupplier on, Button.OnPress press) {
        super(x, y, w, 20, Component.literal(label), press, DEFAULT_NARRATION);
        this.label = label;
        this.on = on;
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        UiTheme th = UiTheme.get(DropParty.theme);
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int edge = isHoveredOrFocused() ? th.accent : th.line;
        g.fill(x, y, x + w, y + h, th.panel);
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        var font = Minecraft.getInstance().font;
        g.drawString(font, label, x + 6, y + (h - 8) / 2, th.text);
        int px = x + w - 30, py = y + 4;
        boolean v = on.getAsBoolean();
        g.fill(px, py, px + 24, py + 12, v ? th.accent : th.line);
        int kx = v ? px + 14 : px + 2;
        g.fill(kx, py + 2, kx + 8, py + 10, 0xFFFFFFFF);
    }
}

class MoveScreen extends Screen {
    MoveScreen() { super(Component.literal("Move")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
            GiveawayScreen.tab = 5;
            minecraft.setScreen(new GiveawayScreen());
        }).bounds(width / 2 - 40, height - 28, 80, 20).build());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        Auction.posX = (int) event.x();
        Auction.posY = (int) event.y();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Auction.draw(g, Auction.style, Auction.posX, Auction.posY, Auction.scale, true);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Click where you want the box, then press Done", width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

class BlacklistScreen extends Screen {
    private EditBox name;

    BlacklistScreen() { super(Component.literal("Blacklist")); }

    @Override
    protected void init() {
        name = new EditBox(font, width / 2 - 100, 40, 140, 18, Component.empty());
        name.setMaxLength(16);
        addRenderableWidget(name);
        addRenderableWidget(Button.builder(Component.literal("Add"), b -> {
            String n = name.getValue().trim().toLowerCase(Locale.ROOT);
            if (!n.isEmpty()) Auction.blacklist.add(n);
            rebuildWidgets();
        }).bounds(width / 2 + 44, 39, 56, 20).build());
        int y = 70;
        for (String n : new ArrayList<>(Auction.blacklist)) {
            addRenderableWidget(Button.builder(Component.literal(n + "  (click to remove)"), b -> {
                Auction.blacklist.remove(n);
                rebuildWidgets();
            }).bounds(width / 2 - 100, y, 200, 20).build());
            y += 22;
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> {
            GiveawayScreen.tab = 5;
            minecraft.setScreen(new GiveawayScreen());
        }).bounds(width / 2 - 40, height - 28, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "BLACKLIST: these names can't bid", width / 2, 20, 0xFFFFC82A);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
