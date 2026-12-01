package com.starhaven.capstone;

import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.SpaceData;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Capstone #2 (Stage 5): the Interstellar Navigation Array. On a station in any orbit, once the Deep-Space Relay is
 * online, it charts the 40-light-year course to Halcyon: 20 minutes of steady power (200 E/t), pausing whenever it is
 * unloaded. When the chart is done, everyone near the array learns the route ({@link #ROUTE}, a research id, so crews
 * share it), and anyone who visits the array later learns it too. A Wayfarer with an Interstellar Drive and a pilot who
 * knows the route can then make the jump (see {@code Travel}).
 */
public class InterstellarNavArray extends ProcessMachine {

    public static final String ROUTE = "research_interstellar_route";
    public static final int POWER = 200, TICKS = 24_000, NOTIFY_RANGE = 32, VISIT_RANGE = 12;
    public static final String[] STATUSES = {"idle", "working", "no_power", "wrong_place", "no_relay", "charted"};

    private int visitClock;

    public InterstellarNavArray(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INTERSTELLAR_NAV_ARRAY, pos, state, 1);
    }

    public InterstellarNavArray(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return ticks(); }
    @Override protected int extra() { return progress * 100 / ticks(); }

    /** The project's length with the server's {@code capstone.time_percent}. */
    public static int ticks() {
        return Math.max(20, (int) ((long) TICKS * com.starhaven.config.StarhavenConfig.CAPSTONE_TIME_PERCENT.get() / 100));
    }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.INTERSTELLAR_NAV_ARRAY; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "interstellar_nav_array"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    public String statusKey() {
        return status;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (!Planets.isOrbit(level)) {
            status = "wrong_place";
        } else if (progress >= ticks()) {
            status = "charted";
            if (++visitClock % 20 == 0) {   // its own clock: once a second, whoever stands near learns the route
                for (ServerPlayer p : Capstones.near(level, pos, VISIT_RANGE)) teach(p);
            }
        } else if (!SpaceData.get(level.getServer()).relayAligned()) {
            status = "no_relay";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            if (++progress >= ticks()) charted(level, pos);
            if (level.getGameTime() % 100 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, 1.8f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working() || status.equals("charted"));
    }

    private void charted(ServerLevel level, BlockPos pos) {
        com.starhaven.Starhaven.LOG.info("[capstone] Interstellar route charted at {} {}", level.dimension().location(), pos);
        for (ServerPlayer p : Capstones.witnesses(level, pos, NOTIFY_RANGE)) teach(p);
        ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 1.0f, 2.0f);
    }

    /** The route is knowledge: a player learns it once, with a message and the advancement. */
    public static void teach(ServerPlayer p) {
        if (!Discoveries.unlock(p, ROUTE)) return;
        com.starhaven.Starhaven.LOG.info("[capstone] {} learned the route to Halcyon", p.getGameProfile().getName());
        p.displayClientMessage(Component.translatable("message.starhaven.route_charted").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        com.starhaven.advancement.Milestones.award(p, "interstellar_route");
        com.starhaven.guide.Hints.show(p, "interstellar_route");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
