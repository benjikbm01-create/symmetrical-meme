package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.block.MachineBlock;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.Shipyard;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Flagship Yard: the console of an orbital construction berth for one Odyssey at a time. Someone orders the ship (and
 * names it; they will own it); anyone may then deliver the components of each stage, which leave their inventory the
 * moment the yard counts them (and drop again if the yard is broken before the ship is commissioned). After the last
 * stage the yard builds, counting only while a player is within {@link FlagshipYard#PRESENCE_RANGE} blocks; then the
 * Odyssey is commissioned at a free point beside the yard and the yard is ready for another order.
 */
public class FlagshipYardBlockEntity extends BlockEntity implements MachineBlock.TickingMachine {

    private int stage;
    private int[][] delivered = fresh();
    @Nullable private UUID orderer;
    private String ordererName = "", shipName = "", lastBuilt = "";
    private int progress;
    private final Set<String> contributors = new LinkedHashSet<>();
    private boolean blocked;

    public FlagshipYardBlockEntity(BlockPos pos, BlockState state) {
        super(OdysseyBlocks.FLAGSHIP_YARD_BE, pos, state);
    }

    private static int[][] fresh() {
        int[][] d = new int[FlagshipYard.STAGES.size()][];
        for (int i = 0; i < d.length; i++) d[i] = new int[FlagshipYard.STAGES.get(i).parts().size()];
        return d;
    }

    // ------------------------------------------------------------------ state for the panel and tests

    public int stage() { return stage; }
    public boolean ordered() { return orderer != null; }
    public boolean building() { return orderer != null && stage >= FlagshipYard.STAGES.size(); }
    public int progress() { return progress; }
    public int delivered(int stage, int part) { return delivered[stage][part]; }
    public String shipName() { return shipName; }
    public String ordererName() { return ordererName; }
    @Nullable public UUID orderer() { return orderer; }
    public String lastBuilt() { return lastBuilt; }
    public Set<String> contributors() { return contributors; }
    public boolean blocked() { return blocked; }

    /** Why the yard cannot take an order or work here, or null. */
    @Nullable
    public Component problem(@Nullable ServerPlayer player) {
        if (!(level instanceof ServerLevel s)) return null;
        if (!Planets.isOrbit(s)) return Component.translatable("odyssey.starhaven.yard_orbit_only");
        if (player != null && !player.getAbilities().instabuild && !Discoveries.knows(player, FlagshipYard.RESEARCH)) {
            return Component.translatable("shipyard.starhaven.needs_research", Component.translatable("research.starhaven." + FlagshipYard.RESEARCH));
        }
        if (parking(s) == null) return Component.translatable("odyssey.starhaven.yard_no_space");
        return null;
    }

    /** Where the new ship will lie: alongside the yard, 40 blocks out in the direction the console faces. */
    public float parkYaw() {
        return getBlockState().getValue(MachineBlock.FACING).getClockWise().toYRot();
    }

    public Vec3 preferredPoint() {
        Direction f = getBlockState().getValue(MachineBlock.FACING);
        return new Vec3(worldPosition.getX() + 0.5 + f.getStepX() * 40, worldPosition.getY() - 6, worldPosition.getZ() + 0.5 + f.getStepZ() * 40);
    }

    @Nullable
    public Vec3 parking(ServerLevel level) {
        return Odysseys.findParking(level, preferredPoint(), parkYaw(), null);
    }

    // ------------------------------------------------------------------ actions

    public Component order(ServerPlayer player, String name) {
        if (orderer != null) return Component.translatable("odyssey.starhaven.yard_busy", shipName, ordererName).withStyle(ChatFormatting.GOLD);
        Component why = problem(player);
        if (why != null) return why.copy().withStyle(ChatFormatting.RED);
        begin(player.getUUID(), player.getGameProfile().getName(), name);
        return Component.translatable("odyssey.starhaven.yard_ordered", shipName).withStyle(ChatFormatting.GREEN);
    }

    /** Starts an order (after {@link #order}'s checks): the ship's name and its future owner. */
    public void begin(UUID owner, String ownerName, String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) n = "Odyssey";
        orderer = owner;
        ordererName = ownerName;
        shipName = n.substring(0, Math.min(32, n.length()));
        stage = 0;
        delivered = fresh();
        progress = 0;
        contributors.clear();
        changed();
        Starhaven.LOG.info("[odyssey] {} ordered '{}' at the yard {}", ordererName, shipName, worldPosition);
    }

    /** Takes what the current stage still needs from the player's inventory (all or part). */
    public Component deliver(ServerPlayer player) {
        if (orderer == null) return Component.translatable("odyssey.starhaven.yard_no_order").withStyle(ChatFormatting.GOLD);
        if (building()) return Component.translatable("odyssey.starhaven.yard_all_delivered").withStyle(ChatFormatting.GOLD);
        FlagshipYard.Stage st = FlagshipYard.STAGES.get(stage);
        int moved = 0;
        for (int i = 0; i < st.parts().size(); i++) {
            Shipyard.Part part = st.parts().get(i);
            int need = part.count() - delivered[stage][i];
            if (need <= 0) continue;
            int took = player.getAbilities().instabuild ? need : take(player, part.item(), need);
            delivered[stage][i] += took;
            moved += took;
        }
        if (moved == 0) return Component.translatable("odyssey.starhaven.yard_nothing", st.title()).withStyle(ChatFormatting.GOLD);
        contributors.add(player.getGameProfile().getName());
        Component msg = Component.translatable("odyssey.starhaven.yard_delivered", moved, st.title()).withStyle(ChatFormatting.GREEN);
        if (stageDone(stage)) {
            stage++;
            if (level != null) level.playSound(null, worldPosition, ModSounds.BUILD_MODULE, SoundSource.BLOCKS, 1.2f, 0.7f);
            msg = building() ? Component.translatable("odyssey.starhaven.yard_build_started", shipName).withStyle(ChatFormatting.AQUA)
                : Component.translatable("odyssey.starhaven.yard_stage_done", st.title(), FlagshipYard.STAGES.get(stage).title()).withStyle(ChatFormatting.AQUA);
        }
        changed();
        return msg;
    }

    private boolean stageDone(int s) {
        FlagshipYard.Stage st = FlagshipYard.STAGES.get(s);
        for (int i = 0; i < st.parts().size(); i++) if (delivered[s][i] < st.parts().get(i).count()) return false;
        return true;
    }

    /** Removes up to {@code count} of {@code item} from the inventory; returns how many were removed. */
    static int take(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        int left = count;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int n = Math.min(left, s.getCount());
            s.shrink(n);
            left -= n;
        }
        inv.setChanged();
        return count - left;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // ------------------------------------------------------------------ building

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        boolean lit = building();
        if (state.getValue(MachineBlock.LIT) != lit) level.setBlock(pos, state.setValue(MachineBlock.LIT, lit), 3);
        if (!building()) return;
        boolean near = !level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(pos).inflate(FlagshipYard.PRESENCE_RANGE),
            p -> !p.isSpectator()).isEmpty();
        if (!near) return;   // the build waits for people (no unattended production)
        if (progress < FlagshipYard.buildTicks()) {
            progress++;
            if (progress % 200 == 0) {
                level.playSound(null, pos, ModSounds.BUILD_MODULE, SoundSource.BLOCKS, 0.8f, 0.6f + level.random.nextFloat() * 0.3f);
                setChanged();
            }
            return;
        }
        commission(level);
    }

    private void commission(ServerLevel level) {
        Vec3 at = parking(level);
        if (at == null) {
            if (!blocked) {
                blocked = true;
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(FlagshipYard.PRESENCE_RANGE))) {
                    p.displayClientMessage(Component.translatable("odyssey.starhaven.yard_no_space").withStyle(ChatFormatting.GOLD), false);
                }
            }
            return;   // waits until the space beside the yard is clear again
        }
        blocked = false;
        var v = Odysseys.create(level.getServer(), level, at, parkYaw(), shipName, orderer, ordererName);
        level.playSound(null, worldPosition, ModSounds.DOCKING_CLAMP, SoundSource.BLOCKS, 2f, 0.6f);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(orderer);
        if (owner != null) Milestones.award(owner, "odyssey_commissioned");
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(FlagshipYard.PRESENCE_RANGE))) {
            p.displayClientMessage(Component.translatable("odyssey.starhaven.yard_commissioned", shipName, ordererName).withStyle(ChatFormatting.GREEN), false);
            Hints.show(p, "odyssey_aboard");
            if (contributors.contains(p.getGameProfile().getName())) Milestones.award(p, "odyssey_commissioned");
        }
        Starhaven.LOG.info("[odyssey] yard {} commissioned '{}' (vessel {}) after {} ticks; contributors {}", worldPosition, shipName, v.id, progress, contributors);
        lastBuilt = shipName;
        orderer = null;
        ordererName = "";
        shipName = "";
        stage = 0;
        delivered = fresh();
        progress = 0;
        contributors.clear();
        changed();
    }

    /** Before the ship is commissioned, a broken yard gives back every delivered component (nothing is lost). */
    public void dropDeliveries() {
        if (level == null || orderer == null) return;
        for (int s = 0; s < FlagshipYard.STAGES.size(); s++) {
            for (int i = 0; i < FlagshipYard.STAGES.get(s).parts().size(); i++) {
                int n = delivered[s][i];
                var item = FlagshipYard.STAGES.get(s).parts().get(i).item();
                while (n > 0) {
                    int k = Math.min(n, item.getDefaultMaxStackSize());
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, new ItemStack(item, k));
                    n -= k;
                }
                delivered[s][i] = 0;
            }
        }
    }

    @Override
    public Component statusLine() {
        if (orderer == null) return Component.translatable("odyssey.starhaven.yard_status_idle").withStyle(ChatFormatting.AQUA);
        if (building()) return Component.translatable("odyssey.starhaven.yard_status_building", shipName,
            progress * 100 / FlagshipYard.buildTicks()).withStyle(ChatFormatting.AQUA);
        return Component.translatable("odyssey.starhaven.yard_status_stage", shipName, FlagshipYard.STAGES.get(stage).title()).withStyle(ChatFormatting.AQUA);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("Stage", stage);
        ListTag d = new ListTag();
        for (int[] row : delivered) {
            CompoundTag x = new CompoundTag();
            x.putIntArray("N", row);
            d.add(x);
        }
        tag.put("Delivered", d);
        if (orderer != null) tag.putUUID("Orderer", orderer);
        tag.putString("OrdererName", ordererName);
        tag.putString("ShipName", shipName);
        tag.putString("LastBuilt", lastBuilt);
        tag.putInt("Progress", progress);
        ListTag c = new ListTag();
        for (String s : contributors) c.add(StringTag.valueOf(s));
        tag.put("Contributors", c);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stage = Math.max(0, Math.min(FlagshipYard.STAGES.size(), tag.getInt("Stage")));
        delivered = fresh();
        ListTag d = tag.getList("Delivered", Tag.TAG_COMPOUND);
        for (int s = 0; s < Math.min(d.size(), delivered.length); s++) {
            int[] row = d.getCompound(s).getIntArray("N");
            for (int i = 0; i < Math.min(row.length, delivered[s].length); i++) delivered[s][i] = row[i];
        }
        orderer = tag.hasUUID("Orderer") ? tag.getUUID("Orderer") : null;
        ordererName = tag.getString("OrdererName");
        shipName = tag.getString("ShipName");
        lastBuilt = tag.getString("LastBuilt");
        progress = tag.getInt("Progress");
        contributors.clear();
        for (Tag t : tag.getList("Contributors", Tag.TAG_STRING)) contributors.add(t.getAsString());
    }
}
