package com.starboundfrontier.spacecraft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Installed components of one spacecraft and their condition.
 * <p>
 * Slot 0 is the engine mount, slots 1..8 the bays (their categories come from the {@link HullType}). {@link Items#AIR}
 * marks an empty bay. Condition is stored per slot in thousandths (1000 = 100 %); on basic rockets slot 0 also tracks
 * the built-in stock engine.
 * <p>
 * Save compatibility: Stage 1 loadouts (4 module entries, no condition) load unchanged; unknown component ids decode to
 * empty bays instead of failing.
 */
public record SpacecraftLoadout(Item engine, List<Item> modules, List<Integer> condition) {

    public static final int MODULES = HullType.MAX_BAYS - 1;
    public static final int FULL = 1000;
    /** Condition index remembering a basic hull's stock engine while an optional engine is installed over it. */
    public static final int STOCK_ENGINE = HullType.MAX_BAYS;
    public static final int CONDITION_ENTRIES = HullType.MAX_BAYS + 1;

    public static final SpacecraftLoadout EMPTY = normalised(Items.AIR, List.of(), List.of());

    private static final Codec<Item> LENIENT_ITEM = ResourceLocation.CODEC.xmap(
        id -> BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR),
        BuiltInRegistries.ITEM::getKey);

    public static final Codec<SpacecraftLoadout> CODEC = RecordCodecBuilder.create(i -> i.group(
        LENIENT_ITEM.optionalFieldOf("engine", Items.AIR).forGetter(SpacecraftLoadout::engine),
        LENIENT_ITEM.listOf().optionalFieldOf("modules", List.of()).forGetter(SpacecraftLoadout::modules),
        Codec.INT.listOf().optionalFieldOf("condition", List.of()).forGetter(SpacecraftLoadout::condition)
    ).apply(i, SpacecraftLoadout::normalised));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpacecraftLoadout> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ITEM), SpacecraftLoadout::engine,
        ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(MODULES)), SpacecraftLoadout::modules,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(CONDITION_ENTRIES)), SpacecraftLoadout::condition,
        SpacecraftLoadout::normalised
    );

    public SpacecraftLoadout {
        modules = List.copyOf(modules);
        condition = List.copyOf(condition);
    }

    /** Pads/truncates to {@link #MODULES} bays and {@link HullType#MAX_BAYS} condition entries (missing = full). */
    public static SpacecraftLoadout normalised(Item engine, List<Item> modules, List<Integer> condition) {
        List<Item> list = new ArrayList<>(modules);
        while (list.size() < MODULES) list.add(Items.AIR);
        while (list.size() > MODULES) list.removeLast();
        List<Integer> cond = new ArrayList<>();
        for (int i = 0; i < CONDITION_ENTRIES; i++) {
            cond.add(i < condition.size() ? Mth.clamp(condition.get(i), 0, FULL) : FULL);
        }
        return new SpacecraftLoadout(engine, list, cond);
    }

    /** Stage 1 compatible constructor. */
    public static SpacecraftLoadout of(Item engine, List<Item> modules) {
        return normalised(engine, modules, List.of());
    }

    /** Slot 0 = engine, 1..8 = bays. */
    public Item get(int slot) {
        return slot == 0 ? engine : modules.get(slot - 1);
    }

    /** Installing or replacing a component resets that slot's condition to 100 %. */
    public SpacecraftLoadout with(int slot, Item item) {
        List<Integer> cond = new ArrayList<>(condition);
        cond.set(slot, FULL);
        if (slot == 0) return new SpacecraftLoadout(item, modules, cond);
        List<Item> list = new ArrayList<>(modules);
        list.set(slot - 1, item);
        return new SpacecraftLoadout(engine, list, cond);
    }

    public int conditionOf(int slot) {
        return condition.get(slot);
    }

    public SpacecraftLoadout withCondition(int slot, int value) {
        List<Integer> cond = new ArrayList<>(condition);
        cond.set(slot, Mth.clamp(value, 0, FULL));
        return new SpacecraftLoadout(engine, modules, cond);
    }

    /** Applies launch/landing wear to every installed component (and the stock engine). */
    public SpacecraftLoadout worn(HullType hull, boolean launch, boolean atmosphericLanding) {
        SpacecraftLoadout result = this;
        for (int slot = 0; slot < hull.bays().size(); slot++) {
            ComponentStats stats = slot == 0 && engine == Items.AIR && hull.hasStockEngine()
                ? ComponentStats.STOCK_ENGINE : SpacecraftComponents.stats(get(slot));
            if (stats == null) continue;
            int wear = (launch ? stats.wearPerLaunch() : 0) + (atmosphericLanding ? stats.wearPerLanding() : 0);
            if (wear > 0) result = result.withCondition(slot, result.conditionOf(slot) - wear);
        }
        return result;
    }

    public boolean isEmpty() {
        return engine == Items.AIR && modules.stream().allMatch(m -> m == Items.AIR);
    }

    public CompoundTag toTag() {
        return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    public static SpacecraftLoadout fromTag(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return EMPTY;
        DataResult<SpacecraftLoadout> result = CODEC.parse(NbtOps.INSTANCE, tag);
        return result.result().orElse(EMPTY);
    }
}
