package com.livedeck;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Geser panel dengan mouse. Esc untuk selesai. */
public final class EditHudScreen extends Screen {
    private Config.Panel dragging;
    private int offsetX, offsetY;

    public EditHudScreen() {
        super(Component.literal("Atur posisi HUD"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Hud.drawAll(g, true);
        g.centeredText(font, "Geser panel dengan mouse, tekan Esc untuk selesai", width / 2, height - 20, 0xFFFFFFFF);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        for (Config.Panel p : Hud.panels()) {
            if (p.show && event.x() >= p.x && event.x() < p.x + Hud.WIDTH
                    && event.y() >= p.y && event.y() < p.y + Hud.height(p)) {
                dragging = p;
                offsetX = (int) event.x() - p.x;
                offsetY = (int) event.y() - p.y;
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        dragging.x = Math.max(0, Math.min((int) event.x() - offsetX, width - Hud.WIDTH));
        dragging.y = Math.max(0, Math.min((int) event.y() - offsetY, height - Hud.height(dragging)));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        LiveDeck.config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
