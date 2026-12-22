package com.livedeck;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Data LIVE. Hanya diakses dari thread utama game. */
public final class LiveState {
    public record Line(String user, String text) {}

    public final Deque<Line> chat = new ArrayDeque<>();
    private final Map<String, Integer> likes = new HashMap<>();
    public int viewers;
    private final BiConsumer<String, String> onRequest;

    public LiveState(BiConsumer<String, String> onRequest) {
        this.onRequest = onRequest;
    }

    /** Format pesan TikFinity: {"event": "...", "data": {...}} */
    public void accept(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            String event = string(root, "event");
            JsonElement element = root.get("data");
            if (element == null || !element.isJsonObject()) return;
            JsonObject data = element.getAsJsonObject();
            String user = string(data, "nickname");
            if (user.isEmpty()) user = string(data, "uniqueId");

            switch (event) {
                case "chat" -> chat(user, string(data, "comment"));
                case "like" -> {
                    if (!user.isEmpty()) likes.merge(user, number(data, "likeCount", 1), Integer::sum);
                }
                case "gift" -> {
                    // gift beruntun (tipe 1) hanya dicatat saat selesai
                    boolean running = number(data, "giftType", 0) == 1
                            && data.has("repeatEnd") && !truthy(data.get("repeatEnd"));
                    if (!running) add(user, "mengirim " + string(data, "giftName") + " x" + number(data, "repeatCount", 1));
                }
                case "follow" -> add(user, "mulai mengikuti");
                case "roomUser" -> viewers = number(data, "viewerCount", viewers);
                default -> { }
            }
        } catch (RuntimeException e) {
            // pesan tak dikenal diabaikan
        }
    }

    public void chat(String user, String text) {
        add(user, text);
        String lower = text.toLowerCase(java.util.Locale.ROOT).trim();
        for (String prefix : new String[] {"!req ", "!play ", "req "}) {
            if (lower.startsWith(prefix)) {
                String title = text.trim().substring(prefix.length()).trim();
                if (!title.isEmpty()) onRequest.accept(user, title);
                return;
            }
        }
    }

    public void add(String user, String text) {
        chat.addLast(new Line(user, text));
        while (chat.size() > 50) chat.removeFirst();
    }

    public List<Map.Entry<String, Integer>> topLikes(int n) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(likes.entrySet());
        list.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        return list.subList(0, Math.min(n, list.size()));
    }

    public void reset() {
        chat.clear();
        likes.clear();
        viewers = 0;
    }

    private static String string(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    private static int number(JsonObject o, String key, int fallback) {
        try {
            return o.has(key) ? o.get(key).getAsInt() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static boolean truthy(JsonElement e) {
        if (!e.isJsonPrimitive()) return false;
        String s = e.getAsString();
        return s.equals("true") || s.equals("1");
    }
}
