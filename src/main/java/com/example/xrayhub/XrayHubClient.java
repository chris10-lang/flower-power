package com.example.xrayhub;

import com.example.xrayhub.gui.BlockSelectScreen;
import com.example.xrayhub.gui.HubScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class XrayHubClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("xrayhub", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xrayhub.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.xrayhub.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, category));

        // To add a future mod to the menu, add one register(...) line like this.
        ModRegistry.register("Block X-Ray", "Choose which blocks stay visible", BlockSelectScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.screen == null) client.setScreen(new HubScreen());
            }
            while (toggle.consumeClick()) {
                XrayState.toggle();
            }
        });

        XrayState.load();
    }
}
