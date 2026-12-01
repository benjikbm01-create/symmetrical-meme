package com.starhaven.client.audio;

import com.starhaven.Starhaven;

/**
 * Debug trace of Starhaven's client audio decisions (what starts, stops, crossfades and why), switched on with
 * {@code -Dstarhaven.audiolog=true}. Lets the managers be checked where no sound can be heard (no audio device,
 * automated client runs). Off by default and free when off.
 */
public final class AudioLog {

    public static boolean ON = Boolean.getBoolean("starhaven.audiolog");

    private AudioLog() {}

    public static void log(String format, Object... args) {
        if (ON) Starhaven.LOG.info("[audio] " + format, args);
    }
}
