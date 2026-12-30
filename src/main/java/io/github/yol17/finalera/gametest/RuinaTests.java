package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.RiftTearBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Ruin;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.world.Era;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La ruina del presente, la grieta y las tres conchas. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class RuinaTests {
    /** Está donde tiene que estar, y los que caen por ella comparten la base. */
    @GameTest(template = "prueba_vacia", batch = "ruina", timeoutTicks = 6000)
    public static void porLaRuinaSeCaeALaMismaBase(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel present = server.overworld();
        PasadoTests.world(helper, Interior.LEVEL);
        PasadoTests.past(helper, Era.PANTANO);
        Ruin ruin = Ruin.get(server);
        BlockPos core = ruin.raise(present);
        BlockPos start = present.getSharedSpawnPos();
        double distance = Math.hypot(core.getX() - start.getX(), core.getZ() - start.getZ());
        helper.assertTrue(distance > Ruin.NEAR - 60 && distance < Ruin.FAR + 60, "La ruina quedó a " + distance);
        Shell.Form form = Shell.form(server, Shell.shapeOf(server), true);
        BlockPos tear = core.offset(form.door().above());
        helper.assertTrue(present.getBlockState(tear).is(ModBlocks.RIFT_TEAR.get()) && present.getBlockEntity(tear) instanceof RiftTearBlockEntity, "No está la grieta: " + present.getBlockState(tear));
        for (BlockPos step : form.passage()) {
            BlockPos pos = core.offset(step);
            helper.assertTrue(present.getBlockState(pos).getCollisionShape(present, pos).isEmpty(), "No se puede llegar a la grieta: " + present.getBlockState(pos) + " en " + step.toShortString());
        }
        helper.assertTrue(ruin.raise(present).equals(core), "Se armó dos veces");
        // El segundo jugador va a la del primero, y el que ya tenía máquina, a la suya.
        UUID owner = UUID.randomUUID();
        UUID mine = UUID.randomUUID();
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        TimeMachineBlockEntity.settle(past, RiftTravel.home(past, new BlockPos(2500, 80, -2500), Era.PANTANO), mine, BlockPos.ZERO);
        Fleet.get(server).board(owner, mine);
        helper.assertTrue(mine.equals(ruin.base(server, owner)), "El que ya tenía máquina perdió la suya");
        UUID first = ruin.base(server, UUID.randomUUID());
        UUID second = ruin.base(server, UUID.randomUUID());
        helper.assertTrue(first != null && first.equals(second), "No comparten la base: " + first + " y " + second);
        TimeMachineBlockEntity machine = Interior.machine(server, first);
        helper.assertTrue(machine != null && machine.isLit() && Fleet.get(server).at(first) != null, "La base no quedó lista");
        System.out.println("BIOMA ra ruina: a " + (int) distance + " bloques, forma " + Shell.shapeOf(server) + ", en " + core.toShortString());
        helper.succeed();
    }

    /** Las tres se apoyan bien, se entra caminando, y al irse no dejan un pozo. */
    @GameTest(template = "prueba_vacia", batch = "conchas", timeoutTicks = 8000)
    public static void lasTresConchasSeApoyan(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        for (int shape = 1; shape <= 3; shape++) {
            BlockPos near = RiftTravel.home(past, new BlockPos(shape * 900, 80, 9000), Era.PANTANO);
            BlockPos core = Landing.site(past, near, null);
            Shell.settle(past, core, shape, false);
            ViajeTests.checkShell(helper, past, core, shape, "la forma " + shape);
            Shell.Form form = Shell.form(past.getServer(), shape, false);
            Shell.remove(past, core, shape);
            for (BlockPos column : form.columns()) {
                BlockPos floor = core.offset(column);
                helper.assertTrue(past.isEmptyBlock(floor) && past.getBlockState(floor.below()).isSolid(), "La forma " + shape + " dejó un pozo en " + column.toShortString() + ": " + past.getBlockState(floor) + " sobre " + past.getBlockState(floor.below()));
            }
            // Un cofre donde iría: ahí no entra. Un árbol, en cambio, no molesta.
            helper.assertTrue(Shell.fits(past, core, shape, Shell.SMALL), "No entra donde ya estuvo");
            BlockPos chest = core.offset(form.columns().stream().filter(column -> column.getX() < -8).findFirst().orElseThrow());
            past.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            helper.assertFalse(Shell.fits(past, core, shape, Shell.SMALL), "Pisaría un cofre");
            past.removeBlock(chest, false);
            past.setBlockAndUpdate(chest, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
            helper.assertFalse(Shell.fits(past, core, shape, Shell.SMALL), "Pisaría una casa de troncos");
            past.setBlock(chest.above(), ModBlocks.LEPIDODENDRON_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, false), 2);
            helper.assertTrue(Shell.fits(past, core, shape, Shell.SMALL), "Un árbol no la deja volver");
            past.removeBlock(chest.above(), false);
            past.removeBlock(chest, false);
        }
        helper.succeed();
    }

    /** Un mundo de antes: la chica pasa a grande sin tocar lo construido, y no se pierde lo de adentro. */
    @GameTest(template = "prueba_vacia", batch = "conchas_viejas", timeoutTicks = 8000)
    public static void laConchaViejaSeAgrandaSinPisarNada(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        MinecraftServer server = past.getServer();
        Fleet fleet = Fleet.get(server);
        for (boolean house : new boolean[] {false, true}) {
            UUID id = UUID.randomUUID();
            BlockPos core = TimeMachineBlockEntity.settle(past, RiftTravel.home(past, new BlockPos(house ? -9000 : -7000, 80, 9000), Era.PANTANO), id, BlockPos.ZERO);
            // Se la deja como la dejaba la versión anterior.
            Shell.remove(past, core, fleet.shape(id));
            Shell.build(past, core, Shell.SMALL);
            fleet.reshape(id, Shell.SMALL);
            BlockPos center = Interior.center(fleet.slot(id));
            Interior.stock(Interior.level(server), center);
            Interior.chest(Interior.level(server), center).setItem(4, new ItemStack(Items.DIAMOND, 11));
            BlockPos chest = core.offset(-7, 0, 0);
            if (house) {
                past.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
                ((ChestBlockEntity) past.getBlockEntity(chest)).setItem(0, new ItemStack(Items.EMERALD, 5));
            }
            Shell.stretch(past, core, id);
            helper.assertTrue(fleet.shape(id) == (house ? Shell.SMALL : Shell.shapeOf(server)), house ? "Se agrandó arriba de una casa" : "No se agrandó");
            ViajeTests.checkShell(helper, past, core, fleet.shape(id), house ? "la que tiene una casa al lado" : "la que se agrandó");
            helper.assertTrue(!house || ((ChestBlockEntity) past.getBlockEntity(chest)).getItem(0).getCount() == 5, "Se perdió el cofre de afuera");
            helper.assertTrue(Interior.chest(Interior.level(server), center).getItem(4).getCount() == 11, "Se perdió lo de adentro");
        }
        helper.succeed();
    }

    /** El tirón arrastra al que se queda quieto, pero caminando se sale. */
    @GameTest(template = "prueba_vacia")
    public static void deLaGrietaSePuedeEscapar(GameTestHelper helper) {
        double still = 0.0;
        double walking = 0.0;
        double close = 0.9;
        double from = close;
        for (int i = 0; i < 40; i++) {
            // La cuenta del juego: roce del piso 0,546 y paso de 0,098.
            walking = (walking + 0.098 - RiftTearBlockEntity.pull(from)) * 0.546;
            from += walking;
        }
        helper.assertTrue(from > RiftTearBlockEntity.REACH, "Caminando no se escapa: llega a " + from);
        double at = 3.0;
        for (int i = 0; i < 400; i++) {
            still = (still + RiftTearBlockEntity.pull(at)) * 0.546;
            at -= still;
        }
        helper.assertTrue(at < 0.0, "No atrae: queda a " + at);
        helper.succeed();
    }
}
