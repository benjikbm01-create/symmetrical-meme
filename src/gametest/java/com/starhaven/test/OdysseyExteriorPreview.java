package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.odyssey.OdysseyRenderer;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;

import java.util.function.Consumer;

/**
 * Screenshot-run only (no registration in the mod): the Odyssey's exterior model drawn by {@link OdysseyRenderer}.
 * O-sys owns the real shell entity; in this branch the renderer is shown on a plain vanilla item display entity, whose
 * renderer is replaced for the Odyssey screenshot run only, placed in Earth orbit and photographed from outside.
 */
final class OdysseyExteriorPreview {

    private static final double X = 6000.5, Y = 160, Z = 6000.5;

    private OdysseyExteriorPreview() {}

    static void install() {
        EntityRendererRegistry.register(EntityType.ITEM_DISPLAY, OdysseyRenderer::new);
    }

    private static void camera(OdysseyShots.Then then, Consumer<String> shot, Consumer<Consumer<ServerPlayer>> onServer,
                               String name, double dx, double dy, double dz, float yaw, float pitch, int state) {
        then.then(5, () -> true, () -> {
            OdysseyRenderer.STATE = e -> state;
            onServer.accept(p -> p.teleportTo(p.server.getLevel(Planets.EARTH_ORBIT_KEY), X + dx, Y + dy, Z + dz, yaw, pitch));
        });
        then.then(100, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().screen == null
            && Minecraft.getInstance().level.dimension() == Planets.EARTH_ORBIT_KEY, () -> shot.accept(name));
    }

    static void plan(OdysseyShots.Then then, Consumer<String> shot, Consumer<Consumer<ServerPlayer>> onServer) {
        then.then(5, () -> true, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.renderDistance().set(16);
            onServer.accept(p -> {
                ServerLevel orbit = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
                p.teleportTo(orbit, X + 72, Y + 32, Z + 88, 141, 16);
                Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(orbit);
                d.moveTo(X, Y, Z, 0, 0);       // yaw 0: the bow faces +z
                orbit.addFreshEntity(d);
                Starhaven.LOG.info("[odysseyshot] exterior preview entity at {} {} {}", X, Y, Z);
            });
        });
        // yaw: the direction the camera looks (0 = +z, 90 = -x, 180 = -z, -90 = +x)
        // within the client's entity tracking distance (about 120 blocks at render distance 8)
        camera(then, shot, onServer, "exterior_bow", 72, 32, 88, 141, 16, 0);
        camera(then, shot, onServer, "exterior_side", -108, 10, 4, -90, 2, 0);
        camera(then, shot, onServer, "exterior_stern", -62, 30, -86, -36, 14, 1);
        camera(then, shot, onServer, "exterior_top", 0, 110, -30, 0, 78, 0);
        then.then(5, () -> true, () -> OdysseyRenderer.STATE = e -> 0);
    }
}
