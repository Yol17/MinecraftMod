package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.block.TitanRiftBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Qué grietas de titán ya se atraparon. Es de todo el mundo, porque hay un solo titán de cada uno. */
public class TitanRifts extends SavedData {
    private static final Factory<TitanRifts> FACTORY = new Factory<>(TitanRifts::new, TitanRifts::load);
    private final Set<TitanKind> caught = EnumSet.noneOf(TitanKind.class);

    public static TitanRifts get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_titan_rifts");
    }

    public void capture(TitanKind titan) {
        caught.add(titan);
        setDirty();
    }

    /** Para volver a probar. */
    public void forget(TitanKind titan) {
        caught.remove(titan);
        setDirty();
    }

    public boolean has(TitanKind titan) {
        return caught.contains(titan);
    }

    /** Cuántas van del período de esa época. Por ahora solo el Carbonífero tiene titanes. */
    public int count(Era era) {
        return isCarboniferous(era) ? (int) caught.stream().filter(titan -> isCarboniferous(titan.era)).count() : 0;
    }

    private static boolean isCarboniferous(Era era) {
        return era == Era.PANTANO || era == Era.QUEMADO;
    }

    /** Si la máquina puede dar por primera vez ese salto. Mientras no estén las tres peleas, no se pide nada: ver "pide_grietas". */
    public static boolean allows(MinecraftServer server, Era target) {
        return target != Era.CENIZA || !TitanConfig.NEEDS_RIFTS.get() || get(server).count(Era.PANTANO) == 3;
    }

    /** Abre la grieta de ese titán en el lugar libre más cercano, sin pisar ningún bloque. */
    public static BlockPos place(ServerLevel level, TitanKind titan, BlockPos near) {
        BlockPos spot = near;
        for (BlockPos pos : BlockPos.withinManhattan(near, 8, 5, 8)) {
            if (isFree(level, pos) && isFree(level, pos.above()) && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                spot = pos.immutable();
                break;
            }
        }
        while (!isFree(level, spot) && spot.getY() < level.getMaxBuildHeight() - 2) {
            spot = spot.above();
        }
        level.setBlockAndUpdate(spot, ModBlocks.TITAN_RIFT.get().defaultBlockState().setValue(TitanRiftBlock.TITAN, titan));
        return spot;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) || level.getBlockState(pos).is(ModBlocks.TITAN_FIRE.get());
    }

    private static TitanRifts load(CompoundTag tag, HolderLookup.Provider registries) {
        TitanRifts rifts = new TitanRifts();
        for (Tag name : tag.getList("Caught", Tag.TAG_STRING)) {
            TitanKind titan = TitanKind.of(name.getAsString());
            if (titan != null) {
                rifts.caught.add(titan);
            }
        }
        return rifts;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag names = new ListTag();
        caught.forEach(titan -> names.add(StringTag.valueOf(titan.getSerializedName())));
        tag.put("Caught", names);
        return tag;
    }
}
