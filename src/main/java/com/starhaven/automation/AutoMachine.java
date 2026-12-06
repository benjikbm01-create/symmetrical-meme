package com.starhaven.automation;

import com.starhaven.data.DataVersions;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Base of the Stage 7G automation machines: an inventory with sided access (hoppers, Transfer Nodes and other mods see
 * exactly the slots a face allows), a status in plain words, an on/off switch, and menu data. Like every Starhaven
 * machine it is a block entity on a power grid that only ticks while its chunk is loaded: no progress while unloaded and
 * no catching up afterwards (no timestamps are kept, only the progress itself).
 *
 * <p>Menu data (shorts): 0 status index, 1 progress, 2 total, 3 grid generation, 4 grid use, 5 this machine's draw
 * (E/t, while it works), 6 on, then {@link #moreData} from index {@link #BASE_DATA}.
 */
public abstract class AutoMachine extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int BASE_DATA = 7;

    protected final NonNullList<ItemStack> items;
    protected String status = "idle";
    protected int progress;
    protected boolean on = true;
    protected long gridGen, gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> statusIndex();
                case 1 -> clampShort(progress);
                case 2 -> clampShort(total());
                case 3 -> clampShort(gridGen);
                case 4 -> clampShort(gridUse);
                case 5 -> power();
                case 6 -> on ? 1 : 0;
                default -> clampShort(moreData(i - BASE_DATA));
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return BASE_DATA + moreDataCount(); }
    };

    protected AutoMachine(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
        this.status = statuses()[0];
    }

    static int clampShort(long v) {
        return (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, v));
    }

    // ------------------------------------------------------------------ what a machine says about itself

    /** Status keys in order (the index is sent to the screen); the first is the idle state. */
    public abstract String[] statuses();

    /** Lang key part: {@code block.starhaven.<key>}, {@code status.starhaven.<key>.<status>}. */
    public abstract String key();

    /** Power this machine draws while it works (E/t). */
    public abstract int power();

    protected int total() {
        return 0;
    }

    protected int moreDataCount() {
        return 0;
    }

    protected int moreData(int i) {
        return 0;
    }

    public String status() {
        return status;
    }

    public int progress() {
        return progress;
    }

    public boolean on() {
        return on;
    }

    public ContainerData data() {
        return data;
    }

    protected boolean working() {
        return status.startsWith("working");
    }

    private int statusIndex() {
        String[] all = statuses();
        for (int i = 0; i < all.length; i++) if (all[i].equals(status)) return i;
        return 0;
    }

    protected void record(PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
    }

    protected void setStatus(String s) {
        if (!s.equals(status)) {
            status = s;
            setChanged();
        }
    }

    /** Switches the machine on or off (the screen's switch; tests and the server check). */
    public void setOn(boolean on) {
        this.on = on;
        setChanged();
        sync();
    }

    /** "Let the Machines Work": everyone near a machine that just did a job (checked on the first and every 16th job). */
    protected void milestone(net.minecraft.server.level.ServerLevel level, int jobs) {
        if (jobs % 16 != 1) return;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(16))) {
            com.starhaven.advancement.Milestones.award(p, "automation");
        }
    }

    /** Menu buttons (validated here, on the server). 0 = on/off for every machine. */
    public void button(ServerPlayer player, int id) {
        if (id == 0) {
            on = !on;
            setChanged();
            sync();
        }
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven." + key() + "." + status, power())
            .withStyle(working() ? ChatFormatting.GREEN : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven." + key());
    }

    @Override
    public abstract @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player);

    /** Stage 7I: the first time a player opens an automation machine, the hint cards that explain the rules. */
    @Override
    public void startOpen(Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        com.starhaven.guide.Hints.show(sp, "automation");
        if (this instanceof ExcavatorBlockEntity) com.starhaven.guide.Hints.show(sp, "excavator");
        if (this instanceof AutoFabricatorBlockEntity) com.starhaven.guide.Hints.show(sp, "auto_fabricator");
    }

    // ------------------------------------------------------------------ client sync (renderers)

    /** Sends the block entity's render data to watching clients (only when something visible changed). */
    protected void sync() {
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** What the client renderer needs; nothing by default. */
    protected void writeSync(CompoundTag tag) {}

    protected void readSync(CompoundTag tag) {}

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("On", on);
        writeSync(tag);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ------------------------------------------------------------------ inventory

    protected boolean fits(ItemStack stack, int from, int to) {
        int left = stack.getCount();
        for (int i = from; i < to && left > 0; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) left -= stack.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(s, stack)) left -= s.getMaxStackSize() - s.getCount();
        }
        return left <= 0;
    }

    /** Whether all of {@code stacks} fit together into slots [from, to). */
    protected boolean fitsAll(java.util.List<ItemStack> stacks, int from, int to) {
        NonNullList<ItemStack> sim = NonNullList.withSize(to - from, ItemStack.EMPTY);
        for (int i = from; i < to; i++) sim.set(i - from, items.get(i).copy());
        for (ItemStack s : stacks) {
            ItemStack left = s.copy();
            for (int i = 0; i < sim.size() && !left.isEmpty(); i++) {
                ItemStack t = sim.get(i);
                if (t.isEmpty()) {
                    sim.set(i, left.copy());
                    left.setCount(0);
                } else if (ItemStack.isSameItemSameComponents(t, left)) {
                    int n = Math.min(left.getCount(), t.getMaxStackSize() - t.getCount());
                    t.grow(n);
                    left.shrink(n);
                }
            }
            if (!left.isEmpty()) return false;
        }
        return true;
    }

    /** Puts {@code stack} into slots [from, to) (stacking first); returns what did not fit. */
    protected ItemStack store(ItemStack stack, int from, int to) {
        ItemStack left = stack.copy();
        for (int i = from; i < to && !left.isEmpty(); i++) {
            ItemStack t = items.get(i);
            if (!t.isEmpty() && ItemStack.isSameItemSameComponents(t, left)) {
                int n = Math.min(left.getCount(), t.getMaxStackSize() - t.getCount());
                t.grow(n);
                left.shrink(n);
            }
        }
        for (int i = from; i < to && !left.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, left.copy());
                left.setCount(0);
            }
        }
        setChanged();
        return left;
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return !isRemoved() && player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Default sided access: every slot from every face, taking only (machines override). */
    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[items.size()];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    // ------------------------------------------------------------------ save

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        DataVersions.write(tag);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
        tag.putBoolean("On", on);
        tag.putString("Status", status);
        writeSync(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            items.clear();
            ContainerHelper.loadAllItems(tag, items, registries);
        }
        if (tag.contains("Progress")) progress = tag.getInt("Progress");
        if (tag.contains("On")) on = tag.getBoolean("On");
        if (tag.contains("Status")) status = tag.getString("Status");
        readSync(tag);
    }
}
