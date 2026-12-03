package com.nangorblast.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Bus event generik thread-safe untuk menerapkan Observer Pattern.
 * PIC: Kyan Saktya Diraya (18224105)
 *
 * @param <E> subtipe dari {@link GameEvent}
 */
public class EventBus<E extends GameEvent> {

    private final List<Consumer<E>> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(Consumer<E> listener) {
        Objects.requireNonNull(listener, "Listener tidak boleh null");
        listeners.add(listener);
    }

    public void unsubscribe(Consumer<E> listener) {
        listeners.remove(listener);
    }

    public void publish(E event) {
        if (event == null) {
            return;
        }
        for (Consumer<E> listener : listeners) {
            listener.accept(event);
        }
    }

    public void clear() {
        listeners.clear();
    }

    public int listenerCount() {
        return listeners.size();
    }
}
