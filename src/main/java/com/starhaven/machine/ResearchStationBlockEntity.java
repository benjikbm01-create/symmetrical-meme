package com.starhaven.machine;

import com.starhaven.discovery.Discoveries;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.science.Research;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Research Station: put in a sample you found (a probe data core, anorthosite, a rover drive unit…). With power it
 * analyses it in 10 seconds, consumes it and unlocks the research for the person using the station.
 */
public class ResearchStationBlockEntity extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int POWER_PER_TICK = 15;
    public static final int TICKS = 200;

    public enum Status { IDLE, WORKING, NO_POWER, NEED_MORE, BLOCKED, NO_RESEARCHER }

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int progress;
    private Status status = Status.IDLE;
    private long gridGen, gridUse;
    @Nullable private UUID researcher;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> TICKS;
                case 2 -> status.ordinal();
                case 3 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                case 5 -> {
                    Research r = Research.forSample(items.get(0));
                    yield r == null ? 0 : r.ordinal() + 1;
                }
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return ProcessMenu.DATA; }
    };

    public ResearchStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_STATION, pos, state);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        Research r = Research.forSample(items.get(0));
        ServerPlayer player = researcher == null ? null : level.getServer().getPlayerList().getPlayer(researcher);
        if (r == null) {
            status = Status.IDLE;
            progress = 0;
        } else if (player == null) {
            status = Status.NO_RESEARCHER;
        } else if (r.blocker(player) != null) {
            status = Status.BLOCKED;
            progress = 0;
        } else if (items.get(0).getCount() < r.samples) {
            status = Status.NEED_MORE;
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = Status.NO_POWER;
        } else {
            grid.draw(POWER_PER_TICK);
            status = Status.WORKING;
            if (progress % 40 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.25f, 1.2f);
            progress += com.starhaven.construction.StationServices.researchBonus(level, pos);   // Stage 7H: a research room
            if (++progress >= TICKS) {
                progress = 0;
                items.get(0).shrink(r.samples);
                Discoveries.unlock(player, r.id());
                com.starhaven.crew.Crews.researchCompleted(player, r.id());   // Stage 5: shared with the crew
                ModSounds.play(level, pos, ModSounds.RESEARCH_COMPLETE, 1f, 1f);
                player.displayClientMessage(Component.translatable("message.starhaven.research_done", r.title())
                    .withStyle(ChatFormatting.AQUA), false);
                player.displayClientMessage(r.unlocks().copy().withStyle(ChatFormatting.GRAY), false);
            }
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(status == Status.WORKING);
    }

    public Status status() {
        return status;
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.research." + status.name().toLowerCase())
            .withStyle(status == Status.WORKING ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.research_station");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        researcher = player.getUUID(); // whoever works at the station gets the results
        setChanged();
        return new ProcessMenu(ModMenus.RESEARCH_STATION, id, inventory, this, data, s -> Research.forSample(s) != null);
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return items.get(0).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); progress = 0; setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return Research.forSample(stack) != null; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
        if (researcher != null) tag.putUUID("Researcher", researcher);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getInt("Progress");
        researcher = tag.hasUUID("Researcher") ? tag.getUUID("Researcher") : null;
    }
}
