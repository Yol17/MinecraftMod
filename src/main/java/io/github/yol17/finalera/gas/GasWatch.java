package io.github.yol17.finalera.gas;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.SwampGasBlock;
import io.github.yol17.finalera.light.Flames;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Mira si hay una llama abierta pegada al gas. Solo alrededor de cada jugador, dos veces por segundo, y salteando lo que no tiene gas. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class GasWatch {
    private static final int REACH = 12;
    private static final int MOST = 600;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % 10 == 0 && event.getEntity().level() instanceof ServerLevel level) {
            check(level, event.getEntity().blockPosition());
        }
    }

    public static void check(ServerLevel level, BlockPos center) {
        Set<BlockPos> gas = gasNear(level, center);
        if (gas.isEmpty()) {
            return;
        }
        BlockPos lit = touching(level, gas);
        if (lit != null) {
            GasPocket.warn(level, lit);
        }
    }

    private static Set<BlockPos> gasNear(ServerLevel level, BlockPos center) {
        Set<BlockPos> found = new LinkedHashSet<>();
        for (int sx = center.getX() - REACH >> 4; sx <= center.getX() + REACH >> 4; sx++) {
            for (int sz = center.getZ() - REACH >> 4; sz <= center.getZ() + REACH >> 4; sz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
                for (int sy = center.getY() - REACH >> 4; chunk != null && sy <= center.getY() + REACH >> 4; sy++) {
                    int index = level.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    if (!section.maybeHas(GasWatch::isCalm)) {
                        continue;
                    }
                    for (int i = 0; i < 4096 && found.size() < MOST; i++) {
                        if (isCalm(section.getBlockState(i & 15, i >> 8, i >> 4 & 15))) {
                            BlockPos pos = new BlockPos(SectionPos.sectionToBlockCoord(sx, i & 15), SectionPos.sectionToBlockCoord(sy, i >> 8), SectionPos.sectionToBlockCoord(sz, i >> 4 & 15));
                            if (pos.closerThan(center, REACH)) {
                                found.add(pos);
                            }
                        }
                    }
                }
            }
        }
        return found;
    }

    private static boolean isCalm(BlockState state) {
        return state.is(ModBlocks.SWAMP_GAS.get()) && !state.getValue(SwampGasBlock.WARNED);
    }

    static boolean flameNear(ServerLevel level, Collection<BlockPos> gas) {
        return !gas.isEmpty() && touching(level, gas) != null;
    }

    /** El bloque de gas que tiene una llama a dos bloques o menos: puesta, en la mano o en alguien prendido fuego. */
    private static BlockPos touching(ServerLevel level, Collection<BlockPos> gas) {
        AABB box = null;
        for (BlockPos pos : gas) {
            for (Direction side : Direction.values()) {
                for (int far = 1; far <= 2; far++) {
                    BlockPos beside = pos.relative(side, far);
                    if (level.isLoaded(beside) && Flames.isFlame(level.getBlockState(beside))) {
                        return pos;
                    }
                }
            }
            box = box == null ? new AABB(pos) : box.minmax(new AABB(pos));
        }
        List<LivingEntity> holders = level.getEntitiesOfClass(LivingEntity.class, box.inflate(3.0), who -> Flames.holdsFlame(who) || who.isAlive() && who.isOnFire());
        for (LivingEntity holder : holders) {
            for (BlockPos pos : gas) {
                if (holder.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) < 6.3) {
                    return pos;
                }
            }
        }
        return null;
    }

    /** Un frasco vacío junta el gas que se tenga adelante. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.GLASS_BOTTLE)) {
            return;
        }
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos gas = ahead(level, player);
        if (gas == null) {
            return;
        }
        if (!level.isClientSide) {
            level.removeBlock(gas, false);
            level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 0.8F, 0.8F);
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(event.getItemStack(), player, ModItems.GAS_BOTTLE.toStack()));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    /** El gas no se puede tocar con la mira, así que se busca a lo largo de la mirada, hasta la primera pared. */
    private static BlockPos ahead(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (double far = 0.0; far <= player.blockInteractionRange(); far += 0.25) {
            BlockPos pos = BlockPos.containing(eye.add(look.scale(far)));
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.SWAMP_GAS.get())) {
                return pos;
            }
            if (state.isSolidRender(level, pos)) {
                return null;
            }
        }
        return null;
    }

    private GasWatch() {
    }
}
