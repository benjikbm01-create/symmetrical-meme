package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.data.DataVersions;
import com.starhaven.data.WorldInfo;
import com.starhaven.deepspace.DeepSpacePlaces;
import com.starhaven.discovery.Discoveries;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.starhaven.test.WorldSelfTest.check;

/**
 * Stage 6J migration check ({@code -Dstarhaven.selftest=migr6}) on a COPY of a world from an earlier release (0.5.0 or
 * 0.5.1): the release history, the old saved data (vessels and their interiors, docks, stations), the old pilot's
 * research and inventory, every Stage 6 dimension created and generated on first use without regenerating anything,
 * and the new stars becoming reachable once their routes are known (and deep space hidden until surveyed).
 */
final class MigrationCheck {

    /** Places that existed before Stage 6 (0.5.x): 19 places. */
    static final Set<String> OLD_PLACES = Set.of("earth", "earth_orbit", "moon", "lunar_orbit", "mars", "mars_orbit", "mercury", "venus",
        "asteroid_belt", "jupiter_orbit", "europa", "saturn_orbit", "titan", "enceladus", "halcyon_orbit", "viridia", "neridia",
        "aetheris", "vulkar");

    private final WorldSelfTest t;
    private ServerPlayer pilot;

    MigrationCheck(WorldSelfTest t) {
        this.t = t;
    }

    void plan() {
        t.run("!the world records its releases: the old ones kept, this release added, data version " + DataVersions.CURRENT, () -> {
            WorldInfo info = WorldInfo.get(t.server);
            ListTag history;
            try {
                var f = WorldInfo.class.getDeclaredField("history");
                f.setAccessible(true);
                history = (ListTag) f.get(info);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
            List<String> h = new ArrayList<>();
            for (int i = 0; i < history.size(); i++) h.add(history.getString(i));
            t.note("history: " + h);
            check(info.dataVersion() == DataVersions.CURRENT, "data version " + info.dataVersion());
            String release = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(Starhaven.MOD_ID).orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
            check(h.size() >= 2 && h.get(h.size() - 1).startsWith(release), release + " appended");
            check(h.stream().anyMatch(s -> s.startsWith("0.5.")), "an older 0.5 release is in the history");
        });
        t.run("the old saved data loaded: vessels, their interiors, docks and stations", () -> {
            SpaceData d = SpaceData.get(t.server);
            t.note("stations " + d.stations().size() + ", docks " + d.docks().size() + ", vessels " + d.vessels().size());
            Set<Integer> cells = new java.util.HashSet<>();
            for (VesselRecord v : d.vessels()) {
                t.note("vessel " + v.id + " " + v.shipClass + " '" + v.name + "' state " + v.state + " at " + v.planet().id() + " fuel " + v.fuel
                    + " O2 " + v.oxygen + "/" + v.oxygenCapacity() + " energy " + v.energy + " water " + v.water + " interiorBuilt "
                    + v.interiorBuilt + " cell " + v.cell);
                check(v.fuel >= 0 && v.oxygen >= 0 && v.oxygen <= v.oxygenCapacity() && v.energy >= 0, "vessel " + v.id + " reserves sane");
                check(v.cell < 0 || cells.add(v.cell), "vessel " + v.id + " has its own interior cell");
            }
            check(!d.docks().isEmpty(), "docks kept");
        });
        t.run("the old pilot's research, inventory and air are kept", () -> {
            pilot = t.joinPilot(t.level(net.minecraft.world.level.Level.OVERWORLD));
            List<String> known = Discoveries.all(pilot);
            int items = 0;
            for (var s : pilot.getInventory().items) if (!s.isEmpty()) items++;
            t.note("pilot in " + pilot.level().dimension().location() + " at " + pilot.blockPosition() + ": " + known.size()
                + " discoveries/research, " + items + " inventory stacks, suit O2 " + com.starhaven.survival.Oxygen.total(pilot));
            // the exact count before the update is compared offline (tools/check/world_summary.py on the pristine copy)
            check(!known.isEmpty(), "research kept: " + known.size());
            check(items > 0, "inventory kept");
        });
        // Radiation removed (DECISIONS 110-111, data version 8): whatever radiation gear the old pilot carried converts once,
        // on the first second online. Holds for any old world; the counts are in the [migrate] line and the note.
        t.await("radiation gear an older world kept is converted once (data version " + DataVersions.CURRENT + ")", () -> t.waited >= 40, 60, () -> {
            var data = pilot.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER);
            check(data.dataVersion() == DataVersions.CURRENT, "player data version " + data.dataVersion());
            var inv = pilot.getInventory();
            List<net.minecraft.world.item.ItemStack> all = new ArrayList<>(inv.items);
            all.addAll(inv.armor);
            all.addAll(inv.offhand);
            int retired = 0;
            for (var s : all) {
                check(!com.starhaven.survival.Suits.modules(s).contains(com.starhaven.survival.Suits.RETIRED_RADIATION_SHIELDING),
                    "no Radiation Shielding module left in " + s.getHoverName().getString());
                var pot = s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                check(pot == null || pot.potion().isEmpty() || !pot.potion().get().unwrapKey().orElseThrow().location().getPath().contains("radiation"),
                    "no Radiation Ward left: " + s.getHoverName().getString());
                if (com.starhaven.survival.RadiationRetired.retired(s.getItem())) retired += s.getCount();
            }
            check(com.starhaven.wildlife.WildEffects.RADIATION_WARD == null || !pilot.hasEffect(com.starhaven.wildlife.WildEffects.RADIATION_WARD),
                "Radiation Ward effect cleared");
            StringBuilder bag = new StringBuilder();
            for (var s : inv.items) if (!s.isEmpty()) bag.append(s.getCount()).append(' ').append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).append(", ");
            t.note("after the migration: " + retired + " retired item(s) left to salvage; bag: " + bag);
        });
        t.run("every Stage 6 dimension exists and generates on first use (no world reset)", () -> {
            int n = 0;
            for (Planet p : Planets.ALL) {
                if (OLD_PLACES.contains(p.id())) continue;
                ServerLevel l = t.server.getLevel(p.dimension());
                check(l != null, p.id() + " dimension loaded");
                long t0 = System.nanoTime();
                LevelChunk c = l.getChunk(0, 0);
                int top = c.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8);
                double ms = (System.nanoTime() - t0) / 1e6;
                if (!p.orbit()) check(top > l.getMinBuildHeight(), p.id() + " has ground at the origin");
                t.note(p.id() + ": chunk (0,0) generated in " + String.format("%.0f", ms) + " ms, surface y " + top);
                n++;
            }
            check(n == Planets.ALL.size() - OLD_PLACES.size(), n + " new places");
        });
        t.run("the new stars become reachable once their routes are known", () -> {
            ShipStats stats = new ShipStats(ShipClass.WAYFARER, EnumSet.of(Upgrade.INTERSTELLAR_DRIVE, Upgrade.DEEP_SPACE_DRIVE));
            Travel.Ship ship = new Travel.Ship(stats, Planets.SATURN_ORBIT, 99_999, 100, false, -1, true, pilot);
            for (String star : List.of("elysian", "obsidian", "nyx")) {
                String route = "research_route_" + star;
                boolean knew = Discoveries.knows(pilot, route);
                List<Travel.Option> before = options(ship, star);
                check(!before.isEmpty(), star + " places listed in navigation");
                if (!knew) check(before.stream().allMatch(o -> key(o.problem()).equals("nav.starhaven.needs_route")), star + ": needs its route first");
                Discoveries.unlock(pilot, route);
                List<Travel.Option> after = options(ship, star);
                check(after.stream().noneMatch(o -> key(o.problem()).equals("nav.starhaven.needs_route")), star + ": the route is known now");
                t.note(star + ": " + before.size() + " places; before the route: " + key(before.get(0).problem()) + "; after: "
                    + (after.get(0).problem() == null ? "ready" : key(after.get(0).problem())));
            }
        });
        t.run("deep space stays hidden until surveyed", () -> {
            ShipStats stats = new ShipStats(ShipClass.KESTREL, EnumSet.of(Upgrade.DEEP_SPACE_DRIVE));
            Travel.Ship ship = new Travel.Ship(stats, Planets.SATURN_ORBIT, 2400, 100, true, -1, true, pilot);
            boolean listed = Travel.options(t.server, ship).stream().anyMatch(o -> o.planet().equals(DeepSpacePlaces.DERELICT_FIELD.id()));
            check(listed == DeepSpacePlaces.visibleTo(pilot, DeepSpacePlaces.DERELICT_FIELD), "listed only when surveyed");
            check(!listed, "an old world's pilot has not surveyed the belt graveyard");
        });
        t.run("the pilot leaves", () -> {
            pilot.connection.disconnect(Component.literal("migration check done"));
            Starhaven.LOG.info("[selftest] migration check done");
        });
    }

    private List<Travel.Option> options(Travel.Ship ship, String star) {
        return Travel.options(t.server, ship).stream()
            .filter(o -> Planets.byId(o.planet()).map(p -> Planets.star(p).id().equals(star)).orElse(false))
            .filter(o -> o.kind() == Travel.Kind.SURFACE).toList();
    }

    private static String key(Component c) {
        if (c == null) return "none";
        return c.getContents() instanceof TranslatableContents tc ? tc.getKey() : c.getString();
    }
}
