package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Bubble;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La máquina como nave: la caída, la carga y la mudanza de época en época hasta volver a casa. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class ViajeTests {
    private static TimeMachineBlockEntity machine(GameTestHelper helper, ServerLevel level, BlockPos core) {
        if (level.getBlockEntity(core) instanceof TimeMachineBlockEntity machine) {
            return machine;
        }
        helper.fail("No hay máquina en " + level.dimension().location() + " " + core.toShortString());
        throw new IllegalStateException();
    }

    /** Hace correr el viaje entero sin esperar al reloj del juego. */
    private static void run(ServerLevel level, TimeMachineBlockEntity machine) {
        for (int i = 0; i < 1000 && machine.isCharging(); i++) {
            TimeMachineBlockEntity.serverTick(level, machine.getBlockPos(), machine.getBlockState(), machine);
        }
    }

    @GameTest(template = "prueba_vacia", batch = "viaje", timeoutTicks = 12000)
    public static void laBaseViajaHastaCasa(GameTestHelper helper) {
        for (Era era : Era.values()) {
            PasadoTests.past(helper, era);
        }
        ServerLevel here = PasadoTests.past(helper, Era.PANTANO);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(4000, 80, 4000);
        BlockPos near = RiftTravel.home(here, origin, Era.PANTANO);
        BlockPos core = TimeMachineBlockEntity.settle(here, near, id, origin);
        TimeMachineBlockEntity machine = machine(helper, here, core);
        System.out.println("BIOMA caída en " + core.toShortString() + " " + here.getBiome(core).getRegisteredName());
        helper.assertTrue(machine.isShip() && machine.isLit() && machine.bubble().side() == 9, "La máquina caída no arranca con 9x9: " + machine.bubble().side());
        helper.assertTrue(here.isEmptyBlock(core.offset(3, 0, 0)) && here.isEmptyBlock(core.offset(3, 1, 0)) && here.isEmptyBlock(core.offset(4, 0, 0)), "La puerta está tapada");
        helper.assertTrue(here.isEmptyBlock(core.offset(1, 0, 1)) && here.isEmptyBlock(core.offset(1, 1, 1)), "No hay lugar para aparecer");
        helper.assertTrue(core.getY() >= here.getSeaLevel(), "Cayó bajo el agua");
        ChestBlockEntity kit = (ChestBlockEntity) here.getBlockEntity(core.offset(-2, 0, 1));
        kit.setItem(0, new ItemStack(Items.DIAMOND, 7));
        BlockPos torch = new BlockPos(4, 1, 4);
        here.setBlockAndUpdate(core.offset(4, 0, 4), Blocks.COBBLESTONE.defaultBlockState());
        here.setBlockAndUpdate(core.offset(torch), Blocks.TORCH.defaultBlockState());
        here.setBlockAndUpdate(core.offset(-3, 1, 4), Blocks.COBBLESTONE.defaultBlockState());
        here.setBlockAndUpdate(core.offset(-4, 1, 4), Blocks.WALL_TORCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        here.setBlockAndUpdate(core.offset(5, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        // Un tronco puesto por un jugador viaja; el paisaje, aunque sea del mismo bloque, no.
        here.setBlockAndUpdate(core.offset(-4, 0, 0), ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
        machine.remember(core.offset(-4, 0, 0), true);
        here.setBlockAndUpdate(core.offset(0, 0, -4), ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
        here.setBlockAndUpdate(core.offset(1, 0, -4), ModBlocks.PEAT.get().defaultBlockState());
        // Una pileta contenida y un charco suelto.
        here.setBlockAndUpdate(core.offset(3, -1, 3), Blocks.WATER.defaultBlockState());
        Dinosaur pet = ModEntities.GASPARINISAURA.get().create(here);
        pet.moveTo(core.getX() + 2.5, core.getY(), core.getZ() + 3.5);
        pet.setCustomName(net.minecraft.network.chat.Component.literal("Prueba"));
        pet.setNoAi(true);
        pet.setInvulnerable(true);
        pet.setPersistenceRequired();
        here.addFreshEntity(pet);

        // No sale sin cargar, ni va a otro lado que no sea la parada que sigue.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(machine.start(player, Era.LLANURA), "Salió vacía");
        for (Supply need : Supply.of(Era.PANTANO)) {
            player.getInventory().add(new ItemStack(need.item(), need.count() + 5));
        }
        helper.assertTrue(machine.load(player) && machine.isSupplied(), "No se cargó");
        for (Supply need : Supply.of(Era.PANTANO)) {
            helper.assertTrue(player.getInventory().countItem(need.item().asItem()) == 5, "Se quedó con de más: " + need);
        }
        helper.assertFalse(machine.start(player, Era.BOSQUE) || machine.start(player, null) || machine.start(player, Era.PANTANO), "Se salteó una parada");
        Landing.load(here, core);
        helper.runAfterDelay(60, () -> hop(helper, here, machine, id, pet.getUUID(), 1, player));
        helper.assertTrue(here.getBlockState(core.offset(5, 0, 0)).is(Blocks.GOLD_BLOCK), "Se llevó algo de afuera de la burbuja");
    }

    /** Un salto a la parada que sigue. Entre uno y otro corre el juego un rato, como en una partida. */
    private static void hop(GameTestHelper helper, ServerLevel level, TimeMachineBlockEntity machine, UUID id, UUID pet, int stop, Player player) {
        Era target = stop < Era.values().length ? Era.values()[stop] : null;
        helper.assertTrue(machine.start(player, target), "No arranca hacia " + target);
        // Mientras los aros giran, el otro lado se va cargando.
        wait(helper, level, machine, target == null ? level.getServer().overworld() : PasadoTests.past(helper, target), () -> jump(helper, level, machine, id, pet, stop, target));
    }

    /** El servidor de pruebas corre a toda velocidad y no espera a nadie: el destino se genera acá mismo. */
    private static void wait(GameTestHelper helper, ServerLevel level, TimeMachineBlockEntity machine, ServerLevel there, Runnable then) {
        BlockPos near = machine.arrival();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                there.getChunk((near.getX() >> 4) + x, (near.getZ() >> 4) + z);
            }
        }
        Landing.load(level, machine.getBlockPos());
        machine.keepLoading(level);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(machine.isReady(level), "El destino no quedó cargado");
            then.run();
        });
    }

    private static void jump(GameTestHelper helper, ServerLevel level, TimeMachineBlockEntity machine, UUID id, UUID pet, int stop, Era target) {
        Bubble old = machine.bubble();
        var pieces = machine.cargo(level).pieces();
        helper.assertTrue(pieces.values().stream().noneMatch(state -> state.is(Blocks.WATER)), "Se lleva un charco de " + level.dimension().location());
        long start = System.nanoTime();
        helper.assertTrue(machine.isCharging(), "Salió antes de tiempo hacia " + target);
        run(level, machine);
        GlobalPos now = Fleet.get(level.getServer()).of(crew(level, id));
        ServerLevel there = target == null ? level.getServer().overworld() : PasadoTests.past(helper, target);
        helper.assertTrue(now.dimension() == there.dimension(), "Quedó en " + now + " y no en " + target);
        pieces.forEach((offset, state) -> {
            BlockState now2 = there.getBlockState(now.pos().offset(offset));
            helper.assertTrue(state.is(ModBlocks.TIME_MACHINE.get()) || state == now2, "Cambió un bloque al llegar a " + target + ": " + state + " -> " + now2);
        });
        helper.assertTrue(there.getBlockState(now.pos().offset(-4, 0, 0)).is(ModBlocks.LEPIDODENDRON_LOG.get()), "No llegó el tronco puesto por el jugador a " + target);
        long strange = BlockPos.betweenClosedStream(new Bubble(now.pos(), old.half()).box()).map(there::getBlockState)
                .filter(state -> state.is(ModBlocks.PEAT.get()) || state.is(ModBlocks.LEPIDODENDRON_LOG.get()) || state.is(ModBlocks.CALAMITES.get())).count();
        helper.assertTrue(strange == 1 || target == Era.QUEMADO, "Llegó paisaje del pantano a " + target + ": " + strange);
        helper.assertTrue(level.isEmptyBlock(old.core()) && level.isEmptyBlock(old.core().offset(-2, 0, 1)), "Quedó una copia en la época vieja");
        TimeMachineBlockEntity arrived = machine(helper, there, now.pos());
        helper.assertTrue(arrived.bubble().half() == (target == null ? old.half() : target.bubble()) && arrived.loaded(0) == 0, "Mal tamaño o quedó cargada en " + target);
        for (BlockPos floor : BlockPos.betweenClosed(now.pos().offset(-3, -2, -2), now.pos().offset(4, -2, 2))) {
            helper.assertTrue(there.getBlockState(floor).isSolid(), "La casita quedó flotando en " + target);
        }
        for (int x = 5; x <= 6; x++) {
            helper.assertTrue(there.getBlockState(now.pos().offset(x, 0, 0)).getCollisionShape(there, now.pos().offset(x, 0, 0)).isEmpty(), "La puerta quedó tapada en " + target);
        }
        System.out.println("BIOMA aa viaje a " + (target == null ? "casa" : target.millions) + ": " + now.pos().toShortString() + " " + there.getBiome(now.pos()).getRegisteredName()
                + ", lado " + arrived.bubble().side() + ", desnivel " + slope(there, arrived.bubble()) + ", " + (System.nanoTime() - start) / 1000000 + " ms");
        // En una partida, los jugadores mantienen cargada la zona.
        Landing.load(there, now.pos());
        helper.runAfterDelay(60, () -> {
            ChestBlockEntity chest = (ChestBlockEntity) there.getBlockEntity(now.pos().offset(-2, 0, 1));
            helper.assertTrue(chest != null && chest.getItem(0).is(Items.DIAMOND) && chest.getItem(0).getCount() == 7, "Se perdió lo del cofre en " + target);
            helper.assertTrue(there.getBlockState(now.pos().offset(-4, 1, 4)).is(Blocks.WALL_TORCH) && there.getBlockState(now.pos().offset(4, 1, 4)).is(Blocks.TORCH), "Se cayeron las antorchas en " + target);
            List<Dinosaur> close = there.getEntitiesOfClass(Dinosaur.class, new AABB(now.pos().offset(2, 0, 3)).inflate(3.0));
            helper.assertTrue(close.stream().anyMatch(one -> one.getUUID().equals(pet)), "El dinosaurio no llegó a " + target + ": " + close);
            helper.assertTrue(level.getEntity(pet) == null, "Quedó otro dinosaurio atrás");
            helper.assertTrue(there.getEntitiesOfClass(Dinosaur.class, Shell.room(now.pos())).isEmpty(), "Un animal quedó metido en la casita, en " + target);
            if (target != null) {
                hop(helper, there, arrived, id, pet, stop + 1, helper.makeMockPlayer(GameType.CREATIVE));
                return;
            }
            helper.assertTrue(there.dimension() == Level.OVERWORLD && arrived.isFree() && arrived.reaches(Era.COSTA) && arrived.reaches(Era.PANTANO), "En casa tendría que poder elegir");
            helper.succeed();
        });
    }

    /** Un tripulante cualquiera, para preguntar dónde está la máquina. */
    private static UUID crew(ServerLevel level, UUID ship) {
        UUID member = new UUID(7L, 7L);
        Fleet.get(level.getServer()).board(member, ship);
        return member;
    }

    /** Cuánto sube o baja el terreno en el espacio nuevo. */
    private static int slope(ServerLevel level, Bubble bubble) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x = -bubble.half(); x <= bubble.half(); x += 2) {
            for (int z = -bubble.half(); z <= bubble.half(); z += 2) {
                int y = Landing.ground(level, bubble.core().getX() + x, bubble.core().getZ() + z).getY();
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low;
    }

    /** El que muere durante el viaje revive al lado de la máquina, no en el presente. */
    @GameTest(template = "prueba_vacia", batch = "viaje_muerte", timeoutTicks = 4000)
    public static void seReviveEnLaMaquina(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(-4000, 80, 0);
        BlockPos core = TimeMachineBlockEntity.settle(past, RiftTravel.home(past, origin, Era.PANTANO), id, origin);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        PlayerRespawnPositionEvent before = respawn(helper, player);
        helper.assertTrue(before.getDimensionTransition().newLevel() == helper.getLevel(), "El que nunca viajó revive en casa");
        Fleet.get(past.getServer()).board(player.getUUID(), id);
        PlayerRespawnPositionEvent after = respawn(helper, player);
        helper.assertTrue(after.getDimensionTransition().newLevel() == past, "No revive en la época de la máquina");
        helper.assertTrue(after.getDimensionTransition().pos().distanceTo(core.getCenter()) < 9.0, "Revive lejos: " + after.getDimensionTransition().pos());
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(past.getBlockState(core).getDestroyProgress(owner, past, core) == 0.0F, "La máquina caída se puede romper");
        helper.succeed();
    }

    /** En el pantano casi siempre hay tormenta, y dormir ahí adelanta la hora de todos. */
    @GameTest(template = "prueba_vacia", batch = "clima", timeoutTicks = 2000)
    public static void tormentasYSuenioEnElCarbonifero(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        EraWeather.install(past);
        int rain = 0;
        int storm = 0;
        for (int time = 0; time < EraWeather.CYCLE; time += 10) {
            rain += EraWeather.rains(Era.PANTANO, time) ? 1 : 0;
            storm += EraWeather.storms(Era.PANTANO, time) ? 1 : 0;
            helper.assertTrue(EraWeather.rains(Era.PANTANO, time) || !EraWeather.storms(Era.PANTANO, time), "Tormenta sin lluvia");
        }
        int all = EraWeather.CYCLE / 10;
        helper.assertTrue(rain > all * 0.75 && rain < all && storm > all * 0.5, "Lluvia " + rain + " y tormenta " + storm + " de " + all);
        helper.assertTrue(past.getLevelData().isRaining() == EraWeather.rains(Era.PANTANO, past.getGameTime()), "El clima no quedó puesto");
        helper.assertFalse(helper.getLevel().getServer().overworld().getLevelData() instanceof EraWeather, "Llueve en el presente");
        ServerLevel present = past.getServer().overworld();
        long hour = present.getDayTime();
        EraWeather.onWake(new net.neoforged.neoforge.event.level.SleepFinishedTimeEvent(past, 48000L, hour));
        helper.assertTrue(present.getDayTime() == 48000L && past.getDayTime() == 48000L, "Al dormir no se hizo de día: " + past.getDayTime());
        present.setDayTime(hour);
        helper.succeed();
    }

    private static PlayerRespawnPositionEvent respawn(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player) {
        PlayerRespawnPositionEvent event = new PlayerRespawnPositionEvent(player,
                new DimensionTransition(helper.getLevel(), Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F, DimensionTransition.DO_NOTHING), false);
        RiftTravel.onRespawn(event);
        return event;
    }
}
