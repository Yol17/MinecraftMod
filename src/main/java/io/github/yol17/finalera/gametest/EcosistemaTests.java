package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.block.entity.IncubatorBlockEntity;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.AncientAnimal;
import io.github.yol17.finalera.entity.Buitreraptor;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Patagopelta;
import io.github.yol17.finalera.entity.Patagotitan;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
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

    @GameTest(template = "prueba_grande", batch = "buscar", timeoutTicks = 600)
    public static void elBuitreraptorTraeLoQueEncuentra(GameTestHelper helper) {
        floor(helper);
        helper.setDayTime(1000);
        // Un jugador simulado no sirve de dueño: el juego lo busca entre los que están en el mundo.
        net.minecraft.server.level.ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        owner.setGameMode(GameType.SURVIVAL);
        BlockPos home = helper.absolutePos(new BlockPos(3, 1, 3));
        owner.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        Buitreraptor raptor = helper.spawn(ModEntities.BUITRERAPTOR.get(), new BlockPos(6, 1, 6));
        raptor.becomeClone(100);
        raptor.imprint(owner);
        helper.spawnItem(net.minecraft.world.item.Items.DIAMOND, new BlockPos(8, 1, 14));
        helper.succeedWhen(() -> {
            helper.assertTrue(owner.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 1, "No lo trajo");
            owner.discard();
            helper.getLevel().getServer().getPlayerList().remove(owner);
        });
    }

    @GameTest(template = "prueba_vacia", batch = "coraza")
    public static void elPatagopeltaAguantaAgachado(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        Patagopelta pelta = helper.spawnWithNoFreeWill(ModEntities.PATAGOPELTA.get(), new BlockPos(2, 1, 2));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 2));
        pelta.hurt(helper.getLevel().damageSources().mobAttack(husk), 8.0F);
        float first = pelta.getMaxHealth() - pelta.getHealth();
        helper.assertTrue(pelta.isBraced(), "No se agachó");
        helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "Las espinas no lastimaron");
        float before = pelta.getHealth();
        pelta.invulnerableTime = 0;
        pelta.hurt(helper.getLevel().damageSources().mobAttack(husk), 8.0F);
        float second = before - pelta.getHealth();
        helper.assertTrue(second > 0.0F && second < first * 0.5F, "Agachado recibe " + second + " y parado " + first);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "hojas")
    public static void elPatagotitanSeAbrePaso(GameTestHelper helper) {
        floor(helper);
        Patagotitan titan = helper.spawnWithNoFreeWill(ModEntities.PATAGOTITAN.get(), new BlockPos(8, 1, 10));
        BlockPos leaves = new BlockPos(11, 2, 10);
        BlockPos log = new BlockPos(11, 3, 10);
        helper.setBlock(leaves, ModBlocks.ARAUCARIA_LEAVES.get());
        helper.setBlock(log, ModBlocks.ARAUCARIA_LOG.get());
        titan.clearLeaves();
        helper.assertBlockNotPresent(ModBlocks.ARAUCARIA_LEAVES.get(), leaves);
        helper.assertBlockPresent(ModBlocks.ARAUCARIA_LOG.get(), log);
        helper.succeed();
    }

    /** Se hunde despacio, pero nadie queda atrapado para siempre. */
    @GameTest(template = "prueba_vacia", batch = "brea", timeoutTicks = 400)
    public static void deLaBreaSeSaleTrepando(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = 0; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), y > 0 && x == 2 && z == 2 ? ModBlocks.TAR.get() : Blocks.STONE);
                }
            }
        }
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 3, 2));
        double start = husk.getY();
        double[] deepest = {0.0};
        int[] ticks = {0};
        helper.onEachTick(() -> {
            ticks[0]++;
            double sunk = start - husk.getY();
            deepest[0] = Math.max(deepest[0], sunk);
            if (ticks[0] == 8) {
                helper.assertTrue(sunk < 1.0, "Cayó de golpe: " + sunk);
            }
            // Primero se hunde y después intenta salir.
            if (ticks[0] > 120) {
                husk.getJumpControl().jump();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(ticks[0] > 120 && deepest[0] > 1.0, "No se hundió: " + deepest[0]);
            helper.assertTrue(start - husk.getY() < 0.2, "No pudo trepar: " + (start - husk.getY()));
        });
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
