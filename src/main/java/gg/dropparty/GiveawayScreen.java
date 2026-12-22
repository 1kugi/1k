package gg.dropparty;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    GiveawayScreen() { super(Component.literal("1kugi1 giveaway mod")); }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 + 60;
        add("Announce", x + 200, y - 24, b -> { if (DropParty.ticks == 0 && !DropParty.open && !DropParty.winners.isEmpty()) DropParty.say(DropParty.winners.get(0) + " won the giveaway!"); });
        add("Start", x, y, b -> { if (DropParty.ticks == 0) DropParty.start(); });
        add("Draw winner", x + 100, y, b -> DropParty.draw());
        add(mode(), x + 200, y, b -> {
            if (DropParty.ticks > 0) return;
            DropParty.race = !DropParty.race;
            DropParty.racers.clear();
            b.setMessage(Component.literal(mode()));
        });
    }

    private String mode() { return DropParty.race ? "Game: Race" : "Game: Spinner"; }

    private void add(String label, int x, int y, Button.OnPress press) {
        addRenderableWidget(Button.builder(Component.literal(label), press).bounds(x, y, 98, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = width / 2, top = height / 2 - 90;
        g.fill(cx - 160, top, cx + 160, top + 180, 0xE0181430);
        g.fill(cx - 160, top, cx + 160, top + 3, 0xFFFFC83D);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "1kugi1 giveaway mod", cx, top + 10, 0xFFFFC83D);
        String status = DropParty.open ? "OPEN" : DropParty.ticks > 0 ? "DRAWING" : "CLOSED";
        g.drawCenteredString(font, status + " - " + DropParty.entries.size() + " entries", cx, top + 24, 0xFFFFFFFF);
        if (DropParty.race && !DropParty.racers.isEmpty()) {
            for (int i = 0; i < DropParty.racers.size(); i++) {
                int y = top + 42 + i * 18;
                g.drawString(font, DropParty.racers.get(i), cx - 150, y, 0xFFFFFFFF);
                g.fill(cx - 40, y, cx - 40 + DropParty.progress[i] * 19 / 10, y + 8, 0xFF4FD1C5);
            }
        } else {
            g.drawCenteredString(font, DropParty.shown, cx, top + 70, 0xFF4FD1C5);
        }
        if (!DropParty.winners.isEmpty())
            g.drawString(font, "Last winner: " + DropParty.winners.get(0), cx - 150, top + 136, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
