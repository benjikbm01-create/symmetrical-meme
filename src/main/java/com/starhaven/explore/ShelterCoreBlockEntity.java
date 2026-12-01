package com.starhaven.explore;

import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The heart of an inflated Emergency Shelter: its oxygen reserve and where its inside is. */
public class ShelterCoreBlockEntity extends BlockEntity {

    private BlockPos floor = BlockPos.ZERO;
    private int oxygen;

    public ShelterCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHELTER_CORE, pos, state);
    }

    void setup(BlockPos floor, int oxygen) {
        this.floor = floor.immutable();
        this.oxygen = oxygen;
        setChanged();
    }

    public int oxygen() {
        // O₂ units left in the shelter
        return oxygen;
    }

    private AABB inside() {
        return new AABB(floor.offset(-1, 0, -1).getCenter().subtract(0.5, 0.5, 0.5), floor.offset(1, 3, 1).getCenter().add(0.5, 0.5, 0.5));
    }

    /** Is the player's head inside a shelter with air left? (Looks for a core within 3 blocks.) */
    public static boolean shelters(ServerLevel level, Player player) {
        return find(level, player) != null;
    }

    private static ShelterCoreBlockEntity find(ServerLevel level, Player player) {
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        for (BlockPos p : BlockPos.betweenClosed(eye.offset(-2, -3, -2), eye.offset(2, 1, 2))) {
            if (level.getBlockEntity(p) instanceof ShelterCoreBlockEntity c && c.oxygen > 0 && c.inside().contains(player.getEyePosition())) {
                return c;
            }
        }
        return null;
    }

    /** O₂ left in the shelter around the player (0 if none). */
    public static int oxygenAround(ServerLevel level, Player player) {
        ShelterCoreBlockEntity c = find(level, player);
        return c == null ? 0 : c.oxygen;
    }

    /** One second of breathing for one person. */
    public static void breathe(ServerLevel level, Player player) {
        ShelterCoreBlockEntity c = find(level, player);
        if (c != null) {
            c.oxygen = Math.max(0, c.oxygen - 1);
            c.setChanged();
        }
    }

    /** Packs the shelter back into a pack with the oxygen left; the shell disappears. */
    public void pack(ServerLevel level, Player player) {
        for (int x = -2; x <= 2; x++) for (int y = -1; y <= 4; y++) for (int z = -2; z <= 2; z++) {
            BlockPos p = floor.offset(x, y, z);
            if (level.getBlockState(p).is(ModBlocks.SHELTER_WALL)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        ItemStack pack = new ItemStack(ModItems.EMERGENCY_SHELTER_PACK);
        ShelterPackItem.setOxygen(pack, oxygen);
        level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), 3);
        if (!player.getInventory().add(pack)) player.drop(pack, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Floor", NbtUtils.writeBlockPos(floor));
        tag.putInt("Oxygen", oxygen);
        com.starhaven.data.DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        floor = NbtUtils.readBlockPos(tag, "Floor").orElse(worldPosition);
        oxygen = tag.getInt("Oxygen");
        if (com.starhaven.data.DataVersions.read(tag) < com.starhaven.data.DataVersions.FINITE_OXYGEN) {
            int before = oxygen;   // ticks of breathing → O₂ units, in proportion to the old 5-minute reserve
            oxygen = (int) Math.round(com.starhaven.explore.ShelterPackItem.capacity() * Math.min(1.0, before / 6000.0));
            com.starhaven.data.DataVersions.log("shelter at " + worldPosition.toShortString(), 0, before + " ticks -> " + oxygen + " O2");
        }
    }
}
