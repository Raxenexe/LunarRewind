package com.lapata58120.lunarrewind.recording;

import com.lapata58120.lunarrewind.LunarRewindClient;
import com.lapata58120.lunarrewind.config.RewindConfig;
import com.lapata58120.lunarrewind.video.Frame;
import com.lapata58120.lunarrewind.video.FrameImages;
import com.lapata58120.lunarrewind.video.Mp4Writer;
import com.lapata58120.lunarrewind.video.Spool;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The render thread only reads back the framebuffer. Compression runs on the "frames" thread
 * (which alone owns the rolling buffer and the manual spool) and MP4 encoding on "export".
 */
public final class RecordingManager {
    private static final int MAX_PENDING = 3;

    private final RewindConfig config;
    private final ExecutorService frameThread = worker("LunarRewind-Frames");
    private final ExecutorService exportThread = worker("LunarRewind-Export");
    private final ArrayDeque<Frame> rolling = new ArrayDeque<>();
    private final AtomicInteger pending = new AtomicInteger();

    private Spool spool;              // frame thread only
    private boolean manualRecording;  // client thread only
    private long nextCaptureNanos;

    public RecordingManager(RewindConfig config) {
        this.config = config;
    }

    private static ExecutorService worker(String name) {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY + 1);
            return t;
        });
    }

    /** Called at the end of every rendered game frame. */
    public void onFrameRendered(MinecraftClient client) {
        if (client.world == null || client.getFramebuffer() == null) return;
        if (!config.autoRewind && !manualRecording) return;

        long now = System.nanoTime();
        if (now < nextCaptureNanos || pending.get() >= MAX_PENDING) return;
        long interval = 1_000_000_000L / config.captureFps;
        // Keep a steady cadence, but never try to catch up after a stall.
        nextCaptureNanos = Math.max(nextCaptureNanos + interval, now + interval / 2);

        boolean auto = config.autoRewind;
        boolean manual = manualRecording;
        pending.incrementAndGet();
        try {
            ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), image -> process(image, now, auto, manual));
        } catch (Exception e) {
            pending.decrementAndGet();
            LunarRewindClient.LOGGER.error("Frame capture failed", e);
        }
    }

    private void process(NativeImage image, long nanos, boolean auto, boolean manual) {
        int width;
        int height;
        int[] pixels;
        try (image) {
            width = image.getWidth();
            height = image.getHeight();
            pixels = image.copyPixelsArgb();
        } catch (Exception e) {
            pending.decrementAndGet();
            LunarRewindClient.LOGGER.error("Could not read captured frame", e);
            return;
        }
        if (frameThread.isShutdown()) return;

        frameThread.execute(() -> {
            try {
                Frame frame = new Frame(nanos, FrameImages.toJpeg(pixels, width, height, config.maxHeight));
                if (auto) {
                    rolling.addLast(frame);
                    long oldest = nanos - config.rewindSeconds * 1_000_000_000L;
                    while (rolling.peekFirst().nanos() < oldest) rolling.removeFirst();
                }
                if (manual && spool != null) spool.add(frame);
            } catch (Exception e) {
                LunarRewindClient.LOGGER.error("Could not store captured frame", e);
            } finally {
                pending.decrementAndGet();
            }
        });
    }

    public void startManualRecording() {
        manualRecording = true;
        frameThread.execute(() -> {
            try {
                spool = new Spool();
            } catch (IOException e) {
                LunarRewindClient.LOGGER.error("Could not start recording", e);
                LunarRewindClient.notifyPlayer("§cCould not start recording, see the log.");
            }
        });
    }

    public void stopManualRecording() {
        manualRecording = false;
        int fps = config.captureFps;
        frameThread.execute(() -> {
            Spool finished = spool;
            spool = null;
            if (finished == null) return;
            if (finished.isEmpty()) {
                try { finished.discard(); } catch (IOException ignored) { }
                LunarRewindClient.notifyPlayer("§eNothing was recorded.");
                return;
            }
            export("recording", output -> finished.export(output, fps));
        });
    }

    public boolean isManualRecording() {
        return manualRecording;
    }

    public void saveReplay() {
        int fps = config.captureFps;
        frameThread.execute(() -> {
            if (rolling.isEmpty()) {
                LunarRewindClient.notifyPlayer("§eNothing to save yet. Is automatic rewind enabled?");
                return;
            }
            List<Frame> snapshot = new ArrayList<>(rolling);
            export("rewind", output -> {
                try (Mp4Writer writer = new Mp4Writer(output, fps)) {
                    for (Frame frame : snapshot) writer.add(frame);
                }
            });
        });
    }

    public void clearRewindBuffer() {
        frameThread.execute(rolling::clear);
    }

    private interface Export {
        void writeTo(Path output) throws IOException;
    }

    private void export(String prefix, Export export) {
        LunarRewindClient.notifyPlayer("§7Encoding video...");
        exportThread.execute(() -> {
            try {
                Path dir = MinecraftClient.getInstance().runDirectory.toPath().resolve("LunarRewind");
                Files.createDirectories(dir);
                String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
                Path output = dir.resolve(prefix + "_" + stamp + ".mp4");
                export.writeTo(output);
                LunarRewindClient.LOGGER.info("Saved video to {}", output.toAbsolutePath());
                LunarRewindClient.notifyPlayer("§aSaved LunarRewind/" + output.getFileName());
            } catch (Exception e) {
                LunarRewindClient.LOGGER.error("MP4 export failed", e);
                LunarRewindClient.notifyPlayer("§cExport failed, see the log.");
            }
        });
    }

    /** Finishes any recording and waits for exports, so closing the game does not corrupt videos. */
    public void shutdown() {
        if (manualRecording) stopManualRecording();
        try {
            frameThread.shutdown();
            frameThread.awaitTermination(10, TimeUnit.SECONDS);
            exportThread.shutdown();
            exportThread.awaitTermination(10, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
