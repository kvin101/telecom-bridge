package com.telecom.bridge.infrastructure.diameter;

import java.util.concurrent.atomic.AtomicInteger;

public final class HopByHopIdGenerator {

    private final long epochBase;
    private final AtomicInteger sequence;

    public HopByHopIdGenerator() {
        this.epochBase = System.nanoTime() & 0xFFFF0000L;
        this.sequence = new AtomicInteger(1);
    }

    public long nextHopByHopId() {
        int seq = sequence.getAndIncrement();
        return epochBase | (seq & 0xFFFFL);
    }

    public long nextEndToEndId() {
        return System.nanoTime() ^ Thread.currentThread().threadId();
    }
}
