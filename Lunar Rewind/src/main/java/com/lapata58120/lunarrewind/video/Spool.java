package com.lapata58120.lunarrewind.video;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Temporary on-disk frame store, so long manual recordings do not fill up memory. */
public final class Spool {
    private final Path file;
    private final DataOutputStream out;
    private int count;

    public Spool() throws IOException {
        file = Files.createTempFile("lunarrewind-", ".frames");
        out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file)));
    }

    public void add(Frame frame) throws IOException {
        out.writeLong(frame.nanos());
        out.writeInt(frame.jpeg().length);
        out.write(frame.jpeg());
        count++;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    /** Encodes everything to an MP4 and deletes the temporary file. */
    public void export(Path output, int fps) throws IOException {
        out.close();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)));
             Mp4Writer writer = new Mp4Writer(output, fps)) {
            for (int i = 0; i < count; i++) {
                long nanos = in.readLong();
                byte[] jpeg = in.readNBytes(in.readInt());
                writer.add(new Frame(nanos, jpeg));
            }
        }
        Files.deleteIfExists(file);
    }

    public void discard() throws IOException {
        out.close();
        Files.deleteIfExists(file);
    }
}
