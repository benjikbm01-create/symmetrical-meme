package com.starhaven.client.machine;

import com.starhaven.Starhaven;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Set;

/**
 * Stage 7 shaped machines on the client (models from tools/art/generate_machine_models.py):
 * <ul>
 * <li>their baked models are wrapped so faces marked by the generator render emissive (lit displays and lamps, full
 *     brightness in the dark), translucent (glass, water) or both (plasma) — through the Fabric Rendering API, which
 *     Indigo and Sodium implement; without a renderer the models draw as plain cutout models;</li>
 * <li>the moving parts are block entity renderers driven only by synced state: the turbine rotor (speed = output),
 *     the reactor core's pulse and confinement rings (lit, load), the Fabricator's gantry and print (working), the
 *     Oxygen Generator's fan and gas bubbles (lit), the Battery Bank's and the Battery's charge pulses (flow) and the
 *     Fuel Cell Generator's exhaust fan (lit), the Oxygen Distributor's fan (lit) and the Suit Refill Station's hose
 *     reel and screen flash (the refill block event).</li>
 * </ul>
 * Since batch b01 the five pilot machines' models are made externally (Blockbench, art_src/&lt;id&gt;/), since batch b02
 * also the Battery and the Fuel Cell Generator, since b03 the two oxygen storage tanks (fill level = the {@code level}
 * block state), the Oxygen Distributor and the Suit Refill Station; they are imported by
 * tools/assets/integrate_batch.py. The moving parts
 * are modelled in place at rest, the renderers move them about the pivots the artist's models give.
 */
public final class MachineModelsClient {

    /** Extra models drawn by the renderers. */
    public static final ResourceLocation ROTOR_HUB = Starhaven.id("block/machine/wind_turbine/ber_hub");
    public static final ResourceLocation ROTOR_BLADE = Starhaven.id("block/machine/wind_turbine/ber_blade");
    public static final ResourceLocation ROTOR_HUB_COMPACT = Starhaven.id("block/machine/wind_turbine/ber_hub_compact");
    public static final ResourceLocation ROTOR_BLADE_COMPACT = Starhaven.id("block/machine/wind_turbine/ber_blade_compact");
    public static final ResourceLocation CORE = Starhaven.id("block/machine/fusion_reactor/ber_core");
    public static final ResourceLocation CORE_COMPACT = Starhaven.id("block/machine/fusion_reactor/ber_core_compact");
    public static final ResourceLocation GANTRY_BRIDGE = Starhaven.id("block/machine/fabricator/ber_bridge");
    public static final ResourceLocation GANTRY_HEAD = Starhaven.id("block/machine/fabricator/ber_head");
    public static final ResourceLocation GANTRY_NOZZLE = Starhaven.id("block/machine/fabricator/ber_nozzle");
    // batch b01 (external models, art_src/<id>/): the remaining moving parts, each modelled in place at rest
    public static final ResourceLocation PRINT_LAYER = Starhaven.id("block/machine/fabricator/ber_layer");
    public static final ResourceLocation RING_LOWER = Starhaven.id("block/machine/fusion_reactor/ber_ring_lower");
    public static final ResourceLocation RING_UPPER = Starhaven.id("block/machine/fusion_reactor/ber_ring_upper");
    public static final ResourceLocation RING_LOWER_COMPACT = Starhaven.id("block/machine/fusion_reactor/ber_ring_lower_compact");
    public static final ResourceLocation RING_UPPER_COMPACT = Starhaven.id("block/machine/fusion_reactor/ber_ring_upper_compact");
    public static final ResourceLocation OXY_FAN = Starhaven.id("block/machine/oxygen_generator/ber_fan");
    public static final ResourceLocation[] OXY_GAS = {Starhaven.id("block/machine/oxygen_generator/ber_gas_1"),
        Starhaven.id("block/machine/oxygen_generator/ber_gas_2"), Starhaven.id("block/machine/oxygen_generator/ber_gas_3")};
    public static final ResourceLocation[] BANK_PULSE = {Starhaven.id("block/machine/battery_bank/ber_pulse_1"),
        Starhaven.id("block/machine/battery_bank/ber_pulse_2"), Starhaven.id("block/machine/battery_bank/ber_pulse_3"),
        Starhaven.id("block/machine/battery_bank/ber_pulse_4")};
    // batch b02
    public static final ResourceLocation BATTERY_PULSE = Starhaven.id("block/machine/battery/ber_pulse");
    public static final ResourceLocation FUEL_CELL_FAN = Starhaven.id("block/machine/fuel_cell_generator/ber_fan");
    // batch b03
    public static final ResourceLocation DISTRIBUTOR_FAN = Starhaven.id("block/machine/oxygen_distributor/ber_fan");
    public static final ResourceLocation REFILL_REEL = Starhaven.id("block/machine/oxygen_refill_station/ber_reel");
    /** The refill flash draws the lit screen layer again (additively). */
    public static final ResourceLocation REFILL_SCREEN = Starhaven.id("block/machine/oxygen_refill_station/lit");

    /** Item models (top-level "inventory" models) that get the same render hints as the block models. */
    private static final Set<String> ITEMS = Set.of("battery_bank", "oxygen_generator", "fusion_reactor", "wind_turbine", "fabricator",
        "battery", "fuel_cell_generator",     // batch b02
        "oxygen_storage_tank", "large_oxygen_storage_tank", "oxygen_distributor", "oxygen_refill_station",     // batch b03
        // Stage 7G (tools/art/generate_automation_models.py)
        "crop_harvester", "excavator", "transfer_node", "sorting_hub", "storage_vault", "induction_furnace", "auto_fabricator",
        // Stage 7H (tools/art/generate_stage7_habitats.py)
        "atmosphere_controller", "storage_cabinet", "science_desk", "display_case");

    private MachineModelsClient() {}

    public static void init() {
        ModelLoadingPlugin.register(ctx -> {
            ctx.addModels(List.of(ROTOR_HUB, ROTOR_BLADE, ROTOR_HUB_COMPACT, ROTOR_BLADE_COMPACT, CORE, CORE_COMPACT,
                GANTRY_BRIDGE, GANTRY_HEAD, GANTRY_NOZZLE, PRINT_LAYER, RING_LOWER, RING_UPPER, RING_LOWER_COMPACT,
                RING_UPPER_COMPACT, OXY_FAN));
            ctx.addModels(OXY_GAS);
            ctx.addModels(BANK_PULSE);
            ctx.addModels(BATTERY_PULSE, FUEL_CELL_FAN);
            ctx.addModels(DISTRIBUTOR_FAN, REFILL_REEL, REFILL_SCREEN);
            // asked when models bake (the renderer — Indigo or Sodium — registers after this entrypoint may have run)
            boolean frapi = RendererAccess.INSTANCE.hasRenderer();
            Starhaven.LOG.info("Starhaven machine models: render hints {}", frapi ? "on (Fabric Rendering API)" : "off (no renderer)");
            if (!frapi) return;
            ctx.modifyModelAfterBake().register((model, c) -> {
                if (model == null) return null;
                ResourceLocation id = c.resourceId();
                if (id != null && id.getNamespace().equals(Starhaven.MOD_ID) && id.getPath().startsWith("block/machine/")) {
                    return new MachineRenderModel(model);
                }
                var top = c.topLevelId();
                if (top != null && top.id().getNamespace().equals(Starhaven.MOD_ID) && "inventory".equals(top.variant())
                    && ITEMS.contains(top.id().getPath())) {
                    return new MachineRenderModel(model);
                }
                return model;
            });
        });
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModBlocks.BATTERY_BANK, ModBlocks.OXYGEN_GENERATOR,
            ModBlocks.FABRICATOR, ModBlocks.WIND_TURBINE, ModBlocks.WIND_TURBINE_PART, InfraBlocks.FUSION_REACTOR,
            InfraBlocks.FUSION_REACTOR_PART, ModBlocks.BATTERY, ModBlocks.FUEL_CELL_GENERATOR,
            ModBlocks.OXYGEN_STORAGE_TANK, ModBlocks.LARGE_OXYGEN_STORAGE_TANK, ModBlocks.OXYGEN_DISTRIBUTOR, ModBlocks.OXYGEN_REFILL_STATION);
        BlockEntityRenderers.register(ModBlockEntities.WIND_TURBINE, WindTurbineRenderer::new);
        BlockEntityRenderers.register(InfraBlocks.FUSION_REACTOR_BE, FusionCoreRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.FABRICATOR, FabricatorRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.BATTERY_BANK, BatteryBankRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.OXYGEN_GENERATOR, OxygenGeneratorRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.BATTERY, BatteryRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.FUEL_CELL_GENERATOR, FuelCellRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.OXYGEN_DISTRIBUTOR, OxygenDistributorRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.OXYGEN_REFILL_STATION, OxygenRefillStationRenderer::new);
    }
}
