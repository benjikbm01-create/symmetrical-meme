package com.starboundfrontier.item;

import com.starboundfrontier.dock.DockingClampBlock;
import com.starboundfrontier.registry.SBEntities;
import com.starboundfrontier.ship.ShipExterior;
import com.starboundfrontier.ship.ShipLocation;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * A finished crewed-spacecraft hull from the NASA Workbench. Using it on open ground or on a Docking Clamp registers a
 * new, empty spacecraft (unique id, persistent record, interior plot) and parks its exterior there. Components, fuel,
 * power and oxygen are added afterwards. The item is consumed; the spacecraft itself is never an item again, so it
 * cannot be duplicated or lost in an inventory.
 */
public class SpacecraftItem extends Item {

    private final HullType hull;

    public SpacecraftItem(HullType hull, Properties properties) {
        super(properties.stacksTo(1));
        this.hull = hull;
    }

    public HullType hull() {
        return hull;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // Only on a real celestial body (surface or orbit) and never inside another ship: otherwise it could never fly.
        if (com.starboundfrontier.interior.Interiors.isInterior(level)
            || com.starboundfrontier.space.CelestialBodies.INSTANCE.siteOf(level.dimension()).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.ship.bad_dimension").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!com.starboundfrontier.interior.Interiors.plotFits(level.getServer(), SpacecraftRegistry.get(level.getServer()).nextInteriorIndex())) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.ship.no_plot").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        BlockPos clicked = context.getClickedPos();
        boolean onClamp = level.getBlockState(clicked).getBlock() instanceof DockingClampBlock;
        BlockPos base = onClamp ? clicked.above() : clicked.relative(context.getClickedFace());
        Vec3 pos = Vec3.atBottomCenterOf(base);
        AABB box = SBEntities.forHull(hull).getDimensions().makeBoundingBox(pos);
        if (!level.noCollision(box) || (!onClamp && !level.getBlockState(base.below()).isSolid())) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.ship.no_room").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (onClamp && !DockingClampBlock.isFree(level, clicked)) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.dock.occupied").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        String name = stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString()
            : Component.translatable(hull.translationKey()).getString() + " " + Integer.toHexString(level.random.nextInt(0xFFFF)).toUpperCase(Locale.ROOT);
        SpacecraftRegistry registry = SpacecraftRegistry.get(level.getServer());
        SpacecraftRecord record = registry.create(player.getUUID(), name, hull,
            new ShipLocation(ShipLocation.Status.LANDED, level.dimension(), base, 0, null));
        record.setEnergy(record.stats().batteryCapacity()); // delivered with a charged battery; oxygen and fuel must be loaded
        float yaw = context.getHorizontalDirection().getOpposite().toYRot();
        ShipExterior.spawn(level, record, pos, yaw, onClamp ? clicked : null, false);
        if (onClamp) DockingClampBlock.occupy(level, clicked, record);
        level.playSound(null, base, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6f, 0.7f);
        player.displayClientMessage(Component.translatable("message.starbound_frontier.ship.registered", name).withStyle(ChatFormatting.GREEN), false);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SpacecraftStats empty = SpacecraftStats.compute(hull, SpacecraftLoadout.EMPTY, 0);
        tooltip.add(Component.translatable(hull.translationKey() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.hull.stats", String.format("%.0f", hull.dryMass()),
            String.format("%.0f", hull.maxMass()), String.format("%,d", empty.fuelCapacity()), empty.cargoSlots()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.hull.bays", hull.bays().size() - 1, hull.rating()).withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.hull.place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
