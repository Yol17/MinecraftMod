package io.github.yol17.finalera.block;

import io.github.yol17.finalera.light.TorchFire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Antorcha en el aire del Carbonífero: arde fuerte, baja, larga humo y se apaga. Dura diez pasos de medio minuto. */
public class BurningTorchBlock extends TorchBlock {
    public static final int LAST = 9;
    /** Desde qué paso arde pareja, y desde cuál se está por apagar. */
    public static final int STEADY = 2;
    public static final int LOW = 7;
    public static final int STEP = TorchFire.LIFE / (LAST + 1);
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, LAST);

    public BurningTorchBlock(Properties properties) {
        super(ParticleTypes.FLAME, properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    public static int light(BlockState state) {
        int age = state.getValue(AGE);
        return age < STEADY ? 15 : age < LOW ? 12 : 7;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this)) {
            level.scheduleTick(pos, this, STEP);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        TorchFire.advance(state, level, pos, random);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return TorchFire.refuel(stack, state, level, pos, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.TORCH);
    }

    @Override
    public String getDescriptionId() {
        return Blocks.TORCH.getDescriptionId();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        smolder(state, level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, random);
    }

    /** La llama y el humo cuentan cuánto le queda. */
    static void smolder(BlockState state, Level level, double x, double y, double z, RandomSource random) {
        int age = state.getValue(AGE);
        boolean low = age >= LOW;
        int flames = age < STEADY ? 3 : low ? random.nextInt(3) / 2 : 1;
        for (int i = 0; i < flames; i++) {
            level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * 0.06, y + i * 0.05, z + (random.nextDouble() - 0.5) * 0.06, 0.0, i * 0.01, 0.0);
        }
        for (int i = 0; i < (low ? 4 : 1); i++) {
            level.addParticle(low && i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.1, y, z + (random.nextDouble() - 0.5) * 0.1, 0.0, 0.01, 0.0);
        }
    }

    /** Lo que hay que correr la llama en una de pared. */
    static double lean(Direction facing, Direction.Axis axis) {
        return facing.getOpposite().getNormal().get(axis) * 0.27;
    }
}
