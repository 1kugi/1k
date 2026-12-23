package gg.dropparty;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;


public class GiveawayScreen extends Screen {
    private static final String[] TABS = {
        "Live", "Twitch", "Games", "Wins", "Themes", "Auction"
    };

    private static int tab;

    private int left, top, panelWidth, panelHeight;

    GiveawayScreen() {
        super(Component.literal("1kugi1"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(440, width - 20);
        panelHeight = 230;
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
                    if (selected == 5) {
                        minecraft.setScreen(new AuctionScreen());
                    } else {
                        tab = selected;
                        rebuildWidgets();
                    }
                }
            ));
        }

        int x = left + 105;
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
        }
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

        super.render(g, mouseX, mouseY, delta);

        g.drawCenteredString(font, "1kugi1", width / 2, t + 9, DropParty.accent());

        int x = l + 105;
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
