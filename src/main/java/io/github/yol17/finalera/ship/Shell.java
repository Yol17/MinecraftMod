package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModBlocks;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** La máquina vista de afuera: un amonite gigante, medio enterrado, con la puerta en la boca. Todo lo demás está en {@link Interior}. */
public final class Shell {
    /** El costado de la chica, de arriba hacia abajo: L concha, D surco de la espiral, G luz. */
    private static final String[] SPIRAL = {
        "..LLL..",
        ".DDDDD.",
        "LDLLLDL",
        "LDLGLDL",
        "LDLDDDL",
        ".DLLLL."};

    /** Qué bloque lleva ahí la chica, o nulo. */
    private static BlockState at(int x, int y, int z) {
        BlockState shell = ModBlocks.AMMONITE_SHELL.get().defaultBlockState();
        BlockState rib = ModBlocks.AMMONITE_RIB.get().defaultBlockState();
        if (x == 4) {
            // El labio de la boca.
            return z == 0 && (y == 0 || y == 1) || Math.abs(z) > 1 || y < 0 || y > 2 ? null : rib;
        }
        if (x < -3 || x > 3 || y < 0 || y > 5 || Math.abs(z) > 2) {
            return null;
        }
        if (x == 3 && z == 0 && y <= 1) {
            return ModBlocks.SHELL_DOOR.get().defaultBlockState();
        }
        char mark = SPIRAL[5 - y].charAt(x + 3);
        if (mark == '.' && !(y == 0 && Math.abs(z) < 2)) {
            return null;
        }
        if (Math.abs(z) == 2) {
            return mark == 'G' ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : mark == 'D' ? rib : shell;
        }
        return x % 2 == 0 ? shell : rib;
    }

    /** La concha chica de versiones anteriores. Las demás van de uno a tres, y cada mundo tiene la suya. */
    public static final int SMALL = 0;
    private static final int KINDS = 3;
    private static final int TALL = 22;
    private static final Map<String, Form> FORMS = new ConcurrentHashMap<>();

    /** Una pieza entera, contada desde el núcleo: los bloques, qué columnas pisa y dónde está la entrada. */
    public record Form(Map<BlockPos, BlockState> blocks, Set<BlockPos> columns, BlockPos door) {
        /** El pasillo, de la entrada al frente: tiene que quedar libre. */
        public List<BlockPos> passage() {
            List<BlockPos> free = new ArrayList<>();
            BlockPos.betweenClosed(door.getX() + 1, 0, -1, 5, 2, 1).forEach(pos -> free.add(pos.immutable()));
            return free;
        }
    }

    /** Cuál le tocó a este mundo. Sale de la semilla: la ruina y la concha del pasado son la misma. */
    public static int shapeOf(MinecraftServer server) {
        return 1 + new Random(server.overworld().getSeed() ^ 0x416D6D6F6E697465L).nextInt(KINDS);
    }

    public static Form form(MinecraftServer server, int shape, boolean ruin) {
        return FORMS.computeIfAbsent(shape == SMALL ? "small" : (ruin ? "ruin_" : "shell_") + (char) ('a' + shape - 1), name -> shape == SMALL ? small() : read(server, name));
    }

    private static Form small() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int y = 5; y >= 0; y--) {
            for (int x = -3; x <= 4; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockState state = at(x, y, z);
                    if (state != null) {
                        blocks.put(new BlockPos(x, y, z), state);
                    }
                }
            }
        }
        return new Form(blocks, Set.of(), new BlockPos(3, 0, 0));
    }

    /** Las escribe tools/ruina.py. */
    private static Form read(MinecraftServer server, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "shell/" + name + ".nbt");
        try (InputStream file = server.getResourceManager().open(id)) {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            List<BlockState> palette = new ArrayList<>();
            for (Tag entry : tag.getList("palette", Tag.TAG_COMPOUND)) {
                palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) entry));
            }
            ListTag cells = tag.getList("cells", Tag.TAG_INT);
            Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
            Set<BlockPos> columns = new HashSet<>();
            for (int i = 0; i < cells.size(); i += 4) {
                BlockPos pos = new BlockPos(cells.getInt(i), cells.getInt(i + 1), cells.getInt(i + 2));
                blocks.put(pos, palette.get(cells.getInt(i + 3)));
                if (pos.getY() >= 0) {
                    BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1)).forEach(near -> columns.add(near.atY(0)));
                }
            }
            Form form = new Form(blocks, columns, new BlockPos(tag.getList("door", Tag.TAG_INT).getInt(0), 0, 0));
            form.passage().forEach(pos -> columns.add(pos.atY(0)));
            return form;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** Hace lugar y la apoya. Con cuidado, no toca el terreno de alrededor. */
    public static void settle(ServerLevel level, BlockPos core, int shape, boolean careful) {
        BlockState soil = Landing.prepare(level, core, form(level.getServer(), shape, false).columns(), careful);
        put(level, core, form(level.getServer(), shape, false), soil);
    }

    /** La misma, hecha piedra. La grieta queda en la boca. */
    public static void settleRuin(ServerLevel level, BlockPos core, int shape) {
        Form form = form(level.getServer(), shape, true);
        put(level, core, form, Landing.prepare(level, core, form.columns(), false));
        level.setBlock(core.offset(form.door().above()), ModBlocks.RIFT_TEAR.get().defaultBlockState(), Voyage.QUIET);
    }

    /** La tierra que empujó la caída es la del lugar. */
    private static void put(ServerLevel level, BlockPos core, Form form, BlockState soil) {
        BlockState below = soil.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : soil;
        form.blocks().forEach((offset, state) -> level.setBlock(core.offset(offset), state.is(Blocks.GRASS_BLOCK) ? soil : state.is(Blocks.DIRT) ? below : state, Voyage.QUIET));
    }

    public static void build(ServerLevel level, BlockPos core, int shape) {
        put(level, core, form(level.getServer(), shape, false), level.getBlockState(core.below()));
    }

    /** La saca de la época que deja, y tapa el pozo donde estaba hundida. */
    public static void remove(ServerLevel level, BlockPos core, int shape) {
        BlockState found = level.getBlockState(core.offset(7, -1, 0));
        BlockState top = Landing.isNatural(found) && !found.is(BlockTags.LOGS) && found.isFaceSturdy(level, core.offset(7, -1, 0), Direction.UP) ? found : Blocks.DIRT.defaultBlockState();
        BlockState below = top.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : top;
        form(level.getServer(), shape, false).blocks().forEach((offset, state) -> level.setBlock(core.offset(offset),
                offset.getY() >= 0 ? Blocks.AIR.defaultBlockState() : offset.getY() == -1 ? top : below, Voyage.QUIET));
    }

    /** Si en todo el lugar que ocuparía no hay nada que haya puesto alguien. La que está parada ahí no cuenta. */
    public static boolean fits(ServerLevel level, BlockPos core, int shape, int standing) {
        Form form = form(level.getServer(), shape, false);
        Set<BlockPos> own = level.getBlockState(core.offset(3, 0, 0)).is(ModBlocks.SHELL_DOOR.get()) ? form(level.getServer(), standing, false).blocks().keySet() : Set.of();
        for (BlockPos column : form.columns()) {
            for (int y = 0; y <= TALL; y++) {
                BlockPos offset = column.above(y);
                if (!own.contains(offset) && !isLoose(level, core.offset(offset))) {
                    return false;
                }
            }
        }
        return form.blocks().keySet().stream().filter(offset -> offset.getY() < 0).allMatch(offset -> isLoose(level, core.offset(offset)));
    }

    private static boolean isLoose(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        if (state.hasBlockEntity() || PlayerBuilt.isBuilt(level, pos)) {
            return false;
        }
        return state.is(BlockTags.LOGS) ? Landing.isTree(level, pos) : state.canBeReplaced() || !state.getFluidState().isEmpty() || Landing.isNatural(state);
    }

    /** En un mundo de antes, la chica pasa a ser la grande donde está, si no pisa nada. Si no, espera al próximo viaje. */
    public static void stretch(ServerLevel level, BlockPos core, UUID ship) {
        Fleet fleet = Fleet.get(level.getServer());
        int shape = shapeOf(level.getServer());
        if (fleet.shape(ship) != SMALL || level.players().stream().anyMatch(player -> player.blockPosition().closerThan(core, 40.0)) || !fits(level, core, shape, SMALL)) {
            return;
        }
        remove(level, core, SMALL);
        settle(level, core, shape, true);
        fleet.reshape(ship, shape);
    }

    /** Hace lugar para la chica donde ya estuvo. Lo que haya puesto alguien ahí cae al piso. */
    public static void free(ServerLevel level, BlockPos core) {
        form(level.getServer(), SMALL, false).blocks().keySet().forEach(offset -> clear(level, core.offset(offset)));
        for (int y = 0; y <= 1; y++) {
            clear(level, core.offset(4, y, 0));
            clear(level, core.offset(5, y, 0));
        }
    }

    private static void clear(ServerLevel level, BlockPos pos) {
        if (!level.isEmptyBlock(pos) && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0.0F) {
            level.destroyBlock(pos, true);
        }
    }

    /** Del lado de afuera de la puerta. */
    public static Vec3 threshold(BlockPos core) {
        return Vec3.atBottomCenterOf(core.offset(5, 0, 0));
    }

    private static boolean isPart(ServerLevel level, BlockPos pos) {
        Fleet fleet = Fleet.get(level.getServer());
        UUID ship = fleet.nearest(level.dimension(), pos);
        return ship != null && form(level.getServer(), fleet.shape(ship), false).blocks().containsKey(pos.subtract(fleet.at(ship).pos()));
    }

    /** No se rompe: es la única forma de volver. */
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isPart(level, event.getPos())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.finalera.shell_hard"), true);
            }
        }
    }

    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getAffectedBlocks().removeIf(pos -> isPart(level, pos));
        }
    }

    private Shell() {
    }
}
