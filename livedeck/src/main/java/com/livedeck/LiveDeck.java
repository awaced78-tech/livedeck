package com.livedeck;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;

public final class LiveDeck implements ClientModInitializer {
    public static Config config;
    public static MusicPlayer music;
    public static LiveState state;
    public static Bridge bridge;

    @Override
    public void onInitializeClient() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("livedeck");
        config = Config.load(dir.resolve("config.json"));
        music = new MusicPlayer(dir.resolve("music"));
        music.volume = config.volume;
        state = new LiveState((user, title) -> {
            if (config.requests) music.request(user, title);
        });
        bridge = new Bridge(config.socketUrl,
                message -> Minecraft.getInstance().execute(() -> state.accept(message)));

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("livedeck", "main"));
        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.livedeck.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new MenuScreen());
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("livedeck", "panels"), (graphics, delta) -> {
                    if (!(Minecraft.getInstance().gui.screen() instanceof EditHudScreen)) Hud.drawAll(graphics, false);
                });
    }
}
