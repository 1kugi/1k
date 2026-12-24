package gg.dropparty;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {"Main", "Bidding", "Tracking", "On Screen", "Logs", "Giveaways", "Custom", "Hotkeys"};
    private static final String[] SUBS = {"Live", "Twitch", "Games", "Wins", "Themes"};
    private static int tab = 5;
    private static int sub = 0;

    GiveawayScreen() { super(Component.literal("1kugi1")); }

    private int pw() { return Math.min(520, width - 20); }
    private int ph() { return Math.min(290, height - 20); }
    private int left() { return (width - pw()) / 2; }
    private int top() { return (height - ph()) / 2; }

    @Override
    protected void init() {
        int l = left(), t = top(), tw = (pw() - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addRenderableWidget(new ThemeButton(l + 8 + i * tw, t + 6, tw - 2, 18, Component.literal(TABS[i]), b -> {
                if (n == 1) { Minecraft.getInstance().gui.setScreen(new AuctionScreen()); return; }
                tab = n;
                rebuildWidgets();
            }));
        }
        if (tab != 5) return;

        for (int i = 0; i < SUBS.length; i++) {
            int n = i;
            add((i == sub ? "> " : "") + SUBS[i], l + 10, t + 40 + i * 24, 74, b -> {
                sub = n;
                rebuildWidgets();
            });
        }
        int x = l + 100, y = t + 50;
        if (sub == 0) {
            add("Open entries", x, y + 40, 200, b -> { if (DropParty.ticks == 0) DropParty.start(); });
            add("Start battle", x, y + 66, 200, b -> { if (DropParty.draw()) Minecraft.getInstance().gui.setScreen(new ArenaScreen()); });
            add("Big screen", x, y + 92, 200, b -> Minecraft.getInstance().gui.setScreen(new ArenaScreen()));
            add("Add 20 test players", x, y + 118, 200, b -> DropParty.addTestPlayers());
        } else if (sub == 1) {
            box(x, y + 12, DropParty.channel, 25, v -> DropParty.channel = v);
            box(x, y + 50, DropParty.word, 20, v -> { DropParty.word = v; DropParty.save(); });
            add("Connect", x, y + 80, 200, b -> DropParty.connect());
        } else if (sub == 2) {
            for (int i = 0; i < DropParty.GAMES.length; i++) {
                int n = i;
                add((i == DropParty.game ? "* " : "") + DropParty.GAMES[i], x + i % 2 * 102, y + i / 2 * 24, 98, b -> {
                    if (DropParty.ticks > 0) return;
                    DropParty.game = n;
                    DropParty.players.clear();
                    DropParty.winner = "";
                    DropParty.save();
                    rebuildWidgets();
                });
            }
        } else if (sub == 4) {
            for (int i = 0; i < DropParty.THEMES.length; i++) {
                int n = i;
                add((i == DropParty.theme ? "* " : "") + DropParty.THEMES[i], x, y + i * 26, 200, b -> {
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
        addRenderableWidget(new ThemeButton(x, y, w, 20, Component.literal(label), press));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int l = left(), t = top();
        g.fill(l, t, l + pw(), t + ph(), DropParty.panel());
        DropParty.decorate(g, l, t, l + pw(), t + ph());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int l = left(), t = top(), tw = (pw() - 16) / TABS.length;
        g.fill(l + 8 + tab * tw, t + 25, l + 8 + tab * tw + tw - 2, t + 27, DropParty.accent());
        if (tab != 5) {
            g.centeredText(font, TABS[tab], l + pw() / 2, t + ph() / 2 - 10, DropParty.accent());
            g.centeredText(font, "Coming soon", l + pw() / 2, t + ph() / 2 + 4, 0xFFAAAAAA);
            return;
        }
        g.fill(l + 4, t + 32, l + 90, t + ph() - 4, 0x60000000);
        g.text(font, "GIVEAWAYS", l + 10, t + 30, 0xFF8FD8FF);
        int x = l + 100, y = t + 50;
        if (sub == 0) {
            g.text(font, DropParty.open ? "Entries OPEN" : "Entries closed", x, y - 4, 0xFFFFFFFF);
            g.text(font, DropParty.entries.size() + " entered with " + DropParty.word, x, y + 8, 0xFFFFFFFF);
            g.text(font, DropParty.status, x, y + 22, 0xFFAAAAAA);
        } else if (sub == 1) {
            g.text(font, "Twitch channel", x, y, 0xFF8FD8FF);
            g.text(font, "Join word", x, y + 38, 0xFF8FD8FF);
            g.text(font, DropParty.status, x, y + 108, 0xFFAAAAAA);
        } else if (sub == 3) {
            if (DropParty.wins.isEmpty()) g.text(font, "No winners yet", x, y, 0xFFAAAAAA);
            for (int i = 0; i < Math.min(12, DropParty.wins.size()); i++)
                g.text(font, DropParty.wins.get(i), x, y + i * 12, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
class ArenaScreen extends Screen {
    ArenaScreen() { super(Component.literal("Battle")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Announce winner"), b -> DropParty.announce()).bounds(width / 2 - 102, height - 26, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> Minecraft.getInstance().gui.setScreen(new GiveawayScreen())).bounds(width / 2 + 2, height - 26, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, DropParty.back());
        DropParty.decorate(g, 0, 0, width, height);
        super.extractRenderState(g, mouseX, mouseY, delta);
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
                if (DropParty.game == 8) { lava(g); return; }
        int alive = DropParty.players.size() - DropParty.dead.size();
        big(g, alive + " ALIVE", 18, 2, DropParty.accent());
        if (!DropParty.lastDeath.isEmpty()) g.centeredText(font, DropParty.lastDeath + " " + DropParty.DEATHS[DropParty.game], width / 2, 38, 0xFFFF5555);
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
            g.text(font, label, x, y, gone ? 0xFF883333 : 0xFFFFFFFF);
            if (gone) g.fill(x, y + 4, x + font.width(label), y + 5, 0xFFFF5555);
            n++;
        }
    }

    private void wheel(GuiGraphicsExtractor g) {
        int n = DropParty.show.size();
        float t = Math.min(1f, DropParty.ticks / 200f), ease = 1 - (1 - t) * (1 - t) * (1 - t);
        int at = (int) ((n * 4 + DropParty.show.indexOf(DropParty.pick)) * ease) % n;
        int r = Math.min(width / 3, height / 2 - 50);
        for (int i = 0; i < n; i++) {
            double angle = Math.PI * 2 * i / n - Math.PI / 2;
            int x = width / 2 + (int) (Math.cos(angle) * r * 1.4), y = height / 2 + (int) (Math.sin(angle) * r);
            String name = DropParty.show.get(i);
            if (i == at) g.fill(x - font.width(name) / 2 - 4, y - 3, x + font.width(name) / 2 + 4, y + 11, 0xFFCC2222);
            g.centeredText(font, name, x, y, 0xFFFFFFFF);
        }
        big(g, DropParty.show.get(at), height / 2 - 6, 2, DropParty.accent());
    }
    
    private void lava(GuiGraphicsExtractor g) {
        int alive = DropParty.players.size() - DropParty.dead.size();
        big(g, alive + " ALIVE", 18, 2, DropParty.accent());
        if (!DropParty.lastDeath.isEmpty()) g.centeredText(font, DropParty.lastDeath + " fell in the lava", width / 2, 38, 0xFFFF5555);
        int size = Math.min((width - 40) / 10, (height - 100) / 10);
        size = Math.max(8, size);
        int x0 = (width - size * 10) / 2, y0 = 54;
        for (int i = 0; i < 100; i++) {
            int cx = x0 + (i % 10) * size, cy = y0 + (i / 10) * size;
            int c = DropParty.floor[i] == 0 ? 0xFF3A3A44 : DropParty.floor[i] == 1 ? 0xFFFFAA22 : 0xFFCC2200;
            g.fill(cx, cy, cx + size - 1, cy + size - 1, c);
        }
        for (var e : DropParty.spot.entrySet()) {
            if (DropParty.dead.contains(e.getKey())) continue;
            int cx = x0 + (e.getValue() % 10) * size, cy = y0 + (e.getValue() / 10) * size;
            int dx = Math.floorMod(e.getKey().hashCode(), Math.max(1, size - 4));
            int dy = Math.floorMod(e.getKey().hashCode() / 7, Math.max(1, size - 4));
            g.fill(cx + dx, cy + dy, cx + dx + 3, cy + dy + 3, 0xFF55FF55);
        }
    }
    private void race(GuiGraphicsExtractor g) {
        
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
            g.text(font, name, 4, y, 0xFFFFFFFF);
            g.fill(x, y + 2, x + 18, y + 8, 0xFF8B5A2B);
            g.fill(x + 6, y - 1, x + 11, y + 2, 0xFFE0B080);
        }
    }

    private void big(GuiGraphicsExtractor g, String text, int y, int scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y);
        g.pose().scale(scale, scale);
        g.centeredText(font, text, 0, 0, color);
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
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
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
        var font = Minecraft.getInstance().font;
        g.centeredText(font, getMessage(), x + w / 2, y + (h - 8) / 2, hot ? th.accent : th.text);
    }
}
