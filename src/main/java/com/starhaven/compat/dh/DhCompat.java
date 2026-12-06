package com.starhaven.compat.dh;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBiomeWrapper;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeGenericObjectRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiLevelLoadEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.starhaven.Starhaven;
import com.starhaven.world.Planets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.FlatLevelSource;

/**
 * Stage 7: Distant Horizons (soft dependency, loaded only when the {@code distanthorizons} mod is present; common code,
 * no client classes).
 * <p>
 * Root cause of "ocean in the distance while travelling": DH's fast <em>rough surface</em> generator (the first half of
 * its default {@code SURFACE_THEN_CHUNKS} plan) fills every column whose surface lies below the chunk generator's sea
 * level with <b>water</b>. A superflat generator without layers (Starhaven's void dimensions: the vessel interiors with
 * the transit lane, and Earth orbit) reports vanilla's flat sea level of -63 over a floor of -64, so DH laid one
 * block of water under the whole dimension: an endless blue plane far below every shuttle on a journey, stored in DH's
 * database and shown again on every later visit.
 * <ul>
 *   <li>Every void dimension gets a world generator override that returns empty (air) chunks, so DH never invents
 *       terrain or water there (players' stations in orbit are still picked up from real chunks as they load).</li>
 *   <li>DH's own clouds are never drawn in a Starhaven dimension (Stage 7A sky fixes).</li>
 *   <li>The vessel interiors dimension draws no LODs at all: it holds vessel cells and the transit lane, never distant
 *       scenery (windows show the mod's sky), so neither neighbouring cells nor water stored by an older version can
 *       appear through a window.</li>
 * </ul>
 * Any failure (an incompatible DH API) is logged and DH keeps working unchanged.
 */
public final class DhCompat {

    private DhCompat() {}

    public static void init() {
        DhApi.events.bind(DhApiLevelLoadEvent.class, new DhApiLevelLoadEvent() {
            @Override
            public void onLevelLoad(DhApiEventParam<DhApiLevelLoadEvent.EventParam> event) {
                try {
                    levelLoaded(event.value.levelWrapper);
                } catch (Throwable t) {
                    Starhaven.LOG.warn("[dh] could not set up Distant Horizons for a level: {}", t.toString());
                }
            }
        });
        DhApi.events.bind(DhApiBeforeRenderEvent.class, new DhApiBeforeRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> event) {
                if (hidesLods(event.value.clientLevelWrapper)) event.cancelEvent();
            }
        });
        DhApi.events.bind(DhApiBeforeGenericObjectRenderEvent.class, new DhApiBeforeGenericObjectRenderEvent() {
            @Override
            public void beforeRender(DhApiCancelableEventParam<DhApiBeforeGenericObjectRenderEvent.EventParam> event) {
                if (hidesLods(event.value.clientLevelWrapper) || hidesClouds(event.value.clientLevelWrapper,
                    event.value.resourceLocationNamespace, event.value.resourceLocationPath)) event.cancelEvent();
            }
        });
        Starhaven.LOG.info("[dh] Distant Horizons {} (API {}.{}) found: empty LODs in void dimensions, none in the vessel interiors",
            DhApi.getModVersion(), DhApi.getApiMajorVersion(), DhApi.getApiMinorVersion());
    }

    /** True for the dimension that never shows distant terrain: the vessel interiors (cells and the transit lane). */
    static boolean hidesLods(IDhApiLevelWrapper level) {
        if (level == null) return false;
        String name = level.getDimensionName();
        return name != null && name.equals(Planets.INTERIORS_KEY.location().toString());
    }

    /**
     * Stage 7A sky fixes: DH's own cloud layer (a generic render object) in a Starhaven dimension. Starhaven draws each
     * world's clouds in its sky and none of its worlds (or orbits, or the transit lane) has Overworld clouds.
     */
    static boolean hidesClouds(IDhApiLevelWrapper level, String namespace, String path) {
        if (level == null || path == null) return false;
        String name = level.getDimensionName();
        return name != null && name.startsWith(Starhaven.MOD_ID + ":")
            && (path.toLowerCase(java.util.Locale.ROOT).contains("cloud") || String.valueOf(namespace).toLowerCase(java.util.Locale.ROOT).contains("cloud"));
    }

    /** Void dimensions: superflat without layers (Earth orbit) and the interiors dimension itself. */
    static boolean isVoid(ServerLevel level) {
        if (level.dimension().equals(Planets.INTERIORS_KEY)) return true;
        return level.getChunkSource().getGenerator() instanceof FlatLevelSource flat && flat.settings().getLayersInfo().isEmpty();
    }

    private static void levelLoaded(IDhApiLevelWrapper wrapper) throws Exception {
        if (!(wrapper.getWrappedMcObject() instanceof ServerLevel level) || !isVoid(level)) return;
        IDhApiBlockStateWrapper air = DhApi.Delayed.wrapperFactory.getAirBlockStateWrapper();
        IDhApiBiomeWrapper biome = null;
        var biomes = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        if (!biomes.isEmpty()) {
            var key = biomes.iterator().next().unwrapKey();
            if (key.isPresent()) biome = DhApi.Delayed.wrapperFactory.getBiomeWrapper(key.get().location().toString(), wrapper);
        }
        var result = DhApi.worldGenOverrides.registerWorldGeneratorOverride(wrapper,
            new EmptyWorldGenerator(level.getMinBuildHeight(), level.getMaxBuildHeight(), air, biome));
        if (result.success) Starhaven.LOG.info("[dh] {}: void dimension, Distant Horizons generates empty LODs", level.dimension().location());
        else Starhaven.LOG.warn("[dh] {}: Distant Horizons refused the empty generator: {}", level.dimension().location(), result.message);
    }
}
