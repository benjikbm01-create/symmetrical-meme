package com.starhaven.mars;

/** The dust storm intensity as the client last heard it (0 on the server and away from Mars). */
public final class ClientWeatherView {

    private static volatile float intensity;
    private static volatile int phase;

    private ClientWeatherView() {}

    public static float intensity() {
        return intensity;
    }

    public static int phase() {
        return phase;
    }

    public static void set(int phase, float intensity) {
        ClientWeatherView.phase = phase;
        ClientWeatherView.intensity = intensity;
    }
}
