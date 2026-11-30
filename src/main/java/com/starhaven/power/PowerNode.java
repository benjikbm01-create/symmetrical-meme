package com.starhaven.power;

/** A block entity on a power grid: generators produce, batteries store, machines draw. */
public interface PowerNode {

    /** Energy generated this tick (generators only). */
    default long generate() {
        return 0;
    }

    /** Batteries: stored energy and capacity. Others return 0. */
    default long stored() {
        return 0;
    }

    default long capacity() {
        return 0;
    }

    /** Batteries: add up to {@code amount}, return what was accepted. */
    default long charge(long amount) {
        return 0;
    }

    /** Batteries: remove up to {@code amount}, return what was removed. */
    default long discharge(long amount) {
        return 0;
    }
}
