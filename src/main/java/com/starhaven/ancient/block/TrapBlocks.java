package com.starhaven.ancient.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The ruins' traps — every one announces itself before it acts, and none can kill outright:
 * <ul>
 *   <li>a <b>vent</b> (scorched grille in the floor): a player on or next to it starts it hissing — steam and a rising
 *       hiss for {@value Vent#WARN} ticks — then it bursts for {@value Vent#BURST} ticks (scalding, 3 damage a half
 *       second, and a shove upward) and rests {@value Vent#REST} ticks;</li>
 *   <li><b>crumbling tiles</b>: cracked tiles that groan and crack under a player's weight and give way after
 *       {@value Crumbling#GIVE_WAY} ticks, into a lower passage with its own way back up; they set again after
 *       {@value Crumbling#REFORM} ticks.</li>
 * </ul>
 */
public final class TrapBlocks {

    private TrapBlocks() {}

    public static final class Vent extends BaseEntityBlock {
        public static final MapCodec<Vent> CODEC = simpleCodec(Vent::new);
        /** 0 idle, 1 hissing (the warning), 2 bursting. */
        public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 2);
        public static final int WARN = 24, BURST = 20, REST = 40;

        public Vent(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PHASE, 0));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(PHASE);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new VentBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, AncientContent.VENT_BE, VentBlockEntity::tick);
        }
    }

    /** The vent's timer (not saved: an unloaded vent simply starts idle). */
    public static final class VentBlockEntity extends BlockEntity {
        private int timer;

        public VentBlockEntity(BlockPos pos, BlockState state) {
            super(AncientContent.VENT_BE, pos, state);
        }

        public static void tick(Level level, BlockPos pos, BlockState state, VentBlockEntity v) {
            ServerLevel sl = (ServerLevel) level;
            int phase = state.getValue(Vent.PHASE);
            if (phase == 0) {
                if (v.timer > 0) {
                    v.timer--;
                    return;
                }
                if (sl.getGameTime() % 4 != 0) return;
                AABB near = new AABB(pos.above()).inflate(1.0, 0.5, 1.0);
                if (sl.getEntitiesOfClass(Player.class, near, p -> !p.isSpectator() && !p.isCreative()).isEmpty()) return;
                sl.setBlock(pos, state.setValue(Vent.PHASE, 1), Block.UPDATE_CLIENTS);
                v.timer = Vent.WARN;
                sl.playSound(null, pos, AncientSounds.VENT_HISS, SoundSource.BLOCKS, 1.0f, 1.0f);
            } else if (phase == 1) {
                sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 1, 0.2, 0.02, 0.2, 0.02);
                if (--v.timer <= 0) {
                    sl.setBlock(pos, state.setValue(Vent.PHASE, 2), Block.UPDATE_CLIENTS);
                    v.timer = Vent.BURST;
                    sl.playSound(null, pos, AncientSounds.VENT_BURST, SoundSource.BLOCKS, 1.2f, 1.0f);
                }
            } else {
                sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 6, 0.25, 0.6, 0.25, 0.05);
                if (v.timer % 10 == 0) {
                    AABB jet = new AABB(pos.above()).expandTowards(0, 2, 0).inflate(0.1, 0, 0.1);
                    List<LivingEntity> hit = sl.getEntitiesOfClass(LivingEntity.class, jet, e -> !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
                    for (LivingEntity e : hit) {
                        e.hurt(sl.damageSources().source(AncientContent.SCALD), 3.0f);
                        e.push(0, 0.45, 0);
                        e.hurtMarked = true;
                    }
                }
                if (--v.timer <= 0) {
                    sl.setBlock(pos, state.setValue(Vent.PHASE, 0), Block.UPDATE_CLIENTS);
                    v.timer = Vent.REST;
                }
            }
        }
    }

    public static final class Crumbling extends Block {
        public static final MapCodec<Crumbling> CODEC = simpleCodec(Crumbling::new);
        /** 0 whole, 1 cracking, 2 about to go, 3 fallen (no collision, invisible) until it sets again. */
        public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
        public static final int GIVE_WAY = 16, REFORM = 200;

        public Crumbling(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(STAGE);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return state.getValue(STAGE) == 3 ? Shapes.empty() : Shapes.block();
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return state.getValue(STAGE) == 3 ? Shapes.empty() : Shapes.block();
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return state.getValue(STAGE) == 3 ? RenderShape.INVISIBLE : RenderShape.MODEL;
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level instanceof ServerLevel sl && entity instanceof Player p && !p.isSpectator() && state.getValue(STAGE) == 0) {
                sl.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_CLIENTS);
                sl.scheduleTick(pos, this, GIVE_WAY / 2);
                sl.playSound(null, pos, AncientSounds.CRUMBLE, SoundSource.BLOCKS, 0.9f, 1.0f);
            }
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int stage = state.getValue(STAGE);
            if (stage == 1) {
                level.setBlock(pos, state.setValue(STAGE, 2), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, this, GIVE_WAY / 2);
                level.playSound(null, pos, AncientSounds.CRUMBLE, SoundSource.BLOCKS, 1.0f, 0.8f);
            } else if (stage == 2) {
                level.setBlock(pos, state.setValue(STAGE, 3), Block.UPDATE_ALL);
                level.levelEvent(2001, pos, Block.getId(AncientContent.crackedState()));
                level.scheduleTick(pos, this, REFORM);
            } else if (stage == 3) {
                // sets again only when nothing stands in it
                if (!level.getEntitiesOfClass(Entity.class, new AABB(pos)).isEmpty()) {
                    level.scheduleTick(pos, this, 20);
                    return;
                }
                level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_ALL);
            }
        }
    }
}
