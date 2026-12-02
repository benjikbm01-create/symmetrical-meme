package com.starhaven.galaxy;

import com.starhaven.capstone.Capstones;
import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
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

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 6D: the Deep-Space Observatory. A large telescope with a cooled detector, built in any orbit (or on an airless
 * world) under open sky. The player picks a target it can resolve; the first time a survey runs, its calibration
 * sample is consumed (once per target, ever, for this observatory); the survey then needs 120 E/t and runs only while
 * the observatory is loaded and powered — nothing happens offline. When the chart is complete, everyone near learns the
 * route (a {@code research_route_<star>} id, so crews share it) and anyone who visits later learns it too, exactly like
 * the Interstellar Navigation Array teaches the way to Halcyon.
 */
public class DeepSpaceObservatory extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int POWER = 120, NOTIFY_RANGE = 32, VISIT_RANGE = 12, SLOTS = 2;
    /** Status keys, in the order the menu sends them. */
    public static final String[] STATUSES = {"idle", "working", "no_power", "wrong_place", "no_sky", "needs_sample", "charted"};

    /**
     * GameTests run in the Overworld, which is never a valid site (breathable air). A test registers its observatory's
     * absolute position here to stand in for an orbit; the value says whether that test site has open sky.
     */
    public static final Map<BlockPos, Boolean> TEST_SITES = new ConcurrentHashMap<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** The selected target id ("" = none). */
    private String target = "";
    /** Progress per target (switching keeps each survey's progress). */
    private final Map<String, Integer> progress = new LinkedHashMap<>();
    /** Targets whose calibration sample has been consumed (never charged twice). */
    private final Set<String> calibrated = new LinkedHashSet<>();
    /** Targets this observatory has finished (visitors learn them). */
    private final Set<String> charted = new LinkedHashSet<>();
    private String status = "idle";
    private long gridGen, gridUse;
    private int visitClock;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            SurveyTarget t = selected();
            return switch (i) {
                case 0 -> t == null ? 0 : (int) Math.min(1000, progressOf(t) * 1000L / t.scaledTicks());
                case 1 -> t == null ? 0 : Math.min(32_000, Math.max(0, t.scaledTicks() - progressOf(t)) / 20);
                case 2 -> statusIndex();
                case 3 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                case 5 -> SurveyTargets.indexOf(t) + 1;
                case 6 -> mask(charted);
                case 7 -> mask(calibrated);
                case 8 -> mask(progress.keySet());
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return ObservatoryMenu.DATA; }
    };

    public DeepSpaceObservatory(BlockPos pos, BlockState state) {
        super(GalaxyContent.OBSERVATORY_BE, pos, state);
    }

    private static int mask(Set<String> ids) {
        int m = 0;
        for (int i = 0; i < SurveyTargets.all().size(); i++) if (ids.contains(SurveyTargets.all().get(i).id())) m |= 1 << i;
        return m;
    }

    private int statusIndex() {
        for (int i = 0; i < STATUSES.length; i++) if (STATUSES[i].equals(status)) return i;
        return 0;
    }

    @Nullable
    public SurveyTarget selected() {
        return SurveyTargets.byId(target).orElse(null);
    }

    public String status() {
        return status;
    }

    public int progressOf(SurveyTarget t) {
        return progress.getOrDefault(t.id(), 0);
    }

    public boolean isCalibrated(SurveyTarget t) {
        return calibrated.contains(t.id());
    }

    public boolean isCharted(SurveyTarget t) {
        return charted.contains(t.id());
    }

    /** GameTests: jump a survey ahead instead of waiting 15 minutes. */
    public void setProgressForTest(SurveyTarget t, int ticks) {
        progress.put(t.id(), ticks);
    }

    // ------------------------------------------------------------------ site

    /** Why the observatory cannot see deep space here ("wrong_place", "no_sky"), or null when it can. */
    @Nullable
    public static String siteProblem(ServerLevel level, BlockPos pos) {
        Boolean testSky = TEST_SITES.get(pos);
        boolean place = testSky != null || Planets.isOrbit(level) || airless(level);
        if (!place) return "wrong_place";
        boolean sky = testSky != null ? testSky : level.canSeeSky(pos.above());
        return sky ? null : "no_sky";
    }

    /** A Starhaven surface without an atmosphere (no air to blur the image): the Moon, Mercury, Europa... */
    public static boolean airless(ServerLevel level) {
        return Planets.of(level.dimension())
            .map(p -> !p.orbit() && !p.breathable() && com.starhaven.industry.EnvironmentGenerator.windDensity(level) == 0)
            .orElse(false);
    }

    // ------------------------------------------------------------------ the survey

    /** The player picks a target (server side, from the menu). Only targets they can resolve, or already charted here. */
    public boolean select(ServerPlayer player, int index) {
        SurveyTarget t = SurveyTargets.byIndex(index);
        if (t == null) return false;
        if (!charted.contains(t.id()) && !t.resolvable(player)) {
            player.displayClientMessage(Component.translatable("observatory.starhaven.cannot_resolve", Component.translatable(t.needsKey()))
                .withStyle(ChatFormatting.GOLD), false);
            return false;
        }
        target = t.id();
        setChanged();
        return true;
    }

    /** Whether both sample slots together hold this target's calibration sample. */
    public boolean hasCalibration(SurveyTarget t) {
        for (SurveyTarget.Part part : t.calibration()) {
            int have = 0;
            for (ItemStack s : items) if (part.matches(s)) have += s.getCount();
            if (have < part.count()) return false;
        }
        return true;
    }

    private void consumeCalibration(SurveyTarget t) {
        for (SurveyTarget.Part part : t.calibration()) {
            int left = part.count();
            for (ItemStack s : items) {
                if (left == 0) break;
                if (!part.matches(s)) continue;
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        calibrated.add(t.id());
        setChanged();
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        SurveyTarget t = selected();
        String site = siteProblem(level, pos);
        if (site != null) {
            status = site;
        } else if (t == null) {
            status = "idle";
        } else if (charted.contains(t.id())) {
            status = "charted";
        } else if (!calibrated.contains(t.id()) && !hasCalibration(t)) {
            status = "needs_sample";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            if (!calibrated.contains(t.id())) consumeCalibration(t);   // the sample is spent once, when the survey begins
            grid.draw(POWER);
            status = "working";
            int p = progressOf(t) + com.starhaven.infra.Projects.observatoryStep(level, pos);   // Stage 6I: the Comms Array doubles it
            progress.put(t.id(), p);
            if (p >= t.scaledTicks()) charted(level, pos, t);
            if (level.getGameTime() % 100 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, 1.6f);
            setChanged();
        }
        // once a second, whoever stands near learns what this observatory has charted (its own clock, as the array)
        if (!charted.isEmpty() && ++visitClock % 20 == 0) {
            for (ServerPlayer p : Capstones.near(level, pos, VISIT_RANGE)) {
                for (String id : charted) SurveyTargets.byId(id).ifPresent(done -> teach(p, done));
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(status.equals("working") || status.equals("charted"));
    }

    private void charted(ServerLevel level, BlockPos pos, SurveyTarget t) {
        charted.add(t.id());
        status = "charted";
        com.starhaven.Starhaven.LOG.info("[galaxy] Deep-Space Observatory charted {} at {} {}", t.id(), level.dimension().location(), pos);
        for (ServerPlayer p : Capstones.witnesses(level, pos, NOTIFY_RANGE)) teach(p, t);
        ModSounds.play(level, pos, ModSounds.DISCOVERY, 1.0f, 0.8f);
    }

    /** The chart is knowledge: a player learns it once, with a message, the advancement and a hint. */
    public static void teach(ServerPlayer p, SurveyTarget t) {
        if (!Discoveries.unlock(p, t.result())) return;
        com.starhaven.Starhaven.LOG.info("[galaxy] {} learned {}", p.getGameProfile().getName(), t.result());
        p.displayClientMessage(Component.translatable(t.kind() == SurveyTarget.Kind.STAR ? "message.starhaven.star_charted"
            : "message.starhaven.survey_done", t.title()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        if (t.kind() == SurveyTarget.Kind.STAR) {
            com.starhaven.advancement.Milestones.award(p, "new_star_charted");
            com.starhaven.guide.Hints.show(p, "new_star_charted");
        } else {
            com.starhaven.deepspace.DeepSpaceContent.surveyed(p, t);     // Stage 6H: deep-space anomaly surveys
        }
    }

    @Override
    public Component statusLine() {
        SurveyTarget t = selected();
        Component name = t == null ? Component.literal("—") : t.title();
        int pct = t == null ? 0 : (int) (progressOf(t) * 100L / t.scaledTicks());
        return Component.translatable("status.starhaven.deep_space_observatory." + status, name, pct)
            .withStyle(status.equals("working") || status.equals("charted") ? ChatFormatting.GREEN : ChatFormatting.GOLD)
            .append("  ").append(gridLine(grid()));
    }

    // ------------------------------------------------------------------ menu and container

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.deep_space_observatory");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (player instanceof ServerPlayer sp) com.starhaven.guide.Hints.show(sp, "deep_space_observatory");
        return new ObservatoryMenu(id, inventory, this, data, this);
    }

    @Override public int getContainerSize() { return SLOTS; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return SurveyTargets.isSample(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putString("Target", target);
        CompoundTag p = new CompoundTag();
        progress.forEach(p::putInt);
        tag.put("Surveys", p);
        tag.put("Calibrated", strings(calibrated));
        tag.put("Charted", strings(charted));
        com.starhaven.data.DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        target = tag.getString("Target");
        progress.clear();
        CompoundTag p = tag.getCompound("Surveys");
        for (String k : p.getAllKeys()) progress.put(k, p.getInt(k));
        calibrated.clear();
        for (Tag t : tag.getList("Calibrated", Tag.TAG_STRING)) calibrated.add(t.getAsString());
        charted.clear();
        for (Tag t : tag.getList("Charted", Tag.TAG_STRING)) charted.add(t.getAsString());
    }

    private static ListTag strings(Set<String> set) {
        ListTag list = new ListTag();
        for (String s : set) list.add(StringTag.valueOf(s));
        return list;
    }
}
