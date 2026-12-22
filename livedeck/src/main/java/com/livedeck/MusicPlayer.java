package com.livedeck;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Pemutar MP3/WAV dari folder musik, dengan antrian. */
public final class MusicPlayer {
    public record Request(String user, String title, Path file) {}

    private final Path folder;
    private final List<Request> queue = new ArrayList<>();
    private volatile List<Path> library = List.of();
    private volatile Thread thread;
    private volatile boolean paused;
    private volatile Path current;
    public volatile int volume = 60;

    public MusicPlayer(Path folder) {
        this.folder = folder;
        rescan();
    }

    public Path folder() { return folder; }
    public List<Path> library() { return library; }
    public boolean paused() { return paused; }

    public synchronized List<Request> queue() { return List.copyOf(queue); }

    public String nowPlaying() {
        Path p = current;
        return p == null ? null : name(p);
    }

    public static String name(Path p) {
        String n = p.getFileName().toString();
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    public void rescan() {
        try {
            Files.createDirectories(folder);
            try (Stream<Path> files = Files.list(folder)) {
                library = files.filter(p -> {
                    String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    return n.endsWith(".mp3") || n.endsWith(".wav");
                }).sorted().toList();
            }
        } catch (IOException e) {
            System.err.println("[LiveDeck] folder musik tidak terbaca: " + e);
        }
    }

    /** Cocok jika semua kata request ada di nama file. */
    public Path find(String title) {
        String[] words = title.toLowerCase(Locale.ROOT).split("\\s+");
        for (Path p : library) {
            String n = name(p).toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String w : words) all &= n.contains(w);
            if (all) return p;
        }
        return null;
    }

    public synchronized void request(String user, String title) {
        if (queue.size() >= 30) return;
        for (Request r : queue) if (r.user().equals(user) && r.title().equalsIgnoreCase(title)) return;
        queue.add(new Request(user, title, find(title)));
        if (current == null) next();
    }

    public synchronized void remove(Request r) { queue.remove(r); }

    /** Putar request berikutnya yang filenya ada. */
    public synchronized void next() {
        for (Request r : queue) {
            if (r.file() != null) {
                queue.remove(r);
                play(r.file());
                return;
            }
        }
        stop();
    }

    public synchronized void play(Path file) {
        stop();
        current = file;
        Thread t = new Thread(() -> run(file), "livedeck-music");
        t.setDaemon(true);
        thread = t;
        t.start();
    }

    public void togglePause() { paused = !paused; }

    public synchronized void stop() {
        Thread t = thread;
        thread = null;
        current = null;
        paused = false;
        if (t != null) t.interrupt();
    }

    private void run(Path file) {
        try {
            if (file.toString().toLowerCase(Locale.ROOT).endsWith(".mp3")) playMp3(file);
            else playWav(file);
        } catch (Exception e) {
            System.err.println("[LiveDeck] gagal memutar " + file + ": " + e);
        }
        synchronized (this) {
            if (thread == Thread.currentThread()) {
                thread = null;
                current = null;
                next();
            }
        }
    }

    private boolean alive() { return thread == Thread.currentThread(); }

    private void waitWhilePaused() {
        while (paused && alive()) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void playMp3(Path file) throws Exception {
        SourceDataLine line = null;
        try (var in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream stream = new Bitstream(in);
            Decoder decoder = new Decoder();
            Header header;
            while (alive() && (header = stream.readFrame()) != null) {
                waitWhilePaused();
                SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, stream);
                if (line == null) line = open(new AudioFormat(out.getSampleFrequency(), 16, out.getChannelCount(), true, false));
                short[] samples = out.getBuffer();
                byte[] bytes = new byte[out.getBufferLength() * 2];
                for (int i = 0; i < out.getBufferLength(); i++) {
                    bytes[i * 2] = (byte) samples[i];
                    bytes[i * 2 + 1] = (byte) (samples[i] >> 8);
                }
                write(line, bytes, bytes.length);
                stream.closeFrame();
            }
            if (line != null && alive()) line.drain();
        } finally {
            if (line != null) line.close();
        }
    }

    private void playWav(Path file) throws Exception {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat f = source.getFormat();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
            try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm, source);
                 SourceDataLine line = open(pcm)) {
                byte[] bytes = new byte[pcm.getFrameSize() * 1024];
                int n;
                while (alive() && (n = in.read(bytes)) > 0) {
                    waitWhilePaused();
                    write(line, bytes, n);
                }
                if (alive()) line.drain();
            }
        }
    }

    private static SourceDataLine open(AudioFormat format) throws Exception {
        SourceDataLine line = AudioSystem.getSourceDataLine(format);
        line.open(format);
        line.start();
        return line;
    }

    /** 16-bit little endian, volume diterapkan langsung ke sampel. */
    private void write(SourceDataLine line, byte[] b, int n) {
        float gain = volume / 100f;
        for (int i = 0; i + 1 < n; i += 2) {
            short s = (short) ((b[i] & 0xff) | (b[i + 1] << 8));
            int v = (int) (s * gain);
            b[i] = (byte) v;
            b[i + 1] = (byte) (v >> 8);
        }
        line.write(b, 0, n);
    }
}
