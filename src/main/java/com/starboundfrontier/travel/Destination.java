package com.starboundfrontier.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.Optional;

/**
 * Where a flight plan ends. Keys are stable strings (stored in saves and sent to the client).
 *
 * @param body    the celestial body (its surface dimension id)
 * @param type    surface, generic orbit, an owned Ad Astra station, or a specific Docking Clamp
 * @param station chunk of the target Ad Astra station when {@code type == STATION}
 * @param dock    position of the target Docking Clamp when {@code type == DOCK} (surface or orbit dimension)
 */
public record Destination(ResourceLocation body, Type type, Optional<ChunkPos> station, Optional<GlobalPos> dock) {

    public enum Type {
        /** Land on the surface (basic rockets: near the last landing site; crewed ships need landing gear). */
        SURFACE,
        /** Basic rockets only: arrive in orbit and use Ad Astra's station screen. */
        ORBIT,
        /** Basic rockets only: dock directly at an owned Ad Astra station. */
        STATION,
        /** Crewed spacecraft: set down on a specific Docking Clamp (planetary pad or station dock). */
        DOCK
    }

    public Destination(ResourceLocation body, Type type, Optional<ChunkPos> station) {
        this(body, type, station, Optional.empty());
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

    public static Destination dock(ResourceLocation body, GlobalPos clamp) {
        return new Destination(body, Type.DOCK, Optional.empty(), Optional.of(clamp));
    }

    /** True when the trip ends in orbit (no descent leg). A DOCK is orbital when its clamp is in an orbit dimension. */
    public boolean isOrbital() {
        return switch (type) {
            case SURFACE -> false;
            case ORBIT, STATION -> true;
            case DOCK -> dock.map(d -> !d.dimension().location().equals(body)).orElse(false);
        };
    }

    public String key() {
        String base = body + "|" + type.name();
        if (type == Type.STATION) return base + station.map(p -> "|" + p.x + "," + p.z).orElse("");
        if (type == Type.DOCK) {
            return base + dock.map(d -> "|" + d.dimension().location() + "|" + d.pos().getX() + "," + d.pos().getY() + "," + d.pos().getZ()).orElse("");
        }
        return base;
    }

    public static Optional<Destination> fromKey(String key) {
        try {
            String[] parts = key.split("\\|");
            ResourceLocation body = ResourceLocation.parse(parts[0]);
            Type type = Type.valueOf(parts[1]);
            return switch (type) {
                case STATION -> {
                    String[] xz = parts[2].split(",");
                    yield Optional.of(station(body, new ChunkPos(Integer.parseInt(xz[0]), Integer.parseInt(xz[1]))));
                }
                case DOCK -> {
                    ResourceKey<net.minecraft.world.level.Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(parts[2]));
                    String[] xyz = parts[3].split(",");
                    yield Optional.of(dock(body, GlobalPos.of(dim, new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])))));
                }
                default -> Optional.of(new Destination(body, type, Optional.empty()));
            };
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
