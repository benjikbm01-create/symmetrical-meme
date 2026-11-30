package com.starboundfrontier.menu;

import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.registry.SBMenus;
import com.starboundfrontier.ship.ShipPanelMenu;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.ShipTarget;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Spacecraft assembly menu of the Shipyard Console. Its slots mirror the serviced ship's engine mount and bays (typed by
 * the hull). The ship (Ad Astra rocket entity or crewed record) is the single source of truth: every change is validated
 * and committed immediately, the mirror is never handed to the player on close, pickups are refused if the mirror
 * diverges, and only one session per ship is allowed. Buttons: 0 = minor repair (Spare Parts Kit), 1 = full overhaul
 * (orbital consoles only).
 */
public class ShipyardMenu extends AbstractContainerMenu {

    public static final int SLOTS = HullType.MAX_BAYS;
    private static final Map<Object, ShipyardMenu> ACTIVE = new IdentityHashMap<>();

    public record OpenData(BlockPos pos, String hull, boolean inOrbit, String shipName) {
        public static final StreamCodec<ByteBuf, OpenData> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenData::pos,
            ByteBufCodecs.STRING_UTF8, OpenData::hull,
            ByteBufCodecs.BOOL, OpenData::inOrbit,
            ByteBufCodecs.STRING_UTF8, OpenData::shipName,
            OpenData::new);
    }

    // data: 0 energy/100, 1 fuel/10, 2.. condition per slot
    private static final int DATA_ENERGY = 0;
    private static final int DATA_FUEL = 1;
    private static final int DATA_COND = 2;

    private final Container mirror;
    private final ContainerData data;
    private final OpenData open;
    private final HullType hull;
    @Nullable private final ShipyardConsoleBlockEntity console;
    @Nullable private final ShipTarget target;
    @Nullable private final Object targetKey;
    @Nullable private final Player owner;
    private boolean syncing;
    private long lastRefusal;

    /** Client constructor. */
    public ShipyardMenu(int id, Inventory inventory, OpenData open) {
        this(id, inventory, open, null, null, null, new SimpleContainerData(DATA_COND + SLOTS));
    }

    public static ShipyardMenu server(int id, Inventory inventory, ShipyardConsoleBlockEntity console, ShipTarget target, Object key) {
        ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                if (index == DATA_ENERGY) return (int) Math.min(Short.MAX_VALUE, console.energy().getStoredAmount() / 100);
                if (index == DATA_FUEL) return (int) Math.min(Short.MAX_VALUE, target.fuelMb() / 10);
                return target.loadout().conditionOf(index - DATA_COND);
            }

            @Override public void set(int index, int value) {}
            @Override public int getCount() { return DATA_COND + SLOTS; }
        };
        OpenData open = new OpenData(console.getBlockPos(), target.hull().id(), console.inOrbit(), target.displayName().getString());
        ShipyardMenu menu = new ShipyardMenu(id, inventory, open, console, target, key, data);
        ACTIVE.put(key, menu);
        return menu;
    }

    private ShipyardMenu(int id, Inventory inventory, OpenData open, @Nullable ShipyardConsoleBlockEntity console,
                         @Nullable ShipTarget target, @Nullable Object key, ContainerData data) {
        super(SBMenus.SHIPYARD, id);
        this.open = open;
        this.hull = HullType.byId(open.hull()).orElse(HullType.BASIC_1);
        this.console = console;
        this.target = target;
        this.targetKey = key;
        this.owner = inventory.player;
        this.data = data;
        this.mirror = new SimpleContainer(SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!syncing) ShipyardMenu.this.commit();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        };
        if (target != null) {
            syncing = true;
            SpacecraftLoadout loadout = target.loadout();
            for (int i = 0; i < SLOTS; i++) mirror.setItem(i, stackFor(loadout, i));
            syncing = false;
        }
        for (int i = 0; i < SLOTS; i++) {
            int[] xy = slotPosition(i);
            addSlot(new ComponentSlot(i, xy[0], xy[1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 26 + col * 18, 156 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 26 + col * 18, 214));
        addDataSlots(data);
    }

    /** The item form of an installed component: carries its wear, so removing and refitting never repairs it. */
    private static ItemStack stackFor(SpacecraftLoadout loadout, int slot) {
        Item item = loadout.get(slot);
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        int condition = loadout.conditionOf(slot);
        if (condition < SpacecraftLoadout.FULL) stack.set(SBDataComponents.CONDITION, condition);
        return stack;
    }

    private static int conditionOf(ItemStack stack) {
        return stack.getOrDefault(SBDataComponents.CONDITION, SpacecraftLoadout.FULL);
    }

    /**
     * Applies a slot change to the loadout keeping wear honest: the installed part brings its own condition, and on a
     * basic hull the stock engine's condition is remembered while another engine is fitted over it.
     */
    private SpacecraftLoadout change(SpacecraftLoadout before, SpacecraftLoadout after, int slot, ItemStack stack) {
        Item item = stack.isEmpty() ? Items.AIR : stack.getItem();
        boolean stock = slot == 0 && hull.hasStockEngine();
        if (stock && before.get(0) == Items.AIR && item != Items.AIR) {
            after = after.withCondition(SpacecraftLoadout.STOCK_ENGINE, before.conditionOf(0));
        }
        after = after.with(slot, item);
        if (item != Items.AIR) return after.withCondition(slot, conditionOf(stack));
        if (stock) return after.withCondition(0, before.get(0) == Items.AIR ? before.conditionOf(0) : before.conditionOf(SpacecraftLoadout.STOCK_ENGINE));
        return after;
    }

    /** Engine mount on the left, bays in a 4-wide grid. */
    public static int[] slotPosition(int index) {
        if (index == 0) return new int[]{14, 46};
        int b = index - 1;
        return new int[]{48 + (b % 4) * 24, 30 + (b / 4) * 32};
    }

    public static boolean isBeingServiced(Object key) {
        return ACTIVE.containsKey(key);
    }

    // ------------------------------------------------------------------ accessors for the screen

    public HullType hull() { return hull; }
    public boolean inOrbit() { return open.inOrbit(); }
    public String shipName() { return open.shipName(); }
    public BlockPos pos() { return open.pos(); }

    public long energy() {
        return console != null ? console.energy().getStoredAmount() : data.get(DATA_ENERGY) * 100L;
    }

    public long fuelMb() {
        return target != null ? target.fuelMb() : data.get(DATA_FUEL) * 10L;
    }

    public int condition(int slot) {
        return target != null ? target.loadout().conditionOf(slot) : data.get(DATA_COND + slot);
    }

    public SpacecraftLoadout mirrorLoadout() {
        SpacecraftLoadout loadout = target != null ? target.loadout() : SpacecraftLoadout.EMPTY;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = mirror.getItem(i);
            Item item = stack.isEmpty() ? Items.AIR : stack.getItem();
            if (loadout.get(i) != item) loadout = change(loadout, loadout, i, stack);
        }
        if (target == null) {
            for (int i = 0; i < SLOTS; i++) loadout = loadout.withCondition(i, data.get(DATA_COND + i));
        }
        return loadout;
    }

    // ------------------------------------------------------------------ server authority

    private boolean targetValid() {
        return target == null || target.serviceable();
    }

    private boolean mirrorMatchesTarget() {
        if (target == null) return true;
        SpacecraftLoadout loadout = target.loadout();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = mirror.getItem(i);
            if ((stack.isEmpty() ? Items.AIR : stack.getItem()) != loadout.get(i)) return false;
        }
        return true;
    }

    private void refuse(Component reason) {
        if (owner instanceof ServerPlayer player && player.level().getGameTime() - lastRefusal > 10) {
            lastRefusal = player.level().getGameTime();
            player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
        }
    }

    private void commit() {
        if (target == null || console == null) return;
        SpacecraftLoadout before = target.loadout();
        SpacecraftLoadout after = before;
        long cost = 0;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = mirror.getItem(i);
            Item item = stack.isEmpty() ? Items.AIR : stack.getItem();
            if (item == before.get(i)) continue;
            cost += ShipyardRules.energyCost(before.get(i)) + ShipyardRules.energyCost(item);
            after = change(before, after, i, stack);
        }
        if (after == before) return;
        if (!targetValid()) {
            for (int i = 0; i < SLOTS; i++) {
                if (after.get(i) != Items.AIR && after.get(i) != before.get(i) && owner != null) {
                    owner.getInventory().placeItemBackInInventory(mirror.getItem(i).copy());
                }
            }
            resyncMirror();
            return;
        }
        console.energy().extract(Math.min(cost, console.energy().getStoredAmount()), false);
        console.setChanged();
        target.setLoadout(after);
        target.clearCourse();
        if (owner != null) owner.level().playSound(null, console.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.4f);
    }

    private void resyncMirror() {
        if (target == null) return;
        syncing = true;
        SpacecraftLoadout loadout = target.loadout();
        for (int i = 0; i < SLOTS; i++) mirror.setItem(i, stackFor(loadout, i));
        syncing = false;
        broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (target == null || console == null || !(player instanceof ServerPlayer sp) || !targetValid()) return false;
        boolean done = id == 0 ? ShipPanelMenu.minorRepair(sp, hull, target.loadout(), target::setLoadout) : id == 1 && overhaul(sp);
        if (done) resyncMirror(); // the mirror stacks carry condition: refresh them after a repair
        return done;
    }

    /** Orbital shipyards restore every component to 100 % for energy and two Spare Parts Kits. */
    private boolean overhaul(ServerPlayer player) {
        if (!console.inOrbit()) {
            refuse(Component.translatable("shipyard.starbound_frontier.overhaul_orbit"));
            return false;
        }
        if (console.energy().getStoredAmount() < ShipyardRules.OVERHAUL_ENERGY) {
            refuse(Component.translatable("shipyard.starbound_frontier.no_energy"));
            return false;
        }
        boolean creative = player.getAbilities().instabuild;
        int kits = player.getInventory().countItem(SBItems.SPARE_PARTS_KIT);
        if (kits < ShipyardRules.OVERHAUL_KITS && !creative) {
            refuse(Component.translatable("shipyard.starbound_frontier.overhaul_kits", ShipyardRules.OVERHAUL_KITS));
            return false;
        }
        if (!creative) {
            int remaining = ShipyardRules.OVERHAUL_KITS;
            for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(SBItems.SPARE_PARTS_KIT)) {
                    int take = Math.min(remaining, s.getCount());
                    s.shrink(take);
                    remaining -= take;
                }
            }
        }
        console.energy().extract(ShipyardRules.OVERHAUL_ENERGY, false);
        SpacecraftLoadout loadout = target.loadout();
        for (int i = 0; i < SpacecraftLoadout.CONDITION_ENTRIES; i++) loadout = loadout.withCondition(i, SpacecraftLoadout.FULL);
        target.setLoadout(loadout);
        player.level().playSound(null, console.getBlockPos(), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, 1);
        player.displayClientMessage(Component.translatable("message.starbound_frontier.repair.overhaul").withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (console == null) return true;
        return !console.isRemoved() && player.distanceToSqr(open.pos().getCenter()) <= 64 && targetValid() && console.inRange(target);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (targetKey != null && ACTIVE.get(targetKey) == this) ACTIVE.remove(targetKey);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private final class ComponentSlot extends Slot {
        private final int index;

        ComponentSlot(int index, int x, int y) {
            super(mirror, index, x, y);
            this.index = index;
        }

        @Override
        public boolean isActive() {
            return ShipyardRules.slotAvailable(hull, index);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!targetValid() || !mirrorMatchesTarget()) return false;
            Optional<Component> reason = ShipyardRules.canInstall(stack, index, hull, open.inOrbit(), energy(), mirrorLoadout());
            // A swap is a removal plus an installation: both must be paid for.
            if (reason.isEmpty() && hasItem()
                && energy() < ShipyardRules.energyCost(stack.getItem()) + ShipyardRules.energyCost(getItem().getItem())) {
                reason = Optional.of(Component.translatable("shipyard.starbound_frontier.no_energy"));
            }
            reason.ifPresent(ShipyardMenu.this::refuse);
            return reason.isEmpty();
        }

        @Override
        public boolean mayPickup(Player player) {
            if (!hasItem()) return false;
            if (!targetValid() || !mirrorMatchesTarget()) {
                if (target != null) resyncMirror();
                return false;
            }
            if (target == null) return true;
            Optional<Component> reason = ShipyardRules.canRemove(getItem().getItem(), index, hull, open.inOrbit(), energy(), target);
            reason.ifPresent(ShipyardMenu.this::refuse);
            return reason.isEmpty();
        }
    }
}
