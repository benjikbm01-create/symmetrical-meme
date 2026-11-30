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

    /** The abandoned site the telescope pointed you to (shown in the PDA and on the HUD compass). */
    public static final AttachmentType<net.minecraft.core.BlockPos> WAYPOINT = AttachmentRegistry.<net.minecraft.core.BlockPos>builder()
        .persistent(net.minecraft.core.BlockPos.CODEC)
        .copyOnDeath()
        .syncWith(net.minecraft.core.BlockPos.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
        .buildAndRegister(Starhaven.id("waypoint"));

    public static void rememberSite(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        player.setAttached(WAYPOINT, pos);
    }

    private ModAttachments() {}

    public static void init() {}
}
