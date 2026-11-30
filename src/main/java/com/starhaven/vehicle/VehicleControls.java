package com.starhaven.vehicle;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Bridge from the client's movement keys to the vehicle code (which also runs on the server, where nobody steers).
 * The client installs the real input source at start-up; the server keeps the no-input default.
 */
public final class VehicleControls {

    /** forward/back (-1..1), strafe/steer (-1..1, + = left), jump held, sneak held. */
    public record Input(float forward, float strafe, boolean jump, boolean sneak) {
        public static final Input NONE = new Input(0, 0, false, false);
    }

    private static Supplier<Input> source = () -> Input.NONE;
    private static Consumer<VehicleEntity> booster = v -> {};

    private VehicleControls() {}

    public static void install(Supplier<Input> input, Consumer<VehicleEntity> boost) {
        source = input;
        booster = boost;
    }

    public static Input input() {
        return source.get();
    }

    /** Client: tells the server the jump jets fire this tick (it draws the power). */
    static void boost(VehicleEntity vehicle) {
        booster.accept(vehicle);
    }
}
