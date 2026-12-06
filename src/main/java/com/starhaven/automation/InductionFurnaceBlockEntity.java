package com.starhaven.automation;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Induction Furnace (Stage 7G): smelts anything a furnace smelts (the game's own smelting recipes, modded ones too)
 * with power instead of fuel, twice as fast as a furnace: half the recipe's time (100 ticks for ore) at
 * {@value #POWER} E/t. Hoppers and Transfer Nodes feed the input from the top and sides and take the result from the
 * bottom, as with a furnace. Experience is kept in it and paid to the player who takes the result (or dropped when it
 * is broken), like a furnace's.
 */
public class InductionFurnaceBlockEntity extends AutoMachine {

    public static final int INPUT = 0, OUTPUT = 1;
    public static final int POWER = 30;
    public static final String[] STATUSES = {"idle", "working", "no_power", "full", "no_recipe", "off"};

    private float experience;
    private int smelted;
    /** What the progress belongs to: a different input starts again from zero (as in a furnace). */
    @Nullable private net.minecraft.world.item.Item cooking;

    public InductionFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.INDUCTION_FURNACE_BE, pos, state, 2);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "induction_furnace"; }
    @Override public int power() { return POWER; }
    @Override protected int moreDataCount() { return 2; }

    @Override
    protected int moreData(int i) {
        return switch (i) {
            case 0 -> smelted;
            case 1 -> Mth.floor(experience);
            default -> 0;
        };
    }

    private int total;

    @Override protected int total() { return total; }

    public int smelted() {
        return smelted;
    }

    public float experience() {
        return experience;
    }

    /** The smelting recipe for a stack (the game's furnace recipes). */
    public static Optional<RecipeHolder<SmeltingRecipe>> recipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        ItemStack in = items.get(INPUT);
        if (in.isEmpty() || in.getItem() != cooking) {
            progress = 0;
            cooking = in.isEmpty() ? null : in.getItem();
        }
        Optional<RecipeHolder<SmeltingRecipe>> r = recipe(level, in);
        if (!on) {
            setStatus("off");
        } else if (in.isEmpty()) {
            progress = 0;
            setStatus("idle");
        } else if (r.isEmpty()) {
            progress = 0;
            setStatus("no_recipe");
        } else {
            SmeltingRecipe recipe = r.get().value();
            ItemStack result = recipe.assemble(new SingleRecipeInput(in), level.registryAccess());
            total = Math.max(20, recipe.getCookingTime() / 2);
            ItemStack out = items.get(OUTPUT);
            boolean room = out.isEmpty() || ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
            if (!room) {
                setStatus("full");
            } else if (!grid.canDraw(POWER)) {
                setStatus("no_power");
            } else {
                grid.draw(POWER);
                setStatus("working");
                if (++progress >= total) {
                    progress = 0;
                    in.shrink(1);
                    if (out.isEmpty()) items.set(OUTPUT, result.copy());
                    else out.grow(result.getCount());
                    experience += recipe.getExperience();
                    smelted++;
                    milestone(level, smelted);
                }
                if (level.getGameTime() % 50 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.3f, 0.9f);
                setChanged();
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    /** Pays the stored experience to a player taking the result. */
    public void payExperience(ServerPlayer player) {
        drop(player.serverLevel(), player.position());
    }

    /** Drops the stored experience as orbs (the furnace was broken, or a player took the result). */
    public void drop(ServerLevel level, Vec3 at) {
        int whole = Mth.floor(experience);
        float frac = experience - whole;
        if (frac > 0 && level.random.nextFloat() < frac) whole++;
        experience = 0;
        if (whole > 0) ExperienceOrb.award(level, at, whole);
        setChanged();
    }

    // sides: top and sides feed the input; the bottom gives the result (as a furnace)
    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? new int[]{OUTPUT} : new int[]{INPUT};
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == INPUT && level != null && recipe(level, stack).isPresent(); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == OUTPUT; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.INDUCTION_FURNACE_MENU, id, inventory, AutomationContent.FURNACE_SPEC, this,
            new net.minecraft.world.SimpleContainer(1), data(), this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Experience", experience);
        tag.putInt("Smelted", smelted);
        tag.putInt("Total", total);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        experience = tag.getFloat("Experience");
        smelted = tag.getInt("Smelted");
        total = tag.getInt("Total");
        cooking = items.get(INPUT).isEmpty() ? null : items.get(INPUT).getItem();   // the saved progress stays its own
    }
}
