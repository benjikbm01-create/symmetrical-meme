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

    /** Players near a finished project, plus their online crewmates (the crew shares the achievement). */
    public static Set<ServerPlayer> witnesses(ServerLevel level, BlockPos pos, int range) {
        Set<ServerPlayer> out = new LinkedHashSet<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(range))) {
            out.add(p);
            var crew = com.starhaven.crew.Crews.get(level.getServer()).crewOf(p.getUUID());
            if (crew != null) out.addAll(com.starhaven.crew.Crews.online(level.getServer(), crew));
        }
        return out;
    }
}
