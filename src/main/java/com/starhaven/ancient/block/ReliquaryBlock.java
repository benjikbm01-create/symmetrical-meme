package com.starhaven.ancient.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.data.DataVersions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An ancient reliquary: the reward at the heart of a vault or behind a guardian. It gives every player their own share
 * — a fresh roll of its loot table, handed to that player once — so one player taking theirs never takes anything from
 * another. A vault reliquary answers anyone who reaches it; a guardian's answers only the players who fought in a
 * victory over its guardian ({@link GuardianCoreBlockEntity#isEligible}). Claims are remembered per player (saved with
 * the block), so nothing can be claimed twice.
 */
public final class ReliquaryBlock extends BaseEntityBlock {

    public static final MapCodec<ReliquaryBlock> CODEC = simpleCodec(ReliquaryBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public ReliquaryBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Entity r && player instanceof ServerPlayer sp) r.claim((ServerLevel) level, sp);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static final class Entity extends BlockEntity implements RuinPlan.Configurable {
        private String mode = "vault";
        private ResourceKey<LootTable> table;
        private BlockPos core;
        private final Set<UUID> claimed = new LinkedHashSet<>();

        public Entity(BlockPos pos, BlockState state) {
            super(AncientContent.RELIQUARY_BE, pos, state);
        }

        public static CompoundTag config(String mode, ResourceKey<LootTable> table, BlockPos core) {
            CompoundTag t = new CompoundTag();
            t.putString("mode", mode);
            t.putString("loot", table.location().toString());
            if (core != null) t.putLong("core", core.asLong());
            return t;
        }

        @Override
        public void configure(CompoundTag tag) {
            loadConfig(tag);
            setChanged();
        }

        private void loadConfig(CompoundTag t) {
            mode = t.getString("mode");
            table = t.contains("loot") ? ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(t.getString("loot"))) : null;
            core = t.contains("core") ? BlockPos.of(t.getLong("core")) : null;
        }

        public Set<UUID> claimed() {
            return claimed;
        }

        public String mode() {
            return mode;
        }

        public ResourceKey<LootTable> table() {
            return table;
        }

        /** What a player gets from the reliquary (and whether they may): gives their share once. */
        public boolean claim(ServerLevel level, ServerPlayer player) {
            if (table == null) return false;
            if (mode.equals("guardian")) {
                GuardianCoreBlockEntity c = core != null && level.getBlockEntity(core) instanceof GuardianCoreBlockEntity g ? g : null;
                if (c == null || !c.isEligible(player.getUUID())) {
                    String why = c != null && c.state() == GuardianCoreBlockEntity.DEFEATED ? "reliquary_not_yours" : "reliquary_sealed";
                    player.displayClientMessage(Component.translatable("ancient.starhaven." + why).withStyle(ChatFormatting.GRAY), true);
                    return false;
                }
            }
            if (claimed.contains(player.getUUID())) {
                player.displayClientMessage(Component.translatable("ancient.starhaven.reliquary_claimed").withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            claimed.add(player.getUUID());
            setChanged();
            LootTable loot = level.getServer().reloadableRegistries().getLootTable(table);
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            List<ItemStack> items = loot.getRandomItems(params, level.getRandom().nextLong());
            for (ItemStack s : items) {
                if (!player.getInventory().add(s)) player.drop(s, false);
            }
            level.playSound(null, worldPosition, AncientSounds.RELIQUARY, SoundSource.BLOCKS, 1.2f, 1.0f);
            level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.05);
            player.displayClientMessage(Component.translatable("ancient.starhaven.reliquary_given", items.size()).withStyle(ChatFormatting.GOLD), true);
            AncientContent.award(player, "ancient/reliquary");
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            DataVersions.write(tag);
            if (table != null) tag.merge(config(mode, table, core));
            ListTag l = new ListTag();
            for (UUID u : claimed) l.add(NbtUtils.createUUID(u));
            tag.put("claimed", l);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            loadConfig(tag);
            claimed.clear();
            for (Tag t : tag.getList("claimed", Tag.TAG_INT_ARRAY)) claimed.add(NbtUtils.loadUUID(t));
        }
    }
}
