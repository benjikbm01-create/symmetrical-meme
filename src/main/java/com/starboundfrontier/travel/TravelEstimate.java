package com.starboundfrontier.travel;

/**
 * Result of a travel calculation. Delta-v values are in km/s; fuel is in millibuckets.
 */
public record TravelEstimate(double ascent, double transfer, double descent, double docking,
                             boolean interstellar, long fuel) {

    public double totalDeltaV() {
        return ascent + transfer + descent + docking;
    }
}
