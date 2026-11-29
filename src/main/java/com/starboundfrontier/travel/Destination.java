package com.starboundfrontier.travel;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.Optional;

/**
 * Where a flight plan ends.
 *
 * @param body    the celestial body (its surface dimension id)
 * @param type    surface, generic orbit, or a specific owned station in that body's orbit
 * @param station chunk of the target station (Ad Astra identifies stations by chunk) when {@code type == STATION}
 */
public record Destination(ResourceLocation body, Type type, Optional<ChunkPos> station) {

    public enum Type {
        /** Land on the surface near the player's previous landing site there (Ad Astra's behaviour). */
        SURFACE,
        /** Arrive in orbit and use Ad Astra's station screen to dock at, or construct, a station in that orbit. */
        ORBIT,
        /** Dock directly at a specific space station the player owns. */
        STATION
    }

    public static Destination surface(ResourceLocation body) {
        return new Destination(body, Type.SURFACE, Optional.empty());
    }

    public static Destination orbit(ResourceLocation body) {
        return new Destination(body, Type.ORBIT, Optional.empty());
    }

    public static Destination station(ResourceLocation body, ChunkPos pos) {
        return new Destination(body, Type.STATION, Optional.of(pos));
    }

    public boolean isOrbital() {
        return type != Type.SURFACE;
    }

    /** Stable string key used by the navigation UI and packets. */
    public String key() {
        return body + "|" + type.name() + station.map(p -> "|" + p.x + "," + p.z).orElse("");
    }

    public static Optional<Destination> fromKey(String key) {
        try {
            String[] parts = key.split("\\|");
            ResourceLocation body = ResourceLocation.parse(parts[0]);
            Type type = Type.valueOf(parts[1]);
            Optional<ChunkPos> pos = Optional.empty();
            if (type == Type.STATION) {
                String[] xz = parts[2].split(",");
                pos = Optional.of(new ChunkPos(Integer.parseInt(xz[0]), Integer.parseInt(xz[1])));
            }
            return Optional.of(new Destination(body, type, pos));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Key", key());
        return tag;
    }

    public static Optional<Destination> fromTag(CompoundTag tag) {
        return tag.contains("Key") ? fromKey(tag.getString("Key")) : Optional.empty();
    }
}
