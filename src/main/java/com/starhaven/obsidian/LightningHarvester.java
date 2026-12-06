package com.starhaven.obsidian;

import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Lightning Harvester (Stage 6F, Tempest): a capacitor that only lightning can charge. A strike on the lightning rod
 * (or the column of conductive spire rock) standing on top of it adds {@link #PER_STRIKE} E to its store, up to
 * {@link #CAPACITY}; nothing else charges it — no strikes, no energy. Machines on its grid draw from the store like
 * from a battery, and it passes its charge on into the grid's other batteries (Storm Capacitors) at up to
 * {@link #RELEASE} E/t while they have room, so nothing is lost. Strikes come from Tempest's storms
 * ({@link TempestStorms}) or from any real lightning that hits the rod (Earth's thunderstorms too).
 */
public class LightningHarvester extends PoweredBlockEntity {

    public static final long PER_STRIKE = 100_000, CAPACITY = 300_000, RELEASE = 2_000;
    /** How tall the conductor column on top may be (rods, spire rock, iron bars). */
    public static final int COLUMN = 16;

    private long stored;
    private int strikes;
    private long lastStrike = -1;

    public LightningHarvester(BlockPos pos, BlockState state) {
        super(ObsidianContent.LIGHTNING_HARVESTER_BE, pos, state);
    }

    public int strikes() {
        return strikes;
    }

    /** Whether a block carries a strike down to a harvester. */
    public static boolean conductor(BlockState s) {
        return s.is(Blocks.LIGHTNING_ROD) || s.is(ObsidianBlocks.SPIRE_ROCK) || s.is(Blocks.IRON_BARS) || s.is(Blocks.COPPER_BLOCK)
            || s.is(Blocks.CUT_COPPER);
    }

    /** The harvester under the conductor column that the struck block belongs to, or null. */
    @Nullable
    public static LightningHarvester below(ServerLevel level, BlockPos struck) {
        BlockPos.MutableBlockPos p = struck.mutable();
        for (int i = 0; i <= COLUMN; i++) {
            BlockState s = level.getBlockState(p);
            if (s.is(ObsidianBlocks.LIGHTNING_HARVESTER)) return level.getBlockEntity(p) instanceof LightningHarvester h ? h : null;
            if (!conductor(s)) return null;
            p.move(0, -1, 0);
        }
        return null;
    }

    /** A strike hit {@code struck}: charge the harvester at the foot of its conductor column. Returns whether one took it. */
    public static boolean strike(ServerLevel level, BlockPos struck) {
        LightningHarvester h = below(level, struck);
        if (h == null) return false;
        h.capture(level);
        return true;
    }

    void capture(ServerLevel level) {
        if (lastStrike == level.getGameTime()) return;     // one bolt, one charge (the entity hook and the storm may both report it)
        lastStrike = level.getGameTime();
        stored = Math.min(CAPACITY, stored + PER_STRIKE);
        strikes++;
        setChanged();
        BlockPos pos = getBlockPos();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 24, 0.4, 0.4, 0.4, 0.2);
        // Stage 7J: the strike flash for watching clients (one block event), and the charge bands at once
        com.starhaven.machine.BlockEventClock.fire(this, com.starhaven.machine.BlockEventClock.FLASH, 0);
        setProperty(com.starhaven.block.BatteryBlock.CHARGE, chargeStep(stored));
        level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.6f, 1.4f);
        ObsidianContent.awardNear(level, pos, "obsidian_lightning");
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            setLit(stored > 0);
            setProperty(com.starhaven.block.BatteryBlock.CHARGE, chargeStep(stored));   // Stage 7J: synced charge bands
        }
    }

    /** The store in fifths for the block state {@code charge} (0 = empty; anything stored shows at least one band). */
    public static int chargeStep(long stored) {
        int c = (int) Math.min(4, (stored * 4 + CAPACITY / 2) / CAPACITY);
        return stored > 0 && c == 0 ? 1 : c;
    }

    /** Passes charge on into the grid's other storage while it has room (never more than the grid can take). */
    @Override
    public long generate() {
        if (stored <= 0 || level == null) return 0;
        PowerGrid g = grid();
        long otherRoom = (g.capacity() - g.stored()) - (CAPACITY - stored);
        long out = Math.min(Math.min(stored, RELEASE), Math.max(0, otherRoom));
        if (out > 0) {
            stored -= out;
            setChanged();
        }
        return out;
    }

    @Override public long stored() { return stored; }
    @Override public long capacity() { return CAPACITY; }

    /** Only lightning charges it: the grid's surplus does not. */
    @Override public long charge(long amount) { return 0; }

    @Override
    public long discharge(long amount) {
        long take = Math.min(amount, stored);
        if (take > 0) {
            stored -= take;
            setChanged();
        }
        return take;
    }

    /** For tests and the PDA example: set the store directly. */
    public void setStored(long value) {
        stored = Math.max(0, Math.min(CAPACITY, value));
        setChanged();
    }

    @Override
    public Component statusLine() {
        String key;
        if (level instanceof ServerLevel sl && below(sl, getBlockPos().above()) == null && !conductor(sl.getBlockState(getBlockPos().above()))) {
            key = "status.starhaven.lightning_harvester.no_rod";
        } else if (stored > 0) {
            key = "status.starhaven.lightning_harvester.charged";
        } else {
            key = "status.starhaven.lightning_harvester.waiting";
        }
        return Component.translatable(key, String.format("%,d", stored), String.format("%,d", CAPACITY), strikes)
            .withStyle(stored > 0 ? ChatFormatting.AQUA : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putLong("Stored", stored);
        tag.putInt("Strikes", strikes);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.getLong("Stored");
        strikes = tag.getInt("Strikes");
    }
}
