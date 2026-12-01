package com.starhaven.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything Starhaven remembers about a player: the spacesuit's built-in oxygen (in ticks), scanned discoveries,
 * hints already shown, and whether the starting PDA was handed out. Immutable; replace it to change it.
 */
/**
 * @param suitOxygen  O₂ units in the spacesuit's own supply (ticks of breathing before data version 4)
 * @param radiation   accumulated radiation dose from spacewalks in orbit (decays in shielded places)
 * @param dataVersion {@link com.starhaven.data.DataVersions}: 0 for data saved before Stage 4
 */
public record PlayerData(int suitOxygen, List<String> discoveries, List<String> hints, boolean welcomed, int radiation, int dataVersion) {

    /** A new astronaut: the suit leaves the factory charged with its basic supply (once per player, ever). */
    public static final PlayerData EMPTY = new PlayerData(300, List.of(), List.of(), false, 0, com.starhaven.data.DataVersions.CURRENT);
    /** Old saves wrote no suit_oxygen while it was full: 45 s in ticks. */
    private static final int LEGACY_FULL_SUIT = 45 * 20;

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf("suit_oxygen", LEGACY_FULL_SUIT).forGetter(PlayerData::suitOxygen),
        Codec.STRING.listOf().optionalFieldOf("discoveries", List.of()).forGetter(PlayerData::discoveries),
        Codec.STRING.listOf().optionalFieldOf("hints", List.of()).forGetter(PlayerData::hints),
        Codec.BOOL.optionalFieldOf("welcomed", false).forGetter(PlayerData::welcomed),
        Codec.INT.optionalFieldOf("radiation", 0).forGetter(PlayerData::radiation),
        Codec.INT.optionalFieldOf("data_version", com.starhaven.data.DataVersions.LEGACY).forGetter(PlayerData::dataVersion)
    ).apply(i, PlayerData::new));

    public static final StreamCodec<ByteBuf, PlayerData> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PlayerData::suitOxygen,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerData::discoveries,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerData::hints,
        ByteBufCodecs.BOOL, PlayerData::welcomed,
        ByteBufCodecs.VAR_INT, PlayerData::radiation,
        ByteBufCodecs.VAR_INT, PlayerData::dataVersion,
        PlayerData::new);

    public PlayerData {
        discoveries = List.copyOf(discoveries);
        hints = List.copyOf(hints);
    }

    public boolean hasDiscovered(String id) {
        return discoveries.contains(id);
    }

    public boolean hasSeenHint(String id) {
        return hints.contains(id);
    }

    public PlayerData withSuitOxygen(int value) {
        return new PlayerData(value, discoveries, hints, welcomed, radiation, dataVersion);
    }

    /** After a migration: the new suit supply and the current data version. */
    public PlayerData migrated(int suitUnits) {
        return new PlayerData(suitUnits, discoveries, hints, welcomed, radiation, com.starhaven.data.DataVersions.CURRENT);
    }

    public PlayerData withDiscovery(String id) {
        if (hasDiscovered(id)) return this;
        List<String> list = new ArrayList<>(discoveries);
        list.add(id);
        return new PlayerData(suitOxygen, list, hints, welcomed, radiation, dataVersion);
    }

    public PlayerData withHint(String id) {
        if (hasSeenHint(id)) return this;
        List<String> list = new ArrayList<>(hints);
        list.add(id);
        return new PlayerData(suitOxygen, discoveries, list, welcomed, radiation, dataVersion);
    }

    public PlayerData welcomed(boolean value) {
        return new PlayerData(suitOxygen, discoveries, hints, value, radiation, dataVersion);
    }

    public PlayerData withRadiation(int value) {
        return new PlayerData(suitOxygen, discoveries, hints, welcomed, Math.max(0, value), dataVersion);
    }
}
