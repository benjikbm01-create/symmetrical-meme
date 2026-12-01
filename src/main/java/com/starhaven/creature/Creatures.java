package com.starhaven.creature;

import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registers one entity type per {@link Species} (id = the species id), with its default attributes and its spawn
 * placement predicate, and maps species ↔ types. The types themselves are fields of
 * {@link com.starhaven.registry.ModEntities}.
 */
public final class Creatures {

    private static final Map<Species, EntityType<AquaticCreature>> TYPES = new HashMap<>();

    private Creatures() {}

    public static EntityType<AquaticCreature> register(Species sp) {
        EntityType<AquaticCreature> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id(sp.id()),
            FabricEntityType.Builder.<AquaticCreature>createMob((t, level) -> new AquaticCreature(t, level, sp), sp.category(),
                    mob -> mob.spawnRestriction(SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (t, level, reason, pos, random) -> CreatureSpawning.canSpawn(sp, level, reason, pos, random))
                        .defaultAttributes(sp::attributes))
                .sized(sp.width(), sp.height())
                .eyeHeight(sp.height() * 0.6f)
                .clientTrackingRange(sp.width() > 2 ? 10 : 6)
                .updateInterval(2)
                .build(sp.id()));
        TYPES.put(sp, type);
        return type;
    }

    public static EntityType<AquaticCreature> type(Species sp) {
        EntityType<AquaticCreature> t = TYPES.get(sp);
        if (t == null) throw new IllegalStateException("species not registered: " + sp.id());
        return t;
    }

    public static Optional<Species> species(EntityType<?> type) {
        return TYPES.entrySet().stream().filter(e -> e.getValue() == type).map(Map.Entry::getKey).findFirst();
    }
}
