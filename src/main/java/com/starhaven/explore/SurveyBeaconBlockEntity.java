package com.starhaven.explore;

import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Survey Beacon's name and lamp colour (also listed in {@link Waypoints} for the compass and map). */
public class SurveyBeaconBlockEntity extends BlockEntity {

    public static final int[] COLOURS = {0x2FB3A6, 0xF2922E, 0x6FD2E8, 0xE0E64A, 0xE8506A, 0x9C7BFF, 0x7FD06A, 0xF2F4F6};
    private String name = "";
    private int colour;

    public SurveyBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SURVEY_BEACON, pos, state);
    }

    public String name() {
        return name;
    }

    public int colour() {
        return COLOURS[Math.floorMod(colour, COLOURS.length)];
    }

    public int colourIndex() {
        return colour;
    }

    public void set(String name, int colourIndex) {
        this.name = name.length() > 24 ? name.substring(0, 24) : name;
        this.colour = Math.floorMod(colourIndex, COLOURS.length);
        setChanged();
        if (level instanceof ServerLevel sl) {
            Waypoints.get(sl).setBeacon(worldPosition, this.name, colour());
            sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** From the editor screen (validated: the player must be near the beacon). */
    public static void edit(ServerPlayer player, BlockPos pos, String name, int colour) {
        if (player.distanceToSqr(pos.getCenter()) > 64 || !player.level().getBlockState(pos).is(ModBlocks.SURVEY_BEACON)) return;
        if (player.level().getBlockEntity(pos) instanceof SurveyBeaconBlockEntity b) b.set(name.strip(), colour);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Name", name);
        tag.putInt("Colour", colour);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        name = tag.getString("Name");
        colour = tag.getInt("Colour");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
