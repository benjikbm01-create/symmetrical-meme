package com.starhaven.creature;

import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Registers one entity type per {@link Species} (id = the species id), with its default attributes and its spawn
 * placement (in water, on the ground, or anywhere for fliers) plus the species' predicate, and maps species ↔ types.
 * The types themselves are fields of {@link com.starhaven.registry.ModEntities}.
 */
public final class Creatures {

    private static final Map<Species, EntityType<? extends Mob>> TYPES = new LinkedHashMap<>();

    private Creatures() {}

    /** A swimmer (Europa, Neridia's seas). */
    public static EntityType<AquaticCreature> register(Species sp) {
        return register(sp, SpawnPlacementTypes.IN_WATER, (t, level) -> new AquaticCreature(t, level, sp));
    }

    /** A walker (Viridia's herds and crawlers, Neridia's shore crabs, Vulkar's lava-field animals). */
    public static EntityType<LandCreature> registerLand(Species sp) {
        if (sp.medium() != Species.Medium.LAND) throw new IllegalArgumentException(sp.id() + " is not a land species");
        return register(sp, SpawnPlacementTypes.ON_GROUND, (t, level) -> new LandCreature(t, level, sp));
    }

    /** A flier or floater (Viridia's gliders and moths, Aetheris' sky animals). */
    public static EntityType<FlyingCreature> registerFlying(Species sp) {
        if (sp.medium() != Species.Medium.AIR) throw new IllegalArgumentException(sp.id() + " is not an air species");
        return register(sp, SpawnPlacementTypes.NO_RESTRICTIONS, (t, level) -> new FlyingCreature(t, level, sp));
    }

    private static <T extends Mob> EntityType<T> register(Species sp, SpawnPlacementType placement, EntityType.EntityFactory<T> factory) {
        EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id(sp.id()),
            FabricEntityType.Builder.createMob(factory, sp.category(),
                    mob -> mob.spawnRestriction(placement, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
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

    public static EntityType<? extends Mob> type(Species sp) {
        EntityType<? extends Mob> t = TYPES.get(sp);
        if (t == null) throw new IllegalStateException("species not registered: " + sp.id());
        return t;
    }

    public static Optional<Species> species(EntityType<?> type) {
        return TYPES.entrySet().stream().filter(e -> e.getValue() == type).map(Map.Entry::getKey).findFirst();
    }

    /** Every registered species, in registration order. */
    public static List<Species> all() {
        return Collections.unmodifiableList(new ArrayList<>(TYPES.keySet()));
    }
}
