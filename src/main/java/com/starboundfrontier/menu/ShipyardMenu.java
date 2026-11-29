package com.starboundfrontier.menu;

import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import com.starboundfrontier.registry.SBMenus;
import com.starboundfrontier.spacecraft.HullClass;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.travel.FlightController;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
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

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Shipyard Console menu. Its five slots mirror the serviced rocket's loadout (engine + four modules). The rocket is
 * the single source of truth: every slot change is validated and committed to the rocket immediately, the mirror is
 * never returned to the player on close, and pickups are refused unless the mirror still matches the rocket. Only one
 * shipyard session per rocket is allowed. Together these rule out component duplication.
 */
public class ShipyardMenu extends AbstractContainerMenu {

    public static final int SLOTS = 1 + HullClass.MAX_MODULE_SLOTS;
    private static final Map<Rocket, ShipyardMenu> ACTIVE = new WeakHashMap<>();

    public record OpenData(BlockPos pos, int rocketId, int tier, boolean inOrbit) {
        public static final StreamCodec<ByteBuf, OpenData> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenData::pos,
            ByteBufCodecs.VAR_INT, OpenData::rocketId,
            ByteBufCodecs.VAR_INT, OpenData::tier,
            ByteBufCodecs.BOOL, OpenData::inOrbit,
            OpenData::new);
    }

    // Data slots (synced as shorts): energy / 100, fuel mB / 10
    private static final int DATA_ENERGY = 0;
    private static final int DATA_FUEL = 1;

    private final Container mirror;
    private final ContainerData data;
    private final BlockPos pos;
    private final int tier;
    private final boolean inOrbit;
    @Nullable private final ShipyardConsoleBlockEntity console;
    @Nullable private final Rocket rocket;
    @Nullable private final Player owner;
    private boolean syncing;
    private long lastRefusal;

    /** Client constructor (from the open-screen packet). */
    public ShipyardMenu(int id, Inventory inventory, OpenData open) {
        this(id, inventory, open.pos(), open.tier(), open.inOrbit(), null, null, new SimpleContainerData(2));
    }

    public static ShipyardMenu server(int id, Inventory inventory, ShipyardConsoleBlockEntity console, Rocket rocket) {
        ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_ENERGY -> (int) Math.min(Short.MAX_VALUE, console.energy().getStoredAmount() / 100);
                    case DATA_FUEL -> (int) Math.min(Short.MAX_VALUE, FlightController.fuelMb(rocket) / 10);
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 2;
            }
        };
        ShipyardMenu menu = new ShipyardMenu(id, inventory, console.getBlockPos(), rocket.tier(), console.inOrbit(), console, rocket, data);
        ACTIVE.put(rocket, menu);
        return menu;
    }

    private ShipyardMenu(int id, Inventory inventory, BlockPos pos, int tier, boolean inOrbit,
                         @Nullable ShipyardConsoleBlockEntity console, @Nullable Rocket rocket, ContainerData data) {
        super(SBMenus.SHIPYARD, id);
        this.pos = pos;
        this.tier = tier;
        this.inOrbit = inOrbit;
        this.console = console;
        this.rocket = rocket;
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
        if (rocket != null) {
            syncing = true;
            SpacecraftLoadout loadout = SpacecraftHolder.of(rocket).sbf$getLoadout();
            for (int i = 0; i < SLOTS; i++) {
                Item item = loadout.get(i);
                mirror.setItem(i, item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item));
            }
            syncing = false;
        }

        addSlot(new ComponentSlot(0, 26, 44));
        for (int i = 1; i < SLOTS; i++) addSlot(new ComponentSlot(i, 62 + (i - 1) * 22, 44));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public static boolean isBeingServiced(Rocket rocket) {
        return ACTIVE.containsKey(rocket);
    }

    // ------------------------------------------------------------------ accessors used by the screen

    public int tier() {
        return tier;
    }

    public boolean inOrbit() {
        return inOrbit;
    }

    public BlockPos pos() {
        return pos;
    }

    public long energy() {
        return console != null ? console.energy().getStoredAmount() : data.get(DATA_ENERGY) * 100L;
    }

    public long fuelMb() {
        return rocket != null ? FlightController.fuelMb(rocket) : data.get(DATA_FUEL) * 10L;
    }

    /** The loadout as currently shown in the slots (live preview on the client). */
    public SpacecraftLoadout mirrorLoadout() {
        SpacecraftLoadout loadout = SpacecraftLoadout.EMPTY;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = mirror.getItem(i);
            loadout = loadout.with(i, stack.isEmpty() ? Items.AIR : stack.getItem());
        }
        return loadout;
    }

    // ------------------------------------------------------------------ server authority

    private boolean rocketValid() {
        if (rocket == null) return true; // client side: server decides
        return rocket.isAlive() && !rocket.isLaunching() && !rocket.hasLaunched() && !rocket.isVehicle()
            && rocket.distanceToSqr(pos.getCenter()) <= Math.pow(ShipyardConsoleBlockEntity.SERVICE_RANGE + 2, 2);
    }

    private boolean mirrorMatchesRocket() {
        return rocket == null || SpacecraftHolder.of(rocket).sbf$getLoadout().equals(mirrorLoadout());
    }

    private void refuse(Component reason) {
        if (owner instanceof ServerPlayer player && player.level().getGameTime() - lastRefusal > 10) {
            lastRefusal = player.level().getGameTime();
            player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
        }
    }

    /** Writes the mirror into the rocket and charges the console for each changed slot. */
    private void commit() {
        if (rocket == null || console == null) return;
        SpacecraftHolder holder = SpacecraftHolder.of(rocket);
        SpacecraftLoadout before = holder.sbf$getLoadout();
        SpacecraftLoadout after = mirrorLoadout();
        if (before.equals(after)) return;
        if (!rocketValid()) {
            // Cannot happen through normal slot rules; restore the mirror and give back anything just placed.
            for (int i = 0; i < SLOTS; i++) {
                if (after.get(i) != Items.AIR && after.get(i) != before.get(i) && owner != null) {
                    owner.getInventory().placeItemBackInInventory(new ItemStack(after.get(i)));
                }
            }
            resyncMirror();
            return;
        }
        long cost = 0;
        for (int i = 0; i < SLOTS; i++) {
            if (before.get(i) == after.get(i)) continue;
            cost += ShipyardRules.energyCost(before.get(i)) + ShipyardRules.energyCost(after.get(i));
        }
        console.energy().extract(Math.min(cost, console.energy().getStoredAmount()), false);
        console.setChanged();
        holder.sbf$setLoadout(after);
    }

    private void resyncMirror() {
        if (rocket == null) return;
        syncing = true;
        SpacecraftLoadout loadout = SpacecraftHolder.of(rocket).sbf$getLoadout();
        for (int i = 0; i < SLOTS; i++) {
            Item item = loadout.get(i);
            mirror.setItem(i, item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item));
        }
        syncing = false;
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        if (console == null) return true;
        return !console.isRemoved() && player.distanceToSqr(pos.getCenter()) <= 64 && rocketValid();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (rocket != null && ACTIVE.get(rocket) == this) ACTIVE.remove(rocket);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, SLOTS, false)) return ItemStack.EMPTY;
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
            return ShipyardRules.slotAvailable(index, tier);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!rocketValid() || !mirrorMatchesRocket()) return false;
            Optional<Component> reason = ShipyardRules.canInstall(stack, index, tier, inOrbit, energy());
            reason.ifPresent(ShipyardMenu.this::refuse);
            return reason.isEmpty();
        }

        @Override
        public boolean mayPickup(Player player) {
            if (!hasItem()) return false;
            if (!rocketValid() || !mirrorMatchesRocket()) {
                if (rocket != null) resyncMirror();
                return false;
            }
            SpacecraftLoadout after = mirrorLoadout().with(index, Items.AIR);
            Optional<Component> reason = ShipyardRules.canRemove(getItem().getItem(), tier, inOrbit, energy(), fuelMb(), after);
            reason.ifPresent(ShipyardMenu.this::refuse);
            return reason.isEmpty();
        }
    }
}
