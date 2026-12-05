package com.starhaven.construction;

import com.starhaven.construction.RoomPurposes.Purpose;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Dock;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 7H — what a base or station does better than a ship (§71, §73). Each is a small, visible gain from a room
 * with a purpose ({@link RoomPurposes}); nothing here is ever needed to play, and none of it runs while nobody is near
 * (machines tick only when loaded):
 * <ul>
 *   <li><b>Research room</b>: a Research Station works 1.5× as fast; in orbit (microgravity, no air in the way of the
 *       instruments) twice as fast.</li>
 *   <li><b>Workshop</b>: an Auto-Fabricator finishes a job in {@value #WORKSHOP_CRAFT_TICKS} ticks instead of 160.</li>
 *   <li><b>Repair bay</b>: a workshop within {@value #REPAIR_RANGE} blocks of a Docking Port mends the hull of the craft
 *       docked there, {@value #REPAIR_STEP}% every five seconds for {@value #REPAIR_ENERGY} E from the port's grid —
 *       the slow, free-of-parts alternative to a Shipyard overhaul. It only restores flight wear; nothing ever wears
 *       out because of it.</li>
 *   <li><b>Greenhouse</b>: crops on Hydroponic Trays get one more growth chance.</li>
 *   <li><b>Living quarters</b>: resting on a bunk heals you fully and gives a short Regeneration.</li>
 * </ul>
 */
public final class StationServices {

    public static final int WORKSHOP_CRAFT_TICKS = 120;
    public static final int REPAIR_RANGE = 12, REPAIR_STEP = 1, REPAIR_ENERGY = 2_500, REPAIR_PERIOD = 100;

    private StationServices() {}

    /** Extra research progress this tick for a Research Station at {@code pos} (0 or 1). */
    public static int researchBonus(ServerLevel level, BlockPos pos) {
        if (!RoomPurposes.has(level, pos, Purpose.RESEARCH)) return 0;
        if (Planets.isOrbit(level)) return 1;
        return level.getGameTime() % 2 == 0 ? 1 : 0;
    }

    /** Extra Auto-Fabricator progress this tick (160 ticks become {@value #WORKSHOP_CRAFT_TICKS} in a workshop). */
    public static int fabricatorBonus(ServerLevel level, BlockPos pos) {
        if (!RoomPurposes.has(level, pos, Purpose.WORKSHOP)) return 0;
        return level.getGameTime() % 3 == 0 ? 1 : 0;
    }

    /** Whether a Hydroponic Tray stands in a greenhouse room (one more growth chance per random tick). */
    public static boolean greenhouse(ServerLevel level, BlockPos pos) {
        return RoomPurposes.has(level, pos, Purpose.GREENHOUSE);
    }

    /** A bunk in living quarters: full heal and a short Regeneration. */
    public static void rested(ServerPlayer player, BlockPos pos) {
        if (!RoomPurposes.has(player.serverLevel(), pos, Purpose.LIVING)) return;
        player.heal(player.getMaxHealth());
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        player.displayClientMessage(Component.translatable("message.starhaven.quarters_rest").withStyle(ChatFormatting.AQUA), true);
    }

    /** The workshop room nearest a docking port within {@value #REPAIR_RANGE} blocks, or null. */
    @Nullable
    public static HabitatModule repairBay(ServerLevel level, BlockPos port) {
        if (Planets.isInterior(level)) return null;
        AABB reach = new AABB(port).inflate(REPAIR_RANGE);
        HabitatModule best = null;
        double bestD = Double.MAX_VALUE;
        for (HabitatModule m : HabitatManager.get(level).modules()) {
            if (!m.box().intersects(reach) || !RoomPurposes.survey(level, m).is(Purpose.WORKSHOP)) continue;
            double d = m.box().getCenter().distanceToSqr(port.getCenter());
            if (d < bestD) {
                bestD = d;
                best = m;
            }
        }
        return best;
    }

    /**
     * Called by a Docking Port once a second: every five seconds a repair bay mends the docked craft's hull a little.
     * @return true if it mended something this call
     */
    public static boolean repairTick(ServerLevel level, BlockPos port, Dock dock, @Nullable VesselRecord vessel,
                                     @Nullable SkylarkEntity shuttle, PowerGrid grid) {
        if ((level.getGameTime() + port.asLong()) % REPAIR_PERIOD >= 20) return false;
        if (dock.vessel >= 0) return false;   // an Odyssey hangar bay has its own service
        int condition = vessel != null ? vessel.condition : shuttle != null ? shuttle.condition() : 100;
        if (condition >= 100 || repairBay(level, port) == null || !grid.canDraw(REPAIR_ENERGY)) return false;
        grid.draw(REPAIR_ENERGY);
        if (vessel != null) {
            vessel.condition = Math.min(100, vessel.condition + REPAIR_STEP);
            SpaceData.get(level.getServer()).touch();
        } else {
            shuttle.setCondition(Math.min(100, shuttle.condition() + REPAIR_STEP));
        }
        ModSounds.play(level, port, ModSounds.MACHINE_HUM, 0.3f, 0.8f);
        return true;
    }
}
