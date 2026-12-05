package com.starhaven.block;

import net.minecraft.core.Vec3i;

import java.util.List;

/**
 * The Stage 7 multi-block machines. Cell order matches tools/art/generate_machine_models.py (the part models are
 * generated per cell index). Local axes: x right (seen from the front), y up, z back.
 */
public final class MachineForms {

    private MachineForms() {}

    /** Fusion Reactor: 2 x 2 x 2, the controller at the front-left bottom; extends right and back. */
    public static final MachineForm FUSION = new MachineForm("fusion_reactor",
        List.of(new Vec3i(0, 0, 0), new Vec3i(1, 0, 0), new Vec3i(0, 0, 1), new Vec3i(1, 0, 1),
            new Vec3i(0, 1, 0), new Vec3i(1, 1, 0), new Vec3i(0, 1, 1), new Vec3i(1, 1, 1)),
        List.of(), () -> com.starhaven.infra.InfraBlocks.FUSION_REACTOR_PART, "machine.starhaven.size.fusion_reactor");

    /** Wind Turbine: a foundation, the mast and the nacelle (1 x 3 x 1); the blades sweep the cells around the top. */
    public static final MachineForm WIND = new MachineForm("wind_turbine",
        List.of(new Vec3i(0, 0, 0), new Vec3i(0, 1, 0), new Vec3i(0, 2, 0)),
        List.of(new Vec3i(-1, 1, 0), new Vec3i(1, 1, 0), new Vec3i(-1, 2, 0), new Vec3i(1, 2, 0),
            new Vec3i(-1, 3, 0), new Vec3i(0, 3, 0), new Vec3i(1, 3, 0), new Vec3i(0, 2, -1)),
        () -> com.starhaven.registry.ModBlocks.WIND_TURBINE_PART, "machine.starhaven.size.wind_turbine");
}
