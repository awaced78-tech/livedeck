package com.livedeck;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    public static final class Panel {
        public boolean show = true;
        public int x, y;

        Panel() {}

        Panel(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    public Panel chat = new Panel(6, 60);
    public Panel likes = new Panel(6, 6);
    public Panel music = new Panel(220, 6);
    public int theme = 0;
    public int volume = 60;
    public int chatLines = 8;
    public boolean requests = true;
    public String socketUrl = "ws://localhost:21213/";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private transient Path file;

    public static Config load(Path file) {
        Config config = null;
        try {
            if (Files.exists(file)) config = GSON.fromJson(Files.readString(file), Config.class);
        } catch (Exception e) {
            System.err.println("[LiveDeck] config rusak, pakai default: " + e);
        }
        if (config == null) config = new Config();
        config.file = file;
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[LiveDeck] gagal simpan config: " + e);
        }
    }
}
