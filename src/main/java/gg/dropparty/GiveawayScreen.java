package gg.dropparty;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {"Live", "Twitch", "Games", "Wins", "Themes", "Auction"};
    private static int tab;

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {"Live", "Giveaway", "Twitch", "Wins", "Themes", "Auction"};
    private static int tab = 1;

    GiveawayScreen() { super(Component.literal("1kugi1")); }

    private int pw() { return Math.min(700, width - 20); }
    private int ph() { return Math.min(380, height - 20); }
    private int left() { return (width - pw()) / 2; }
    private int top() { return (height - ph()) / 2; }

    @Override
    protected void init() {
        int tw = (pw() - 24) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            add((i == tab ? "> " : "") + TABS[i], left() + 12 + i * tw, top() + 8, tw - 4, b -> {
                if (n == 5) { minecraft.setScreen(new AuctionScreen()); return; }
                tab = n;
                rebuildWidgets();
            });
        }
        int x = left() + 12, y = top() + 44;
        int half = pw() / 2;
        if (tab == 0) {
            add("Open entries", x, y + 40, half - 24, b -> { if (DropParty.ticks == 0) DropParty.start(); });
            add("Start battle", x, y + 66, half - 24, b -> { if (DropParty.draw()) minecraft.setScreen(new ArenaScreen()); });
        } else if (tab == 1) {
            int bw = half - 20;
            for (int i = 0; i < DropParty.GAMES.length; i++) {
                int n = i;
                add((i == DropParty.game ? "* " : "") + DropParty.GAMES[i], x + i % 2 * (bw / 2 + 2), y + i / 2 * 26, bw / 2 - 2, b -> {
                    if (DropParty.ticks > 0) return;
                    DropParty.game = n;
                    DropParty.players.clear();
                    DropParty.winner = "";
                    DropParty.save();
                    rebuildWidgets();
                });
            }
            int rx = left() + half + 8, rw = half - 24;
            add("Open entries", rx, y + 40, rw, b -> { if (DropParty.ticks == 0) DropParty.start(); });
            add("Start battle", rx, y + 66, rw, b -> { if (DropParty.draw()) minecraft.setScreen(new ArenaScreen()); });
        } else if (tab == 2) {
            box(x, y + 12, DropParty.channel, 25, v -> DropParty.channel = v);
            box(x, y + 50, DropParty.word, 20, v -> { DropParty.word = v; DropParty.save(); });
            add("Connect", x, y + 80, 200, b -> DropParty.connect());
        } else if (tab == 4) {
            for (int i = 0; i < UiTheme.NAMES.length; i++) {
                int n = i;
                add((i == DropParty.theme ? "* " : "") + UiTheme.NAMES[i], x + i % 2 * 210, y + i / 2 * 26, 204, b -> {
                    DropParty.theme = n;
                    DropParty.save();
                    rebuildWidgets();
                });
            }
        }
    }

    private void box(int x, int y, String value, int max, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, x, y, 200, 18, Component.empty());
        box.setMaxLength(max);
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
    }

    private void add(String label, int x, int y, int w, Button.OnPress press) {
        addRenderableWidget(Button.builder(Component.literal(label), press).bounds(x, y, w, 20).build());
    }

    private void outline(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1, y1, x2, y1 + 1, c);
        g.fill(x1, y2 - 1, x2, y2, c);
        g.fill(x1, y1, x1 + 1, y2, c);
        g.fill(x2 - 1, y1, x2, y2, c);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int l = left(), t = top(), r = l + pw(), b = t + ph();
        UiTheme th = UiTheme.get(DropParty.theme);
        g.fill(l, t, r, b, th.panel);
        outline(g, l, t, r, b, th.line);
        g.fill(l + 8, t + 34, r - 8, t + 35, th.line);
        DropParty.decorate(g, l, t, r, b);
        super.render(g, mouseX, mouseY, delta);
        int x = l + 12, y = t + 44;
        if (tab == 0) {
            g.drawString(font, DropParty.open ? "Entries OPEN" : "Entries closed", x, y - 4, th.text);
            g.drawString(font, DropParty.entries.size() + " entered with " + DropParty.word, x, y + 8, th.text);
            g.drawString(font, DropParty.status, x, y + 22, th.dim);
        } else if (tab == 1) {
            int rx = l + pw() / 2 + 8;
            g.drawString(font, "GAMES", x, y - 10, th.accent);
            g.drawString(font, "CONTROLS", rx, y - 10, th.accent);
            g.drawString(font, DropParty.GAMES[DropParty.game], rx, y + 8, th.text);
            g.drawString(font, DropParty.entries.size() + " entered with " + DropParty.word, rx, y + 22, th.dim);
            g.drawString(font, DropParty.status, rx, y + 100, th.dim);
            outline(g, l + pw() / 2 - 4, t + 40, l + pw() / 2 - 3, b - 12, th.line);
        } else if (tab == 2) {
            g.drawString(font, "Twitch channel", x, y, th.text);
            g.drawString(font, "Join word", x, y + 38, th.text);
            g.drawString(font, DropParty.status, x, y + 108, th.dim);
        } else if (tab == 3) {
            if (DropParty.wins.isEmpty()) g.drawString(font, "No winners yet", x, y, th.dim);
            for (int i = 0; i < Math.min(16, DropParty.wins.size()); i++)
                g.drawString(font, DropParty.wins.get(i), x, y + i * 12, th.text);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
    class UiTheme {
    static final String[] NAMES = {"Regular", "Christmas", "Winter", "Halloween", "Neon", "Space", "Autumn", "Summer"};
    int panel, line, accent, text, dim;

    UiTheme(int panel, int line, int accent) {
        this.panel = panel;
        this.line = line;
        this.accent = accent;
        this.text = 0xFFFFFFFF;
        this.dim = 0xFFAAAAAA;
    }

    static UiTheme get(int i) {
        return switch (Math.floorMod(i, NAMES.length)) {
            case 1 -> new UiTheme(0xF00C1F14, 0xFFCC2222, 0xFF33DD55);
            case 2 -> new UiTheme(0xF00A1626, 0xFFBFE9FF, 0xFFFFFFFF);
            case 3 -> new UiTheme(0xF0120A18, 0xFFFF7A18, 0xFFFF7A18);
            case 4 -> new UiTheme(0xF005050F, 0xFFFF2BD6, 0xFF2BFFF0);
            case 5 -> new UiTheme(0xF0070718, 0xFF7B5CFF, 0xFFB9A8FF);
            case 6 -> new UiTheme(0xF0201208, 0xFFD2691E, 0xFFFFB347);
            case 7 -> new UiTheme(0xF00A2233, 0xFFFFD43B, 0xFF4FD1C5);
            default -> new UiTheme(0xF00A1626, 0xFF6EC8FF, 0xFF8FD8FF);
        };
    }
}
