package io.github.yol17.finalera.block;

import io.github.yol17.finalera.light.Flames;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Charco de brea: frena al que lo pisa, se seca solo, y con una llama cerca se prende y le pasa el fuego al charco de al lado. */
public class TarPuddleBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** De 0 a 15: lo que falta para que se seque o se consuma. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    private static final int STEP = 10;
    private static final int RADIUS = 2;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);
    private static final Vec3 STICKY = new Vec3(0.3, 0.8, 0.3);

    public TarPuddleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(AGE, 0).setValue(PipeBlock.NORTH, false).setValue(PipeBlock.EAST, false).setValue(PipeBlock.SOUTH, false).setValue(PipeBlock.WEST, false));
    }

    /** Lo desparrama alrededor de ese lugar, siguiendo el suelo. Devuelve cuántos bloques cubrió. */
    public static int splash(ServerLevel level, BlockPos center, boolean burning) {
        if (level.dimension() == Interior.LEVEL) {
            return 0;
        }
        int covered = 0;
        BlockState puddle = ModBlocks.TAR_PUDDLE.get().defaultBlockState().setValue(LIT, burning);
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS + 1) {
                    continue;
                }
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState there = level.getBlockState(pos);
                    if ((there.isAir() || there.canBeReplaced()) && there.getFluidState().isEmpty() && !there.is(Blocks.FIRE) && puddle.canSurvive(level, pos)) {
                        level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(puddle, level, pos));
                        covered++;
                        break;
                    }
                }
            }
        }
        return covered;
    }

    public static void light(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.TAR_PUDDLE.get()) && !state.getValue(LIT)) {
            level.setBlockAndUpdate(pos, state.setValue(LIT, true).setValue(AGE, 0));
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 0.8F + level.random.nextFloat() * 0.3F);
            level.scheduleTick(pos, ModBlocks.TAR_PUDDLE.get(), STEP);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, AGE, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
        if (!canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        // De cada lado: si sigue la brea, se junta; si no, el borde es irregular.
        return side.getAxis().isHorizontal() ? state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), other.is(this)) : state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, STEP);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean lit = state.getValue(LIT);
        if (!lit && Flames.isNear(level, pos, 1)) {
            light(level, pos);
            return;
        }
        if (lit) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    light(level, pos.relative(side).above(dy));
                }
            }
        }
        // Sin prender dura unos 45 segundos; prendido, unos 8.
        if (lit || random.nextInt(6) == 0) {
            int age = state.getValue(AGE);
            if (age == 15) {
                boolean fuel = lit && Direction.stream().anyMatch(side -> level.getBlockState(pos.relative(side)).isFlammable(level, pos.relative(side), side.getOpposite()));
                // Si toca algo que arde, le pasa el fuego; el resto lo decide el sistema de incendios.
                level.setBlockAndUpdate(pos, fuel ? Blocks.FIRE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                return;
            }
            level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, STEP);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof Titan || entity instanceof TitanPart || !(entity instanceof LivingEntity)) {
            return;
        }
        entity.makeStuckInBlock(state, STICKY);
        if (level.isClientSide) {
            return;
        }
        if (state.getValue(LIT)) {
            entity.igniteForSeconds(4.0F);
            entity.hurt(level.damageSources().inFire(), 1.0F);
        } else if (entity.isOnFire()) {
            light(level, pos);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean flint = stack.is(Items.FLINT_AND_STEEL);
        if (state.getValue(LIT) || !flint && !stack.is(Items.FIRE_CHARGE) && !stack.is(ModTags.HELD_FLAMES)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            light(level, pos);
            if (flint) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            } else if (stack.is(Items.FIRE_CHARGE)) {
                stack.consume(1, player);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
        return state.getValue(LIT) ? PathType.DAMAGE_FIRE : null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 0.7, pos.getZ() + random.nextDouble(), 0.0, 0.03, 0.0);
        }
    }
}
