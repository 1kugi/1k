package gg.dropparty;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    GiveawayScreen() { super(Component.literal("1kugi1")); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 60;
        box(x, y, DropParty.channel, 25, v -> DropParty.channel = v);
        box(x, y + 34, DropParty.word, 20, v -> { DropParty.word = v; DropParty.save(); });
        add("Connect", x, y + 62, 200, b -> DropParty.connect());
        add("Open entries", x, y + 86, 98, b -> { if (DropParty.ticks == 0) DropParty.start(); });
        add("Start battle", x + 102, y + 86, 98, b -> { if (DropParty.draw()) minecraft.setScreen(new ArenaScreen()); });
        add("Big screen", x, y + 110, 200, b -> minecraft.setScreen(new ArenaScreen()));
        add("Game: " + DropParty.GAMES[DropParty.game], x, y + 134, 200, b -> {
            if (DropParty.ticks > 0) return;
            DropParty.game = (DropParty.game + 1) % DropParty.GAMES.length;
            DropParty.players.clear();
            DropParty.winner = "";
            DropParty.save();
            b.setMessage(Component.literal("Game: " + DropParty.GAMES[DropParty.game]));
        });
        add("Theme: " + DropParty.THEMES[DropParty.theme], width - 114, 4, 110, b -> {
            DropParty.theme = (DropParty.theme + 1) % DropParty.THEMES.length;
            DropParty.save();
            b.setMessage(Component.literal("Theme: " + DropParty.THEMES[DropParty.theme]));
        });
        add("Auction", 4, 4, 70, b -> minecraft.setScreen(new AuctionScreen()));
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = width / 2, y = height / 2 - 60;
        g.fill(cx - 130, y - 40, cx + 130, y + 188, DropParty.panel());
        DropParty.decorate(g, cx - 130, y - 40, cx + 130, y + 188);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "1kugi1", cx, y - 32, DropParty.accent());
        g.drawString(font, "Twitch channel", cx - 100, y - 11, 0xFFFFFFFF);
        g.drawString(font, "Join word", cx - 100, y + 23, 0xFFFFFFFF);
        g.drawCenteredString(font, (DropParty.open ? "OPEN - " : "CLOSED - ") + DropParty.entries.size() + " entries", cx, y + 160, 0xFF4FD1C5);
        g.drawCenteredString(font, DropParty.status, cx, y + 174, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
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
