package com.lapata58120.lunarrewind.config;

import com.lapata58120.lunarrewind.LunarRewindClient;
import net.minecraft.client.MinecraftClient;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class RewindConfig {
    public boolean autoRewind = true;
    public int rewindSeconds = 15;
    public int captureFps = 10;
    public int maxHeight = 720;

    private final Path path;

    private RewindConfig(Path path) {
        this.path = path;
    }

    public static RewindConfig load() {
        Path path = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("lunarrewind.properties");
        RewindConfig config = new RewindConfig(path);
        if (Files.exists(path)) {
            Properties p = new Properties();
            try (Reader reader = Files.newBufferedReader(path)) {
                p.load(reader);
                config.autoRewind = Boolean.parseBoolean(p.getProperty("autoRewind", "true"));
                config.rewindSeconds = clamp(parseInt(p.getProperty("rewindSeconds"), 15), 3, 60);
                config.captureFps = clamp(parseInt(p.getProperty("captureFps"), 10), 1, 20);
                config.maxHeight = clamp(parseInt(p.getProperty("maxHeight"), 720), 240, 2160);
            } catch (IOException e) {
                LunarRewindClient.LOGGER.warn("Could not read LunarRewind config", e);
            }
        }
        config.save(); // creates the file on first run so it can be edited
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(path.getParent());
            Properties p = new Properties();
            p.setProperty("autoRewind", Boolean.toString(autoRewind));
            p.setProperty("rewindSeconds", Integer.toString(rewindSeconds));
            p.setProperty("captureFps", Integer.toString(captureFps));
            p.setProperty("maxHeight", Integer.toString(maxHeight));
            try (Writer writer = Files.newBufferedWriter(path)) {
                p.store(writer, "LunarRewind settings");
            }
        } catch (IOException e) {
            LunarRewindClient.LOGGER.error("Could not save LunarRewind config", e);
        }
    }

    private static int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); }
        catch (Exception ignored) { return fallback; }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
