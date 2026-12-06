package com.starhaven.capstone;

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
 * Capstone #1 (Stage 5): the Deep-Space Relay. Built on a station in Saturn orbit — the edge of the charted system —
 * it spends 10 minutes of steady power (150 E/t) aligning a high-gain link with Earth. Once aligned, the server's
 * relay is online for good (a world fact, {@link SpaceData#relayAligned()}), which is what an Interstellar Navigation
 * Array needs to chart a course to another star. It pauses whenever its chunk is unloaded or the power fails.
 */
public class DeepSpaceRelay extends ProcessMachine {

    /**
     * Stage 7J: 0 idle, 1 aligning (the dish sweeps), 2 online (locked on Earth): a block state so every client sees
     * it; set with the lit check, twice a second. Old saves load at 0 and catch up at once.
     */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty MODE =
        net.minecraft.world.level.block.state.properties.IntegerProperty.create("mode", 0, 2);

    public static final int POWER = 150, TICKS = 12_000, NOTIFY_RANGE = 32;
    public static final String[] STATUSES = {"idle", "working", "no_power", "wrong_place", "online"};

    public DeepSpaceRelay(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEEP_SPACE_RELAY, pos, state, 1);
    }

    public DeepSpaceRelay(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return ticks(); }
    @Override protected int extra() { return progress * 100 / ticks(); }

    /** The project's length with the server's {@code capstone.time_percent}. */
    public static int ticks() {
        return Math.max(20, (int) ((long) TICKS * com.starhaven.config.StarhavenConfig.CAPSTONE_TIME_PERCENT.get() / 100));
    }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.DEEP_SPACE_RELAY; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "deep_space_relay"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    public String statusKey() {
        return status;
    }

    /** Where a relay can align: Saturn orbit, the outermost station orbit. */
    public static boolean rightPlace(ServerLevel level) {
        return level.dimension().equals(Planets.SATURN_ORBIT_KEY);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        SpaceData data = SpaceData.get(level.getServer());
        if (!rightPlace(level)) {
            status = "wrong_place";
        } else if (progress >= ticks()) {
            status = "online";
            if (!data.relayAligned()) data.setRelayAligned();
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            if (++progress >= ticks()) aligned(level, pos, data);
            if (level.getGameTime() % 80 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.4f, 0.7f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            setLit(working() || status.equals("online"));
            setProperty(MODE, status.equals("online") ? 2 : working() ? 1 : 0);
        }
    }

    private void aligned(ServerLevel level, BlockPos pos, SpaceData data) {
        data.setRelayAligned();
        com.starhaven.Starhaven.LOG.info("[capstone] Deep-Space Relay aligned at {} {}", level.dimension().location(), pos);
        for (ServerPlayer p : Capstones.witnesses(level, pos, NOTIFY_RANGE)) {
            p.displayClientMessage(Component.translatable("message.starhaven.relay_online").withStyle(ChatFormatting.AQUA), false);
            com.starhaven.advancement.Milestones.award(p, "deep_space_relay");
        }
        ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 1.0f, 1.4f);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
