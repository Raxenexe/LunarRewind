package com.lapata58120.lunarrewind.video;

/** One captured JPEG frame and the System.nanoTime() at which it was taken. */
public record Frame(long nanos, byte[] jpeg) {}
