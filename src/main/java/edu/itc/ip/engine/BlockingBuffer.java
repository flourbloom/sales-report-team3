package edu.itc.ip.engine;

/**
 * Minimal blocking queue contract for producer-consumer coordination.
 */
public interface BlockingBuffer<T> {
    void put(T item) throws InterruptedException;

    T take() throws InterruptedException;
}
