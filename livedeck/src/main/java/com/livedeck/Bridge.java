package com.livedeck;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Sambungan WebSocket ke TikFinity, menyambung ulang otomatis. */
public final class Bridge {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "livedeck-bridge");
        t.setDaemon(true);
        return t;
    });
    private final String url;
    private final Consumer<String> onMessage;
    private volatile WebSocket socket;
    private volatile boolean connecting;

    public Bridge(String url, Consumer<String> onMessage) {
        this.url = url;
        this.onMessage = onMessage;
        timer.scheduleWithFixedDelay(this::connect, 0, 5, TimeUnit.SECONDS);
    }

    public boolean connected() {
        WebSocket s = socket;
        return s != null && !s.isInputClosed();
    }

    private void connect() {
        if (connecting || connected()) return;
        connecting = true;
        try {
            http.newWebSocketBuilder().buildAsync(URI.create(url), new Listener())
                    .whenComplete((s, error) -> {
                        socket = s;
                        connecting = false;
                    });
        } catch (RuntimeException e) {
            connecting = false;
        }
    }

    private final class Listener implements WebSocket.Listener {
        private final StringBuilder buffer = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                onMessage.accept(buffer.toString());
                buffer.setLength(0);
            }
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket ws, int status, String reason) {
            socket = null;
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            socket = null;
        }
    }
}
