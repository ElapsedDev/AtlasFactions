package com.massivecraft.factions.lifecycle;


import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LifecycleResources {

    private final Logger logger;
    private final Deque<Resource> resources;

    private State state;

    public LifecycleResources(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.resources = new ArrayDeque<>();
        this.state = State.NEW;
    }

    public synchronized void beginStartup() {
        requireState(State.NEW, "begin startup");
        state = State.STARTING;
    }

    public synchronized void register(String name, Runnable closeAction) {
        if (state != State.STARTING && state != State.RUNNING) {
            throw new IllegalStateException("Cannot register lifecycle resource while " + state);
        }

        resources.push(new Resource(name, closeAction));
    }

    public synchronized void markRunning() {
        requireState(State.STARTING, "mark lifecycle running");
        state = State.RUNNING;
    }

    public void failStartup(Throwable failure) {
        Objects.requireNonNull(failure, "failure");

        synchronized (this) {
            if (state != State.STARTING) return;
            state = State.FAILED;
        }

        logger.log(Level.SEVERE, "AtlasFactions startup failed. Rolling back initialized resources.", failure);
        closeResources();
    }

    public void shutdown() {
        boolean failed;

        synchronized (this) {
            if (state == State.NEW || state == State.STOPPED) {
                state = State.STOPPED;
                return;
            }

            failed = state == State.FAILED;
            if (!failed) state = State.STOPPING;
        }

        closeResources();

        synchronized (this) {
            if (!failed) state = State.STOPPED;
        }
    }

    public synchronized State getState() {
        return state;
    }

    public synchronized int getResourceCount() {
        return resources.size();
    }

    private void closeResources() {
        List<Resource> closing = new ArrayList<>();

        synchronized (this) {
            while (!resources.isEmpty()) {
                closing.add(resources.pop());
            }
        }

        for (Resource resource : closing) {
            try {
                resource.closeAction.run();
            } catch (Throwable failure) {
                logger.log(Level.SEVERE, "Failed to close lifecycle resource " + resource.name + ".", failure);
            }
        }
    }

    private void requireState(State expected, String operation) {
        if (state == expected) return;

        throw new IllegalStateException(
                "Cannot " + operation + " while lifecycle is " + state + "; expected " + expected
        );
    }

    public enum State {
        NEW,
        STARTING,
        RUNNING,
        STOPPING,
        STOPPED,
        FAILED
    }

    private static final class Resource {

        private final String name;
        private final Runnable closeAction;

        private Resource(String name, Runnable closeAction) {
            this.name = Objects.requireNonNull(name, "name");
            this.closeAction = Objects.requireNonNull(closeAction, "closeAction");
        }
    }
}
