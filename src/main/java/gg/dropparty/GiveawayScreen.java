package gg.dropparty;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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
         if (DropParty.game == 0) { floor(g); return; }
        if (DropParty.game == 3 || DropParty.game == 4) { ring(g); return; }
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
    private void floor(GuiGraphics g) {
        int n = DropParty.players.size();
        int areaW = width - 40, areaH = height - 110;
        int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n * (double) areaW / areaH)));
        int rows = (n + cols - 1) / cols;
        int cw = areaW / cols, chh = Math.max(10, areaH / rows);
        int x0 = 20, y0 = 60;
        g.fill(x0 - 3, y0 - 3, x0 + cols * cw + 3, y0 + rows * chh + 3, 0xFF000000);
        long now = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            String name = DropParty.players.get(i);
            boolean gone = DropParty.dead.contains(name);
            int x = x0 + i % cols * cw, y = y0 + i / cols * chh;
            if (gone) {
                int glow = 0xFF3A0A0A + ((int) (Math.sin(now / 300.0 + i) * 12 + 12) << 16);
                g.fill(x, y, x + cw - 1, y + chh - 1, glow);
                g.fill(x + 2, y + 2, x + cw - 3, y + chh - 3, 0xFF140404);
                continue;
            }
            int tile = (i % cols + i / cols) % 2 == 0 ? 0xFF4A3C30 : 0xFF3A2F26;
            boolean last = name.equals(DropParty.lastDeath);
            g.fill(x, y, x + cw - 1, y + chh - 1, tile);
            g.fill(x, y, x + cw - 1, y + 1, 0xFF6B5846);
            String shown = font.plainSubstrByWidth(name, cw - 4);
            g.fill(x + cw / 2 - 2, y + chh / 2 - 12, x + cw / 2 + 2, y + chh / 2 - 8, DropParty.accent());
            g.drawString(font, shown, x + (cw - font.width(shown)) / 2, y + chh / 2 - 4, 0xFFFFFFFF);
        }
        g.drawCenteredString(font, "Pick a tile. The floor is falling.", width / 2, height - 44, 0xFFAAAAAA);
    }
        private void ring(GuiGraphics g) {
        int n = DropParty.players.size();
        int cx = width / 2, cy = height / 2 + 10;
        int rx = Math.max(60, width / 2 - 70), ry = Math.max(40, height / 2 - 70);
        long now = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            String name = DropParty.players.get(i);
            boolean gone = DropParty.dead.contains(name);
            double a = Math.PI * 2 * i / n - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * rx), y = cy + (int) (Math.sin(a) * ry);
            boolean held = name.equals(DropParty.holder) && !gone;
            if (gone) {
                g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF553333);
                continue;
            }
            if (held) {
                int p = (int) (Math.sin(now / 80.0) * 2) + 7;
                g.fill(x - p, y - p, x + p, y + p, 0xFFCC2222);
                g.fill(x - 1, y - p - 4, x + 1, y - p, 0xFFFFDD33);
            } else {
                g.fill(x - 3, y - 3, x + 3, y + 3, 0xFF4FD1C5);
            }
            if (held || n <= 30) {
                String s = font.plainSubstrByWidth(name, 70);
                g.drawString(font, s, x - font.width(s) / 2, y + 9, 0xFFFFFFFF);
            }
        }
        if (!DropParty.holder.isEmpty()) big(g, DropParty.holder + " HAS THE BOMB", cy - 6, 2, 0xFFFF5555);
    }    private void ring(GuiGraphics g) {
        int n = DropParty.players.size();
        int cx = width / 2, cy = height / 2 + 10;
        int rx = Math.max(60, width / 2 - 70), ry = Math.max(40, height / 2 - 70);
        long now = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            String name = DropParty.players.get(i);
            boolean gone = DropParty.dead.contains(name);
            double a = Math.PI * 2 * i / n - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * rx), y = cy + (int) (Math.sin(a) * ry);
            boolean held = name.equals(DropParty.holder) && !gone;
            if (gone) {
                g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF553333);
                continue;
            }
            if (held) {
                int p = (int) (Math.sin(now / 80.0) * 2) + 7;
                g.fill(x - p, y - p, x + p, y + p, 0xFFCC2222);
                g.fill(x - 1, y - p - 4, x + 1, y - p, 0xFFFFDD33);
            } else {
                g.fill(x - 3, y - 3, x + 3, y + 3, 0xFF4FD1C5);
            }
            if (held || n <= 30) {
                String s = font.plainSubstrByWidth(name, 70);
                g.drawString(font, s, x - font.width(s) / 2, y + 9, 0xFFFFFFFF);
            }
        }
        if (!DropParty.holder.isEmpty()) big(g, DropParty.holder + " HAS THE BOMB", cy - 6, 2, 0xFFFF5555);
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
