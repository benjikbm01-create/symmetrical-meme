package com.starhaven.automation;

import com.starhaven.block.MachineBlock;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Oxygen;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Auto-Fabricator (Stage 7G): makes one chosen Fabricator blueprint again and again from what it is given. The
 * blueprint is chosen on its screen from those <b>the choosing player has unlocked</b> (checked on the server, exactly
 * as at a Fabricator); ingredients come from its 18-slot input buffer (hoppers and Transfer Nodes fill it with
 * ingredients of that blueprint only) and from inventories touching its top, back and sides. Each run takes
 * {@value #CRAFT_TICKS} ticks at {@value #POWER} E/t; at the end the ingredients are taken all at once in one
 * transaction (if something is missing by then, nothing is taken and nothing is made). Results go to 9 output slots
 * that a hopper below can empty. Oxygen tanks come out empty, as at the Fabricator.
 */
public class AutoFabricatorBlockEntity extends AutoMachine {

    public static final int INPUTS = 18, OUTPUTS = 9;
    public static final int POWER = 40, CRAFT_TICKS = 160;
    public static final int MAX_PARTS = 8;
    public static final String[] STATUSES = {"no_blueprint", "working", "missing", "no_power", "full", "off"};

    @Nullable private String recipeId;
    private String chosenBy = "";
    private int made;
    private final int[] have = new int[MAX_PARTS];

    public AutoFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.AUTO_FABRICATOR_BE, pos, state, INPUTS + OUTPUTS);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "auto_fabricator"; }
    @Override public int power() { return POWER; }
    @Override protected int total() { return CRAFT_TICKS; }
    @Override protected int moreDataCount() { return 2 + MAX_PARTS; }

    @Override
    protected int moreData(int i) {
        if (i == 0) return recipeIndex() + 1;
        if (i == 1) return made;
        return have[i - 2];
    }

    @Nullable
    public FabricatorRecipe recipe() {
        return recipeId == null ? null : FabricatorRecipes.byId(recipeId).orElse(null);
    }

    public int made() {
        return made;
    }

    public String chosenBy() {
        return chosenBy;
    }

    private int recipeIndex() {
        FabricatorRecipe r = recipe();
        return r == null ? -1 : FabricatorRecipes.all().indexOf(r);
    }

    /**
     * Chooses a blueprint for {@code player}: only one they have unlocked (null clears). Returns false (and says why)
     * when it is locked for them.
     */
    public boolean choose(ServerPlayer player, @Nullable FabricatorRecipe r) {
        if (r != null && !r.unlocked(player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries())) {
            player.displayClientMessage(Component.translatable("fabricator.starhaven.locked").withStyle(ChatFormatting.RED), true);
            return false;
        }
        recipeId = r == null ? null : r.id();
        chosenBy = r == null ? "" : player.getGameProfile().getName();
        progress = 0;
        setChanged();
        return true;
    }

    /** Where ingredients are taken from: the input buffer, then the inventories on the top, back and sides. */
    private List<Storage<ItemVariant>> sources(ServerLevel level, BlockPos pos, BlockState state) {
        List<Storage<ItemVariant>> out = new ArrayList<>();
        InventoryStorage own = InventoryStorage.of(this, null);
        out.add(new net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage<>(own.getSlots().subList(0, INPUTS)));
        Direction front = state.getValue(MachineBlock.FACING);
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN || d == front) continue;
            Storage<ItemVariant> s = ItemPorts.neighbour(level, pos, d);
            if (s != null && s.supportsExtraction()) out.add(s);
        }
        return out;
    }

    private void countHave(ServerLevel level, BlockPos pos, BlockState state, FabricatorRecipe r) {
        java.util.Arrays.fill(have, 0);
        List<Storage<ItemVariant>> src = sources(level, pos, state);
        for (int k = 0; k < r.parts().size() && k < MAX_PARTS; k++) {
            FabricatorRecipe.Part part = r.parts().get(k);
            long sum = 0;
            for (Storage<ItemVariant> s : src) {
                for (StorageView<ItemVariant> v : s.nonEmptyViews()) {
                    if (part.matches(v.getResource().toStack())) sum += v.getAmount();
                }
            }
            have[k] = (int) Math.min(Short.MAX_VALUE, sum);
        }
    }

    /** Takes every ingredient in one transaction; false (and nothing taken) if anything is short. */
    private boolean takeParts(ServerLevel level, BlockPos pos, BlockState state, FabricatorRecipe r) {
        List<Storage<ItemVariant>> src = sources(level, pos, state);
        try (Transaction tx = Transaction.openOuter()) {
            for (FabricatorRecipe.Part part : r.parts()) {
                long left = part.count();
                for (Storage<ItemVariant> s : src) {
                    if (left <= 0) break;
                    for (StorageView<ItemVariant> v : s.nonEmptyViews()) {
                        if (left <= 0) break;
                        ItemVariant res = v.getResource();
                        if (!part.matches(res.toStack())) continue;
                        left -= v.extract(res, left, tx);
                    }
                }
                if (left > 0) return false;      // aborted: the transaction closes without committing
            }
            tx.commit();
            return true;
        }
    }

    private ItemStack result(FabricatorRecipe r) {
        ItemStack result = new ItemStack(r.result(), r.count());
        if (Oxygen.capacity(result) > 0) Oxygen.setStored(result, 0);
        if (result.getItem() instanceof com.starhaven.explore.ShelterPackItem) com.starhaven.explore.ShelterPackItem.setOxygen(result, 0);
        return result;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        FabricatorRecipe r = recipe();
        if (r == null) {
            progress = 0;
            setStatus("no_blueprint");
        } else {
            if ((level.getGameTime() + pos.asLong()) % 20 == 0) countHave(level, pos, state, r);
            boolean enough = true;
            for (int k = 0; k < r.parts().size() && k < MAX_PARTS; k++) if (have[k] < r.parts().get(k).count()) enough = false;
            if (!on) {
                setStatus("off");
            } else if (!fits(result(r), INPUTS, INPUTS + OUTPUTS)) {
                setStatus("full");
            } else if (!enough && progress == 0) {
                setStatus("missing");
            } else if (!grid.canDraw(POWER)) {
                setStatus("no_power");
            } else {
                grid.draw(POWER);
                setStatus("working");
                progress += com.starhaven.construction.StationServices.fabricatorBonus(level, pos);   // Stage 7H: a workshop room
                if (++progress >= CRAFT_TICKS) {
                    progress = 0;
                    if (takeParts(level, pos, state, r)) {
                        store(result(r), INPUTS, INPUTS + OUTPUTS);
                        made++;
                        milestone(level, made);
                        ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.4f, 1.6f);
                    } else {
                        setStatus("missing");
                    }
                    countHave(level, pos, state, r);
                }
                setChanged();
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    @Override
    public void button(ServerPlayer player, int id) {
        super.button(player, id);
        if (id == 1) choose(player, null);
        if (id >= 1000) {
            List<FabricatorRecipe> all = FabricatorRecipes.all();
            int i = id - 1000;
            if (i >= 0 && i < all.size()) choose(player, all.get(i));
        }
    }

    // sides: inputs from the top and sides (only this blueprint's ingredients), results out of the bottom
    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] s = new int[side == Direction.DOWN ? OUTPUTS : INPUTS];
        for (int i = 0; i < s.length; i++) s[i] = side == Direction.DOWN ? INPUTS + i : i;
        return s;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= INPUTS) return false;
        FabricatorRecipe r = recipe();
        if (r == null) return false;
        for (FabricatorRecipe.Part p : r.parts()) if (p.matches(stack)) return true;
        return false;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= INPUTS; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.AUTO_FABRICATOR_MENU, id, inventory, AutomationContent.AUTOFAB_SPEC, this,
            new net.minecraft.world.SimpleContainer(1), data(), this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (recipeId != null) tag.putString("Recipe", recipeId);
        tag.putString("ChosenBy", chosenBy);
        tag.putInt("Made", made);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        recipeId = tag.contains("Recipe") ? tag.getString("Recipe") : null;
        chosenBy = tag.getString("ChosenBy");
        made = tag.getInt("Made");
    }
}
