package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

/** La casita: una concha de amonite parada, con el núcleo adentro y la boca de puerta. */
public final class Shell {
    /** El costado, de arriba hacia abajo: L concha, D surco de la espiral, G luz. La última fila es el piso. */
    private static final String[] SPIRAL = {
        "..LLL..",
        ".DDDDD.",
        "LDLLLDL",
        "LDLGLDL",
        "LDLDDDL",
        ".DLLLL.",
        "..DDD.."};

    /** El lugar de adentro. */
    public static AABB room(BlockPos core) {
        return new AABB(core).inflate(1.5, 0.0, 0.5).expandTowards(0.0, 1.5, 0.0);
    }

    public static void build(ServerLevel level, BlockPos core) {
        BlockState shell = ModBlocks.AMMONITE_SHELL.get().defaultBlockState();
        BlockState rib = ModBlocks.AMMONITE_RIB.get().defaultBlockState();
        for (int row = 0; row < 7; row++) {
            int y = 5 - row;
            for (int x = -3; x <= 3; x++) {
                char mark = SPIRAL[row].charAt(x + 3);
                if (mark != '.') {
                    BlockState side = mark == 'G' ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : mark == 'D' ? rib : shell;
                    level.setBlock(core.offset(x, y, -2), side, Voyage.QUIET);
                    level.setBlock(core.offset(x, y, 2), side, Voyage.QUIET);
                }
                for (int z = -1; z <= 1; z++) {
                    boolean room = y >= 0 && y <= 2 && Math.abs(x) <= 2;
                    boolean door = x == 3 && z == 0 && (y == 0 || y == 1);
                    if (!room && !door && (mark != '.' || y == 0 || y == -1)) {
                        level.setBlock(core.offset(x, y, z), y == -1 ? Blocks.CUT_COPPER.defaultBlockState() : x % 2 == 0 ? shell : rib, Voyage.QUIET);
                    }
                }
            }
        }
        // El labio de la boca.
        for (int y = 0; y <= 2; y++) {
            level.setBlock(core.offset(4, y, -1), rib, Voyage.QUIET);
            level.setBlock(core.offset(4, y, 1), rib, Voyage.QUIET);
        }
        for (int z = -1; z <= 1; z++) {
            level.setBlock(core.offset(4, 3, z), rib, Voyage.QUIET);
            level.setBlock(core.offset(4, -1, z), Blocks.CUT_COPPER.defaultBlockState(), Voyage.QUIET);
        }
        // Los golpes de la caída.
        for (int[] gap : new int[][] {{-1, 5, 0}, {1, 5, 1}, {-2, 4, 1}, {4, 3, -1}}) {
            level.setBlock(core.offset(gap[0], gap[1], gap[2]), Blocks.AIR.defaultBlockState(), Voyage.QUIET);
        }
        for (int[] piece : new int[][] {{1, 4}, {-3, -4}, {4, 3}}) {
            BlockPos pos = core.offset(piece[0], 0, piece[1]);
            if (level.isEmptyBlock(pos)) {
                level.setBlock(pos, piece[0] == 1 ? rib : shell, Voyage.QUIET);
            }
        }
        level.setBlock(core, ModBlocks.TIME_MACHINE.get().defaultBlockState().setValue(TimeMachineBlock.LIT, true).setValue(TimeMachineBlock.FACING, Direction.EAST), 2);
        level.setBlock(core.offset(-2, 0, -1), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(core.offset(-2, 0, 0), Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), 2);
        level.setBlock(core.offset(-2, 0, 1), Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), 2);
        BlockState bed = Blocks.ORANGE_BED.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
        level.setBlock(core.offset(1, 0, -1), bed.setValue(BedBlock.PART, BedPart.FOOT), Voyage.QUIET);
        level.setBlock(core.offset(0, 0, -1), bed.setValue(BedBlock.PART, BedPart.HEAD), Voyage.QUIET);
        if (level.getBlockEntity(core.offset(-2, 0, 1)) instanceof ChestBlockEntity chest) {
            ItemStack[] kit = {new ItemStack(Items.STONE_AXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SHOVEL),
                new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 16)};
            for (int i = 0; i < kit.length; i++) {
                chest.setItem(10 + i, kit[i]);
            }
        }
    }

    private Shell() {
    }
}
