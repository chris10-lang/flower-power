package com.example.xrayhub.gui;

import com.example.xrayhub.ModRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HubScreen extends Screen {
    private static final int ROW = 30, WIDTH = 240, TOP = 40;
    private int selected = -1;
    private int scroll = 0;

    public HubScreen() {
        super(Component.literal("Mod Menu"));
    }

    private int visibleRows() {
        return Math.max(1, (height - TOP - 30) / ROW);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int left = (width - WIDTH) / 2;
        g.drawCenteredString(font, "Mod Menu", width / 2, 15, 0xFFFFFFFF);
        var entries = ModRegistry.entries();
        for (int row = 0; row < visibleRows() && row + scroll < entries.size(); row++) {
            int index = row + scroll;
            int y = TOP + row * ROW;
            g.fill(left, y, left + WIDTH, y + ROW - 2, index == selected ? 0xFF3A6EA5 : 0xC0202020);
            g.drawString(font, entries.get(index).name(), left + 8, y + 5, 0xFFFFFFFF);
            g.drawString(font, entries.get(index).description(), left + 8, y + 17, 0xFFAAAAAA);
        }
        g.drawCenteredString(font, "Double-click a mod to open its options", width / 2, height - 20, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int left = (width - WIDTH) / 2;
        double x = event.x(), y = event.y();
        if (event.button() == 0 && x >= left && x < left + WIDTH && y >= TOP) {
            int row = (int) (y - TOP) / ROW;
            int index = row + scroll;
            if (row < visibleRows() && index < ModRegistry.entries().size()) {
                if (doubleClick && index == selected) {
                    minecraft.setScreen(ModRegistry.entries().get(index).options().apply(this));
                }
                selected = index;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, ModRegistry.entries().size() - visibleRows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
