package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.block.entity.IncubatorBlockEntity;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.AncientAnimal;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class EcosistemaTests {
    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    private static Player use(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(pos);
        player.moveTo(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
        helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player, new BlockHitResult(at.getCenter(), Direction.UP, at, false));
        return player;
    }

    @GameTest(template = "prueba_grande", batch = "espacio", timeoutTicks = 900)
    public static void losAdultosSeSeparan(GameTestHelper helper) {
        floor(helper);
        helper.setDayTime(1000);
        List<Amargasaurus> herd = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            herd.add(helper.spawn(ModEntities.AMARGASAURUS.get(), new BlockPos(8, 1, 11 + i)));
        }
        helper.succeedWhen(() -> helper.assertTrue(herd.get(0).distanceTo(herd.get(1)) > 6.0F, "Siguen a " + herd.get(0).distanceTo(herd.get(1))));
    }

    @GameTest(template = "prueba_grande", batch = "nido")
    public static void sacarUnHuevoEnfureceALosPadres(GameTestHelper helper) {
        floor(helper);
        BlockPos nest = new BlockPos(8, 1, 12);
        helper.setBlock(nest, ModBlocks.NEST.get().defaultBlockState().setValue(NestBlock.SPECIES, Species.AMARGASAURUS).setValue(NestBlock.EGGS, 2));
        Amargasaurus parent = helper.spawn(ModEntities.AMARGASAURUS.get(), new BlockPos(8, 1, 4));
        Player thief = use(helper, nest);
        ItemStack egg = thief.getInventory().getItem(0);
        helper.assertTrue(egg.is(ModItems.egg(Species.AMARGASAURUS, 0).getItem()) && egg.getOrDefault(ModDataComponents.WILD.get(), false), "No dio un huevo salvaje");
        helper.assertTrue(helper.getBlockState(nest).getValue(NestBlock.EGGS) == 1, "El nido no perdió el huevo");
        helper.assertTrue(parent.getTarget() == thief, "El padre no reaccionó");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "huevo", timeoutTicks = 200)
    public static void elHuevoSalvajeNoDaUnClon(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, ModBlocks.INCUBATOR.get());
        IncubatorBlockEntity machine = helper.getBlockEntity(pos);
        ItemStack egg = ModItems.egg(Species.GASPARINISAURA, 100);
        egg.set(ModDataComponents.WILD.get(), true);
        helper.assertTrue(machine.insert(egg), "No aceptó el huevo");
        for (int i = 0; i < IncubatorBlockEntity.HATCH_TICKS; i++) {
            IncubatorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), machine);
        }
        List<? extends Dinosaur> born = helper.getEntities(ModEntities.GASPARINISAURA.get(), pos, 4.0);
        helper.assertTrue(born.size() == 1 && !born.getFirst().isClone() && born.getFirst().isBaby(), "Nació mal: " + born);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "resina")
    public static void laResinaDaAmbarUnaVez(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.RESIN_LOG.get());
        use(helper, pos);
        helper.assertBlockPresent(ModBlocks.ARAUCARIA_LOG.get(), pos);
        helper.assertItemEntityPresent(ModItems.AMBER.get(), pos, 3.0);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "tortuga")
    public static void laTortugaSeEsconde(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        AncientAnimal turtle = helper.spawn(ModEntities.PATAGONIAEMYS.get(), new BlockPos(2, 1, 2));
        turtle.hurt(helper.getLevel().damageSources().playerAttack(helper.makeMockPlayer(GameType.SURVIVAL)), 2.0F);
        helper.assertTrue(turtle.isHiding(), "No se escondió");
        helper.succeed();
    }
}
