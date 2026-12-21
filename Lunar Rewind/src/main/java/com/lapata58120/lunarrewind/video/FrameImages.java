package com.lapata58120.lunarrewind.video;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class FrameImages {
    private FrameImages() {}

    /** Converts ARGB pixels to a JPEG, downscaled to maxHeight, with even dimensions for H.264. */
    public static byte[] toJpeg(int[] argb, int width, int height, int maxHeight) throws IOException {
        BufferedImage source = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        source.setRGB(0, 0, width, height, argb, 0, width);

        double scale = Math.min(1.0, (double) maxHeight / height);
        int w = even((int) Math.round(width * scale));
        int h = even((int) Math.round(height * scale));

        BufferedImage result = source;
        if (w != width || h != height) {
            result = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = result.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, w, h, null);
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(result, "jpg", out)) throw new IOException("No JPEG writer available");
        return out.toByteArray();
    }

    static int even(int value) {
        return Math.max(16, value & ~1);
    }
}
