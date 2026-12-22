package com.livedeck;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Tiga panel HUD: chat, top like, musik. */
public final class Hud {
    public static final int WIDTH = 160;
    public static final String[] THEME_NAMES = {"Malam", "Sakura", "Mint"};
    private static final int[] BACK = {0xC0101018, 0xD0FFF0F5, 0xD0EFFFF8};
    private static final int[] TEXT = {0xFFFFFFFF, 0xFF3A2430, 0xFF14332A};
    private static final int[] ACCENT = {0xFF8AB4FF, 0xFFE0558A, 0xFF12956C};

    public static int back() { return BACK[theme()]; }
    public static int text() { return TEXT[theme()]; }
    public static int accent() { return ACCENT[theme()]; }

    private static int theme() {
        return Math.floorMod(LiveDeck.config.theme, THEME_NAMES.length);
    }

    public static void drawAll(GuiGraphicsExtractor g, boolean preview) {
        for (Config.Panel p : panels()) {
            if (p.show) draw(g, p, preview);
        }
    }

    public static List<Config.Panel> panels() {
        Config c = LiveDeck.config;
        return List.of(c.chat, c.likes, c.music);
    }

    public static int height(Config.Panel p) {
        Config c = LiveDeck.config;
        int rows = p == c.chat ? c.chatLines : p == c.likes ? 5 : 2;
        return 16 + rows * 10;
    }

    private static void draw(GuiGraphicsExtractor g, Config.Panel p, boolean preview) {
        Config c = LiveDeck.config;
        Font font = Minecraft.getInstance().font;
        int x = Math.max(0, Math.min(p.x, g.guiWidth() - WIDTH));
        int y = Math.max(0, Math.min(p.y, g.guiHeight() - height(p)));

        String title;
        List<String> rows = new ArrayList<>();
        if (p == c.chat) {
            title = "LIVE CHAT  " + LiveDeck.state.viewers + " penonton";
            var lines = new ArrayList<>(LiveDeck.state.chat);
            for (var line : lines.subList(Math.max(0, lines.size() - c.chatLines), lines.size())) {
                rows.add(line.user() + ": " + line.text());
            }
        } else if (p == c.likes) {
            title = "TOP LIKE";
            int rank = 1;
            for (var e : LiveDeck.state.topLikes(5)) rows.add(rank++ + ". " + e.getKey() + "  " + e.getValue());
        } else {
            title = LiveDeck.music.paused() ? "DIJEDA" : "MUSIK";
            String now = LiveDeck.music.nowPlaying();
            rows.add(now == null ? "Tidak ada lagu" : now);
            rows.add("Antrian: " + LiveDeck.music.queue().size());
        }
        if (rows.isEmpty() && preview) rows.add("(contoh isi panel)");

        g.fill(x, y, x + WIDTH, y + height(p), back());
        g.fill(x, y, x + WIDTH, y + 2, accent());
        g.text(font, title, x + 4, y + 5, accent());
        int rowY = y + 16;
        for (String row : rows) {
            g.text(font, font.plainSubstrByWidth(row, WIDTH - 8), x + 4, rowY, text());
            rowY += 10;
        }
    }
}
