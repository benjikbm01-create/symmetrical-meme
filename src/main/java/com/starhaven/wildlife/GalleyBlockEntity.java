package com.starhaven.wildlife;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Stage 7F: the Galley's state — four ingredient slots, a bowl slot, the dish — and its cooking. While loaded, whenever
 * the ingredients make a recipe ({@link GalleyRecipes}) and the dish slot has room, it cooks for the recipe's time, then
 * takes the ingredients (and a bowl) and puts out the dish. No fuel, no power: a hob that runs off the base's own
 * supply. It pauses when the chunk unloads (nothing is simulated while away) and keeps exactly one copy of its contents.
 */
public class GalleyBlockEntity extends BlockEntity implements MenuProvider {

    public static final int INPUTS = 4, SLOT_BOWL = 4, SLOT_OUT = 5, SIZE = 6;

    final SimpleContainer items = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            GalleyBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container_stillValid(player);
        }
    };
    private int progress;
    @Nullable private String cooking;

    /** Menu data: 0 progress, 1 total ticks of the current recipe (0 = nothing to cook), 2 recipe index + 1, 3 blocked. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            GalleyRecipes.Recipe r = current();
            return switch (i) {
                case 0 -> progress;
                case 1 -> r == null ? 0 : r.ticks();
                case 2 -> r == null ? 0 : GalleyRecipes.all().indexOf(r) + 1;
                case 3 -> r != null && !fits(r) ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {}

        @Override
        public int getCount() {
            return 4;
        }
    };

    public GalleyBlockEntity(BlockPos pos, BlockState state) {
        super(WildlifeContent.GALLEY_BE, pos, state);
    }

    private boolean Container_stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
            && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
    }

    List<ItemStack> inputs() {
        return List.of(items.getItem(0), items.getItem(1), items.getItem(2), items.getItem(3));
    }

    @Nullable
    public GalleyRecipes.Recipe current() {
        return GalleyRecipes.find(inputs(), items.getItem(SLOT_BOWL));
    }

    private boolean fits(GalleyRecipes.Recipe r) {
        ItemStack out = items.getItem(SLOT_OUT);
        ItemStack result = r.resultStack();
        return out.isEmpty() || ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    public int progress() {
        return progress;
    }

    public SimpleContainer items() {
        return items;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GalleyBlockEntity be) {
        be.tick();
    }

    /** One tick of cooking (also called by the GameTests). */
    public void tick() {
        GalleyRecipes.Recipe r = current();
        boolean lit = false;
        if (r == null || !fits(r)) {
            if (progress != 0 || cooking != null) {
                progress = 0;
                cooking = null;
                setChanged();
            }
        } else {
            if (!r.id().equals(cooking)) {
                cooking = r.id();
                progress = 0;
            }
            lit = true;
            if (++progress >= r.ticks()) {
                finish(r);
                progress = 0;
            }
            setChanged();
        }
        if (level != null && getBlockState().hasProperty(GalleyBlock.LIT) && getBlockState().getValue(GalleyBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(GalleyBlock.LIT, lit), 3);
        }
    }

    private void finish(GalleyRecipes.Recipe r) {
        int[] slots = r.match(inputs(), items.getItem(SLOT_BOWL));
        if (slots == null) return;
        for (int k = 0; k < slots.length; k++) {
            ItemStack in = items.getItem(slots[k]);
            ItemStack remainder = in.getItem().hasCraftingRemainingItem() ? new ItemStack(in.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
            in.shrink(r.parts().get(k).count());
            if (in.isEmpty() && !remainder.isEmpty()) items.setItem(slots[k], remainder);
        }
        if (r.bowl()) items.getItem(SLOT_BOWL).shrink(1);
        ItemStack out = items.getItem(SLOT_OUT);
        if (out.isEmpty()) items.setItem(SLOT_OUT, r.resultStack());
        else out.grow(r.count());
        if (level != null) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.SMOKER_SMOKE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.2f);
        }
        items.setChanged();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.galley");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GalleyMenu(id, inventory, items, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; i++) list.set(i, items.getItem(i));
        ContainerHelper.saveAllItems(tag, list, registries);
        tag.putInt("Progress", progress);
        com.starhaven.data.DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list, registries);
        for (int i = 0; i < SIZE; i++) items.setItem(i, list.get(i));
        progress = tag.getInt("Progress");
    }

    /** Whether a stack belongs in the bowl slot. */
    public static boolean isBowl(ItemStack stack) {
        return stack.is(Items.BOWL);
    }
}
