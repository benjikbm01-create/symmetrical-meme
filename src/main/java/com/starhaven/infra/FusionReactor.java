package com.starhaven.infra;

import com.starhaven.advancement.Milestones;
import com.starhaven.capstone.Capstones;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Fusion Reactor (Stage 6I): the power plant for big habitats, stations and shipyards. It fuses pellets of
 * deuterium and helium-3 ({@link InfraItems#FUSION_FUEL_PELLET}; the Glacius {@link InfraItems#CRYO_FUSION_PELLET}
 * holds 2.5 times as much) and needs cooling: at least {@link #MIN_COOLANT} of its six faces against water or ice
 * (any block in {@code starhaven:fusion_coolant}). It follows the load: each tick it makes what the grid used last tick
 * plus the room left in its batteries, less what the grid's other generators make, up to {@link #MAX_OUTPUT} E/t — so
 * no fuel is burnt for nothing, and every E it makes comes out of a pellet (conserved: {@link #produced()} equals the
 * pellet energy used). It stores nothing itself (batteries and capacitors do), pauses with its chunk, and never
 * explodes or breaks: without coolant or fuel it simply shuts down and says why.
 */
public class FusionReactor extends PoweredBlockEntity implements WorldlyContainer {

    public static final long MAX_OUTPUT = 800;
    public static final long PELLET_ENERGY = 4_000_000L, CRYO_PELLET_ENERGY = 10_000_000L;
    public static final int MIN_COOLANT = 2;
    public static final String[] STATUSES = {"off", "no_coolant", "no_fuel", "standby", "running"};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    /** Energy left in the pellet being fused (E). */
    private long charge;
    private long planned, lastOutput, produced;
    private int pelletsUsed;
    private boolean on = true;
    private int coolant = -1;
    private String status = "standby";
    /** Stage 7: output step 0-8 shown by the core's pulse (synced to clients). */
    private int load;
    private final com.starhaven.machine.FormKeeper form = new com.starhaven.machine.FormKeeper();

    public FusionReactor(BlockPos pos, BlockState state) {
        super(InfraBlocks.FUSION_REACTOR_BE, pos, state);
    }

    // ------------------------------------------------------------------ rules

    /** Energy one pellet holds, or 0 for anything else. */
    public static long energyOf(ItemStack stack) {
        if (stack.is(InfraItems.FUSION_FUEL_PELLET)) return PELLET_ENERGY;
        if (stack.is(InfraItems.CRYO_FUSION_PELLET)) return CRYO_PELLET_ENERGY;
        return 0;
    }

    /** Faces against water (any water) or a coolant block (ice of every world, glacial and deep ice, ...). */
    public static int coolantFaces(Level level, BlockPos pos) {
        BlockState self = level.getBlockState(pos);
        if (com.starhaven.block.MultiblockMachineBlock.assembled(self)) {
            return coolantSides(level, com.starhaven.block.MachineForms.FUSION.worldCells(pos, self.getValue(com.starhaven.block.MachineBlock.FACING)));
        }
        int n = 0;
        for (Direction d : Direction.values()) {
            if (isCoolant(level.getBlockState(pos.relative(d)))) n++;
        }
        return n;
    }

    private static boolean isCoolant(BlockState s) {
        return s.is(InfraContent.FUSION_COOLANT) || s.getFluidState().is(FluidTags.WATER);
    }

    /**
     * Stage 7, the assembled 2 x 2 x 2 reactor: a side (one of six) counts when any block touching that side of the
     * machine is coolant — the same rule as the single block's faces, applied to the whole machine. Assembling an old
     * reactor only ever takes free air, so a coolant block touching it before still touches the same side after.
     */
    static int coolantSides(Level level, BlockPos[] cells) {
        int n = 0;
        for (Direction d : Direction.values()) {
            boolean found = false;
            for (int i = 0; i < cells.length && !found; i++) {
                BlockPos p = cells[i].relative(d);
                boolean inside = false;
                for (BlockPos c : cells) if (c.equals(p)) { inside = true; break; }
                if (!inside && isCoolant(level.getBlockState(p))) found = true;
            }
            if (found) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ state for the panel and tests

    public boolean on() { return on; }
    public String status() { return status; }
    public int coolant() { return Math.max(0, coolant); }
    public long lastOutput() { return lastOutput; }
    public long produced() { return produced; }
    public int pelletsUsed() { return pelletsUsed; }
    public long charge() { return charge; }
    public ItemStack fuel() { return items.get(0); }

    /** Energy left: the pellet being fused plus the pellets in the fuel bay. */
    public long fuelLeft() {
        ItemStack s = items.get(0);
        return charge + energyOf(s) * s.getCount();
    }

    /** Seconds the fuel lasts at {@code perTick} E/t (Long.MAX_VALUE at 0). */
    public long secondsAt(long perTick) {
        return perTick <= 0 ? Long.MAX_VALUE : fuelLeft() / (perTick * 20);
    }

    public void setOn(boolean value) {
        on = value;
        setChanged();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if (coolant < 0 || (level.getGameTime() + pos.asLong()) % 20 == 0) coolant = coolantFaces(level, pos);
        if (!on) {
            planned = 0;
            status = "off";
        } else if (coolant < MIN_COOLANT) {
            planned = 0;
            status = "no_coolant";
        } else if (fuelLeft() <= 0) {
            planned = 0;
            status = "no_fuel";
        } else {
            // this tick's generation (others + ours) is still in the grid's pool: what the machines do not use of it
            // charges the batteries next tick, so it is subtracted from their room (no fuel burnt for energy that
            // would find no room)
            long others = Math.max(0, grid.generation() - lastOutput), used = grid.consumption();
            long pending = Math.max(0, others + lastOutput - used);
            long demand = used + Math.max(0, grid.capacity() - grid.stored()) - others - pending;
            planned = Math.max(0, Math.min(MAX_OUTPUT, demand));
            status = planned > 0 || lastOutput > 0 ? "running" : "standby";
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            setLit(status.equals("running"));
            // Stage 7: the core's pulse follows the real output (0-8), sent to watching clients only when it changes
            int load = status.equals("running") ? (int) Math.min(8, Math.max(1, (lastOutput * 8 + MAX_OUTPUT - 1) / MAX_OUTPUT)) : 0;
            if (load != this.load) {
                this.load = load;
                level.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        }
        form.tick(level, pos, state, this::setChanged);
        if (status.equals("running") && (level.getGameTime() + pos.asLong()) % 100 == 0) {
            ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.5f, 0.55f);
            for (ServerPlayer p : Capstones.near(level, pos, 16)) Milestones.award(p, "fusion_power");
        }
    }

    /** This tick's output into the grid, taken from the pellets (only when the grid asks for it). */
    @Override
    public long generate() {
        long out = 0;
        while (out < planned) {
            if (charge <= 0 && !nextPellet()) break;
            long take = Math.min(planned - out, charge);
            charge -= take;
            out += take;
        }
        lastOutput = out;
        produced += out;
        if (out > 0) setChanged();
        return out;
    }

    private boolean nextPellet() {
        ItemStack s = items.get(0);
        long e = energyOf(s);
        if (e <= 0 || s.isEmpty()) return false;
        s.shrink(1);
        charge += e;
        pelletsUsed++;
        return true;
    }

    // ------------------------------------------------------------------ loading from the panel

    /** Moves pellets from the player's inventory into the fuel bay (one kind at a time, up to a stack). */
    public Component load(Player player) {
        int moved = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (energyOf(s) <= 0) continue;
            ItemStack bay = items.get(0);
            if (!bay.isEmpty() && !ItemStack.isSameItemSameComponents(bay, s)) continue;
            int room = s.getMaxStackSize() - bay.getCount();
            int n = Math.min(room, s.getCount());
            if (n <= 0) continue;
            if (bay.isEmpty()) items.set(0, s.copyWithCount(n));
            else bay.grow(n);
            s.shrink(n);
            moved += n;
        }
        inv.setChanged();
        setChanged();
        return moved > 0 ? Component.translatable("infra.starhaven.fusion_loaded", moved).withStyle(ChatFormatting.GREEN)
            : Component.translatable("infra.starhaven.fusion_no_pellets").withStyle(ChatFormatting.GOLD);
    }

    /** Gives the pellets in the bay back (the one being fused stays: its energy is already in the plasma). */
    public Component unload(Player player) {
        ItemStack bay = items.get(0);
        if (bay.isEmpty()) return Component.translatable("infra.starhaven.fusion_bay_empty").withStyle(ChatFormatting.GOLD);
        int n = bay.getCount();
        if (!player.getInventory().add(bay.copy())) player.drop(bay.copy(), false);
        items.set(0, ItemStack.EMPTY);
        setChanged();
        return Component.translatable("infra.starhaven.fusion_unloaded", n).withStyle(ChatFormatting.GREEN);
    }

    @Override
    public Component statusLine() {
        return Component.translatable("infra.starhaven.fusion_status." + status, lastOutput, coolant(), MIN_COOLANT)
            .withStyle(status.equals("running") ? ChatFormatting.GREEN : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    // ------------------------------------------------------------------ container (hoppers may feed pellets)

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return items.get(0).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return energyOf(stack) > 0; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putLong("Charge", charge);
        tag.putBoolean("On", on);
        tag.putLong("Produced", produced);
        tag.putInt("PelletsUsed", pelletsUsed);
        form.save(tag);
    }

    /** Stage 7: what clients need to draw the core (its load), nothing else. */
    public int load() { return load; }

    // client-side confinement-ring state (the renderer integrates the angle; never read on the server, never saved)
    public float ringAngle, ringSpeed;
    public double ringTime = -1;

    public com.starhaven.machine.FormKeeper form() { return form; }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Load", load);
        form.save(tag);
        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        charge = tag.getLong("Charge");
        on = !tag.contains("On") || tag.getBoolean("On");
        produced = tag.getLong("Produced");
        pelletsUsed = tag.getInt("PelletsUsed");
        load = tag.getInt("Load");
        form.load(tag);
    }
}
