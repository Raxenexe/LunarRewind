package com.lapata58120.lunarrewind.video;

import org.jcodec.api.SequenceEncoder;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.io.SeekableByteChannel;
import org.jcodec.common.model.Rational;
import org.jcodec.javase.scale.AWTUtil;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Writes timestamped frames to a constant-frame-rate MP4. If the game captured slower than
 * the target rate, frames are repeated so playback speed still matches real time.
 */
public final class Mp4Writer implements AutoCloseable {
    private final SeekableByteChannel channel;
    private final SequenceEncoder encoder;
    private final int fps;
    private final long interval;

    private BufferedImage current;
    private long nextSlot;
    private int width;
    private int height;

    public Mp4Writer(Path output, int fps) throws IOException {
        this.fps = fps;
        this.interval = 1_000_000_000L / fps;
        this.channel = NIOUtils.writableChannel(output.toFile());
        this.encoder = SequenceEncoder.createWithFps(channel, Rational.R(fps, 1));
    }

    public void add(Frame frame) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(frame.jpeg()));
        if (image == null) return;

        if (current == null) {
            width = image.getWidth();
            height = image.getHeight();
            nextSlot = frame.nanos();
        } else {
            // Repeat the previous picture across a gap, for one second at most
            // (longer gaps are pauses, such as sitting on the title screen).
            int repeats = 0;
            while (nextSlot + interval / 2 < frame.nanos() && repeats++ < fps) {
                write(current);
            }
            if (repeats > fps) nextSlot = frame.nanos();
        }
        current = fit(image);
        write(current);
    }

    private void write(BufferedImage image) throws IOException {
        encoder.encodeNativeFrame(AWTUtil.fromBufferedImageRGB(image));
        nextSlot += interval;
    }

    /** A video has one size, so letterbox frames taken after the window was resized. */
    private BufferedImage fit(BufferedImage image) {
        if (image.getWidth() == width && image.getHeight() == height) return image;
        double scale = Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
        int w = (int) (image.getWidth() * scale);
        int h = (int) (image.getHeight() * scale);
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.drawImage(image, (width - w) / 2, (height - h) / 2, w, h, null);
        g.dispose();
        return result;
    }

    @Override
    public void close() throws IOException {
        try {
            if (current != null) encoder.finish();
        } finally {
            channel.close();
        }
    }
}
