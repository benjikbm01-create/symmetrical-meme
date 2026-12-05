package com.starhaven.obsidian;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Deep Drill (Stage 6F, Ferrus): high-volume metal extraction. Placed over a Ferrus lode (an exposed seam of iron-rich
 * rock, 1–6 blocks below it, at most 2 sideways) it bores into the seam and brings up raw iron every cycle, with raw
 * copper every 3rd cycle, raw gold every 7th and raw ferrite every 10th. More lodes in reach (up to 3) drill faster.
 * Needs 120 E/t — real infrastructure. Output goes into a chest or barrel touching it, otherwise into its own two
 * slots (raw iron left, by-products right). Like every machine it stops while its chunk is unloaded; a lode is never
 * used up (by hand it only yields a little ore once).
 */
public class DeepDrill extends ProcessMachine {

    public static final int POWER = 120, TICKS = 200, MAX_LODES = 3;
    public static final String[] STATUSES = {"idle", "working", "no_lode", "no_power", "full"};

    private int lodes = -1;
    private int cycles;

    public DeepDrill(BlockPos pos, BlockState state) {
        super(ObsidianContent.DEEP_DRILL_BE, pos, state, 2);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return Math.max(0, lodes); }
    @Override protected MenuType<ProcessMenu> menuType() { return ObsidianContent.DEEP_DRILL_MENU; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "deep_drill"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1}; }

    public int lodes() {
        return Math.max(0, lodes);
    }

    /** Lodes within reach: 1–6 blocks below, up to 2 blocks sideways. */
    public static int countLodes(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -6, -2), pos.offset(2, -1, 2))) {
            if (level.getBlockState(p).is(ObsidianBlocks.FERRUS_LODE)) n++;
        }
        return n;
    }

    /** What the n-th cycle (1-based) brings up besides the raw iron (null = nothing extra). */
    public static Item byProduct(int cycle) {
        if (cycle % 10 == 0) return ObsidianItems.RAW_FERRITE;
        if (cycle % 7 == 0) return Items.RAW_GOLD;
        if (cycle % 3 == 0) return Items.RAW_COPPER;
        return null;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (lodes < 0 || (level.getGameTime() + pos.asLong()) % 100 == 0) lodes = countLodes(level, pos);
        if (lodes == 0) {
            status = "no_lode";
        } else if (!room(level, pos)) {
            status = "full";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            progress += Math.min(MAX_LODES, lodes);
            if (progress >= TICKS) {
                progress = 0;
                cycles++;
                deliver(level, pos, new ItemStack(Items.RAW_IRON));
                Item extra = byProduct(cycles);
                if (extra != null) deliver(level, pos, new ItemStack(extra));
                ObsidianContent.awardNear(level, pos, "obsidian_deep_drill");
            }
            if (level.getGameTime() % 40 == 0) ModSounds.play(level, pos, ModSounds.ASTEROID_DRILL, 0.4f, 0.7f);   // Stage 7 mix: was 0.6
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    /** Room for at least one more raw iron somewhere (a touching container or the left slot). */
    private boolean room(ServerLevel level, BlockPos pos) {
        ItemStack own = items.get(0);
        if (own.isEmpty() || own.getCount() < own.getMaxStackSize()) return true;
        for (Direction d : Direction.values()) {
            Container c = HopperBlockEntity.getContainerAt(level, pos.relative(d));
            if (c != null && !(c instanceof DeepDrill)) {
                for (int i = 0; i < c.getContainerSize(); i++) {
                    ItemStack s = c.getItem(i);
                    if (s.isEmpty() || (s.is(Items.RAW_IRON) && s.getCount() < s.getMaxStackSize())) return true;
                }
            }
        }
        return false;
    }

    /** Into a touching container first, then into its own slots; whatever fits nowhere stays in the ground. */
    private void deliver(ServerLevel level, BlockPos pos, ItemStack stack) {
        for (Direction d : Direction.values()) {
            if (stack.isEmpty()) return;
            Container c = HopperBlockEntity.getContainerAt(level, pos.relative(d));
            if (c != null && !(c instanceof DeepDrill)) stack = HopperBlockEntity.addItem(null, c, stack, d.getOpposite());
        }
        if (stack.isEmpty()) return;
        int slot = stack.is(Items.RAW_IRON) ? 0 : 1;
        ItemStack here = items.get(slot);
        if (here.isEmpty()) items.set(slot, stack);
        else if (ItemStack.isSameItemSameComponents(here, stack) && here.getCount() < here.getMaxStackSize()) here.grow(1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("Cycles", cycles);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cycles = tag.getInt("Cycles");
    }
}
