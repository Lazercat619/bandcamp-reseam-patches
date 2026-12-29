package com.bandcamp.android.util;

public class Promise<T> {
    /** Runs on success, at once if already there. */
    public Promise<T> g(i<T> callback) { throw new UnsupportedOperationException(); }

    /** Runs on failure, at once if already failed. */
    public Promise<T> h(j callback) { throw new UnsupportedOperationException(); }

    /** Succeeds. */
    public Promise<T> m(T value) { throw new UnsupportedOperationException(); }

    /** Fails. */
    public Promise<T> l(String message, Throwable failure) { throw new UnsupportedOperationException(); }

    public interface i<T> {
        void a(T value);
    }

    public interface j {
        void b(String message, Throwable failure);
    }
}
