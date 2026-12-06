package com.starhaven.survival;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.world.MoonTerrain;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The environment acting on players: once a second they breathe (consume or refill oxygen), take vacuum damage when
 * out of air, feel crater cold and orbital radiation, and get the planet's gravity; in orbit, several times a second,
 * zero-gravity spacewalking is switched on outside pressurised modules and off inside them. Also welcomes new players
 * with a PDA and recovers spacewalkers who drift too far from their station.
 */
public final class SurvivalTicker {

    public static final ResourceKey<DamageType> VACUUM = ResourceKey.create(Registries.DAMAGE_TYPE, Starhaven.id("vacuum"));
    private static final net.minecraft.resources.ResourceLocation GRAVITY_ID = Starhaven.id("planet_gravity");
    private static final net.minecraft.resources.ResourceLocation FALL_ID = Starhaven.id("planet_fall");
    private static final net.minecraft.resources.ResourceLocation SAFE_FALL_ID = Starhaven.id("planet_safe_fall");
    /** Player tag: this player's flight was granted by zero-g spacewalking (so we may take it away again). */
    private static final String EVA_TAG = "starhaven_eva";
    public static final int RADIATION_SICK = 300;
    /** Spacewalkers further than this from every station are pulled back by their suit tether. */
    public static final int TETHER_RANGE = 160;
    /** A spacewalker within this many blocks of a spacecraft is tethered to it (Stage 5). */
    public static final int SHIP_TETHER_RANGE = 96;

    /** Environment flags for the HUD. */
    public static final int FLAG_COLD = 1, FLAG_RADIATION = 2, FLAG_EVA = 4, FLAG_LAMP = 8, FLAG_STORM = 16, FLAG_MARS = 32;

    private SurvivalTicker() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(SurvivalTicker::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> welcome(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WARNED.remove(handler.getPlayer().getUUID()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof LivingEntity living) applyGravity(living);
            // Dropped items float in orbit instead of falling into the void.
            if (entity instanceof ItemEntity item && Planets.isOrbit(level)) item.setNoGravity(true);
        });
    }

    /** First-habitat guide, last step: carrying an emergency reserve (an Oxygen Candle or a full spare tank). */
    private static void reserveCheck(ServerPlayer player) {
        boolean reserve = false;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(com.starhaven.registry.ModItems.OXYGEN_CANDLE)
                || (Oxygen.capacity(s) > 0 && Oxygen.stored(s) >= Oxygen.capacity(s))) {
                reserve = true;
                break;
            }
        }
        if (!reserve) return;
        var done = player.server.getAdvancements().get(com.starhaven.Starhaven.id("finite_oxygen"));
        if (done != null && player.getAdvancements().getOrStartProgress(done).isDone()) {
            com.starhaven.advancement.Milestones.lifeSupport(player, "ls_reserve");
        }
    }

    private static void welcome(ServerPlayer player) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.welcomed()) return;
        player.setAttached(ModAttachments.PLAYER, data.welcomed(true));
        player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.PDA));
        Hints.show(player, "welcome");
    }

    private static void tick(MinecraftServer server) {
        boolean second = server.getTickCount() % 20 == 0;
        boolean quick = server.getTickCount() % 5 == 0;
        if (second) Hazards.stormNotices(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level().dimension().equals(Planets.ENCELADUS_KEY)) Hazards.geysers(player);
            if (quick) spacewalk(player);
            if (!second) continue;
            applyGravity(player);
            if (player.isSpectator()) continue;
            if (server.getTickCount() % 100 == 0) reserveCheck(player);
            breathe(player);
        }
    }

    // ------------------------------------------------------------------ spacewalking

    /** Inside a station module: gravity plating. Outside, in orbit: suit thrusters (flight controls, slow). */
    private static void spacewalk(ServerPlayer player) {
        boolean orbit = Planets.isOrbit(player.level());
        boolean ours = player.getTags().contains(EVA_TAG);
        boolean survival = !player.isCreative() && !player.isSpectator();
        boolean eva = orbit && survival && !insideModule(player) && !player.isPassenger() && !inAncientField(player);
        var abilities = player.getAbilities();
        if (eva) {
            float speed = Suits.has(player, Suits.MANEUVERING_UNIT) ? 0.045f : 0.022f;
            if (!ours || !abilities.mayfly || !abilities.flying || abilities.getFlyingSpeed() != speed) {
                abilities.mayfly = true;
                abilities.flying = true;
                abilities.setFlyingSpeed(speed);
                player.addTag(EVA_TAG);
                player.onUpdateAbilities();
                applyGravity(player);
                Hints.show(player, "spacewalk");
            }
            player.fallDistance = 0;
            if (player.getY() < SpaceData.STATION_Y - 120 || player.getY() > SpaceData.STATION_Y + 150 || tooFar(player)) tether(player);
        } else if (ours) {
            player.removeTag(EVA_TAG);
            if (survival) {
                abilities.mayfly = false;
                abilities.flying = false;
            }
            abilities.setFlyingSpeed(0.05f);
            player.onUpdateAbilities();
            applyGravity(player); // gravity plating takes hold the moment you step inside
        }
    }

    /** Stage 7E: inside an ancient gravity field (an orbital ruin's halls) a player walks, at the field's gravity. */
    private static boolean inAncientField(ServerPlayer player) {
        return com.starhaven.ancient.ruin.Wards.gravityAt(player.serverLevel(), player.blockPosition()) >= 0;
    }

    private static boolean insideModule(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        HabitatManager habitats = HabitatManager.get(level);
        return habitats.interiorAt(player.blockPosition()) != null || habitats.interiorAt(BlockPos.containing(player.getEyePosition())) != null;
    }

    private static boolean tooFar(ServerPlayer player) {
        if (player.server.getTickCount() % 20 != 0) return false;
        // Stage 5: your own spacecraft is an anchor too, so a derelict far from any station can be reached by flying
        // there (local flight) and stepping out: the tether only reels you in when you drift away from both
        if (!player.serverLevel().getEntitiesOfClass(com.starhaven.ship.SkylarkEntity.class, player.getBoundingBox().inflate(SHIP_TETHER_RANGE)).isEmpty()) return false;
        // Stage 6: a parked Odyssey anchors spacewalkers around its hull too
        if (!player.serverLevel().getEntitiesOfClass(com.starhaven.odyssey.OdysseyEntity.class, player.getBoundingBox().inflate(TETHER_RANGE)).isEmpty()) return false;
        // Stage 6H: a deep-space site (derelict, station, rig, observation post) anchors spacewalkers around it too
        if (com.starhaven.deepspace.DeepSpaceContent.anchored(player)) return false;
        Station s = SpaceData.get(player.server).nearestStation(Planets.of(player.level().dimension()).get().id(), player.blockPosition());
        return s == null || Math.sqrt(s.centre.distSqr(player.blockPosition())) > TETHER_RANGE;
    }

    /** The suit tether reels a lost spacewalker back to the nearest station's docking port (or to Earth). */
    private static void tether(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SpaceData data = SpaceData.get(player.server);
        Station s = data.nearestStation(Planets.of(level.dimension()).get().id(), player.blockPosition());
        Vec3 to;
        // Stage 6: reeled back to the nearest parked Odyssey's airlock when it is closer than any station
        com.starhaven.space.VesselRecord ship = null;
        double best = s == null ? Double.MAX_VALUE : s.centre.distSqr(player.blockPosition());
        for (com.starhaven.space.VesselRecord v : com.starhaven.odyssey.Odysseys.all(player.server)) {
            if (!v.dimension.equals(level.dimension()) || v.state != com.starhaven.space.VesselRecord.State.LANDED) continue;
            double d = v.ground.distanceToSqr(player.position());
            if (d < best) { best = d; ship = v; }
        }
        if (ship != null) {
            Vec3 side = new Vec3(com.starhaven.odyssey.Odysseys.HULL_WIDTH / 2.0 + 2, 6, 0).yRot(-ship.yaw * net.minecraft.util.Mth.DEG_TO_RAD);
            to = ship.ground.add(side);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), player.getXRot());
        } else if (s != null) {
            Dock dock = data.docksOf(s.id).stream().findFirst().orElse(null);
            to = dock != null ? Docks.park(dock.pos, dock.facing, ShipClass.SKYLARK).add(0, 1, 0) : Vec3.atCenterOf(s.centre.above(2));
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), player.getXRot());
        } else {
            ServerLevel earth = player.server.overworld();
            BlockPos spawn = earth.getSharedSpawnPos();
            player.teleportTo(earth, spawn.getX() + 0.5, earth.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ()), spawn.getZ() + 0.5, 0, 0);
        }
        player.displayClientMessage(Component.translatable("message.starhaven.tether").withStyle(ChatFormatting.GOLD), false);
        player.playNotifySound(ModSounds.HATCH, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    // ------------------------------------------------------------------ breathing and hazards

    /** Personal-supply warnings, in seconds of air at the current rate of use (O₂ units at the plain 1 O₂/s). */
    public static final int WARN_LOW = 60, WARN_CRITICAL = 20;
    /** Stage 7A: the last warning each player heard (0 none, 1 low, 2 critical), so a rise in the rate warns at once. */
    private static final java.util.Map<java.util.UUID, Integer> WARNED = new java.util.concurrent.ConcurrentHashMap<>();

    private static void breathe(ServerPlayer player) {
        com.starhaven.data.Migrations.player(player);
        if (player.getInventory().countItem(net.minecraft.world.item.Items.RAW_IRON) > 0
            || player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT) > 0) Hints.show(player, "first_iron");
        Breathing.Air air = Breathing.air(player);
        boolean creative = player.isCreative() || player.isSpectator();
        boolean suit = Oxygen.wearsFullSuit(player);
        int flags = 0;
        boolean cold = false;
        double breathingRate = 0;   // Stage 7: sent to the HUD so its "time left" uses the warnings' rate
        if (air != Breathing.Air.VACUUM) {
            // Breathable air comes from a finite supply (except a planet's own atmosphere). Ships, vehicles and vessels
            // also top the suit and tanks up — moving oxygen out of their reservoir, never creating it.
            com.starhaven.oxygen.OxygenReservoir craft = Breathing.craft(player, air);
            // a sealed cabin with air: the occupant never drowns, even under water
            if (craft != null) player.setAirSupply(player.getMaxAirSupply());
            if (craft != null && !creative) {
                if (air != Breathing.Air.VESSEL) craft.takeOxygen(1);   // vessels count their crew in Vessels.tick
                com.starhaven.oxygen.OxygenTransfers.toPlayer(craft, player, com.starhaven.oxygen.OxygenTransfers.refillRate());
                lowSupplyWarning(player, craft.oxygen(), craft.oxygenCapacity());
            }
            if (air == Breathing.Air.HABITAT) Hints.show(player, "habitat_air");
            if (air == Breathing.Air.HABITAT || air == Breathing.Air.ATMOSPHERE) com.starhaven.Stage3Events.breathable(player);
            if (air == Breathing.Air.HABITAT && com.starhaven.world.Planets.isMars(player.level())) {
                com.starhaven.advancement.Milestones.award(player, "mars_habitat");
            }
            if (air == Breathing.Air.SHELTER) {
                if (!creative) com.starhaven.explore.ShelterCoreBlockEntity.breathe(player.serverLevel(), player);
                Hints.show(player, "shelter");
            }
        } else if (!creative) {
            var habitats = HabitatManager.get(player.serverLevel());
            var module = habitats.interiorAt(BlockPos.containing(player.getEyePosition()));
            if (module != null) Hints.show(player, "habitat_no_air");
            if (player.getVehicle() instanceof com.starhaven.oxygen.OxygenReservoir r && r.oxygen() <= 0) Hints.show(player, "craft_no_air");
            Hints.show(player, "vacuum");
            cold = inCraterShadow(player) || com.starhaven.mars.MarsWorld.cold(player) || extremeTemperature(player);
            float storm = com.starhaven.mars.MarsWeather.intensity(player.serverLevel());
            if (storm > 0.5f) flags |= FLAG_STORM;
            if (!suit) {
                hurt(player, 3.0f);
                player.displayClientMessage(Component.translatable("message.starhaven.no_suit").withStyle(ChatFormatting.RED), true);
            } else {
                int use = 1;                                   // one O₂ unit a second
                if (cold && !Suits.has(player, Suits.THERMAL_LINING)) {
                    use = 2;                                   // suit heaters
                    Hints.show(player, com.starhaven.world.Planets.isMars(player.level()) ? "mars_cold"
                        : Planets.has(player.level(), com.starhaven.world.Planet.Hazard.HEAT) ? "heat" : "crater_cold");
                }
                // the average rate (a storm adds its share every other second)
                double rate = use + (storm > 0.5f ? 0.5 * Math.max(1, use / 2) : 0);
                breathingRate = rate;
                if (storm > 0.5f && player.server.getTickCount() % 40 < 20) use += Math.max(1, use / 2);   // ×1.5: filters against the dust
                int missing = Oxygen.consume(player, use);
                int after = Oxygen.total(player);
                // Stage 7A: the warnings follow the time left, not the units left. In heat, cold or a dust storm 60 O₂
                // lasts 30 or 24 s, so the "low" warning used to come with half the time it promises. Thresholds are
                // now 60 and 20 seconds at the current rate, and a rate that rises (stepping into a cold crater) warns
                // at once instead of waiting for the next crossing.
                int low = (int) Math.ceil(WARN_LOW * rate), critical = (int) Math.ceil(WARN_CRITICAL * rate);
                int level = after <= critical ? 2 : after <= low ? 1 : 0;
                int warned = WARNED.getOrDefault(player.getUUID(), 0);
                if (level != warned) WARNED.put(player.getUUID(), level);
                if (missing > 0) {
                    hurt(player, 2.0f);
                    player.displayClientMessage(Component.translatable("message.starhaven.out_of_oxygen").withStyle(ChatFormatting.RED), true);
                    player.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
                    Hints.show(player, "oxygen_recovery");
                } else if (level > warned) {
                    warn(player, (int) (after / rate), level == 2 ? ModSounds.OXYGEN_CRITICAL : ModSounds.OXYGEN_LOW);
                } else if (level == 2 && player.server.getTickCount() % 60 < 20) {
                    player.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 0.6f, 1f);
                }
            }
        }
        if (!creative) destinationHazards(player, air, suit);
        if (cold) flags |= FLAG_COLD;
        if (com.starhaven.world.Planets.isMars(player.level())) flags |= FLAG_MARS;
        int dose = radiation(player, air);
        if (dose > 0) flags |= FLAG_RADIATION;
        if (player.getTags().contains(EVA_TAG)) flags |= FLAG_EVA;
        if (helmetLamp(player)) flags |= FLAG_LAMP;
        int[] supply = Breathing.supply(player, air);
        int habitatStatus = 0;
        if (player.level() instanceof net.minecraft.server.level.ServerLevel sl && air != Breathing.Air.COCKPIT && air != Breathing.Air.VEHICLE) {
            var habitats = com.starhaven.habitat.HabitatManager.get(sl);
            var module = habitats.interiorAt(BlockPos.containing(player.getEyePosition()));
            if (module != null) {
                habitatStatus = 1 + habitats.status(sl, module).ordinal();
                if (supply == null) {
                    var h = habitats.habitat(module);
                    supply = new int[]{habitats.oxygen(h), habitats.airCapacity(h)};
                }
            }
        }
        ModNetwork.sendEnvironment(player, air, flags, dose, supply == null ? -1 : supply[0], supply == null ? 0 : supply[1], habitatStatus, breathingRate);
    }

    /** A craft's reservoir crossing 10 % (and running dry) warns everyone breathing from it. */
    private static void lowSupplyWarning(ServerPlayer player, int oxygen, int capacity) {
        if (capacity <= 0) return;
        int tenth = capacity / 10;
        if (oxygen == tenth || oxygen == tenth - 1) {
            player.displayClientMessage(Component.translatable("message.starhaven.craft_air_low", Oxygen.time(oxygen)).withStyle(ChatFormatting.GOLD), false);
            player.playNotifySound(ModSounds.OXYGEN_LOW, SoundSource.PLAYERS, 1f, 1f);
        } else if (oxygen == 0) {
            player.displayClientMessage(Component.translatable("message.starhaven.craft_air_out").withStyle(ChatFormatting.RED), false);
            player.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
        }
    }

    /** {@code secondsLeft}: the air left at the current rate of use. */
    private static void warn(ServerPlayer player, int secondsLeft, net.minecraft.sounds.SoundEvent sound) {
        player.displayClientMessage(Component.translatable("message.starhaven.low_oxygen", Oxygen.time(secondsLeft)).withStyle(ChatFormatting.GOLD), true);
        player.playNotifySound(sound, SoundSource.PLAYERS, 1f, 1f);
        Hints.show(player, "low_oxygen");
    }

    /**
     * Stage 4 worlds: scorching (Mercury by day, Venus) or frozen (Mercury's night and shadowed valleys, Europa, Titan,
     * Enceladus). Either way the suit's climate control doubles its oxygen use unless the Thermal Lining is fitted.
     */
    private static boolean extremeTemperature(ServerPlayer player) {
        var planet = Planets.of(player.level().dimension()).orElse(null);
        if (planet == null) return false;
        if (planet == Planets.MERCURY) return true;   // day: heat; night and shadowed valleys: cold
        return planet.has(com.starhaven.world.Planet.Hazard.HEAT) || planet.has(com.starhaven.world.Planet.Hazard.COLD);
    }

    /**
     * Venus' crushing, acidic air and Europa's deep ocean: without the Pressure Layer suit module the pressure hurts and
     * the acid eats the suit. Underwater a suited astronaut breathes from the suit, never from the water (no drowning).
     */
    private static void destinationHazards(ServerPlayer player, Breathing.Air air, boolean suit) {
        boolean shielded = suit && Suits.has(player, Suits.PRESSURE_LAYER);
        if (suit && player.isUnderWater() && Oxygen.total(player) > 0) player.setAirSupply(player.getMaxAirSupply());
        if (air != Breathing.Air.VACUUM || player.getVehicle() != null) return;
        boolean venus = player.level().dimension().equals(Planets.VENUS_KEY);
        boolean deep = player.level().dimension().equals(Planets.EUROPA_KEY) && player.isUnderWater() && player.getY() < 20;
        if (player.level().dimension().equals(Planets.EUROPA_KEY) && player.isInWater() && player.getY() < 12) {
            com.starhaven.advancement.Milestones.award(player, "europa_ocean");
        }
        // Stage 5: Venus's pressure depends on how low you are (the high tessera is survivable, the rifts are not)
        int crush = venus ? Hazards.venusPressure(player, shielded) : deep && !shielded ? 1 : 0;
        if (crush == 1) {
            hurt(player, venus ? 2.0f : 1.0f);
            player.displayClientMessage(Component.translatable(venus ? "message.starhaven.venus_pressure_depth" : "message.starhaven.ocean_pressure",
                Hazards.VENUS_SAFE_BARE).withStyle(ChatFormatting.RED), true);
            Hints.show(player, venus ? "venus_surface" : "ocean_pressure");
        } else if (crush == 2 && player.server.getTickCount() % 40 < 20) {
            hurt(player, 1.0f);
            player.displayClientMessage(Component.translatable("message.starhaven.venus_pressure_deep", Hazards.VENUS_SAFE_LAYER)
                .withStyle(ChatFormatting.GOLD), true);
        }
        if (venus && suit && !shielded && player.server.getTickCount() % 40 < 20) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                player.getItemBySlot(slot).hurtAndBreak(1, player, slot);
            }
        }
    }

    /** Deep crater floors on the Moon never see the Sun: bitterly cold. */
    public static boolean inCraterShadow(ServerPlayer player) {
        return player.level().dimension().equals(Planets.MOON_KEY) && player.getY() < MoonTerrain.BASE_HEIGHT - 10;
    }

    /** Spacewalks in orbit build up a radiation dose; it fades again under shielding (anywhere else). */
    private static int radiation(ServerPlayer player, Breathing.Air air) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        int dose = data.radiation();
        boolean orbit = Planets.isOrbit(player.level());
        boolean belts = Planets.has(player.level(), com.starhaven.world.Planet.Hazard.RADIATION);
        boolean exposed = (orbit || belts || com.starhaven.mars.MarsWorld.irradiated(player)) && air == Breathing.Air.VACUUM && !player.isCreative();
        // Jupiter's belts reach into habitats without Radiation Lining (and into an unshielded ship)
        // (Mercury's radiation is the Sun's: it bites outdoors, but any sealed habitat there is shielding enough)
        if (belts && Hazards.inJovianSpace(player.serverLevel()) && !player.isCreative() && air == Breathing.Air.HABITAT) exposed = !habitatLined(player);
        int next = dose;
        if (exposed) {
            // In orbit +1 a second; on Mars' surface (thin atmosphere) +1 every 2 s; shielding cuts both by four.
            int period = (belts ? 10 : orbit ? 20 : 40) * (Suits.has(player, Suits.RADIATION_SHIELDING) ? 4 : 1);
            if (belts && air == Breathing.Air.HABITAT) period = 40;
            if (com.starhaven.wildlife.WildEffects.radiationWard(player)) period *= 2;   // Stage 7F: Potion of Radiation Ward
            int storm = Hazards.stormMultiplier(player, air);   // Stage 5: Jovian radiation storms
            if (player.server.getTickCount() % period < 20) next = dose + storm * (belts && air == Breathing.Air.VACUUM && !Suits.has(player, Suits.RADIATION_SHIELDING) ? 2 : 1);
            if (dose == 120) Hints.show(player, "radiation");
        } else if (dose > 0) {
            next = Math.max(0, dose - 3);
        }
        int flare = com.starhaven.environment.EnvironmentEvents.flareDose(player, air);   // Stage 7H: a solar flare
        if (flare > 0) next = Math.max(next, dose) + flare;
        if (next != dose) player.setAttached(ModAttachments.PLAYER, data.withRadiation(next));
        if (next >= RADIATION_SICK) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false, true));
            if (dose < RADIATION_SICK) {
                player.displayClientMessage(Component.translatable("message.starhaven.radiation_sick").withStyle(ChatFormatting.RED), false);
            }
        }
        return next;
    }

    private static boolean habitatLined(ServerPlayer player) {
        var habitats = HabitatManager.get(player.serverLevel());
        var m = habitats.interiorAt(BlockPos.containing(player.getEyePosition()));
        return m == null || HabitatManager.allHave(habitats.habitat(m), com.starhaven.habitat.HabitatModule.Plating.RADIATION);
    }

    /** Helmet lamp: lights dark places away from Earth (night vision while it is dark around you). */
    private static boolean helmetLamp(ServerPlayer player) {
        if (!Suits.has(player, Suits.HELMET_LAMP) || Planets.breathable(player.level())) return false;
        int light = player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition()));
        if (light >= 8) return false;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15 * 20, 0, true, false, false));
        return true;
    }

    private static void hurt(ServerPlayer player, float amount) {
        DamageSource source = new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(VACUUM));
        player.hurt(source, amount);
    }

    // ------------------------------------------------------------------ gravity

    /** Moon gravity: lower gravity attribute and softer falls; inside a station module, gravity plating (Earth-normal). */
    public static void applyGravity(LivingEntity entity) {
        double g = Planets.gravity(entity.level());
        if (Planets.isOrbit(entity.level()) && entity.level() instanceof ServerLevel level
            && HabitatManager.get(level).interiorAt(entity.blockPosition()) != null) {
            g = 1.0;
        } else if (Planets.isOrbit(entity.level()) && entity.level() instanceof ServerLevel level) {
            float field = com.starhaven.ancient.ruin.Wards.gravityAt(level, entity.blockPosition());
            if (field >= 0) g = field;     // Stage 7E: an ancient gravity field
        }
        AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        AttributeInstance fall = entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
        if (gravity == null) return;
        AttributeModifier existing = gravity.getModifier(GRAVITY_ID);
        if (g >= 0.999) {
            if (existing != null) gravity.removeModifier(GRAVITY_ID);
            if (fall != null) fall.removeModifier(FALL_ID);
            AttributeInstance safe = entity.getAttribute(Attributes.SAFE_FALL_DISTANCE);
            if (safe != null) safe.removeModifier(SAFE_FALL_ID);
            return;
        }
        if (existing != null && Math.abs(existing.amount() - (g - 1.0)) > 1e-6) {
            gravity.removeModifier(GRAVITY_ID);
            existing = null;
        }
        if (existing == null) gravity.addTransientModifier(new AttributeModifier(GRAVITY_ID, g - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        // A fall hurts as much as the impact speed says: falling h blocks at gravity g lands like h*g blocks on Earth,
        // so the 3-block safe distance becomes 3/g (18 on the Moon). Without this, an ordinary Moon jump (apex ~6.7
        // blocks) cost half a heart every time: vanilla rounds any positive fall damage up to 1.
        AttributeInstance safe = entity.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (safe != null) {
            double extra = 3.0 / Math.max(0.05, g) - 3.0;
            AttributeModifier safeMod = safe.getModifier(SAFE_FALL_ID);
            if (safeMod != null && Math.abs(safeMod.amount() - extra) > 1e-6) {
                safe.removeModifier(SAFE_FALL_ID);
                safeMod = null;
            }
            if (safeMod == null) safe.addTransientModifier(new AttributeModifier(SAFE_FALL_ID, extra, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeModifier fallMod = fall == null ? null : fall.getModifier(FALL_ID);
        if (fall != null && fallMod != null && Math.abs(fallMod.amount() - (g - 1.0)) > 1e-6) {
            fall.removeModifier(FALL_ID);
            fallMod = null;
        }
        if (fall != null && fallMod == null) fall.addTransientModifier(new AttributeModifier(FALL_ID, g - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}
