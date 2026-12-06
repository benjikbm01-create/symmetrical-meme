package com.starhaven.automation;

import com.starhaven.power.PowerGrid;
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

/**
 * Sorting Hub (Stage 7G): items put into it (by hand, a hopper, a Transfer Node, a Crop Harvester or Excavator touching
 * it) wait in a 9-slot buffer and are sent out through its six faces into the inventories touching them. Each face is
 * <b>off</b>, a <b>filter</b> (up to {@value #PER_FACE} kinds of item) or <b>the rest</b> (whatever no filter face
 * took). Up to {@value #BATCH} items move every {@value #PERIOD} ticks for {@value #BATCH_ENERGY} E per batch; nothing
 * can be pulled out of the buffer by automation, so it never feeds itself in a loop. Faces start off: nothing moves
 * until you say where it goes.
 */
public class SortingHubBlockEntity extends AutoMachine {

    public static final int BUFFER = 9, PER_FACE = 4;
    public static final int PERIOD = 4, BATCH = 16, BATCH_ENERGY = 4;
    public static final int OFF = 0, FILTER = 1, REST = 2;
    public static final String[] STATUSES = {"off", "working", "waiting", "no_route", "jammed", "no_power"};

    /** Face order everywhere (menu, data, save): down, up, north, south, west, east. */
    public static final Direction[] FACES = Direction.values();

    private final FilterList filters = new FilterList(PER_FACE * 6, this::setChanged);
    private final int[] modes = new int[6];
    private int cursor;
    private long sorted;
    private int connected;     // bit per face: an inventory is there

    public SortingHubBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.SORTING_HUB_BE, pos, state, BUFFER);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "sorting_hub"; }
    @Override public int power() { return BATCH_ENERGY; }
    @Override protected int moreDataCount() { return 9; }

    @Override
    protected int moreData(int i) {
        if (i < 6) return modes[i];
        return switch (i) {
            case 6 -> (int) Math.min(Short.MAX_VALUE, sorted);
            case 7 -> connected;
            case 8 -> BATCH * 20 / PERIOD;
            default -> 0;
        };
    }

    public long sorted() {
        return sorted;
    }

    public FilterList filters() {
        return filters;
    }

    public int mode(Direction face) {
        return modes[face.ordinal()];
    }

    public void setMode(Direction face, int mode) {
        int m = Math.floorMod(mode, 3);
        if (modes[face.ordinal()] == m) return;
        modes[face.ordinal()] = m;
        setChanged();
        sync();                                   // Stage 7J: the port lamps show each face's mode
    }

    /** Stage 7J: each face's mode goes to watching clients (the port lamps), sent when a mode changes. */
    @Override
    protected void writeSync(CompoundTag tag) {
        tag.putIntArray("Modes", modes);
    }

    /** Sets the filter of a face (test/setup helper; players use the ghost slots). */
    public void setFilter(Direction face, ItemStack... kinds) {
        for (int i = 0; i < PER_FACE; i++) filters.setGhost(face.ordinal() * PER_FACE + i, i < kinds.length ? kinds[i] : ItemStack.EMPTY);
    }

    private boolean faceTakes(int face, ItemStack stack) {
        for (int i = 0; i < PER_FACE; i++) {
            ItemStack f = filters.getItem(face * PER_FACE + i);
            if (!f.isEmpty() && f.is(stack.getItem())) return true;
        }
        return false;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if ((level.getGameTime() + pos.asLong()) % PERIOD != 0) return;
        int conn = 0;
        for (Direction d : FACES) {
            var s = ItemPorts.neighbour(level, pos, d);
            if (s != null && s.supportsInsertion()) conn |= 1 << d.ordinal();
        }
        connected = conn;
        boolean anyRoute = false;
        for (int m : modes) anyRoute |= m != OFF;
        if (!on) {
            setStatus("off");
        } else if (isEmpty()) {
            setStatus(anyRoute ? "waiting" : "no_route");
        } else if (!anyRoute) {
            setStatus("no_route");
        } else if (!grid.canDraw(BATCH_ENERGY)) {
            setStatus("no_power");
        } else {
            boolean moved = false;
            for (int k = 0; k < BUFFER && !moved; k++) {
                int slot = (cursor + k) % BUFFER;
                ItemStack s = items.get(slot);
                if (s.isEmpty()) continue;
                moved = route(level, pos, s);
                if (moved) cursor = slot;     // keep emptying the same slot next time
            }
            if (moved) {
                grid.draw(BATCH_ENERGY);
                setStatus("working");
                setChanged();
            } else {
                cursor = (cursor + 1) % BUFFER;
                setStatus("jammed");
            }
        }
        boolean lit = working();
        if (state.hasProperty(com.starhaven.block.MachineBlock.LIT) && state.getValue(com.starhaven.block.MachineBlock.LIT) != lit) setLit(lit);
    }

    /** Sends up to {@value #BATCH} of {@code stack}: first to matching filter faces, then to "the rest" faces. */
    private boolean route(ServerLevel level, BlockPos pos, ItemStack stack) {
        int want = Math.min(BATCH, stack.getCount());
        int sent = 0;
        boolean matched = false;
        for (int pass = 0; pass < 2 && sent < want; pass++) {
            for (Direction d : FACES) {
                if (sent >= want) break;
                int f = d.ordinal();
                boolean use = pass == 0 ? modes[f] == FILTER && faceTakes(f, stack) : modes[f] == REST && !matched;
                if (!use) continue;
                if (pass == 0) matched = true;
                ItemStack part = stack.copyWithCount(want - sent);
                int n = ItemPorts.insert(level, pos, d, part);
                if (n > 0) {
                    stack.shrink(n);
                    sent += n;
                }
            }
            // an item that has a filter face waits for it (it never spills into "the rest" while that face is full)
            if (matched) break;
        }
        if (sent > 0) sorted += sent;
        return sent > 0;
    }

    @Override
    public void button(ServerPlayer player, int id) {
        super.button(player, id);
        if (id >= 10 && id < 16) setMode(FACES[id - 10], modes[id - 10] + 1);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.SORTING_HUB_MENU, id, inventory, AutomationContent.HUB_SPEC, this, filters, data(), this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        filters.save(tag, "Filters", registries);
        tag.putIntArray("Modes", modes);
        tag.putLong("Sorted", sorted);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Filters")) filters.load(tag, "Filters", registries);
        int[] m = tag.getIntArray("Modes");
        for (int i = 0; i < 6 && i < m.length; i++) modes[i] = Math.floorMod(m[i], 3);
        if (tag.contains("Sorted")) sorted = tag.getLong("Sorted");
    }
}
