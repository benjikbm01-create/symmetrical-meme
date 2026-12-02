package com.starhaven.galaxy;

import com.starhaven.Starhaven;
import com.starhaven.space.Dock;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * The galaxy map's one server round trip. What the client already has: the star table and places (common code) and
 * the player's discoveries (routes, visited places; synced attachment). What only the server knows is sent on request:
 * where the player really is (aboard a vessel the client only sees the interiors dimension), the orbital stations, and
 * the landing pads the player may see — filtered exactly like the navigation computer's list ({@link Dock#allows}), and
 * only around stars the player has charted.
 */
public final class GalaxyNet {

    private GalaxyNet() {}

    /** Client → server: send me the galaxy map's server-side facts. */
    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Starhaven.id("galaxy_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC = StreamCodec.unit(new Request());
        @Override public Type<Request> type() { return TYPE; }
    }

    /** Server → client: {here, transit, stations: [{name, orbit}], docks: [{name, planet, station}]}. */
    public record Info(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Info> TYPE = new Type<>(Starhaven.id("galaxy_info"));
        public static final StreamCodec<ByteBuf, Info> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Info::new, Info::data);
        @Override public Type<Info> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Info.TYPE, Info.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ServerPlayNetworking.send(player, new Info(info(player)));
        });
    }

    /** Where the player is: their vessel's place when aboard one, else their dimension's place (Earth if unknown). */
    public static Planet here(ServerPlayer player) {
        VesselRecord v = com.starhaven.space.Vessels.of(player);
        if (v != null) return Planets.of(v.dimension).orElse(Planets.EARTH);
        return Planets.of(player.level().dimension()).orElse(Planets.EARTH);
    }

    public static CompoundTag info(ServerPlayer player) {
        CompoundTag t = new CompoundTag();
        Planet here = here(player);
        VesselRecord v = com.starhaven.space.Vessels.of(player);
        t.putString("here", here.id());
        t.putBoolean("transit", v != null && v.state == VesselRecord.State.TRANSIT);
        SpaceData data = SpaceData.get(player.server);
        ListTag stations = new ListTag();
        for (Station st : data.stations()) {
            Planet orbit = Planets.byId(st.orbit).orElse(null);
            if (orbit == null || !Galaxy.charted(player, Planets.star(orbit))) continue;
            CompoundTag x = new CompoundTag();
            x.putString("name", st.name);
            x.putString("orbit", st.orbit);
            stations.add(x);
        }
        t.put("stations", stations);
        ListTag docks = new ListTag();
        for (Dock d : data.docks()) {
            if (!d.allows(player)) continue;     // private pads stay private, crew pads show for the crew
            Planet p = Planets.of(d.dimension).orElse(null);
            if (p == null || !Galaxy.charted(player, Planets.star(p))) continue;
            Station st = d.station >= 0 ? data.station(d.station) : null;
            CompoundTag x = new CompoundTag();
            x.putString("name", d.name);
            x.putString("planet", p.id());
            x.putString("station", st == null ? "" : st.name);
            docks.add(x);
        }
        t.put("docks", docks);
        return t;
    }
}
