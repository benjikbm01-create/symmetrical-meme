package com.starhaven.machine;

import com.starhaven.block.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stage 7 multi-block bookkeeping for a controller's block entity (Fusion Reactor, Wind Turbine).
 *
 * <p>Saved data gains one field, {@code StarhavenForm} (1 = written by Stage 7 or later). Its absence means the data
 * was written before multi-block machines existed: the machine was a single block, and on its first server tick it is
 * offered {@link MultiblockMachineBlock#migrate}: assembled if every cell around it is free air, else kept as the
 * compact form for good. This is one-time and non-repeatable (the field is written on the next save) and never fails
 * the load; the meaning of every other saved field is unchanged, so the store's data version is not bumped
 * (docs/DECISIONS.md). New controllers created in code (not loaded) are never migrated.
 */
public final class FormKeeper {

    public static final String KEY = "StarhavenForm";

    private boolean pending;
    private int retries;
    private int timer;

    public void load(CompoundTag tag) {
        pending = !tag.contains(KEY);
        retries = 0;
    }

    public void save(CompoundTag tag) {
        tag.putInt(KEY, 1);
    }

    /** True while an old-save migration is still to run (for tests and the world summary). */
    public boolean pending() {
        return pending;
    }

    /** Runs from the controller's server tick: the one-time migration, then a cheap repair check every 5 s. */
    public void tick(ServerLevel level, BlockPos pos, BlockState state, Runnable changed) {
        if (pending) {
            if (timer > 0) {
                timer--;
                return;
            }
            // done, or someone has stood in the way for a minute: then it simply stays compact
            if (MultiblockMachineBlock.migrate(level, pos, state) || ++retries > 12) {
                pending = false;
                changed.run();
            } else {
                timer = 100;
            }
            return;
        }
        if (++timer >= 100) {
            timer = 0;
            MultiblockMachineBlock.repair(level, pos, state);
        }
    }
}
