package io.github.yol17.finalera.block;

import io.github.yol17.finalera.entity.WaterFauna;
import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** El agua de un charco de la playa: sube y baja sola con la marea. No corre ni se derrama, así que no mueve la de al lado. */
public class TidePoolBlock extends Block implements LiquidBlockContainer {
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, 8);
    /** De una marea alta a la otra: dos por día. */
    public static final int CYCLE = 12000;

    public TidePoolBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, 8));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER);
    }

    /** Cuánta agua toca a esa hora: un rato lleno, un rato vacío y en el medio de a poco. */
    public static int tide(long time) {
        return Math.clamp(Math.round(4.0 + 5.2 * Math.cos(Math.floorMod(time, (long) CYCLE) * Math.PI * 2.0 / CYCLE)), 0, 8);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        int water = state.getValue(WATER);
        return water == 0 ? Fluids.EMPTY.defaultFluidState() : water == 8 ? Fluids.WATER.getSource(false) : Fluids.WATER.getFlowing(water, false);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, net.minecraft.world.item.context.BlockPlaceContext context) {
        return true;
    }

    @Override
    public boolean canPlaceLiquid(Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, 20 + level.random.nextInt(100));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, 90 + random.nextInt(40));
        int now = state.getValue(WATER);
        int goal = tide(level.getGameTime());
        if (goal == now) {
            return;
        }
        // De a un escalón, salvo que el lugar haya estado mucho tiempo sin nadie.
        int next = Math.abs(goal - now) > 2 ? goal : now + Integer.signum(goal - now);
        level.setBlock(pos, state.setValue(WATER, next), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (now == 8 && next == 7 && random.nextInt(220) == 0) {
            leave(level, pos, random);
        }
    }

    /** La marea se va y alguno no llega a salir. */
    public static boolean leave(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getEntitiesOfClass(WaterFauna.class, new AABB(pos).inflate(14.0)).isEmpty()) {
            return false;
        }
        EntityType<? extends Mob> type = random.nextInt(3) == 0 ? ModEntities.GONIATITE.get() : ModEntities.AMPHICENTRUM.get();
        return type.spawn(level, pos, MobSpawnType.EVENT) != null;
    }
}
