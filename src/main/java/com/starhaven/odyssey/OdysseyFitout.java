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
 * The Odyssey's fit-out (workstream O-sys): once the interior build has left every {@link OdysseyLayout} anchor as
 * air, this places the functional blocks there and registers the hangar bays as docks linked to the ship. Installed
 * as {@link OdysseyInterior#FITOUT} at start-up. Deck-map terminals are the interior build's (O-art), not placed here.
 */
public final class OdysseyFitout {

    private OdysseyFitout() {}

    public static void install() {
        OdysseyInterior.FITOUT = OdysseyFitout::fit;
    }

    public static void fit(ServerLevel level, BlockPos origin) {
        VesselRecord v = SpaceData.get(level.getServer()).vesselByCell(VesselRecord.cellOf(origin));
        place(level, origin, OdysseyLayout.HELM, ModBlocks.HELM_CONSOLE);
        place(level, origin, OdysseyLayout.NAV_TABLE, OdysseyBlocks.NAV_TABLE);
        place(level, origin, OdysseyLayout.COMMS, OdysseyBlocks.COMMS_CONSOLE);
        place(level, origin, OdysseyLayout.ENGINEERING, ModBlocks.ENGINEERING_CONSOLE);
        place(level, origin, OdysseyLayout.LIFE_SUPPORT, OdysseyBlocks.LIFE_SUPPORT_CORE);
        place(level, origin, OdysseyLayout.REACTOR, OdysseyBlocks.REACTOR);
        place(level, origin, OdysseyLayout.LAB, ModBlocks.RESEARCH_STATION);
        place(level, origin, OdysseyLayout.MEDICAL, OdysseyBlocks.MEDICAL_STATION);
        for (OdysseyLayout.Anchor a : OdysseyLayout.AIRLOCKS) place(level, origin, a, ModBlocks.VESSEL_HATCH);
        for (OdysseyLayout.Anchor a : OdysseyLayout.POWER_TAPS) place(level, origin, a, OdysseyBlocks.POWER_TAP);
        for (OdysseyLayout.Anchor a : OdysseyLayout.OXYGEN_TAPS) place(level, origin, a, OdysseyBlocks.OXYGEN_TAP);
        for (OdysseyLayout.Anchor a : OdysseyLayout.STATUS_DISPLAYS) place(level, origin, a, ModBlocks.STATUS_DISPLAY);
        for (OdysseyLayout.Anchor a : OdysseyLayout.VEHICLE_PADS) place(level, origin, a, ModBlocks.VEHICLE_CHARGING_PAD);
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) {
            place(level, origin, b.bunk(), ModBlocks.BUNK);
            place(level, origin, b.locker(), ModBlocks.LOCKER);
            place(level, origin, b.plaque(), OdysseyBlocks.BERTH_PLAQUE);
        }
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) {
            BlockPos port = place(level, origin, b.port(), ModBlocks.DOCKING_PORT);
            if (v == null) continue;
            SpaceData data = SpaceData.get(level.getServer());
            Dock d = data.addDock("Bay " + b.number(), level.dimension(), port, b.port().facing(), -1);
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
