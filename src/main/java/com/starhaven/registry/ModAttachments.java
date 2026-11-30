package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.survival.PlayerData;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {

    /** Per-player survival state; synced to its own player for the HUD and the PDA; kept through death. */
    public static final AttachmentType<PlayerData> PLAYER = AttachmentRegistry.<PlayerData>builder()
        .persistent(PlayerData.CODEC)
        .initializer(() -> PlayerData.EMPTY)
        .copyOnDeath()
        .syncWith(PlayerData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
        .buildAndRegister(Starhaven.id("player"));

    private ModAttachments() {}

    public static void init() {}
}
