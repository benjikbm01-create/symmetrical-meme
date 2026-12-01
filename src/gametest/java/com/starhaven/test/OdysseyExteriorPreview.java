package com.starhaven.test;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/** Exterior model preview for the Odyssey screenshot run (filled in once the renderer exists). */
final class OdysseyExteriorPreview {

    private OdysseyExteriorPreview() {}

    static void install() {}

    static void plan(OdysseyShots.Then then, Consumer<String> shot, Consumer<Consumer<ServerPlayer>> onServer) {}
}
