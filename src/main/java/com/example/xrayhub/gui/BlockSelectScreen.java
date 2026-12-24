package com.example.xrayhub.gui;

import com.example.xrayhub.XrayState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BlockSelectScreen extends Screen {
    private static final int CELL = 22, TOP = 58;
    private final Screen parent;
    private final List<Block> shown = new ArrayList<>();
    private String query = "";
    private int scroll = 0;

    public BlockSelectScreen(Screen parent) {
        super(Component.literal("Choose visible blocks"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        EditBox search = new EditBox(font, width / 2 - 100, 24, 200, 18, Component.literal("Search"));
        search.setHint(Component.literal("Search blocks..."));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            scroll = 0;
            filter();
        });
        addRenderableWidget(search);

        int y = height - 26, x = width / 2 - 154;
        addRenderableWidget(Button.builder(tracerLabel(), button -> {
            XrayState.toggleTracers();
            button.setMessage(tracerLabel());
        }).bounds(width / 2 + 106, 23, 90, 20).build());
        addRenderableWidget(Button.builder(toggleLabel(), button -> {
            XrayState.toggle();
            button.setMessage(toggleLabel());
        }).bounds(x, y, 74, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Add ores"), b -> XrayState.selectOres())
                .bounds(x + 78, y, 74, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> XrayState.clear())
                .bounds(x + 156, y, 74, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x + 234, y, 74, 20).build());
        filter();
    }

    private Component toggleLabel() {
        return Component.literal("ESP: " + (XrayState.isEnabled() ? "ON" : "OFF"));
    }

    private Component tracerLabel() {
        return Component.literal("Tracers: " + (XrayState.tracers() ? "ON" : "OFF"));
    }

    private void filter() {
        shown.clear();
        String q = query.toLowerCase(Locale.ROOT).trim();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block.defaultBlockState().isAir()) continue;
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            String name = block.getName().getString().toLowerCase(Locale.ROOT);
            if (id.contains(q) || name.contains(q)) shown.add(block);
        }
    }

    private int columns() {
        return Math.max(1, Math.min(14, (width - 20) / CELL));
    }

    private int rows() {
        return Math.max(1, (height - TOP - 34) / CELL);
    }

    private int left() {
        return (width - columns() * CELL) / 2;
    }

    private Block blockAt(double x, double y) {
        if (x < left() || y < TOP) return null;
        int col = (int) (x - left()) / CELL;
        int row = (int) (y - TOP) / CELL;
        if (col >= columns() || row >= rows()) return null;
        int index = (row + scroll) * columns() + col;
        return index < shown.size() ? shown.get(index) : null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Click blocks to highlight (green = selected)", width / 2, 8, 0xFFFFFFFF);
        for (int i = 0; i < rows() * columns(); i++) {
            int index = scroll * columns() + i;
            if (index >= shown.size()) break;
            Block block = shown.get(index);
            int x = left() + (i % columns()) * CELL;
            int y = TOP + (i / columns()) * CELL;
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1,
                    XrayState.isSelected(block) ? 0xFF2E9E44 : 0x80000000);
            if (block.asItem() != Items.AIR) {
                g.renderItem(new ItemStack(block), x + 3, y + 3);
            } else {
                // Blocks with no item (water, lava...) show their first two letters.
                String name = block.getName().getString();
                g.drawString(font, name.substring(0, Math.min(2, name.length())), x + 5, y + 7, 0xFFFFFFFF);
            }
        }
        Block hovered = blockAt(mouseX, mouseY);
        if (hovered != null) g.setTooltipForNextFrame(font, hovered.getName(), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Block block = blockAt(event.x(), event.y());
        if (event.button() == 0 && block != null) {
            XrayState.flip(block);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int total = (shown.size() + columns() - 1) / columns();
        int max = Math.max(0, total - rows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
        return true;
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
