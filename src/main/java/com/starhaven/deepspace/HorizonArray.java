package com.starhaven.deepspace;

import com.starhaven.advancement.Milestones;
import com.starhaven.config.StarhavenConfig;
import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Horizon Array (Stage 6H): the long observation of Erebus. A cooled detector stack that watches the black hole's
 * photon ring through its own Photonic Crystals: {@value #CRYSTALS} crystals and {@value #POWER} E/t for
 * {@value #MINUTES} minutes (× {@code capstone.time_percent}) → 1 Singularity Dataset, the research sample of
 * Singularity Physics (the late propulsion research). Works only at Erebus, under open space, outside the tidal zone
 * (the shear spoils the detector); pauses while unloaded — no offline observation. Erebus Watch has one standing, its
 * batteries flat: bring power.
 */
public class HorizonArray extends ProcessMachine {

    public static final String[] STATUSES = {"idle", "working", "no_power", "full", "no_input", "wrong_place", "no_sky", "tidal"};
    public static final int POWER = 200, CRYSTALS = 2, MINUTES = 15;

    /** GameTests: a test registers its array here to stand in for Erebus (value: open sky). */
    public static final Map<BlockPos, Boolean> TEST_SITES = new ConcurrentHashMap<>();

    public HorizonArray(BlockPos pos, BlockState state) {
        super(DeepSpaceContent.HORIZON_ARRAY_BE, pos, state, 2);
    }

    public static int ticks() {
        return Math.max(20, (int) ((long) MINUTES * 60 * 20 * StarhavenConfig.CAPSTONE_TIME_PERCENT.get() / 100));
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.PHOTONIC_CRYSTAL);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return ticks(); }
    @Override protected int extra() { return POWER; }
    @Override protected MenuType<ProcessMenu> menuType() { return DeepSpaceContent.HORIZON_ARRAY_MENU; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "horizon_array"; }

    public String status() {
        return status;
    }

    /** GameTests: skip most of a quarter-hour observation. */
    public void setProgressForTest(int ticks) {
        progress = ticks;
    }

    @Nullable
    public static String siteProblem(Level level, BlockPos pos) {
        Boolean test = TEST_SITES.get(pos);
        if (test == null && !level.dimension().equals(DeepSpacePlaces.EREBUS_KEY)) return "wrong_place";
        if (test == null && TidalZone.band(pos.getX() + 0.5) > 0) return "tidal";
        boolean sky = test != null ? test : level.canSeeSky(pos.above());
        return sky ? null : "no_sky";
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        String why = siteProblem(level, pos);
        ItemStack in = items.get(0);
        if (why != null) {
            status = why;
        } else if (!accepts(in) || in.getCount() < CRYSTALS) {
            status = "no_input";
        } else if (!items.get(1).isEmpty()) {
            status = "full";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            if (++progress >= ticks()) {
                progress = 0;
                in.shrink(CRYSTALS);
                items.set(1, new ItemStack(DeepSpaceItems.SINGULARITY_DATASET));
                ModSounds.play(level, pos, ModSounds.DISCOVERY, 1.0f, 0.6f);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(32))) Milestones.award(p, "deep_space_horizon");
            }
            if (level.getGameTime() % 80 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, 0.6f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
