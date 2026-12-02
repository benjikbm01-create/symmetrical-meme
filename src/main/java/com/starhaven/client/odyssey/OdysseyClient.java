package com.starhaven.client.odyssey;

import com.starhaven.odyssey.OdysseyEntities;
import com.starhaven.odyssey.OdysseyEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client side of the Odyssey (workstream O-sys): the shell's renderer and its synced-state hook. */
public final class OdysseyClient {

    private OdysseyClient() {}

    public static void init() {
        OdysseyRenderer.STATE = e -> e instanceof OdysseyEntity o ? o.stateInt() : 0;
        // room acoustics: only inside an Odyssey cell (a Wayfarer cell has no rooms)
        com.starhaven.client.audio.AudioHooks.ODYSSEY_ROOM = p -> {
            // read the synced vessel class directly (aboardOdyssey() falls back to this hook: no recursion)
            var v = com.starhaven.client.ClientState.vessel;
            if (v == null || !"odyssey".equals(v.getString("class"))) return null;
            var l = com.starhaven.client.audio.AudioHooks.local(p);
            return com.starhaven.odyssey.OdysseyLayout.roomAt(l.getX(), l.getY(), l.getZ())
                .map(com.starhaven.odyssey.OdysseyLayout.Room::id).orElse(null);
        };
        EntityRendererRegistry.register(OdysseyEntities.ODYSSEY, OdysseyRenderer::new);
    }
}
