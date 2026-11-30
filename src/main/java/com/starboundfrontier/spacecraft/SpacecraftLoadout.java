package com.starboundfrontier.spacecraft;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The installed components of one spacecraft. Stored as a data component on the rocket item and as NBT (plus a
 * synchronised copy) on the rocket entity, so it survives placement, flight, landing, pickup, saving and restarts.
 * <p>
 * The loadout stores component <em>items</em>; their engineering values live in {@link SpacecraftComponents}.
 * {@link Items#AIR} marks an empty slot. Index 0 is the engine; 1..{@link HullClass#MAX_MODULE_SLOTS} are modules.
 */
public record SpacecraftLoadout(Item engine, List<Item> modules) {

    public static final SpacecraftLoadout EMPTY = new SpacecraftLoadout(Items.AIR, emptyModules());

    /**
     * Lenient item codec for save compatibility: an id that no longer exists (a component removed or renamed in a later
     * version) decodes to an empty bay instead of failing and wiping the whole loadout.
     */
    private static final Codec<Item> LENIENT_ITEM = net.minecraft.resources.ResourceLocation.CODEC.xmap(
        id -> BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR),
        BuiltInRegistries.ITEM::getKey);

    public static final Codec<SpacecraftLoadout> CODEC = RecordCodecBuilder.create(i -> i.group(
        LENIENT_ITEM.optionalFieldOf("engine", Items.AIR).forGetter(SpacecraftLoadout::engine),
        LENIENT_ITEM.listOf().optionalFieldOf("modules", List.of()).forGetter(SpacecraftLoadout::modules)
    ).apply(i, SpacecraftLoadout::normalised));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpacecraftLoadout> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM), SpacecraftLoadout::engine,
        ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM).apply(ByteBufCodecs.list(HullClass.MAX_MODULE_SLOTS)), SpacecraftLoadout::modules,
        SpacecraftLoadout::normalised
    );

    public SpacecraftLoadout {
        modules = List.copyOf(modules);
    }

    /** Pads or truncates the module list to exactly {@link HullClass#MAX_MODULE_SLOTS} entries. */
    public static SpacecraftLoadout normalised(Item engine, List<Item> modules) {
        List<Item> list = new ArrayList<>(modules);
        while (list.size() < HullClass.MAX_MODULE_SLOTS) list.add(Items.AIR);
        while (list.size() > HullClass.MAX_MODULE_SLOTS) list.removeLast();
        return new SpacecraftLoadout(engine, list);
    }

    private static List<Item> emptyModules() {
        List<Item> list = new ArrayList<>();
        for (int i = 0; i < HullClass.MAX_MODULE_SLOTS; i++) list.add(Items.AIR);
        return list;
    }

    /** Slot 0 = engine, 1..n = modules. */
    public Item get(int slot) {
        return slot == 0 ? engine : modules.get(slot - 1);
    }

    public SpacecraftLoadout with(int slot, Item item) {
        if (slot == 0) return new SpacecraftLoadout(item, modules);
        List<Item> list = new ArrayList<>(modules);
        list.set(slot - 1, item);
        return new SpacecraftLoadout(engine, list);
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
