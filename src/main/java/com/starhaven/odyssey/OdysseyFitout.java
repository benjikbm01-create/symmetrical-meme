package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlocks;
import com.starhaven.space.Dock;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Odyssey's fit-out (workstream O-sys): once the interior build has left the functional {@link OdysseyLayout}
 * anchors as air, this places the functional blocks there and registers the hangar bays as docks linked to the ship.
 * Installed as {@link OdysseyInterior#FITOUT} at start-up.
 * <p>
 * Exactly these anchors are filled here: HELM, NAV_TABLE, COMMS, ENGINEERING, LIFE_SUPPORT, REACTOR, LAB, MEDICAL,
 * every POWER_TAP and OXYGEN_TAP, the bay ports and the berth plaques. The interior build (O-art) already places the
 * hatches (AIRLOCKS), deck-map terminals, status displays, vehicle charging pads, berth bunks and lockers, so they are
 * never placed twice. An anchor's facing is the side the block's front shows.
 */
public final class OdysseyFitout {

    /** Stage 7F: the galley counter's cooker (port forward, deck 1; the interior design put a smoker here). */
    public static final OdysseyLayout.Anchor GALLEY = new OdysseyLayout.Anchor(50, 8, 92, Direction.SOUTH);

    private OdysseyFitout() {}

    public static void install() {
        OdysseyInterior.FITOUT = OdysseyFitout::fit;
    }

    public static void fit(ServerLevel level, BlockPos origin) {
        SpaceData data = SpaceData.get(level.getServer());
        VesselRecord v = data.vesselByCell(VesselRecord.cellOf(origin));
        place(level, origin, OdysseyLayout.HELM, ModBlocks.HELM_CONSOLE);
        place(level, origin, OdysseyLayout.NAV_TABLE, OdysseyBlocks.NAV_TABLE);
        place(level, origin, OdysseyLayout.COMMS, OdysseyBlocks.COMMS_CONSOLE);
        place(level, origin, OdysseyLayout.ENGINEERING, ModBlocks.ENGINEERING_CONSOLE);
        place(level, origin, OdysseyLayout.LIFE_SUPPORT, OdysseyBlocks.LIFE_SUPPORT_CORE);
        place(level, origin, OdysseyLayout.REACTOR, OdysseyBlocks.REACTOR);
        place(level, origin, OdysseyLayout.LAB, ModBlocks.RESEARCH_STATION);
        place(level, origin, OdysseyLayout.MEDICAL, OdysseyBlocks.MEDICAL_STATION);
        for (OdysseyLayout.Anchor a : OdysseyLayout.POWER_TAPS) place(level, origin, a, OdysseyBlocks.POWER_TAP);
        for (OdysseyLayout.Anchor a : OdysseyLayout.OXYGEN_TAPS) place(level, origin, a, OdysseyBlocks.OXYGEN_TAP);
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) place(level, origin, b.plaque(), OdysseyBlocks.BERTH_PLAQUE);
        // Stage 7F: the galley kitchen's cooker is a working Galley (it replaces the decorative smoker of the interior
        // design). Only new builds run the fit-out; an existing Odyssey keeps its smoker, and a crafted Galley can go there.
        place(level, origin, GALLEY, com.starhaven.wildlife.WildBlocks.GALLEY);
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) {
            BlockPos port = place(level, origin, b.port(), ModBlocks.DOCKING_PORT);
            if (v == null) continue;
            // a build restarted after a stop calls the fit-out again: keep one dock per bay
            Dock d = null;
            for (Dock existing : Odysseys.bays(level.getServer(), v)) if (existing.bay == b.number()) d = existing;
            if (d == null) d = data.addDock("Bay " + b.number(), level.dimension(), port, b.port().facing(), -1);
            d.vessel = v.id;
            d.bay = b.number();
            d.ownerName = v.names.getOrDefault(v.owner, "");
            data.touch();
        }
        Starhaven.LOG.info("[odyssey] fit-out of cell {} done ({} bays, {} berths)", VesselRecord.cellOf(origin), OdysseyLayout.BAYS.size(),
            OdysseyLayout.BERTHS.size());
    }

    private static BlockPos place(ServerLevel level, BlockPos origin, OdysseyLayout.Anchor a, Block block) {
        BlockPos pos = origin.offset(a.x(), a.y(), a.z());
        BlockState s = block.defaultBlockState();
        Direction f = a.facing();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) s = s.setValue(HorizontalDirectionalBlock.FACING, f);
        else if (s.hasProperty(MachineBlock.FACING)) s = s.setValue(MachineBlock.FACING, f);
        level.setBlock(pos, s, Block.UPDATE_ALL);
        return pos;
    }
}
