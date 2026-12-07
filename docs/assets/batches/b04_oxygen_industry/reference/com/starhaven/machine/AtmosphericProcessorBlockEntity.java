package com.starhaven.machine;

import com.starhaven.item.WaterCanisterItem;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Atmospheric Processor: breathes in Mars' carbon dioxide and, with water and power, makes rocket propellant — one
 * Fuel Canister (or 100 fuel straight into a touching Fuel Storage Tank) per 4 water and 10 s at 40 E/t. Works only
 * on Mars' surface under open sky. Water comes from Ice Crystals or Water Canisters in its slot, or from a touching
 * Water Extractor. This is how you refuel for the journey home.
 */
public class AtmosphericProcessorBlockEntity extends ProcessMachine {

    public static final int POWER_PER_TICK = 40;
    public static final int TICKS = 200;
    public static final int WATER_PER_CANISTER = 4;
    public static final int TANK = 20;
    private int water;

    public AtmosphericProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ATMOSPHERIC_PROCESSOR, pos, state, 2);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.LUNAR_ICE_CRYSTAL) || stack.is(ModItems.WATER_CANISTER);
    }

    public static final String[] STATUSES = {"idle", "working", "not_on_mars", "no_sky", "no_water", "no_power", "output_full"};
    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return water; }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.ATMOSPHERIC_PROCESSOR; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "atmospheric_processor"; }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        // take on water
        if (water < TANK) {
            ItemStack in = items.get(0);
            if (in.is(ModItems.LUNAR_ICE_CRYSTAL) && water <= TANK - 2) {
                in.shrink(1);
                water += 2;
            } else if (in.is(ModItems.WATER_CANISTER) && WaterCanisterItem.water(in) > 0) {
                WaterCanisterItem.setWater(in, WaterCanisterItem.water(in) - 1);
                water++;
            }
            for (Direction d : Direction.values()) {
                if (water >= TANK) break;
                if (level.getBlockEntity(pos.relative(d)) instanceof WaterExtractorBlockEntity ex) water += ex.take(TANK - water);
            }
        }
        ItemStack out = items.get(1);
        FuelTankBlockEntity tank = adjacentTank(level, pos);
        boolean room = tank != null && tank.fuel() + 100 <= FuelTankBlockEntity.CAPACITY
            || out.isEmpty() || out.is(ModItems.FUEL_CANISTER) && out.getCount() < out.getMaxStackSize();
        if (!Planets.isMars(level) || Planets.isOrbit(level)) {
            status = "not_on_mars";
        } else if (!level.canSeeSky(pos.above())) {
            status = "no_sky";
        } else if (water < WATER_PER_CANISTER && progress == 0) {
            status = water == 0 && items.get(0).isEmpty() ? "idle" : "no_water";
        } else if (!room) {
            status = "output_full";
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = "no_power";
        } else {
            grid.draw(POWER_PER_TICK);
            status = "working";
            if (progress == 0) water -= WATER_PER_CANISTER;
            if (++progress >= TICKS) {
                progress = 0;
                if (tank != null && tank.fuel() + 100 <= FuelTankBlockEntity.CAPACITY) tank.add(100);
                else if (out.isEmpty()) items.set(1, new ItemStack(ModItems.FUEL_CANISTER));
                else out.grow(1);
                ModSounds.play(level, pos, ModSounds.REFUEL, 0.6f, 1.2f);
            }
        }
        setChanged();
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    private static FuelTankBlockEntity adjacentTank(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(pos.relative(d)) instanceof FuelTankBlockEntity t) return t;
        }
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Water", water);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = tag.getInt("Water");
    }
}
