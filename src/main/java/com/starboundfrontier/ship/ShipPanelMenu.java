package com.starboundfrontier.ship;

import com.starboundfrontier.interior.Interiors;
import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.registry.SBMenus;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import earth.terrarium.adastra.common.utils.FluidUtils;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Ship panel: hatch (outside) or terminal (inside). Service slots pour fuel/oxygen containers into the ship, the cargo
 * grid is the ship's hold (sized when opened), data slots report fuel, power, oxygen and component condition, and
 * button 0 performs a minor repair with a Spare Parts Kit.
 */
public class ShipPanelMenu extends AbstractContainerMenu {

    public record OpenData(UUID ship, String name, String hull, int cargoSlots) {
        public static final StreamCodec<ByteBuf, OpenData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OpenData::ship,
            ByteBufCodecs.STRING_UTF8, OpenData::name,
            ByteBufCodecs.STRING_UTF8, OpenData::hull,
            ByteBufCodecs.VAR_INT, OpenData::cargoSlots,
            OpenData::new);
    }

    public static final int SERVICE_SLOTS = 4;
    public static final int DATA_COUNT = 7 + HullType.MAX_BAYS;
    // data: 0 fuel/10, 1 fuelCap/10, 2 energy/100, 3 energyCap/100, 4 oxygen/10, 5 oxygenCap/10, 6 flags, 7.. condition
    public static final int FLAG_LIFE_SUPPORT = 1;
    public static final int FLAG_IN_TRANSIT = 2;

    private final OpenData open;
    private final Container service = new SimpleContainer(SERVICE_SLOTS);
    private final ContainerData data;
    @Nullable private final SpacecraftRecord record;
    private final int cargoSlots;
    private final int cargoRows;

    /** Client constructor. */
    public ShipPanelMenu(int id, Inventory inventory, OpenData open) {
        this(id, inventory, open, null, new SimpleContainer(Math.max(open.cargoSlots(), 1)), new SimpleContainerData(DATA_COUNT));
    }

    static ShipPanelMenu server(int id, Inventory inventory, SpacecraftRecord record) {
        OpenData open = new OpenData(record.id(), record.name(), record.hull().id(), record.stats().cargoSlots());
        ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                SpacecraftStats s = record.stats();
                return switch (index) {
                    case 0 -> clamp(record.fuelMb() / 10);
                    case 1 -> clamp(s.fuelCapacity() / 10);
                    case 2 -> clamp(record.energy() / 100);
                    case 3 -> clamp(s.batteryCapacity() / 100);
                    case 4 -> clamp(record.oxygenMb() / 10);
                    case 5 -> clamp(s.oxygenCapacity() / 10);
                    case 6 -> (Interiors.lifeSupportOnline(record) ? FLAG_LIFE_SUPPORT : 0) | (record.serviceable() ? 0 : FLAG_IN_TRANSIT);
                    default -> record.loadout().conditionOf(index - 7);
                };
            }

            @Override public void set(int index, int value) {}
            @Override public int getCount() { return DATA_COUNT; }
        };
        return new ShipPanelMenu(id, inventory, open, record, record.cargo(), data);
    }

    private static int clamp(long v) {
        return (int) Math.max(0, Math.min(Short.MAX_VALUE, v));
    }

    private ShipPanelMenu(int id, Inventory inventory, OpenData open, @Nullable SpacecraftRecord record, Container cargo, ContainerData data) {
        super(SBMenus.SHIP_PANEL, id);
        this.open = open;
        this.record = record;
        this.data = data;
        this.cargoSlots = Math.min(open.cargoSlots(), CargoHold.MAX_SLOTS);
        this.cargoRows = (cargoSlots + 8) / 9;

        addSlot(new Slot(service, 0, 8, 20) { @Override public boolean mayPlace(ItemStack s) { return true; } });
        addSlot(new Slot(service, 1, 8, 40) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        addSlot(new Slot(service, 2, 30, 20) { @Override public boolean mayPlace(ItemStack s) { return true; } });
        addSlot(new Slot(service, 3, 30, 40) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        for (int i = 0; i < cargoSlots; i++) {
            final int index = i;
            addSlot(new Slot(cargo, i, 8 + (i % 9) * 18, cargoTop() + (i / 9) * 18) {
                // The hold may shrink while this panel is open (a Cargo Module removed): never fill a slot that no longer exists.
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ShipPanelMenu.this.record == null || index < ShipPanelMenu.this.record.stats().cargoSlots();
                }
            });
        }
        int invTop = cargoTop() + cargoRows * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, invTop + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, invTop + 58));
        addDataSlots(data);
    }

    public static int cargoTop() {
        return 74;
    }

    public OpenData open() { return open; }
    public int cargoRows() { return cargoRows; }
    public int cargoSlots() { return cargoSlots; }
    public int data(int index) { return data.get(index); }

    @Override
    public void broadcastChanges() {
        if (record != null) {
            FluidUtils.moveItemToContainer(service, record.tank(), 0, 1, 0);
            FluidUtils.moveItemToContainer(service, new OxygenTank(record), 2, 3, 0);
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || record == null || !(player instanceof ServerPlayer sp)) return false;
        return minorRepair(sp, record);
    }

    /** Uses one Spare Parts Kit on the most worn installed component (+25 %). Works anywhere. */
    public static boolean minorRepair(ServerPlayer player, SpacecraftRecord record) {
        return minorRepair(player, record.hull(), record.loadout(), record::setLoadout);
    }

    public static boolean minorRepair(ServerPlayer player, HullType hull, SpacecraftLoadout loadout, java.util.function.Consumer<SpacecraftLoadout> apply) {
        int worst = -1;
        for (int slot = 0; slot < hull.bays().size(); slot++) {
            boolean installed = loadout.get(slot) != Items.AIR || (slot == 0 && hull.hasStockEngine());
            if (!installed || loadout.conditionOf(slot) >= SpacecraftLoadout.FULL) continue;
            if (worst < 0 || loadout.conditionOf(slot) < loadout.conditionOf(worst)) worst = slot;
        }
        if (worst < 0) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.repair.nothing").withStyle(ChatFormatting.GREEN), true);
            return false;
        }
        int kit = player.getInventory().findSlotMatchingItem(new ItemStack(SBItems.SPARE_PARTS_KIT));
        if (kit < 0 && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.repair.no_kit").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!player.getAbilities().instabuild) player.getInventory().removeItem(kit, 1);
        apply.accept(loadout.withCondition(worst, loadout.conditionOf(worst) + ShipyardRules.KIT_REPAIR));
        player.level().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("message.starbound_frontier.repair.done").withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) clearContainer(player, service);
    }

    @Override
    public boolean stillValid(Player player) {
        if (record == null) return true;
        if (record.stats().cargoSlots() < cargoSlots) return false; // hold shrank: reopen to see the real hold
        if (Interiors.isInterior(player.level())) return record.equals(Interiors.recordAt(player.getServer(), player.blockPosition()));
        SpacecraftEntity exterior = ShipExterior.find(player.getServer(), record);
        return exterior != null && exterior.level() == player.level() && player.distanceToSqr(exterior) < 100 && record.serviceable();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int cargoEnd = SERVICE_SLOTS + cargoSlots;
        if (index < cargoEnd) {
            if (!moveItemStackTo(stack, cargoEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, SERVICE_SLOTS, cargoEnd, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
