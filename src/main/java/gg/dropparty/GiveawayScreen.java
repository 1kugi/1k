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
        g.fill(cx - 130, y - 40, cx + 130, y + 160, 0xE0181430);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "1kugi1", cx, y - 32, 0xFFFFC83D);
        g.drawString(font, "Twitch channel", cx - 100, y - 11, 0xFFFFFFFF);
        g.drawString(font, "Join word", cx - 100, y + 23, 0xFFFFFFFF);
        g.drawCenteredString(font, (DropParty.open ? "OPEN - " : "CLOSED - ") + DropParty.entries.size() + " entries", cx, y + 136, 0xFF4FD1C5);
        g.drawCenteredString(font, DropParty.status, cx, y + 148, 0xFFAAAAAA);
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
        g.fill(0, 0, width, height, 0xF0100C20);
        super.render(g, mouseX, mouseY, delta);
        if (!DropParty.winner.isEmpty()) {
            big(g, "WINNER", height / 2 - 50, 3, 0xFFFFC83D);
            big(g, DropParty.winner, height / 2, 4, 0xFF55FF55);
            return;
        }
        if (DropParty.players.isEmpty()) {
            big(g, "Type " + DropParty.word + " YourName", height / 2 - 20, 2, 0xFFFFC83D);
            big(g, DropParty.entries.size() + " entered", height / 2 + 20, 2, 0xFFFFFFFF);
            return;
        }
        int alive = DropParty.players.size() - DropParty.dead.size();
        big(g, alive + " ALIVE", 8, 2, 0xFFFFC83D);
        if (!DropParty.lastDeath.isEmpty()) g.drawCenteredString(font, DropParty.lastDeath + " died", width / 2, 30, 0xFFFF5555);
        int cols = Math.max(1, width / 100), max = cols * Math.max(1, (height - 76) / 12), n = 0;
        boolean showDead = DropParty.players.size() <= max;
        for (String name : DropParty.players) {
            boolean gone = DropParty.dead.contains(name);
            if (gone && !showDead) continue;
            if (n >= max) break;
            int x = (width - cols * 100) / 2 + (n % cols) * 100 + 4, y = 44 + (n / cols) * 12;
            g.drawString(font, name, x, y, gone ? 0xFF883333 : 0xFFFFFFFF);
            if (gone) g.fill(x, y + 4, x + font.width(name), y + 5, 0xFFFF5555);
            n++;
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
