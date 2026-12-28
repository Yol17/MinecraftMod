package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Acantherpestes;
import io.github.yol17.finalera.entity.Carbonodraco;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los animales de la cordillera. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CordilleraTests {
    /** El Carbonodraco lo muerde, él se enrosca, y al volver a morder se pincha y lo deja. */
    @GameTest(template = "prueba_grande", batch = "puas", timeoutTicks = 900)
    public static void elAcantherpestesSeEnroscaYPincha(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Acantherpestes prey = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(8, 1, 12));
        Carbonodraco hunter = helper.spawn(ModEntities.CARBONODRACO.get(), new BlockPos(8, 1, 15));
        boolean[] curled = new boolean[1];
        helper.runAfterDelay(20, () -> hunter.setTarget(prey));
        helper.onEachTick(() -> curled[0] |= prey.isLow());
        helper.succeedWhen(() -> {
            helper.assertTrue(curled[0], "No se enroscó; el Carbonodraco está a " + hunter.distanceTo(prey) + ", objetivo " + hunter.getTarget());
            helper.assertTrue(hunter.getHealth() < hunter.getMaxHealth(), "No se pinchó: " + hunter.getHealth() + ", la presa tiene " + prey.getHealth());
            helper.assertTrue(prey.isAlive() && hunter.isAlive(), "Se murió uno de los dos");
            helper.assertTrue(hunter.getTarget() == null, "Lo sigue atacando");
        });
    }

    /** Se desenrosca solo cuando pasa el susto. */
    @GameTest(template = "prueba_grande", batch = "puas2", timeoutTicks = 300)
    public static void elAcantherpestesSeDesenrosca(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Acantherpestes animal = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(8, 1, 12));
        animal.hurt(helper.getLevel().damageSources().cactus(), 1.0F);
        helper.assertTrue(animal.isLow(), "No se enroscó");
        helper.succeedWhen(() -> helper.assertFalse(animal.isLow(), "Sigue enroscado"));
    }

    /** Varios, y todos encuentran el tronco caído; al que está de pie no le hacen caso. */
    @GameTest(template = "prueba_grande", batch = "madera", timeoutTicks = 1500)
    public static void losAcantherpestesComenDelTroncoCaido(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        for (int i = 0; i < 6; i++) {
            helper.setBlock(new BlockPos(5 + i, 1, 12), ModBlocks.CORDAITES_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        helper.setBlock(new BlockPos(3, 1, 18), ModBlocks.CORDAITES_LOG.get());
        helper.assertTrue(Acantherpestes.fallenLog(helper.getLevel(), helper.absolutePos(new BlockPos(6, 1, 12))) && !Acantherpestes.fallenLog(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 18))), "Confunde los troncos");
        Acantherpestes[] all = new Acantherpestes[4];
        for (int i = 0; i < 4; i++) {
            all[i] = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(4 + i % 2 * 8, 1, i < 2 ? 7 : 17));
            all[i].starve();
        }
        helper.onEachTick(() -> {
            for (Acantherpestes one : all) {
                one.setNoActionTime(0);
            }
        });
        helper.succeedWhen(() -> {
            for (Acantherpestes one : all) {
                helper.assertTrue(one.meals() > 0, "No comió; está en " + helper.relativePos(one.blockPosition()));
            }
        });
    }
}
