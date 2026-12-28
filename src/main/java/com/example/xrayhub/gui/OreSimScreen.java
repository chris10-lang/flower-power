package com.example.xrayhub.gui;

import com.example.xrayhub.OreSim;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreSimScreen extends Screen {
    private final Screen parent;

    public OreSimScreen(Screen parent) {
        super(Component.literal("Ore Sim"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 75, y = height / 2 - 40;

        EditBox seed = new EditBox(font, x, y - 26, 150, 20, Component.literal("World seed"));
        seed.setMaxLength(64);
        seed.setHint(Component.literal("World seed"));
        seed.setValue(OreSim.seedText);
        seed.setResponder(OreSim::setSeed);
        addRenderableWidget(seed);

        addRenderableWidget(Button.builder(label("Ore Sim", OreSim.enabled), b -> {
            OreSim.enabled = !OreSim.enabled;
            b.setMessage(label("Ore Sim", OreSim.enabled));
        }).bounds(x, y, 150, 20).build());

        addRenderableWidget(Button.builder(label("Tracers", OreSim.tracers), b -> {
            OreSim.tracers = !OreSim.tracers;
            b.setMessage(label("Tracers", OreSim.tracers));
        }).bounds(x, y + 24, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 48, 150, 20).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, "Gold Ore Sim", width / 2, height / 2 - 82, 0xFFFFFFFF);
        g.drawCenteredString(font, OreSim.status, width / 2, height / 2 + 36, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
