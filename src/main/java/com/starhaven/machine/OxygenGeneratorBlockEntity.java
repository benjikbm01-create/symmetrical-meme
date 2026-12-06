package com.starhaven.machine;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.data.DataVersions;
import com.starhaven.item.WaterCanisterItem;
import com.starhaven.oxygen.OxygenGrid;
import com.starhaven.oxygen.OxygenGrids;
import com.starhaven.oxygen.OxygenNode;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Oxygen Generator: splits water into oxygen with electricity (Earth: compresses the open air instead, no water
 * needed). Water comes from a Water Canister, Water Bucket, Ice Crystals or ice in its water slot, or straight from a
 * touching Water Extractor. Output goes into its own 1,000-unit buffer, then over the oxygen network into storage tanks,
 * distributors, refill stations and docks; a portable tank in its second slot is filled from the buffer. It stops
 * without water, without power, when there is no room for its output, or when switched off.
 */
public class OxygenGeneratorBlockEntity extends PoweredBlockEntity implements WorldlyContainer, MenuProvider, OxygenNode {

    public static final int BUFFER = 1_000;
    public static final int WATER_TANK = 16;
    public static final int SLOT_WATER = 0, SLOT_TANK = 1;

    public enum Status { RUNNING, NO_WATER, NO_POWER, FULL, DISABLED }

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    // client-side compressor fan state (the renderer integrates the angle; never read on the server, never saved)
    public float fanAngle, fanSpeed;
    public double fanTime = -1;
    private Status status = Status.FULL;
    private boolean enabled = true;
    private int water;
    /** O₂ still to be split from the water unit already taken. */
    private int waterLeft;
    private int buffer;
    /** Twentieths of an O₂ unit made so far this second. */
    private int progress;
    private int rate;
    private int networkStored;
    private int networkCapacity;
    private long gridGen;
    private long gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> status.ordinal();
                case 1 -> water;
                case 2 -> WATER_TANK;
                case 3 -> buffer;
                case 4 -> BUFFER;
                case 5 -> rate;
                case 6 -> networkStored & 0x7FFF;
                case 7 -> networkStored >>> 15;
                case 8 -> networkCapacity & 0x7FFF;
                case 9 -> networkCapacity >>> 15;
                case 10 -> airIntake() ? 1 : 0;
                case 11 -> enabled ? 1 : 0;
                case 12 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 13 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                case 14 -> StarhavenConfig.GENERATOR_POWER.get();
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 15; }
    };

    public OxygenGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OXYGEN_GENERATOR, pos, state);
    }

    /** On a planet with breathable air (Earth) the generator compresses the air itself: no water needed. */
    public boolean airIntake() {
        return level != null && Planets.of(level.dimension()).map(p -> p.breathable()).orElse(true) && !Planets.isInterior(level);
    }

    public boolean enabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
        setChanged();
    }

    // ------------------------------------------------------------------ water

    /** Water units one item in the water slot gives (and what it leaves behind). */
    public static int waterValue(ItemStack stack) {
        if (stack.is(ModItems.WATER_CANISTER)) return WaterCanisterItem.water(stack) > 0 ? 1 : 0;
        if (stack.is(Items.WATER_BUCKET)) return 4;
        if (stack.is(ModItems.LUNAR_ICE_CRYSTAL)) return 2;
        if (stack.is(Items.ICE) || stack.is(Items.SNOW_BLOCK)) return 2;
        if (stack.is(Items.PACKED_ICE)) return 6;
        if (stack.is(Items.BLUE_ICE)) return 16;
        return 0;
    }

    public static boolean acceptsWater(ItemStack stack) {
        return stack.is(ModItems.WATER_CANISTER) || stack.is(Items.WATER_BUCKET) || stack.is(ModItems.LUNAR_ICE_CRYSTAL)
            || stack.is(Items.ICE) || stack.is(Items.SNOW_BLOCK) || stack.is(Items.PACKED_ICE) || stack.is(Items.BLUE_ICE);
    }

    private void takeWater(ServerLevel level, BlockPos pos) {
        if (water >= WATER_TANK) return;
        // a touching Water Extractor hands its water over directly
        for (Direction d : Direction.values()) {
            if (water >= WATER_TANK) break;
            if (level.getBlockEntity(pos.relative(d)) instanceof WaterExtractorBlockEntity ex && ex.water() > 0) {
                water += ex.take(WATER_TANK - water);
            }
        }
        ItemStack in = items.get(SLOT_WATER);
        int value = waterValue(in);
        if (value <= 0 || water + value > WATER_TANK) return;
        if (in.is(ModItems.WATER_CANISTER)) {
            WaterCanisterItem.setWater(in, WaterCanisterItem.water(in) - 1);
        } else if (in.is(Items.WATER_BUCKET)) {
            items.set(SLOT_WATER, new ItemStack(Items.BUCKET));
        } else {
            in.shrink(1);
        }
        water += value;
        setChanged();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        OxygenGrid o2 = OxygenGrids.of(level).gridAt(level, pos);
        o2.beginTick(level.getGameTime());
        if (level.getGameTime() % 10 == 0) {
            takeWater(level, pos);
            networkStored = o2.stored();
            networkCapacity = o2.capacity();
        }
        boolean intake = airIntake();
        int perSecond = StarhavenConfig.GENERATOR_RATE.get();
        int power = StarhavenConfig.GENERATOR_POWER.get();
        if (!enabled) {
            status = Status.DISABLED;
        } else if (buffer >= BUFFER) {
            status = Status.FULL;
        } else if (!intake && water <= 0 && waterLeft <= 0) {
            status = Status.NO_WATER;
        } else if (!grid.canDraw(power)) {
            status = Status.NO_POWER;
        } else {
            grid.draw(power);
            status = Status.RUNNING;
            progress += perSecond;
            while (progress >= 20 && buffer < BUFFER) {
                if (!intake) {
                    if (waterLeft <= 0) {
                        if (water <= 0) break;
                        water--;
                        waterLeft = StarhavenConfig.WATER_TO_OXYGEN.get();
                    }
                    waterLeft--;
                }
                progress -= 20;
                buffer++;
            }
            if (progress >= 20) progress = 0;
            setChanged();
        }
        rate = status == Status.RUNNING ? perSecond : 0;
        // first-habitat guide: power reached the generator, it has water (or Earth air), it runs
        if (status != Status.NO_POWER && status != Status.DISABLED) com.starhaven.advancement.Milestones.lifeSupport(level, pos, "ls_power");
        if (intake || water > 0 || waterLeft > 0) com.starhaven.advancement.Milestones.lifeSupport(level, pos, "ls_water");
        if (status == Status.RUNNING) com.starhaven.advancement.Milestones.lifeSupport(level, pos, "ls_generator");
        if (o2.tanks() > 0 && o2.stored() > 0) com.starhaven.advancement.Milestones.lifeSupport(level, pos, "ls_storage");
        // fill a portable tank in the second slot from the buffer
        ItemStack tank = items.get(SLOT_TANK);
        int room = Oxygen.capacity(tank) - Oxygen.stored(tank);
        if (room > 0 && buffer > 0) {
            int move = Math.min(Math.min(room, buffer), Math.max(1, StarhavenConfig.REFILL_RATE.get() / 20));
            buffer -= move;
            Oxygen.setStored(tank, Oxygen.stored(tank) + move);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            setLit(status == Status.RUNNING);
            showContents(level, pos);
        }
    }

    /** Stage 7 model: the water in the glass cell and the buffer bars on the display follow the real contents. */
    private void showContents(ServerLevel level, BlockPos pos) {
        BlockState s = getBlockState();
        if (!s.hasProperty(com.starhaven.block.OxygenGeneratorBlock.WATER)) return;
        int w = com.starhaven.block.OxygenGeneratorBlock.level(water + (waterLeft > 0 ? 1 : 0), WATER_TANK);
        int o = com.starhaven.block.OxygenGeneratorBlock.level(buffer, BUFFER);
        if (s.getValue(com.starhaven.block.OxygenGeneratorBlock.WATER) != w || s.getValue(com.starhaven.block.OxygenGeneratorBlock.OXYGEN) != o) {
            level.setBlock(pos, s.setValue(com.starhaven.block.OxygenGeneratorBlock.WATER, w)
                .setValue(com.starhaven.block.OxygenGeneratorBlock.OXYGEN, o), 3);
        }
    }

    public Status status() {
        return status;
    }

    public int water() {
        return water;
    }

    // ------------------------------------------------------------------ oxygen node

    @Override public int o2Stored() { return buffer; }
    @Override public int o2Capacity() { return BUFFER; }
    @Override public boolean o2Producer() { return true; }

    @Override
    public int o2Take(int amount) {
        int t = Math.max(0, Math.min(amount, buffer));
        if (t > 0) {
            buffer -= t;
            setChanged();
        }
        return t;
    }

    @Override
    public int o2Put(int amount) {
        int a = Math.max(0, Math.min(amount, BUFFER - buffer));
        if (a > 0) {
            buffer += a;
            setChanged();
        }
        return a;
    }

    // ------------------------------------------------------------------ menu, status

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.oxygen." + status.name().toLowerCase())
            .withStyle(status == Status.RUNNING || status == Status.FULL ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.oxygen_generator");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OxygenGeneratorMenu(id, inventory, this, data, this);
    }

    @Override public int getContainerSize() { return 2; }
    @Override public boolean isEmpty() { return items.get(0).isEmpty() && items.get(1).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_WATER ? acceptsWater(stack) : Oxygen.capacity(stack) > 0;
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_WATER, SLOT_TANK}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (slot == SLOT_TANK) return Oxygen.stored(stack) >= Oxygen.capacity(stack);
        return waterValue(stack) == 0;   // empty buckets and canisters come back out
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putBoolean("Enabled", enabled);
        tag.putInt("Water", water);
        tag.putInt("WaterLeft", waterLeft);
        tag.putInt("Buffer", buffer);
        DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        water = Math.max(0, Math.min(WATER_TANK, tag.getInt("Water")));
        waterLeft = Math.max(0, tag.getInt("WaterLeft"));
        buffer = Math.max(0, Math.min(BUFFER, tag.getInt("Buffer")));
        if (DataVersions.read(tag) < DataVersions.FINITE_OXYGEN && Oxygen.capacity(items.get(SLOT_WATER)) > 0) {
            // Before Stage 4 the generator had one slot, for a tank: move it to the tank slot.
            items.set(SLOT_TANK, items.get(SLOT_WATER));
            items.set(SLOT_WATER, ItemStack.EMPTY);
            DataVersions.log("oxygen generator at " + worldPosition.toShortString(), DataVersions.read(tag), "tank moved to the new tank slot");
        }
    }
}
