package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.BrushHandler;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.fossil.PlasterState;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class YacimientoTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static BlockState fossil(FossilBone bone, int cover) {
        return ModBlocks.FOSSILS.get(Species.GASPARINISAURA).get().defaultBlockState()
                .setValue(FossilBlock.BONE, bone).setValue(FossilBlock.COVER, cover);
    }

    private static boolean dig(GameTestHelper helper, Item tool) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        BlockPos pos = helper.absolutePos(POS);
        ServerLevel level = helper.getLevel();
        return level.getBlockState(pos).onDestroyedByPlayer(level, pos, player, true, level.getFluidState(pos));
    }

    private static void use(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(POS);
        helper.getLevel().getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    private static List<ItemStack> drops(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(POS);
        return Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
    }

    @GameTest(template = "prueba_vacia")
    public static void elPincelNoDania(GameTestHelper helper) {
        helper.setBlock(POS, fossil(FossilBone.RIBS, FossilBlock.MAX_COVER));
        for (int i = 0; i < FossilBlock.MAX_COVER; i++) {
            helper.assertTrue(BrushHandler.brush(helper.getLevel(), helper.absolutePos(POS)), "El pincel no sacó la capa " + i);
        }
        helper.assertFalse(BrushHandler.brush(helper.getLevel(), helper.absolutePos(POS)), "Quedó sedimento de más");
        helper.assertBlockProperty(POS, FossilBlock.COVER, 0);
        helper.assertBlockProperty(POS, FossilBlock.CONDITION, BoneCondition.INTACT);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void unaHerramientaAgrietaYLaManoNo(GameTestHelper helper) {
        for (Item tool : List.of(Items.IRON_SHOVEL, Items.AIR)) {
            helper.setBlock(POS, fossil(FossilBone.LEG, FossilBlock.MAX_COVER));
            helper.assertFalse(dig(helper, tool), "El primer golpe no debe romper el bloque");
            helper.assertBlockProperty(POS, FossilBlock.COVER, 0);
            helper.assertBlockProperty(POS, FossilBlock.CONDITION, tool == Items.AIR ? BoneCondition.INTACT : BoneCondition.CRACKED);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void sinYesoElHuesoCorreRiesgo(GameTestHelper helper) {
        helper.setBlock(POS, fossil(FossilBone.TAIL, 0));
        int intact = 0;
        int cracked = 0;
        for (int i = 0; i < 100; i++) {
            ItemStack drop = drops(helper).getFirst();
            helper.assertTrue(drop.is(ModItems.boneItem(Species.GASPARINISAURA, FossilBone.TAIL)), "Salió " + drop);
            if (drop.get(ModDataComponents.CONDITION.get()) == BoneCondition.CRACKED) {
                cracked++;
            } else {
                intact++;
            }
        }
        helper.assertTrue(intact > 20 && cracked > 20, "Intactos " + intact + ", agrietados " + cracked);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = FossilBlock.PLASTER_TICKS + 60)
    public static void elYesoProtegeYLaMesaLoAbre(GameTestHelper helper) {
        helper.setBlock(POS, fossil(FossilBone.SKULL, 0));
        use(helper, new ItemStack(ModItems.PLASTER.get()));
        helper.assertBlockProperty(POS, FossilBlock.PLASTER, PlasterState.WET);
        helper.runAfterDelay(FossilBlock.PLASTER_TICKS + 20, () -> {
            helper.assertBlockProperty(POS, FossilBlock.PLASTER, PlasterState.DRY);
            ItemStack jacket = drops(helper).getFirst();
            helper.assertTrue(jacket.is(ModItems.PLASTERED_FOSSIL.get()), "No salió enyesado: " + jacket);
            helper.setBlock(POS, ModBlocks.PREPARATION_TABLE.get());
            use(helper, jacket);
            helper.assertTrue(jacket.isEmpty(), "La mesa no consumió el fósil enyesado");
            helper.assertItemEntityPresent(ModItems.boneItem(Species.GASPARINISAURA, FossilBone.SKULL), POS, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_vacia")
    public static void elSedimentoSaleDeUnGolpe(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SEDIMENT.get());
        helper.assertTrue(dig(helper, Items.IRON_SHOVEL), "El sedimento no salió entero");
        helper.assertBlockNotPresent(ModBlocks.SEDIMENT.get(), POS);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDeGasparinisaura(GameTestHelper helper) {
        siteGenerates(helper, Species.GASPARINISAURA, 64);
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDeAmargasaurus(GameTestHelper helper) {
        siteGenerates(helper, Species.AMARGASAURUS, 160);
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDeCarnotaurus(GameTestHelper helper) {
        siteGenerates(helper, Species.CARNOTAURUS, 256);
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDePatagotitan(GameTestHelper helper) {
        siteGenerates(helper, Species.PATAGOTITAN, 352);
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDeBuitreraptor(GameTestHelper helper) {
        siteGenerates(helper, Species.BUITRERAPTOR, 448);
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void yacimientoDePatagopelta(GameTestHelper helper) {
        siteGenerates(helper, Species.PATAGOPELTA, 544);
    }

    @GameTest(template = "prueba_vacia", batch = "yacimiento7", timeoutTicks = 400)
    public static void elYacimientoDeArchaeothyrisApareceEntero(GameTestHelper helper) {
        siteGenerates(helper, Species.ARCHAEOTHYRIS, 640);
    }

    private static void siteGenerates(GameTestHelper helper, Species species, int distance) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(POS).offset(distance, 0, distance);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        helper.runAfterDelay(60, () -> {
            // Espera de verdad a que la zona esté cargada: con el servidor ocupado, 60 ticks pueden no alcanzar.
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
                }
            }
            // Puede haber un yacimiento natural al lado: sus huesos no cuentan.
            BlockPos from = center.offset(-44, -12, -44);
            BlockPos to = center.offset(44, 12, 44);
            Set<BlockPos> others = BlockPos.betweenClosedStream(from, to).filter(pos -> level.getBlockState(pos).is(ModBlocks.FOSSILS.get(species).get()))
                    .map(BlockPos::immutable).collect(Collectors.toSet());
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level),
                    "place structure finalera:" + species.getSerializedName() + "_site " + center.getX() + " " + center.getY() + " " + center.getZ());
            int fossils = 0;
            int exposed = 0;
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                BlockState state = level.getBlockState(pos);
                if (!state.is(ModBlocks.FOSSILS.get(species).get()) || others.contains(pos)) {
                    continue;
                }
                fossils++;
                if (level.getBlockState(pos.above()).isAir()) {
                    exposed++;
                }
                // La pieza siguiente tiene que estar del lado de la cola, gire como gire el yacimiento.
                Direction tail = state.getValue(FossilBlock.FACING).getClockWise();
                BlockState next = level.getBlockState(pos.relative(tail, species.fossilStep));
                if (next.is(state.getBlock())) {
                    helper.assertTrue(next.getValue(FossilBlock.BONE).ordinal() == state.getValue(FossilBlock.BONE).ordinal() + 1,
                            "El esqueleto quedó desordenado");
                }
            }
            helper.assertTrue(fossils >= 2 && fossils <= 5, "Fósiles encontrados: " + fossils);
            helper.assertTrue(exposed == 1, "Huesos a la vista: " + exposed);
            helper.succeed();
        });
    }
}
