package com.starhaven.capstone;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.LinkedHashSet;
import java.util.Set;

/** Shared helpers for the Stage 5 capstone projects. */
public final class Capstones {

    private Capstones() {}

    /** Players in this level within {@code range} blocks (box) of {@code pos}: the level's own player list. */
    public static java.util.List<ServerPlayer> near(ServerLevel level, BlockPos pos, int range) {
        AABB box = new AABB(pos).inflate(range);
        return level.players().stream().filter(p -> !p.isSpectator() && box.contains(p.position())).toList();
    }

    /** Players near a finished project, plus their online crewmates (the crew shares the achievement). */
    public static Set<ServerPlayer> witnesses(ServerLevel level, BlockPos pos, int range) {
        Set<ServerPlayer> out = new LinkedHashSet<>();
        for (ServerPlayer p : near(level, pos, range)) {
            out.add(p);
            var crew = com.starhaven.crew.Crews.get(level.getServer()).crewOf(p.getUUID());
            if (crew != null) out.addAll(com.starhaven.crew.Crews.online(level.getServer(), crew));
        }
        return out;
    }
}
