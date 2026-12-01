package com.starhaven.nyx;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Deep Cryo Plant (Stage 6G): the advanced cryogenics of Glacius. It works only in Glacius' deep cold — at or below
 * y {@value #DEEP_COLD_Y}, packed in by at least {@value #ICE_NEEDED} blocks of glacial or deep ice within 2 blocks
 * (it sheds its heat into the ancient ice) — never on Europa, Enceladus or Titan, whose cold is shallower.
 * <ul>
 * <li>3 Cryo Crystals + {@value #POWER} E/t for 20 s → 1 Cryogenic Core (the advanced cooling component);</li>
 * <li>2 Conductive Alloy → 2 Superconductors (twice the Cryo Condenser's yield).</li>
 * </ul>
 * Pauses when its chunk is unloaded, like every machine.
 */
public class DeepCryoPlant extends ProcessMachine {

    public static final String[] STATUSES = {"idle", "working", "no_power", "full", "no_input", "wrong_place", "not_deep", "no_ice"};
    public static final int POWER = 120, TICKS = 400, DEEP_COLD_Y = 40, ICE_NEEDED = 6;

    public record Recipe(int in, Item out, int count) {}

    public static Map<Item, Recipe> recipes() {
        return Map.of(NyxItems.CRYO_CRYSTAL, new Recipe(3, NyxItems.CRYOGENIC_CORE, 1),
            ModItems.CONDUCTIVE_ALLOY, new Recipe(2, ModItems.SUPERCONDUCTOR, 2));
    }

    public static boolean accepts(ItemStack stack) {
        return recipes().containsKey(stack.getItem());
    }

    private int iceCache = -1;
    private long iceChecked = -1000;

    public DeepCryoPlant(BlockPos pos, BlockState state) {
        super(NyxContent.DEEP_CRYO_PLANT_BE, pos, state, 2);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return POWER; }
    @Override protected MenuType<ProcessMenu> menuType() { return NyxContent.DEEP_CRYO_PLANT_MENU; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "deep_cryo_plant"; }

    /** Blocks of glacial or deep ice within 2 blocks of {@code pos}. */
    public static int iceAround(BlockGetter level, BlockPos pos) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            BlockState s = level.getBlockState(p);
            if (s.is(NyxBlocks.GLACIAL_ICE) || s.is(NyxBlocks.DEEP_ICE)) n++;
        }
        return n;
    }

    /** Why the deep cold is not here (a status key), or null when it is: Glacius, deep enough, packed in ice. */
    public static String coldProblem(ResourceKey<Level> dimension, int y, int ice) {
        if (!dimension.equals(Planets.GLACIUS_KEY)) return "wrong_place";
        if (y > DEEP_COLD_Y) return "not_deep";
        if (ice < ICE_NEEDED) return "no_ice";
        return null;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (level.getGameTime() - iceChecked > 100) {
            iceCache = iceAround(level, pos);
            iceChecked = level.getGameTime();
        }
        String why = coldProblem(level.dimension(), pos.getY(), iceCache);
        ItemStack in = items.get(0);
        Recipe r = recipes().get(in.getItem());
        if (why != null) {
            status = why;
        } else if (r == null || in.getCount() < r.in()) {
            status = "no_input";
        } else if (!fits(r.out(), r.count())) {
            status = "full";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            if (++progress >= TICKS) {
                progress = 0;
                in.shrink(r.in());
                ItemStack out = items.get(1);
                if (out.isEmpty()) items.set(1, new ItemStack(r.out(), r.count()));
                else out.grow(r.count());
                for (var p : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, new net.minecraft.world.phys.AABB(pos).inflate(8))) {
                    com.starhaven.advancement.Milestones.award(p, "nyx_deep_cryo");
                }
            }
            if (level.getGameTime() % 60 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, 1.3f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    private boolean fits(Item item, int count) {
        ItemStack out = items.get(1);
        return out.isEmpty() || (out.is(item) && out.getCount() + count <= out.getMaxStackSize());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
