package com.livedeck;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

public final class MenuScreen extends Screen {
    private static final String[] TABS = {"Musik", "Request", "Setelan"};
    private static final int PER_PAGE = 5;
    private static int tab = 0;
    private int page = 0;
    private int shownQueue = -1;

    public MenuScreen() {
        super(Component.literal("LiveDeck"));
    }

    private int left() { return width / 2 - 150; }
    private int top() { return Math.max(4, height / 2 - 110); }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .pos(x, y).size(w, 20).build());
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            button((tab == i ? "> " : "") + TABS[i], x + 6 + i * 97, y + 22, 94, () -> {
                tab = index;
                page = 0;
                rebuildWidgets();
            });
        }
        if (tab == 0) musicTab(x, y + 48);
        else if (tab == 1) requestTab(x, y + 48);
        else settingsTab(x, y + 48);
    }

    private void musicTab(int x, int y) {
        MusicPlayer music = LiveDeck.music;
        button(music.paused() ? "Lanjut" : "Jeda", x + 6, y, 55, () -> { music.togglePause(); rebuildWidgets(); });
        button("Skip", x + 63, y, 45, () -> { music.next(); rebuildWidgets(); });
        button("Stop", x + 110, y, 45, () -> music.stop());
        button("Vol -", x + 157, y, 40, () -> volume(-10));
        button("Vol +", x + 199, y, 40, () -> volume(10));
        button("Muat", x + 241, y, 53, () -> { music.rescan(); page = 0; rebuildWidgets(); });

        List<Path> songs = music.library();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < songs.size(); i++) {
            Path song = songs.get(page * PER_PAGE + i);
            button(font.plainSubstrByWidth(MusicPlayer.name(song), 276), x + 6, y + 24 + i * 22, 288, () -> music.play(song));
        }
        pager(x, y + 136, songs.size());
    }

    private void requestTab(int x, int y) {
        MusicPlayer music = LiveDeck.music;
        List<MusicPlayer.Request> queue = music.queue();
        shownQueue = queue.hashCode();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < queue.size(); i++) {
            MusicPlayer.Request r = queue.get(page * PER_PAGE + i);
            String label = font.plainSubstrByWidth(r.user() + ": " + r.title(), 190);
            boolean found = r.file() != null;
            button(label + (found ? "" : " (tak ada)"), x + 6, y + i * 22, 264, () -> {
                if (found) {
                    music.remove(r);
                    music.play(r.file());
                } else {
                    // salin link pencarian supaya bisa dibuka di browser
                    minecraft.keyboardHandler.setClipboard("https://www.youtube.com/results?search_query="
                            + java.net.URLEncoder.encode(r.title(), java.nio.charset.StandardCharsets.UTF_8));
                }
                rebuildWidgets();
            });
            button("X", x + 274, y + i * 22, 20, () -> { music.remove(r); rebuildWidgets(); });
        }
        pager(x, y + 136, queue.size());
    }

    private void settingsTab(int x, int y) {
        Config c = LiveDeck.config;
        toggle("HUD Chat", c.chat, x + 6, y);
        toggle("HUD Top Like", c.likes, x + 152, y);
        toggle("HUD Musik", c.music, x + 6, y + 22);
        button("Request: " + (c.requests ? "ON" : "OFF"), x + 152, y + 22, 142, () -> { c.requests = !c.requests; saved(); });
        button("Tema: " + Hud.THEME_NAMES[Math.floorMod(c.theme, 3)], x + 6, y + 44, 142, () -> { c.theme = (c.theme + 1) % 3; saved(); });
        button("Baris chat: " + c.chatLines, x + 152, y + 44, 142, () -> { c.chatLines = c.chatLines >= 12 ? 4 : c.chatLines + 2; saved(); });
        button("Atur posisi HUD", x + 6, y + 66, 288, () -> minecraft.gui.setScreen(new EditHudScreen()));
        button("Tes event", x + 6, y + 88, 142, () -> {
            LiveDeck.state.chat("penonton_tes", "halo kak!");
            LiveDeck.state.accept("{\"event\":\"like\",\"data\":{\"nickname\":\"penonton_tes\",\"likeCount\":15}}");
        });
        button("Reset data LIVE", x + 152, y + 88, 142, () -> LiveDeck.state.reset());
    }

    private void toggle(String label, Config.Panel p, int x, int y) {
        button(label + ": " + (p.show ? "ON" : "OFF"), x, y, 142, () -> { p.show = !p.show; saved(); });
    }

    private void pager(int x, int y, int total) {
        int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        button("<", x + 6, y, 30, () -> { page = Math.floorMod(page - 1, pages); rebuildWidgets(); });
        button(">", x + 264, y, 30, () -> { page = (page + 1) % pages; rebuildWidgets(); });
    }

    private void volume(int delta) {
        LiveDeck.config.volume = Math.max(0, Math.min(100, LiveDeck.config.volume + delta));
        LiveDeck.music.volume = LiveDeck.config.volume;
        LiveDeck.config.save();
    }

    private void saved() {
        LiveDeck.config.save();
        rebuildWidgets();
    }

    @Override
    public void tick() {
        // request baru muncul tanpa harus buka ulang menu
        if (tab == 1 && LiveDeck.music.queue().hashCode() != shownQueue) rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        g.fill(x, y, x + 300, y + 210, Hud.back());
        g.fill(x, y, x + 300, y + 2, Hud.accent());
        g.text(font, "LiveDeck", x + 6, y + 8, Hud.accent());
        String status = LiveDeck.bridge.connected() ? "TikFinity tersambung" : "TikFinity belum tersambung";
        g.text(font, status, x + 294 - font.width(status), y + 8, Hud.text());

        String footer = "";
        if (tab == 0) {
            String now = LiveDeck.music.nowPlaying();
            footer = LiveDeck.music.library().isEmpty() ? "Taruh MP3/WAV di config/livedeck/music"
                    : (now == null ? "Volume " + LiveDeck.config.volume + "%" : now + "  |  " + LiveDeck.config.volume + "%");
        } else if (tab == 1) {
            footer = LiveDeck.music.queue().isEmpty() ? "Penonton ketik: !req judul lagu"
                    : "Klik request yang tak ada = salin link YouTube";
        }
        g.centeredText(font, font.plainSubstrByWidth(footer, 220), width / 2, y + 190, Hud.text());
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
