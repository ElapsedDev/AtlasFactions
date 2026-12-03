package com.massivecraft.factions.persist.store;


public interface Store<T> {

    T load();

    /**
     * Saves the supplied state. The JSON backend currently completes every save before returning;
     * managed asynchronous dispatch is owned by the platform lifecycle phase.
     */
    void save(T data, boolean sync);

    String name();

}
