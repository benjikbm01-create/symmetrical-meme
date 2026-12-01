package com.starhaven.client.odyssey;

import com.starhaven.odyssey.OdysseyEntities;
import com.starhaven.odyssey.OdysseyEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client side of the Odyssey (workstream O-sys): the shell's renderer and its synced-state hook. */
public final class OdysseyClient {

    private OdysseyClient() {}

    public static void init() {
        OdysseyRenderer.STATE = e -> e instanceof OdysseyEntity o ? o.stateInt() : 0;
        EntityRendererRegistry.register(OdysseyEntities.ODYSSEY, OdysseyRenderer::new);
    }
}
