package gg.dropparty;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class AuctionScreen extends Screen {
    AuctionScreen() { super(Component.literal("Auction")); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 30;
        addRenderableWidget(Button.builder(Component.literal("Start auction"), b -> Auction.start()).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Stop auction"), b -> { Auction.running = false; }).bounds(x, y + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> Minecraft.getInstance().gui.setScreen(new GiveawayScreen())).bounds(x, y + 52, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, DropParty.back());
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, "Auction", width / 2, height / 2 - 50, DropParty.accent());
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
