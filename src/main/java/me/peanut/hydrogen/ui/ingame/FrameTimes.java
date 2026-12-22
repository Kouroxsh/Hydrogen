package me.peanut.hydrogen.ui.ingame;

import java.util.Arrays;

public final class FrameTimes {

    private final long[] samples;
    private final long[] sortedSamples;
    private int size;
    private int position;
    private long total;

    public FrameTimes(int capacity) {
        samples = new long[capacity];
        sortedSamples = new long[capacity];
    }

    public void add(long nanos) {
        if (nanos <= 0) {
            return;
        }
        total += nanos - (size == samples.length ? samples[position] : 0);
        samples[position] = nanos;
        position = (position + 1) % samples.length;
        size = Math.min(size + 1, samples.length);
    }

    public int size() {
        return size;
    }

    public double averageFps() {
        return size == 0 ? 0 : size * 1_000_000_000.0 / total;
    }

    public double averageMs() {
        return size == 0 ? 0 : total / (size * 1_000_000.0);
    }

    public double p95Ms() {
        if (size == 0) {
            return 0;
        }
        System.arraycopy(samples, 0, sortedSamples, 0, size);
        Arrays.sort(sortedSamples, 0, size);
        return sortedSamples[(int) Math.ceil(size * 0.95) - 1] / 1_000_000.0;
    }

    public void clear() {
        size = 0;
        position = 0;
        total = 0;
    }
}
