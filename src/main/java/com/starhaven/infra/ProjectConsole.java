package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.capstone.Capstones;
import com.starhaven.crew.Crews;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.Shipyard;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Project Console (Stage 6I): where one long-term scientific project ({@link Projects}) is built. Someone starts a
 * project the console's world suits; anyone may then deliver each stage's materials (they leave the inventory the
 * moment they are counted, never twice, and drop again if the console is broken before the project is finished).
 * After the last stage the run draws {@link Projects.Project#power} E/t and advances only while the console is loaded
 * and powered. When it completes, everyone near and their crews learn the project's reward; anyone who comes within
 * {@link #VISIT_RANGE} blocks later learns it too. A finished console stays as a monument and a place of learning.
 */
public class ProjectConsole extends PoweredBlockEntity {

    /**
     * Stage 7J: the project's progress in eighths (8 = complete), a block state so the console's progress segments
     * show it to every client; set with the lit check, twice a second. Old saves load at 0 and catch up at once.
     */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty PROGRESS =
        net.minecraft.world.level.block.state.properties.IntegerProperty.create("progress", 0, 8);

    public static final int NOTIFY_RANGE = 32, VISIT_RANGE = 12;
    public static final String[] STATUSES = {"idle", "delivering", "working", "no_power", "wrong_place", "complete"};

    private String project = "";
    private int stage;
    private int[][] delivered = new int[0][];
    private int progress;
    private boolean complete;
    @Nullable private UUID owner;
    private String ownerName = "";
    private final Set<String> contributors = new LinkedHashSet<>();
    private String status = "idle";
    private int visitClock;

    public ProjectConsole(BlockPos pos, BlockState state) {
        super(InfraBlocks.PROJECT_CONSOLE_BE, pos, state);
    }

    // ------------------------------------------------------------------ state for the panel and tests

    @Nullable
    public Projects.Project project() {
        return Projects.of(project);
    }

    public int stage() { return stage; }
    public int progress() { return progress; }
    public boolean complete() { return complete; }
    public String status() { return status; }
    public String ownerName() { return ownerName; }
    public Set<String> contributors() { return contributors; }

    public int delivered(int s, int part) {
        return s < delivered.length && part < delivered[s].length ? delivered[s][part] : 0;
    }

    public boolean running() {
        Projects.Project p = project();
        return p != null && !complete && stage >= p.stages().size();
    }

    /** GameTests: jump the run close to its end (the run itself is still ticked and powered for real). */
    public void setProgressForTest(int ticks) {
        progress = ticks;
        setChanged();
    }

    private static int[][] fresh(Projects.Project p) {
        int[][] d = new int[p.stages().size()][];
        for (int i = 0; i < d.length; i++) d[i] = new int[p.stages().get(i).parts().size()];
        return d;
    }

    // ------------------------------------------------------------------ actions

    /** Starts a project here (anyone; the starter is named on the console). */
    public Component begin(ServerPlayer player, String id) {
        if (!project.isEmpty()) return Component.translatable("infra.starhaven.project_busy").withStyle(ChatFormatting.GOLD);
        Projects.Project p = Projects.of(id);
        if (p == null) return Component.empty();
        if (!(level instanceof ServerLevel s) || !Projects.rightPlace(s, worldPosition, p)) {
            return Component.translatable("infra.starhaven.project_wrong_place", p.title(), p.placeName()).withStyle(ChatFormatting.RED);
        }
        project = p.id();
        stage = 0;
        delivered = fresh(p);
        progress = 0;
        complete = false;
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        contributors.clear();
        changed();
        Hints.show(player, "science_project");
        Starhaven.LOG.info("[project] {} started '{}' at {} {}", ownerName, p.id(), level.dimension().location(), worldPosition);
        return Component.translatable("infra.starhaven.project_started", p.title()).withStyle(ChatFormatting.GREEN);
    }

    /** Takes what the current stage still needs from the player's inventory (all or part). */
    public Component deliver(ServerPlayer player) {
        Projects.Project p = project();
        if (p == null) return Component.translatable("infra.starhaven.project_none").withStyle(ChatFormatting.GOLD);
        if (stage >= p.stages().size()) return Component.translatable("infra.starhaven.project_all_delivered").withStyle(ChatFormatting.GOLD);
        Projects.Stage st = p.stages().get(stage);
        int moved = 0;
        for (int i = 0; i < st.parts().size(); i++) {
            Shipyard.Part part = st.parts().get(i);
            int need = part.count() - delivered[stage][i];
            if (need <= 0) continue;
            int took = player.getAbilities().instabuild ? need : take(player, part.item(), need);
            delivered[stage][i] += took;
            moved += took;
        }
        if (moved == 0) return Component.translatable("infra.starhaven.project_nothing", st.title()).withStyle(ChatFormatting.GOLD);
        contributors.add(player.getGameProfile().getName());
        Component msg = Component.translatable("infra.starhaven.project_delivered", moved, st.title()).withStyle(ChatFormatting.GREEN);
        if (stageDone(p, stage)) {
            stage++;
            if (level != null) level.playSound(null, worldPosition, ModSounds.BUILD_MODULE, SoundSource.BLOCKS, 1.2f, 0.8f);
            msg = stage >= p.stages().size()
                ? Component.translatable("infra.starhaven.project_run_started", p.title(), p.power()).withStyle(ChatFormatting.AQUA)
                : Component.translatable("infra.starhaven.project_stage_done", st.title(), p.stages().get(stage).title()).withStyle(ChatFormatting.AQUA);
        }
        changed();
        return msg;
    }

    /** The starter (or anyone, if nothing was delivered yet) may abandon a project before its run: deliveries drop back. */
    public Component abandon(ServerPlayer player) {
        if (project.isEmpty() || complete) return Component.empty();
        boolean any = false;
        for (int[] row : delivered) for (int n : row) any |= n > 0;
        if (any && !player.getUUID().equals(owner) && !player.getAbilities().instabuild) {
            return Component.translatable("infra.starhaven.project_owner_only", ownerName).withStyle(ChatFormatting.GOLD);
        }
        if (running() && progress > 0) return Component.translatable("infra.starhaven.project_running").withStyle(ChatFormatting.GOLD);
        dropDeliveries();
        project = "";
        stage = 0;
        delivered = new int[0][];
        progress = 0;
        owner = null;
        ownerName = "";
        contributors.clear();
        changed();
        return Component.translatable("infra.starhaven.project_abandoned").withStyle(ChatFormatting.GREEN);
    }

    private boolean stageDone(Projects.Project p, int s) {
        Projects.Stage st = p.stages().get(s);
        for (int i = 0; i < st.parts().size(); i++) if (delivered[s][i] < st.parts().get(i).count()) return false;
        return true;
    }

    static int take(ServerPlayer player, Item item, int count) {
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

    /** Before the project is finished, a broken console gives back every delivered material (nothing is lost). */
    public void dropDeliveries() {
        Projects.Project p = project();
        if (level == null || p == null || complete) return;
        for (int s = 0; s < Math.min(delivered.length, p.stages().size()); s++) {
            for (int i = 0; i < Math.min(delivered[s].length, p.stages().get(s).parts().size()); i++) {
                int n = delivered[s][i];
                Item item = p.stages().get(s).parts().get(i).item();
                while (n > 0) {
                    int k = Math.min(n, item.getDefaultMaxStackSize());
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, new ItemStack(item, k));
                    n -= k;
                }
                delivered[s][i] = 0;
            }
        }
    }

    // ------------------------------------------------------------------ the run

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        Projects.Project p = project();
        if (p == null) {
            status = "idle";
        } else if (complete) {
            status = "complete";
            if (++visitClock % 20 == 0) for (ServerPlayer pl : Capstones.near(level, pos, VISIT_RANGE)) teach(pl, p);
        } else if (!Projects.rightPlace(level, pos, p)) {
            status = "wrong_place";
        } else if (stage < p.stages().size()) {
            status = "delivering";
        } else if (!grid.canDraw(p.power())) {
            status = "no_power";
        } else {
            grid.draw(p.power());
            status = "working";
            if (++progress >= p.scaledTicks()) finish(level, pos, p);
            if (level.getGameTime() % 100 == 0) {
                ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.4f, 1.2f);
                setChanged();
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            setLit(status.equals("working") || status.equals("complete"));
            setProperty(PROGRESS, progressStep(p));
        }
    }

    /** The progress in eighths: 0 with no project, 8 once complete. */
    int progressStep(@Nullable Projects.Project p) {
        if (p == null) return 0;
        if (complete) return 8;
        return Math.max(0, Math.min(7, (int) ((long) progress * 8 / Math.max(1, p.scaledTicks()))));
    }

    private void finish(ServerLevel level, BlockPos pos, Projects.Project p) {
        complete = true;
        status = "complete";
        changed();
        Starhaven.LOG.info("[project] '{}' complete at {} {} (started by {}, contributors {})", p.id(), level.dimension().location(), pos,
            ownerName, contributors);
        ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 1.0f, 1.8f);
        for (ServerPlayer pl : Capstones.witnesses(level, pos, NOTIFY_RANGE)) teach(pl, p);
        // the starter's crew, wherever they are online, learns it too (the crew shares research anyway)
        if (owner != null) {
            ServerPlayer starter = level.getServer().getPlayerList().getPlayer(owner);
            if (starter != null) teach(starter, p);
        }
    }

    /** The reward is knowledge: a player learns it once, with a message and the advancement; their crew shares it. */
    public static void teach(ServerPlayer player, Projects.Project p) {
        if (!Discoveries.unlock(player, p.reward())) return;
        Starhaven.LOG.info("[project] {} learned {}", player.getGameProfile().getName(), p.reward());
        player.displayClientMessage(Component.translatable("infra.starhaven.project_learned", p.title(),
            Component.translatable("infra.starhaven.reward." + p.id())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        Milestones.award(player, "project_" + p.id());
        Crews.researchCompleted(player, p.reward());
    }

    @Override
    public Component statusLine() {
        Projects.Project p = project();
        if (p == null) return Component.translatable("infra.starhaven.project_status.idle").withStyle(ChatFormatting.AQUA);
        int pct = running() ? progress * 100 / Math.max(1, p.scaledTicks()) : complete ? 100 : 0;
        return Component.translatable("infra.starhaven.project_status." + status, p.title(), pct, p.power())
            .withStyle(status.equals("working") || complete ? ChatFormatting.GREEN : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putString("Project", project);
        tag.putInt("Stage", stage);
        ListTag d = new ListTag();
        for (int[] row : delivered) {
            CompoundTag x = new CompoundTag();
            x.putIntArray("N", row);
            d.add(x);
        }
        tag.put("Delivered", d);
        tag.putInt("Progress", progress);
        tag.putBoolean("Complete", complete);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        ListTag c = new ListTag();
        for (String s : contributors) c.add(StringTag.valueOf(s));
        tag.put("Contributors", c);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        project = tag.getString("Project");
        Projects.Project p = project();
        if (p == null) project = "";
        delivered = p == null ? new int[0][] : fresh(p);
        stage = p == null ? 0 : Math.max(0, Math.min(p.stages().size(), tag.getInt("Stage")));
        ListTag d = tag.getList("Delivered", Tag.TAG_COMPOUND);
        for (int s = 0; s < Math.min(d.size(), delivered.length); s++) {
            int[] row = d.getCompound(s).getIntArray("N");
            for (int i = 0; i < Math.min(row.length, delivered[s].length); i++) delivered[s][i] = row[i];
        }
        progress = tag.getInt("Progress");
        complete = tag.getBoolean("Complete");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        contributors.clear();
        for (Tag t : tag.getList("Contributors", Tag.TAG_STRING)) contributors.add(t.getAsString());
    }
}
