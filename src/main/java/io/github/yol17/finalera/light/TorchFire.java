package io.github.yol17.finalera.light;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.BurningTorchBlock;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** El fuego en el aire del Carbonífero: las antorchas arden rápido, puestas o en la mano, y pueden prender lo que tengan pegado. */
public final class TorchFire {
    /** Cinco minutos. */
    public static final int LIFE = 6000;
    private static final int STRONG_UNTIL = 1200;
    private static final int LOW_FROM = 4200;
    private static final int EVERY = 20;

    // ---------- puestas ----------

    /** La antorcha común puesta en el Carbonífero pasa a ser la que se consume. Las que ya estaban en un mundo viejo no cambian. */
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && HeldLight.isRichAir(level)) {
            BlockState placed = level.getBlockState(event.getPos());
            if (placed.is(Blocks.TORCH) || placed.is(Blocks.WALL_TORCH)) {
                level.setBlock(event.getPos(), lit(level, placed), Block.UPDATE_ALL);
            }
        }
    }

    /** La antorcha nueva que corresponde a ese lugar, mirando para el mismo lado. */
    private static BlockState lit(Level level, BlockState old) {
        boolean rich = HeldLight.isRichAir(level);
        if (old.hasProperty(WallTorchBlock.FACING)) {
            return (rich ? ModBlocks.BURNING_WALL_TORCH.get() : Blocks.WALL_TORCH).defaultBlockState().setValue(WallTorchBlock.FACING, old.getValue(WallTorchBlock.FACING));
        }
        return (rich ? ModBlocks.BURNING_TORCH.get() : Blocks.TORCH).defaultBlockState();
    }

    private static BlockState burnt(BlockState old) {
        return old.hasProperty(WallTorchBlock.FACING)
                ? ModBlocks.BURNT_WALL_TORCH.get().defaultBlockState().setValue(WallTorchBlock.FACING, old.getValue(WallTorchBlock.FACING))
                : ModBlocks.BURNT_TORCH.get().defaultBlockState();
    }

    /** Un paso de los diez que dura. */
    public static void advance(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(BurningTorchBlock.AGE);
        if (random.nextFloat() < (age < BurningTorchBlock.STEADY ? 0.1F : 0.025F)) {
            spread(level, pos, random);
        }
        if (age == BurningTorchBlock.LAST) {
            level.setBlock(pos, burnt(state), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, 6, 0.05, 0.1, 0.05, 0.01);
        } else {
            level.setBlock(pos, state.setValue(BurningTorchBlock.AGE, age + 1), Block.UPDATE_ALL);
            level.scheduleTick(pos, state.getBlock(), BurningTorchBlock.STEP);
        }
    }

    /** Con carbón o brea vuelve a arder como nueva. */
    public static ItemInteractionResult refuel(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!stack.is(ModTags.TORCH_FUEL) || state.hasProperty(BurningTorchBlock.AGE) && state.getValue(BurningTorchBlock.AGE) == 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, lit(level, state), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Prende una de las maderas o turbas pegadas a la antorcha. Devuelve si prendió algo. */
    public static boolean spread(ServerLevel level, BlockPos torch, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            return false;
        }
        for (Direction side : Direction.allShuffled(random)) {
            BlockPos fuel = torch.relative(side);
            BlockState state = level.getBlockState(fuel);
            if (state.is(ModTags.TORCH_IGNITES) && !state.is(ModBlocks.CHARRED_LOG.get()) && ignite(level, torch, fuel, state)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ignite(ServerLevel level, BlockPos torch, BlockPos fuel, BlockState state) {
        boolean ours = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(FinalEra.MOD_ID);
        if (!ours && !state.isFlammable(level, fuel, Direction.UP)) {
            return false;
        }
        boolean caught = false;
        for (Direction side : Direction.values()) {
            BlockPos beside = fuel.relative(side);
            if (!beside.equals(torch) && level.isEmptyBlock(beside)) {
                BlockState fire = BaseFireBlock.getState(level, beside);
                if (fire.canSurvive(level, beside)) {
                    level.setBlock(beside, fire, Block.UPDATE_ALL);
                    caught = true;
                    break;
                }
            }
        }
        // La madera del mod y la turba no propagan el fuego, así una tormenta no quema la selva entera: se consume solo ese bloque.
        if (ours) {
            if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                level.setBlock(fuel, ModBlocks.CHARRED_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), Block.UPDATE_ALL);
            } else {
                level.removeBlock(fuel, false);
                BlockState fire = BaseFireBlock.getState(level, fuel);
                if (fire.canSurvive(level, fuel)) {
                    level.setBlock(fuel, fire, Block.UPDATE_ALL);
                }
            }
            caught = true;
        }
        if (caught) {
            level.playSound(null, fuel, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        return caught;
    }

    // ---------- en la mano ----------

    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % EVERY == 0) {
            burn(player, EVERY);
        }
    }

    /** Gasta la antorcha de la mano. El tiempo lo lleva el jugador y no el objeto, así las antorchas se siguen apilando. */
    public static void burn(ServerPlayer player, int ticks) {
        boolean burning = HeldLight.holdsTorch(player) && HeldLight.isRichAir(player.level()) && !player.isUnderWater() && !player.isSpectator() && !player.isCreative();
        if (!burning) {
            return;
        }
        int spent = player.getData(ModAttachments.TORCH_SPENT) + ticks;
        if (spent >= LIFE) {
            spent = 0;
            (player.getMainHandItem().is(Items.TORCH) ? player.getMainHandItem() : player.getOffhandItem()).shrink(1);
            player.getInventory().placeItemBackInInventory(ModItems.BURNT_TORCH.toStack());
            player.level().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 1.4F);
        }
        player.setData(ModAttachments.TORCH_SPENT, spent);
        int phase = spent < STRONG_UNTIL ? 0 : spent < LOW_FROM ? 1 : 2;
        // Solo se avisa a los demás cuando cambia: tres veces por antorcha.
        if (player.getData(ModAttachments.TORCH_PHASE) != phase) {
            player.setData(ModAttachments.TORCH_PHASE, phase);
        }
        if (phase == 2) {
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0.0, -0.25, 0.0);
            player.serverLevel().sendParticles(ParticleTypes.SMOKE, hand.x, hand.y, hand.z, 3, 0.08, 0.05, 0.08, 0.005);
        }
    }

    private TorchFire() {
    }
}
