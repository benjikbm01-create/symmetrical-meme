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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Crop Harvester (Stage 7G): watches a 9 × 9 field beyond its back (the direction you faced when you placed it, one
 * block out, crops one block lower to one block higher than the machine), picks what is ripe ({@link Harvesting}),
 * replants from the harvest's own seeds and keeps the produce: in its 18 slots, or straight into an inventory touching
 * any other side (a chest on top, a Storage Vault beside it). It does not make anything grow: crops ripen at their
 * normal pace, only while loaded, and a harvest gives exactly what picking by hand gives.
 * <p>Power: {@value #SCAN_POWER} E/t while watching, {@value #HARVEST_ENERGY} E per plant picked.
 */
public class CropHarvesterBlockEntity extends AutoMachine {

    public static final int SLOTS = 18;
    public static final int RADIUS = 4;            // 9 x 9
    public static final int SCAN_POWER = 2;
    public static final int HARVEST_ENERGY = 60;
    public static final int PUSH_PERIOD = 10, PUSH_MAX = 16;
    public static final String[] STATUSES = {"off", "working", "working_harvest", "no_power", "full"};

    private int cursor;
    private int harvested;
    private int cooldown;
    private int lastHarvest = -1000;
    /** Stage 7J: game time of the cursor sent to clients (they advance it one column a tick while lit); last sync. */
    private long cursorAt, lastSync = -1000;
    private boolean preview = true;

    public CropHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.CROP_HARVESTER_BE, pos, state, SLOTS);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "crop_harvester"; }
    @Override public int power() { return SCAN_POWER; }
    @Override protected int total() { return (2 * RADIUS + 1) * (2 * RADIUS + 1); }
    @Override protected int moreDataCount() { return 3; }

    @Override
    protected int moreData(int i) {
        return switch (i) {
            case 0 -> harvested;
            case 1 -> preview ? 1 : 0;
            case 2 -> HARVEST_ENERGY;
            default -> 0;
        };
    }

    public int harvested() {
        return harvested;
    }

    public boolean preview() {
        return preview;
    }

    /** The direction the field lies in (the machine's back). */
    public static Direction fieldSide(BlockState state) {
        return state.getValue(MachineBlock.FACING).getOpposite();
    }

    /** The centre of the field at the machine's height. */
    public static BlockPos fieldCentre(BlockPos pos, BlockState state) {
        return pos.relative(fieldSide(state), RADIUS + 1);
    }

    /**
     * The column of the field with index {@code i}, at the machine's height: rows across the field, starting with the
     * row next to the machine and moving away from it (as the screen draws it).
     */
    static BlockPos column(BlockPos pos, BlockState state, int i) {
        int side = 2 * RADIUS + 1;
        Direction away = fieldSide(state), across = away.getClockWise();
        int a = i % side - RADIUS, b = i / side - RADIUS;
        return fieldCentre(pos, state).relative(across, a).relative(away, b);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (level.getGameTime() % PUSH_PERIOD == 0) pushOut(level, pos, state);
        if (!on) {
            setStatus("off");
        } else if (!grid.canDraw(SCAN_POWER)) {
            setStatus("no_power");
        } else {
            grid.draw(SCAN_POWER);
            boolean full = false;
            if (cooldown > 0) {
                cooldown--;
            } else {
                BlockPos col = column(pos, state, cursor);
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos p = col.above(dy);
                    if (!level.isLoaded(p)) continue;
                    Harvesting.Pick pick = Harvesting.plan(level, p);
                    if (pick == null) continue;
                    if (!fitsAll(pick.drops(), 0, SLOTS)) {
                        full = true;
                        break;
                    }
                    if (!grid.canDraw(HARVEST_ENERGY)) break;
                    grid.draw(HARVEST_ENERGY);
                    Harvesting.apply(level, pick);
                    for (ItemStack d : pick.drops()) store(d, 0, SLOTS);
                    harvested++;
                    milestone(level, harvested);
                    lastHarvest = (int) (level.getGameTime() & 0x3FFFFFFF);
                    cooldown = 4;
                    // Stage 7J: watching clients get the pick (reel) and the cursor (sensor sweep), at most twice a second
                    if (level.getGameTime() - lastSync >= 10) {
                        lastSync = level.getGameTime();
                        cursorAt = lastSync;
                        sync();
                    }
                    if (level.random.nextInt(4) == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.25f, 1.4f);
                    break;
                }
                if (!full) cursor = (cursor + 1) % total();
            }
            if (full) setStatus("full");
            else setStatus((level.getGameTime() & 0x3FFFFFFF) - lastHarvest < 60 ? "working_harvest" : "working");
            progress = cursor;
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            boolean lit = on && working();
            if (state.hasProperty(com.starhaven.block.MachineBlock.LIT) && state.getValue(com.starhaven.block.MachineBlock.LIT) != lit) {
                cursorAt = level.getGameTime();       // Stage 7J: clients restart the sweep from the real cursor
                sync();
            }
            setLit(lit);
        }
    }

    /** Produce goes into any inventory touching the machine, except on the field side. */
    private void pushOut(ServerLevel level, BlockPos pos, BlockState state) {
        if (isEmpty()) return;
        List<Direction> sides = new ArrayList<>();
        sides.add(Direction.UP);
        for (Direction d : Direction.values()) if (d != Direction.UP && d != fieldSide(state)) sides.add(d);
        if (ItemPorts.push(level, pos, items, sides, PUSH_MAX) > 0) setChanged();
    }

    @Override
    public void button(ServerPlayer player, int id) {
        super.button(player, id);
        if (id == 1) {
            preview = !preview;
            setChanged();
            sync();
        }
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.CROP_HARVESTER_MENU, id, inventory, AutomationContent.HARVESTER_SPEC, this,
            new net.minecraft.world.SimpleContainer(1), data(), this);
    }

    @Override
    protected void writeSync(CompoundTag tag) {
        tag.putBoolean("Preview", preview);
        tag.putInt("Harvested", harvested);
        tag.putInt("Cursor", cursor);
        tag.putLong("CursorAt", cursorAt);
    }

    @Override
    protected void readSync(CompoundTag tag) {
        if (tag.contains("Preview")) preview = tag.getBoolean("Preview");
        if (tag.contains("CursorAt")) cursorAt = tag.getLong("CursorAt");
    }

    /**
     * Stage 7J: the scanned column. On the server the real cursor; on a client the last one it was sent, advanced one
     * column a tick while the machine is lit (the server's pace between picks), resent with each pick.
     */
    public int cursor() {
        if (level == null || !level.isClientSide()) return cursor;
        long ahead = getBlockState().hasProperty(com.starhaven.block.MachineBlock.LIT) && getBlockState().getValue(com.starhaven.block.MachineBlock.LIT)
            ? Math.max(0, level.getGameTime() - cursorAt) : 0;
        return (int) Math.floorMod(cursor + ahead, (long) total());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Cursor", cursor);
        tag.putInt("Harvested", harvested);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Cursor")) cursor = Math.floorMod(tag.getInt("Cursor"), total());
        if (tag.contains("Harvested")) harvested = tag.getInt("Harvested");
    }
}
