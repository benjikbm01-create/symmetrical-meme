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
 * @param radiation accumulated radiation dose from spacewalks in orbit (decays in shielded places)
 */
public record PlayerData(int suitOxygen, List<String> discoveries, List<String> hints, boolean welcomed, int radiation) {

    public static final PlayerData EMPTY = new PlayerData(Oxygen.SUIT_CAPACITY, List.of(), List.of(), false, 0);

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf("suit_oxygen", Oxygen.SUIT_CAPACITY).forGetter(PlayerData::suitOxygen),
        Codec.STRING.listOf().optionalFieldOf("discoveries", List.of()).forGetter(PlayerData::discoveries),
        Codec.STRING.listOf().optionalFieldOf("hints", List.of()).forGetter(PlayerData::hints),
        Codec.BOOL.optionalFieldOf("welcomed", false).forGetter(PlayerData::welcomed),
        Codec.INT.optionalFieldOf("radiation", 0).forGetter(PlayerData::radiation)
    ).apply(i, PlayerData::new));

    public static final StreamCodec<ByteBuf, PlayerData> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PlayerData::suitOxygen,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerData::discoveries,
        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerData::hints,
        ByteBufCodecs.BOOL, PlayerData::welcomed,
        ByteBufCodecs.VAR_INT, PlayerData::radiation,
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
        return new PlayerData(value, discoveries, hints, welcomed, radiation);
    }

    public PlayerData withDiscovery(String id) {
        if (hasDiscovered(id)) return this;
        List<String> list = new ArrayList<>(discoveries);
        list.add(id);
        return new PlayerData(suitOxygen, list, hints, welcomed, radiation);
    }

    public PlayerData withHint(String id) {
        if (hasSeenHint(id)) return this;
        List<String> list = new ArrayList<>(hints);
        list.add(id);
        return new PlayerData(suitOxygen, discoveries, list, welcomed, radiation);
    }

    public PlayerData welcomed(boolean value) {
        return new PlayerData(suitOxygen, discoveries, hints, value, radiation);
    }

    public PlayerData withRadiation(int value) {
        return new PlayerData(suitOxygen, discoveries, hints, welcomed, Math.max(0, value));
    }
}
