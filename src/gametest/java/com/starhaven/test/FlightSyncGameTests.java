package com.starhaven.test;

import com.starhaven.registry.ModEntities;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Hotfix 0.5.1: the cockpit's ship id and the trackers' position base (since Stage 7K the server moves the ship in
 * every state, ground maneuvering included). The network side (latency,
 * packets) is covered for real by the landing repro on a dedicated server ({@code tools/check/run_landrepro.sh}).
 */
public class FlightSyncGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /**
     * Menu data travels as 16-bit shorts (ClientboundContainerSetDataPacket). The cockpit must still name the right
     * ship when entity ids pass 32767 (any server that has run a while), or it says "sit in the pilot seat" to the pilot.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void cockpitMenuCarriesLargeShipIds(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        for (var type : new net.minecraft.world.entity.EntityType[]{ModEntities.SKYLARK, ModEntities.KESTREL}) {
            SkylarkEntity ship = (SkylarkEntity) type.create(h.getLevel());
            ship.setFuel(777);
            for (int id : new int[]{7, 32_767, 32_768, 40_000, 65_535, 65_536, 1_234_567}) {
                ship.setId(id);
                CockpitMenu server = new CockpitMenu(1, player.getInventory(), ship);
                CockpitMenu client = new CockpitMenu(1, player.getInventory());
                ContainerData data = data(server);
                // exactly what the network does: write as short, read back as short
                for (int i = 0; i < data.getCount(); i++) client.setData(i, (short) data.get(i));
                check(client.shipId() == id, type + ": ship id " + id + " arrived as " + client.shipId());
                check(client.fuel() == 777, "fuel arrived as " + client.fuel());
                check(client.state() == SkylarkEntity.State.LANDED, "state arrived as " + client.state());
            }
        }
        h.succeed();
    }

    private static ContainerData data(CockpitMenu menu) {
        try {
            for (var f : CockpitMenu.class.getDeclaredFields()) {
                if (ContainerData.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return (ContainerData) f.get(menu);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("menu data: " + e);
        }
        throw new GameTestAssertException("no menu data");
    }

    /**
     * Stage 7K: there is no client control any more. Entering and leaving ground maneuvering still asks the tracker for
     * the absolute position once (every client's base agrees with the server), and nothing is ever handed to a client.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void landingHandOverResyncsTrackers(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var pilot = h.makeMockServerPlayerInLevel();
        pilot.setGameMode(GameType.SURVIVAL);
        SkylarkEntity ship = ModEntities.SKYLARK.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        ship.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(ship);
        ship.setFuel(500);
        pilot.startRiding(ship, true);
        check(ship.hasPassenger(pilot), "pilot seated");
        ship.command(pilot, "maneuver");
        check(ship.state() == SkylarkEntity.State.MANEUVER, "maneuvering: " + ship.state());
        check(resyncPending(ship), "lifting into the hover asks the tracker for an absolute position");
        check(ship.getControllingPassenger() == null, "the server moves the ship");
        h.runAfterDelay(2, () -> {
            check(!resyncPending(ship), "sent on the next tracker update");
            ship.command(pilot, "maneuver");
            check(ship.state() == SkylarkEntity.State.DESCENDING, "setting down: " + ship.state());
            check(resyncPending(ship), "leaving the hover asks the tracker for an absolute position");
            check(ship.getControllingPassenger() == null, "the server steers the descent");
        });
        h.runAfterDelay(4, () -> check(!resyncPending(ship), "sent on the next tracker update"));
        h.succeedWhen(() -> {
            check(ship.state() == SkylarkEntity.State.LANDED, "landed: " + ship.state());
            check(ship.hasPassenger(pilot), "pilot still seated after landing");
            check(!resyncPending(ship), "no resync for DESCENDING -> LANDED");
        });
    }

    private static boolean resyncPending(SkylarkEntity ship) {
        return com.starhaven.ship.TrackerSync.absolutePending(ship);
    }

    /** Bunched updates: a position-only update in the same tick must not drop a pending turn (the parking yaw). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
    public void positionUpdateKeepsPendingTurn(GameTestHelper h) {
        SkylarkEntity ship = ModEntities.SKYLARK.create(h.getLevel());
        ship.setYRot(10);
        ship.lerpTo(1, 2, 3, 90, 0, 3);
        check(Math.abs(ship.lerpTargetYRot() - 90) < 1e-3, "pending turn kept: " + ship.lerpTargetYRot());
        h.succeed();
    }
}
