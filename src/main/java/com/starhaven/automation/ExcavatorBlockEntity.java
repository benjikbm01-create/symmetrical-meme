package com.starhaven.automation;

import com.starhaven.block.MachineBlock;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Excavator (Stage 7G): digs out a square pit beyond its back (3 × 3 to 9 × 9, chosen on its screen), layer by layer
 * from its own height down to the bottom of the world. Its area is drawn in the world (an outline that follows the
 * current layer) until it is switched off, and it only starts when told to.
 * <p>It digs only natural ground and never anything built ({@link ExcavationRules}): no placed blocks or what touches
 * them, no block entities, nothing next to water or lava (those stay as walls), no protected area, never bedrock. Each
 * block takes 4 + 4 × hardness ticks at {@value #POWER} E/t (stone: 10 ticks, 400 E). Drops are a diamond pickaxe's
 * (no fortune, no silk touch) into its 27 slots or any inventory touching another side. The ground is finite: a pit is
 * dug once, and it pauses whenever its chunk is unloaded.
 */
public class ExcavatorBlockEntity extends AutoMachine {

    public static final int SLOTS = 27;
    public static final int POWER = 40;
    public static final int[] SIZES = {3, 5, 7, 9};
    public static final int SCAN_PER_TICK = 48;
    public static final int PUSH_PERIOD = 10, PUSH_MAX = 16;
    public static final String[] STATUSES = {"off", "working", "no_power", "full", "finished", "scanning"};
    private static final ItemStack TOOL = new ItemStack(Items.DIAMOND_PICKAXE);

    private int sizeIndex = 1;
    private int layer = Integer.MIN_VALUE;   // y of the layer being dug (MIN_VALUE: not started)
    private int index;                       // column within the layer
    @Nullable private BlockPos target;
    private int targetTicks;
    private boolean preview = true;
    private int mined, leftBuilt, leftFluid, leftProtected;
    private long energyUsed;
    private int floor = Integer.MIN_VALUE;

    public ExcavatorBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.EXCAVATOR_BE, pos, state, SLOTS);
        on = false;
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "excavator"; }
    @Override public int power() { return POWER; }
    @Override protected int total() { return targetTicks; }
    @Override protected int moreDataCount() { return 9; }

    @Override
    protected int moreData(int i) {
        return switch (i) {
            case 0 -> size();
            case 1 -> layer == Integer.MIN_VALUE ? worldPosition.getY() : layer;
            case 2 -> mined;
            case 3 -> leftBuilt;
            case 4 -> leftFluid;
            case 5 -> leftProtected;
            case 6 -> preview ? 1 : 0;
            case 7 -> level == null ? 0 : bottom();
            case 8 -> worldPosition.getY();
            default -> 0;
        };
    }

    public int size() {
        return SIZES[Math.floorMod(sizeIndex, SIZES.length)];
    }

    /** Chooses the area size ({@link #SIZES} index) and starts again from the top. */
    public void setSizeIndex(int i) {
        sizeIndex = Math.floorMod(i, SIZES.length);
        restart();
    }

    /** The lowest layer it digs: the bottom of the world, or a floor set by a test or the server check. */
    public int bottom() {
        int min = level == null ? Integer.MIN_VALUE : level.getMinBuildHeight();
        return Math.max(min, floor);
    }

    /** Stops the pit at height {@code y} (tests and the dedicated-server check; players dig to the bottom). */
    public void setFloor(int y) {
        floor = y;
        setChanged();
    }


    public int mined() {
        return mined;
    }

    public long energyUsed() {
        return energyUsed;
    }

    public int leftBuilt() {
        return leftBuilt;
    }

    public int leftFluid() {
        return leftFluid;
    }

    public int leftProtected() {
        return leftProtected;
    }

    public boolean preview() {
        return preview;
    }

    /** The layer being dug (the machine's own height before it starts). */
    public int layer() {
        return layer == Integer.MIN_VALUE ? worldPosition.getY() : layer;
    }

    public static Direction workSide(BlockState state) {
        return state.getValue(MachineBlock.FACING).getOpposite();
    }

    /** The area's corner columns (min and max x/z) for a size, at any height. */
    public static int[] area(BlockPos pos, BlockState state, int size) {
        int half = (size - 1) / 2;
        BlockPos c = pos.relative(workSide(state), half + 1);
        return new int[]{c.getX() - half, c.getZ() - half, c.getX() + half, c.getZ() + half};
    }

    private BlockPos at(BlockState state, int y, int i) {
        int[] a = area(worldPosition, state, size());
        int s = size();
        return new BlockPos(a[0] + i % s, y, a[1] + i / s);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (level.getGameTime() % PUSH_PERIOD == 0) pushOut(level, pos, state);
        if (layer == Integer.MIN_VALUE) layer = pos.getY();
        if (!on) {
            setStatus("off");
        } else if (layer < bottom()) {
            setStatus("finished");
        } else if (target == null) {
            findTarget(level, state);
            if (target == null && layer >= bottom()) setStatus("scanning");
        } else {
            dig(level, pos, state, grid);
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(on && working());
    }

    /** Looks through up to {@value #SCAN_PER_TICK} columns of the current layer for the next block to dig. */
    private void findTarget(ServerLevel level, BlockState state) {
        int per = size() * size();
        for (int n = 0; n < SCAN_PER_TICK && target == null; n++) {
            if (index >= per) {
                index = 0;
                layer--;
                setChanged();
                sync();
                if (layer < bottom()) return;
            }
            BlockPos p = at(state, layer, index);
            if (!level.isLoaded(p)) return;          // the area's chunk is not here: wait, do not skip
            ExcavationRules.Verdict v = ExcavationRules.judge(level, p);
            switch (v) {
                case DIG, CLEAR -> {
                    target = p.immutable();
                    float hardness = level.getBlockState(p).getDestroySpeed(level, p);
                    targetTicks = v == ExcavationRules.Verdict.CLEAR ? 2 : Math.max(4, Math.min(40, 4 + Math.round(4 * hardness)));
                    progress = 0;
                }
                case BUILT, UNBREAKABLE, NOT_NATURAL -> { leftBuilt++; index++; }
                case FLUID -> { leftFluid++; index++; }
                case PROTECTED -> { leftProtected++; index++; }
                case AIR -> index++;
            }
        }
        setChanged();
    }

    private void dig(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if (!level.isLoaded(target)) {
            setStatus("scanning");
            return;
        }
        if (!grid.canDraw(POWER)) {
            setStatus("no_power");
            return;
        }
        BlockState ts = level.getBlockState(target);
        List<ItemStack> drops = Block.getDrops(ts, level, target, null, null, TOOL);
        if (progress >= targetTicks - 1 && !fitsAll(drops, 0, SLOTS)) {
            setStatus("full");
            return;
        }
        long drawn = grid.draw(POWER);
        energyUsed += drawn;
        setStatus("working");
        progress++;
        int breaker = -(int) (worldPosition.asLong() & 0x3FFFFFFF) - 1;
        if (progress % 3 == 0) level.destroyBlockProgress(breaker, target, Math.min(9, progress * 10 / Math.max(1, targetTicks)));
        if (progress >= targetTicks) {
            level.destroyBlockProgress(breaker, target, -1);
            // the world may have changed while we worked: judge again, and only then dig
            ExcavationRules.Verdict v = ExcavationRules.judge(level, target);
            if (v == ExcavationRules.Verdict.DIG || v == ExcavationRules.Verdict.CLEAR) {
                ts = level.getBlockState(target);
                drops = Block.getDrops(ts, level, target, null, null, TOOL);
                if (!fitsAll(drops, 0, SLOTS)) {
                    progress = targetTicks;
                    setStatus("full");
                    return;
                }
                level.levelEvent(2001, target, Block.getId(ts));
                level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
                for (ItemStack d : drops) store(d, 0, SLOTS);
                if (v == ExcavationRules.Verdict.DIG) milestone(level, ++mined);
                if (level.random.nextInt(6) == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.3f, 0.8f);
            }
            target = null;
            progress = 0;
            index++;
        }
        setChanged();
    }

    private void pushOut(ServerLevel level, BlockPos pos, BlockState state) {
        if (isEmpty()) return;
        List<Direction> sides = new ArrayList<>();
        sides.add(Direction.UP);
        for (Direction d : Direction.values()) if (d != Direction.UP && d != Direction.DOWN && d != workSide(state)) sides.add(d);
        if (ItemPorts.push(level, pos, items, sides, PUSH_MAX) > 0) setChanged();
    }

    /** Starts the pit again from the top (blocks left before are judged again). */
    public void restart() {
        layer = worldPosition.getY();
        index = 0;
        target = null;
        progress = 0;
        setChanged();
        sync();
    }

    @Override
    public void button(ServerPlayer player, int id) {
        super.button(player, id);
        switch (id) {
            case 1 -> { preview = !preview; setChanged(); sync(); }
            case 2 -> { sizeIndex = (sizeIndex + 1) % SIZES.length; restart(); }
            case 3 -> restart();
            default -> {}
        }
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.EXCAVATOR_MENU, id, inventory, AutomationContent.EXCAVATOR_SPEC, this,
            new net.minecraft.world.SimpleContainer(1), data(), this);
    }

    @Override
    protected void writeSync(CompoundTag tag) {
        tag.putInt("Size", sizeIndex);
        tag.putBoolean("Preview", preview);
        tag.putInt("Layer", layer);
    }

    @Override
    protected void readSync(CompoundTag tag) {
        if (tag.contains("Size")) sizeIndex = tag.getInt("Size");
        if (tag.contains("Preview")) preview = tag.getBoolean("Preview");
        if (tag.contains("Layer")) layer = tag.getInt("Layer");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Index", index);
        if (target != null) tag.putLong("Target", target.asLong());
        tag.putInt("TargetTicks", targetTicks);
        tag.putInt("Mined", mined);
        tag.putInt("LeftBuilt", leftBuilt);
        tag.putInt("LeftFluid", leftFluid);
        tag.putInt("LeftProtected", leftProtected);
        tag.putLong("EnergyUsed", energyUsed);
        if (floor != Integer.MIN_VALUE) tag.putInt("Floor", floor);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        index = tag.getInt("Index");
        target = tag.contains("Target") ? BlockPos.of(tag.getLong("Target")) : null;
        targetTicks = tag.getInt("TargetTicks");
        mined = tag.getInt("Mined");
        leftBuilt = tag.getInt("LeftBuilt");
        leftFluid = tag.getInt("LeftFluid");
        leftProtected = tag.getInt("LeftProtected");
        energyUsed = tag.getLong("EnergyUsed");
        floor = tag.contains("Floor") ? tag.getInt("Floor") : Integer.MIN_VALUE;
    }
}
