package com.starhaven.oxygen;

/**
 * A block on an oxygen network. Oxygen is conserved: every transfer is a {@link #o2Take} from one node matched by an
 * {@link #o2Put} into another (or into a breathing reservoir: a habitat, suit, ship or vehicle).
 */
public interface OxygenNode {

    /** O₂ units held that the network may draw. */
    int o2Stored();

    /** Most O₂ units this node can hold (0 for pass-through consumers such as distributors). */
    int o2Capacity();

    /** Removes up to {@code amount}; returns what was removed. */
    int o2Take(int amount);

    /** Adds up to {@code amount}; returns what was accepted. */
    int o2Put(int amount);

    /** Producers (generators) hand their output to storage first and are drawn from before storage. */
    default boolean o2Producer() {
        return false;
    }
}
