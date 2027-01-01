package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.ship.Sources;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.GlobalPos;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Interior;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.client.screen.NotebookScreen;
import io.github.yol17.finalera.client.EndingScene;
import io.github.yol17.finalera.client.screen.TimeTunnelScreen;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur.Action;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Abre el juego solo y saca fotos: del Carnotaurus en cada estado, o de un bioma del pasado. Solo funciona con -Dfinalera.foto=escena. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class Fotografo {
    private static final String SCENE = System.getProperty("finalera.foto", "");
    private static final boolean ON = !SCENE.isEmpty();
    /** Tiempo para generar y dibujar el lugar, en ticks. */
    private static final int WAIT = 1100;
    private static final Action[] POSES = {Action.NONE, Action.WARN, Action.WINDUP, Action.STUN, Action.SLEEP};
    private static final List<Carnotaurus> CAST = new ArrayList<>();
    private static boolean started;
    private static int ticks;
    private static int arrived;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) throws Exception {
        if (!ON) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.getOverlay() == null && mc.screen != null) {
                started = true;
                mc.options.pauseOnLostFocus = false;
                mc.options.gamma().set(1.0);
                mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
                mc.options.renderDistance().set(SCENE.equals("carnotaurus") ? 6 : SCENE.startsWith("sitio_altura") ? 16 : 10);
                LevelSettings settings = new LevelSettings("foto", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("foto", settings, new WorldOptions(SCENE.startsWith("ruina_") ? FotosRuina.seed(SCENE) : 1L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(SCENE.startsWith("ruina_") ? WorldPresets.NORMAL : WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        mc.options.hideGui = !EndingScene.isPlaying();
        if (SCENE.equals("objetos")) {
            mc.options.hideGui = ticks < 265;
            FotosObjetos.run(mc, ticks);
            return;
        }
        if (SCENE.equals("titan_libro")) {
            FotosLibro.run(mc);
            return;
        }
        if (SCENE.startsWith("titan_actos_") || SCENE.startsWith("titan_extra_")) {
            FotosActos.run(mc, SCENE);
            return;
        }
        if (SCENE.startsWith("titan_m")) {
            FotosMega.run(mc, SCENE);
            return;
        }
        if (SCENE.startsWith("titan_p")) {
            FotosPholi.run(mc, SCENE);
            return;
        }
        if (SCENE.startsWith("titan_")) {
            FotosTitan.run(mc, SCENE);
            return;
        }
        if (SCENE.equals("maquina") || SCENE.equals("cuaderno")) {
            screens(mc);
            return;
        }
        if (SCENE.startsWith("base_")) {
            FotosSalas.tick(mc, ticks, SCENE);
            return;
        }
        if (SCENE.equals("lobby")) {
            FotosLobby.tick(mc, ticks);
            return;
        }
        if (SCENE.startsWith("ruina_")) {
            FotosRuina.tick(mc, ticks);
            return;
        }
        if (SCENE.startsWith("fuentes")) {
            sources(mc);
            return;
        }
        if (SCENE.equals("fauna")) {
            fauna(mc);
            return;
        }
        if (SCENE.equals("salas")) {
            rooms(mc);
            return;
        }
        if (SCENE.equals("minerales")) {
            gallery(mc);
            return;
        }
        if (SCENE.equals("retoques")) {
            closeUps(mc);
            return;
        }
        if (SCENE.equals("hueso")) {
            unearth(mc);
            return;
        }
        if (SCENE.startsWith("azar_")) {
            anywhere(mc);
            return;
        }
        if (SCENE.startsWith("sitio_")) {
            sites(mc);
            return;
        }
        if (SCENE.startsWith("cueva_")) {
            caves(mc);
            return;
        }
        if (SCENE.startsWith("escorpion")) {
            FotosEscorpion.tick(mc, SCENE, ticks);
            return;
        }
        if (SCENE.equals("cueva")) {
            cave(mc);
            return;
        }
        if (!SCENE.equals("carnotaurus")) {
            landscape(mc);
            return;
        }
        if (ticks == 60) {
            mc.getSingleplayerServer().execute(() -> setUp(mc));
        }
        if (ticks == 90) {
            mc.setScreen(null);
        }
        // Mientras tanto, el último camina y después corre.
        if (ticks > 80 && CAST.size() > POSES.length) {
            Carnotaurus walker = CAST.getLast();
            mc.getSingleplayerServer().execute(() -> walker.getNavigation().moveTo(walker.getX() + 6.0, walker.getY(), 12.0, ticks > 150 ? 1.35 : 0.9));
        }
        if (ticks == 126 || ticks == 140 || ticks == 190) {
            shoot(mc, "foto" + ticks);
        }
        if (ticks == 200) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    /** La máquina puesta en el mundo y las pantallas, con el cuaderno a medio llenar. */
    private static void screens(Minecraft mc) throws Exception {
        BlockPos machine = new BlockPos(0, -60, 0);
        if (ticks == 40) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SURVIVAL);
                player.serverLevel().setDayTime(4000);
                player.serverLevel().setBlockAndUpdate(machine, ModBlocks.TIME_MACHINE.get().defaultBlockState().setValue(TimeMachineBlock.LIT, true));
                player.serverLevel().setBlockAndUpdate(machine.offset(-3, 0, 1), ModBlocks.TIME_MACHINE.get().defaultBlockState());
                // Un charco de brea hundido y otro que corre.
                for (BlockPos pool : BlockPos.betweenClosed(-1, -61, -2, 0, -61, -1)) {
                    player.serverLevel().setBlockAndUpdate(pool, ModBlocks.TAR.get().defaultBlockState());
                }
                player.serverLevel().setBlockAndUpdate(new BlockPos(2, -60, 2), ModBlocks.TAR.get().defaultBlockState());
                player.connection.teleport(1.9, -60.0, -2.9, 28.0F, 3.0F);
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.FIELD_NOTEBOOK.toStack());
                FieldNotes notes = FieldNotes.EMPTY;
                for (Page page : Page.values()) {
                    if (page.era == Era.LLANURA || page.era == Era.PANTANO || page.era == Era.BOSQUE && page.ordinal() % 3 != 0) {
                        notes = notes.with(page);
                    }
                }
                player.setData(ModAttachments.FIELD_NOTES, notes);
            });
        }
        if (ticks == 60) {
            mc.setScreen(null);
        }
        NotebookScreen book = new NotebookScreen();
        if (SCENE.equals("maquina")) {
            trip(mc, machine);
        } else {
            // Cada par de hojas, y diez ticks después su foto.
            List<java.util.function.Consumer<NotebookScreen>> spreads = List.of(NotebookScreen::openIndex, open -> open.openChapter(0), open -> open.openChapter(2), open -> open.openChapter(4), open -> open.openChapter(6),
                    open -> open.openPart(io.github.yol17.finalera.world.Period.CARBONIFEROUS), open -> open.openPart(io.github.yol17.finalera.world.Period.CRETACEOUS), open -> open.openEpisode(Era.PANTANO, Page.ARTHROPLEURA),
                    open -> {
                        open.openEpisode(Era.PANTANO, Page.PHOLIDERPETON);
                        open.showAlive(true);
                    }, open -> open.openEpisode(Era.PANTANO, Page.PYRITE_SUN), open -> open.openEpisode(Era.PANTANO, Page.PLACE_310), open -> open.openEpisode(Era.BOSQUE, Page.PATAGOTITAN), open -> open.openEpisode(Era.BOSQUE, Page.of(Era.BOSQUE).getFirst()));
            int spread = (ticks - 100) / 10;
            if (ticks >= 100 && ticks % 10 == 0 && spread <= spreads.size()) {
                if (spread > 0) {
                    shoot(mc, "cuaderno_" + (char) ('a' + spread - 1));
                }
                if (spread < spreads.size()) {
                    spreads.get(spread).accept(book);
                    mc.setScreen(book);
                }
            }
        }
        if (SCENE.equals("cuaderno") && ticks == 250 || arrived == 1910 || ticks == 9000) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    /** La historia completa: se enciende, se descontrola, cae, y desde el pantano sube a la época que sigue. */
    private static void trip(Minecraft mc, BlockPos machine) throws Exception {
        if (ticks == 90) {
            ClientScreens.openTimeMachine(machine);
        }
        if (ticks == 110) {
            
            mc.setScreen(null);
            onServer(mc, player -> ((TimeMachineBlockEntity) player.serverLevel().getBlockEntity(machine)).start(player, TimeMachineBlockEntity.FIRST_TARGET));
        }
        if (ticks == 110 + TimeMachineBlockEntity.ACCIDENT_TICKS - 18) {
            shoot(mc, "viaje_1");
        }
        if (mc.screen instanceof TimeTunnelScreen) {
            tunnel++;
            if (tunnel == 55 || tunnel == 125) {
                shoot(mc, "a_tunel" + tunnel);
            }
            return;
        }
        if (mc.level.dimension() != Interior.LEVEL && arrived == 0) {
            return;
        }
        arrived++;
        // Recién caído: el corazón y los ventanales.
        if (arrived == 1) {
            System.out.println("FOTO cae en el tick " + ticks);
        }
        if (arrived == 2) {
            onServer(mc, player -> stand(player, 7.0, 0.0, 3.5, 118.0F, 2.0F));
        }
        if (arrived == 1500 && !settled) {
            settled = true;
            shoot(mc, "viaje_2");
            arrived = 260;
            onServer(mc, player -> stand(player, -4.0, 0.0, 0.5, -90.0F, -2.0F));
        }
        if (settled && arrived == 320) {
            shoot(mc, "viaje_3");
            onServer(mc, player -> {
                GlobalPos ship = Fleet.get(player.server).of(player.getUUID());
                ServerLevel past = player.server.getLevel(ship.dimension());
                Vec3 spot = Vec3.atBottomCenterOf(ship.pos().offset(11, 1, 2));
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(past, spot.x, spot.y, spot.z, 100.0F, -4.0F);
            });
        }
        if (settled && arrived == 480) {
            shoot(mc, "viaje_4");
            onServer(mc, player -> Interior.enter(player, Fleet.get(player.server).shipOf(player.getUUID())));
        }
        if (settled && arrived == 495) {
            onServer(mc, player -> {
                stand(player, 4.0, 1.5, 3.0, 128.0F, 32.0F);
                machine(player).setEnergy(65);
            });
        }
        if (settled && arrived == 520) {
            shoot(mc, "a_6");
            ClientScreens.openTimeMachine(Interior.centerOf(mc.player.blockPosition()));
        }
        if (settled && arrived == 535) {
            shoot(mc, "a_7");
            mc.setScreen(null);
        }
        if (settled && arrived == 540) {
            onServer(mc, player -> {
                stand(player, -4.0, 0.0, 0.5, -90.0F, -2.0F);
                machine(player).start(player, Era.QUEMADO);
            });
        }
        if (arrived == 760) {
            shoot(mc, "viaje_5");
        }
        TimeMachineBlockEntity core = mc.level.getBlockEntity(Interior.centerOf(mc.player.blockPosition())) instanceof TimeMachineBlockEntity found ? found : null;
        if (core != null && core.isInTransit() && core.transit() < 70 && !passed) {
            passed = true;
            shoot(mc, "a_ventana");
            arrived = 1000;
        }
        if (settled && arrived >= 990 && arrived < 1000 && !passed) {
            arrived = 980;
        }
        if (arrived == 1900) {
            shoot(mc, "b_llegada");
        }
    }

    private static boolean passed;
    private static final java.util.Set<Era> taken = new java.util.HashSet<>();
    private static boolean settled;
    private static int inside;

    private static TimeMachineBlockEntity machine(ServerPlayer player) {
        return Interior.machine(player.server, Fleet.get(player.server).shipOf(player.getUUID()));
    }

    /** Se para en ese lugar, contando desde el núcleo de la máquina en la que está. */
    private static void stand(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        BlockPos center = Interior.centerOf(player.blockPosition());
        player.connection.teleport(center.getX() + 0.5 + x, center.getY() + y, center.getZ() + 0.5 + z, yaw, pitch);
    }

    /** Las fuentes de varias épocas, una atrás de otra. */
    private static void sources(Minecraft mc) throws Exception {
        List<Era> eras = SCENE.endsWith("1") ? List.of(Era.PANTANO, Era.QUEMADO, Era.CENIZA, Era.SALINA) : List.of(Era.POLAR, Era.SABANA);
        int turn = (ticks - 40) / 1500;
        int step = (ticks - 40) % 1500;
        if (ticks < 40) {
            return;
        }
        if (turn == eras.size()) {
            System.out.println("FOTO listo");
            Runtime.getRuntime().halt(0);
        }
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) {
            mc.setScreen(null);
        }
        Era era = eras.get(turn);
        if (step == 0) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(era.dimension);
                player.server.overworld().setDayTime(era == Era.POLAR ? 16500 : 3500);
                BlockPos ship = io.github.yol17.finalera.rift.RiftTravel.home(past, new BlockPos(0, 80, 0), era);
                Sources all = Sources.get(player.server);
                while (!all.ensure(past, era, ship)) {
                    BlockPos spot = all.planned(era);
                    for (int x = -4; x <= 4; x++) {
                        for (int z = -4; z <= 4; z++) {
                            past.getChunk((spot.getX() >> 4) + x, (spot.getZ() >> 4) + z);
                        }
                    }
                }
                BlockPos focus = all.near(era, ship, 600);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                BlockPos cell = focus.offset(6, 0, 3);
                while (past.isEmptyBlock(cell.below())) {
                    cell = cell.below();
                }
                past.setBlockAndUpdate(cell, ModBlocks.RIFT_CELL.get().defaultBlockState().setValue(io.github.yol17.finalera.block.RiftCellBlock.FILL, 3));
                int base = io.github.yol17.finalera.ship.Landing.ground(past, focus.getX() + 26, focus.getZ() + 10).getY();
                player.teleportTo(past, focus.getX() + 24.5, Math.max(base + 4, focus.getY() + 5), focus.getZ() + 10.5, 113.0F, era == Era.POLAR ? 4.0F : 12.0F);
            });
        }
        if (step >= 1470 && !taken.contains(era) && (era != Era.SABANA || mc.getSingleplayerServer().getTickCount() % 200 > 185)) {
            taken.add(era);
            shoot(mc, "f_" + era.millions);
        }
    }

    private static final List<net.minecraft.world.entity.Mob> ZOO = new ArrayList<>();

    /** Los animales del pantano, posando de a tres; los de agua, en una pecera. */
    private static void fauna(Minecraft mc) throws Exception {
        List<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> types = List.of(ModEntities.DIPLOCAULUS.get(), ModEntities.TRILOBITE.get(), ModEntities.DIPLOCAULUS.get(), ModEntities.STETHACANTHUS.get(), ModEntities.STETHACANTHUS.get(), ModEntities.GONIATITE.get(), ModEntities.CARNOTAURUS.get(), ModEntities.EOSCORPIUS.get());
        int turn = (ticks - 40) / 60;
        int step = (ticks - 40) % 60;
        if (ticks < 40) {
            return;
        }
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        if (turn == 6) {
            alive(mc);
            return;
        }
        if (turn > 9) {
            System.out.println("FOTO listo");
            Runtime.getRuntime().halt(0);
        }
        if (turn > 6) {
            if (step == 42) {
                shoot(mc, "z_vivos" + turn);
            }
            return;
        }
        if (step == 0) {
            onServer(mc, player -> {
                ServerLevel level = player.serverLevel();
                level.setDayTime(5000);
                level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
                ZOO.forEach(net.minecraft.world.entity.Entity::discard);
                ZOO.clear();
                boolean wet = turn < 2;
                for (BlockPos pos : BlockPos.betweenClosed(-6, -60, -4, 6, -56, 4)) {
                    boolean wall = pos.getZ() == 4 || pos.getZ() == -4 || Math.abs(pos.getX()) == 6;
                    level.setBlockAndUpdate(pos, wet ? (wall ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
                if (turn >= 4) {
                    for (int y = -60; y < -52; y++) {
                        level.setBlockAndUpdate(new BlockPos(0, y, 0), ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
                    }
                }
                List<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> cast = turn < 2 ? types.subList(turn * 3, turn * 3 + 3) : turn < 4 ? types.subList(turn + 4, turn + 5)
                        : turn == 4 ? List.of(ModEntities.EOSCORPIUS.get(), ModEntities.MEGANEURA.get()) : List.of(ModEntities.ARTHROPLEURA.get(), ModEntities.EOSCORPIUS.get());
                // El zombi mide lo mismo que un jugador: sirve de regla.
                boolean lineup = turn == 2 || turn == 3;
                if (lineup) {
                    cast = turn == 2 ? List.of(ModEntities.OPHIACODON.get(), net.minecraft.world.entity.EntityType.ZOMBIE, ModEntities.OPHIACODON.get()) : List.of(ModEntities.DESMATODON.get(), net.minecraft.world.entity.EntityType.ZOMBIE, ModEntities.LIMNOSCELIS.get());
                }
                double gap = turn == 1 ? 1.7 : 1.2;
                for (int i = 0; i < cast.size(); i++) {
                    net.minecraft.world.entity.Mob one = cast.get(i).create(level);
                    boolean trunk = turn == 4;
                    double x = trunk ? 0.5 + (i == 0 ? 0.0 : 0.85) : turn == 5 ? i * 3.2 - 1.2 : lineup ? (i - 1) * 2.6 : (i - 1) * gap;
                    one.moveTo(x, trunk ? -58.5 : wet ? (i == 1 ? -59.6 : -58.4) : -60.0, trunk ? (i == 0 ? 1.3 : 0.5) : wet ? 1.8 : 0.0, trunk ? (i == 0 ? 180.0F : 90.0F) : lineup ? (i == 1 ? 0.0F : 75.0F) : turn == 5 ? 20.0F : 55.0F, 0.0F);
                    one.yBodyRot = one.getYRot();
                    // La cabeza de costado: si algo se acumula cuadro a cuadro, se nota.
                    one.yHeadRot = one.getYRot() + (turn == 1 ? -35.0F : 0.0F);
                    one.goalSelector.removeAllGoals(goal -> true);
                    one.targetSelector.removeAllGoals(goal -> true);
                    one.setNoGravity(true);
                    one.setPersistenceRequired();
                    if (one instanceof io.github.yol17.finalera.entity.WildAnimal wild) {
                        wild.setClinging(trunk);
                        if (turn == 2 && i == 2) {
                            wild.makeHuge();
                        }
                        if (trunk && wild instanceof io.github.yol17.finalera.entity.Eoscorpius scorpion) {
                            scorpion.hang();
                        }
                        wild.setLow(turn == 5 && i == 1);
                    }
                    level.addFreshEntity(one);
                    ZOO.add(one);
                }
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                // Cada grupo a su distancia: el Patagotitan mide 24 metros.
                double[] eye = turn == 0 ? new double[] {-0.9, -58.6, 3.2, 38.0} : turn == 1 ? new double[] {0.0, -60.0, 5.0, 10.0}
                        : lineup ? new double[] {0.0, -60.3, 5.6, 6.0} : new double[] {2.0, -59.6, 3.6, 18.0};
                player.connection.teleport(eye[0], eye[1], eye[2], turn >= 4 ? 150.0F : 180.0F, (float) eye[3]);
            });
        }
        if (turn == 5 && step == 24) {
            onServer(mc, player -> ((io.github.yol17.finalera.entity.WildAnimal) ZOO.getFirst()).triggerAnim("action", "warn"));
        }
        if (step == 42) {
            shoot(mc, "a_fauna" + turn);
        }
    }

    /** Un corral con los bichos sueltos, moviéndose solos. */
    private static void alive(Minecraft mc) throws Exception {
        if ((ticks - 40) % 60 != 0) {
            return;
        }
        onServer(mc, player -> {
            ServerLevel level = player.serverLevel();
            ZOO.forEach(net.minecraft.world.entity.Entity::discard);
            ZOO.clear();
            for (BlockPos pos : BlockPos.betweenClosed(-6, -60, -10, 6, -52, 2)) {
                boolean wall = pos.getZ() == 2 || pos.getZ() == -10 || Math.abs(pos.getX()) == 6;
                boolean trunk = Math.abs(pos.getX()) == 3 && pos.getZ() == -5;
                level.setBlockAndUpdate(pos, (trunk ? ModBlocks.LEPIDODENDRON_LOG.get() : wall && pos.getY() < -58 ? net.minecraft.world.level.block.Blocks.GLASS
                        : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
            }
            List<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> cast = List.of(ModEntities.GASPARINISAURA.get(), ModEntities.GASPARINISAURA.get(), ModEntities.BUITRERAPTOR.get(), ModEntities.PATAGOPELTA.get(), ModEntities.VINCELESTES.get(), ModEntities.PATAGONIAEMYS.get(), ModEntities.YAMINUECHELYS.get(), ModEntities.MEGANEURA.get());
            for (int i = 0; i < cast.size(); i++) {
                net.minecraft.world.entity.Mob one = cast.get(i).create(level);
                one.moveTo(i % 5 * 2 - 4, i < 2 ? -57.0 : -60.0, -3.5 - i / 5 * 3, i * 70.0F, 0.0F);
                one.setPersistenceRequired();
                level.addFreshEntity(one);
                ZOO.add(one);
            }
            player.connection.teleport(0.0, -58.4, 1.0, 180.0F, 24.0F);
        });
    }

    private static volatile Vec3 caveSpot;
    private static volatile Vec3 caveWay;
    private static int caveStart;
    private static int caveBad;

    private static void check(String what, boolean good, Object found) {
        caveBad += good ? 0 : 1;
        System.out.println("FOTO luz " + (good ? "bien: " : "MAL: ") + what + " (" + found + ")");
    }

    private static int blockLight(Minecraft mc, Vec3 eye) {
        return mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(eye));
    }

    /** Bloques de luz que haya cerca de la cueva, en ese mundo. */
    private static int leftovers(net.minecraft.world.level.Level level) {
        int found = 0;
        BlockPos center = BlockPos.containing(caveSpot);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-14, -8, -14), center.offset(14, 8, 14))) {
            found += level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.LIGHT) ? 1 : 0;
        }
        return found;
    }

    private static void hands(ServerPlayer player, net.minecraft.world.item.ItemStack main, net.minecraft.world.item.ItemStack off) {
        player.setItemInHand(InteractionHand.MAIN_HAND, main);
        player.setItemInHand(InteractionHand.OFF_HAND, off);
    }

    private static void standIn(ServerPlayer player, Vec3 eye) {
        float yaw = (float) Math.toDegrees(Math.atan2(-caveWay.x, caveWay.z));
        player.teleportTo(player.server.getLevel(Era.PANTANO.dimension), eye.x, eye.y - 1.62, eye.z, yaw, 6.0F);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    /** Las cuatro caras de una antorcha del Carbonífero: recién puesta, pareja, por apagarse y quemada. */
    private static void torches(ServerLevel level, boolean there) {
        BlockState[] stages = new BlockState[4];
        for (int i = 0; i < 3; i++) {
            stages[i] = ModBlocks.BURNING_TORCH.get().defaultBlockState().setValue(io.github.yol17.finalera.block.BurningTorchBlock.AGE, new int[] {0, 4, 8}[i]);
        }
        stages[3] = ModBlocks.BURNT_TORCH.get().defaultBlockState();
        Vec3 side = new Vec3(-caveWay.z, 0.0, caveWay.x);
        for (int i = 0; i < 4; i++) {
            BlockPos pos = BlockPos.containing(caveSpot.add(caveWay.scale(3.0)).add(side.scale(i - 1.5))).below();
            level.setBlock(pos.below(), (there ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
            level.setBlock(pos, there ? stages[i] : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Una cueva de verdad, a oscuras: primero sin nada y después con cada luz. De paso revisa que la luz siga al jugador y no quede ninguna suelta. */
    private static void cave(Minecraft mc) throws Exception {
        mc.options.hideGui = false;
        net.minecraft.world.item.ItemStack none = net.minecraft.world.item.ItemStack.EMPTY;
        net.minecraft.world.item.ItemStack lantern = ModItems.AMBER_LANTERN.toStack();
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.PANTANO.dimension);
                past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                player.getInventory().clearContent();
                findCave(past);
                standIn(player, caveSpot);
            });
        }
        if (mc.screen != null && ticks > 60 && caveStart / 100 < 17) {
            mc.setScreen(null);
        }
        if (caveSpot == null || mc.level.dimension() != Era.PANTANO.dimension && caveStart == 0) {
            return;
        }
        if (++caveStart < 500 || caveStart % 100 != 0) {
            return;
        }
        Vec3 ahead = caveSpot.add(caveWay.scale(4.0));
        switch (caveStart / 100 - 5) {
            case 0 -> {
                check("la cueva está a oscuras", blockLight(mc, caveSpot) == 0, blockLight(mc, caveSpot));
                shoot(mc, "cueva_1_sin_farol");
                onServer(mc, player -> hands(player, lantern, none));
            }
            case 1 -> {
                check("el farol alumbra", blockLight(mc, caveSpot) >= 13, blockLight(mc, caveSpot));
                shoot(mc, "cueva_2_farol");
                onServer(mc, player -> standIn(player, ahead));
            }
            case 2 -> {
                check("la luz siguió al jugador", blockLight(mc, ahead) >= 13 && blockLight(mc, caveSpot) <= 12, blockLight(mc, ahead) + " y atrás " + blockLight(mc, caveSpot));
                check("hay una sola", leftovers(mc.level) == 1, leftovers(mc.level));
                onServer(mc, player -> hands(player, none, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH)));
            }
            case 3 -> {
                check("la antorcha alumbra menos", blockLight(mc, ahead) >= 9 && blockLight(mc, ahead) <= 12, blockLight(mc, ahead));
                onServer(mc, player -> {
                    hands(player, none, none);
                    standIn(player, caveSpot);
                });
            }
            case 4 -> {
                check("al guardar no queda luz", blockLight(mc, ahead) == 0 && blockLight(mc, caveSpot) == 0 && leftovers(mc.level) == 0, leftovers(mc.level));
                onServer(mc, player -> torches(player.serverLevel(), true));
            }
            case 5 -> {
                shoot(mc, "cueva_3_antorchas");
                onServer(mc, player -> torches(player.serverLevel(), false));
                net.minecraft.client.player.RemotePlayer other = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "otro"));
                other.setPos(ahead.x, ahead.y - 1.62, ahead.z);
                other.setOldPosAndRot();
                other.setNoGravity(true);
                other.setItemInHand(InteractionHand.OFF_HAND, lantern);
                mc.level.addEntity(other);
            }
            case 6 -> {
                check("se ve la luz de otro jugador", blockLight(mc, ahead) >= 12, blockLight(mc, ahead));
                shoot(mc, "cueva_4_otro_jugador");
                for (var one : List.copyOf(mc.level.players())) {
                    if (one != mc.player) {
                        mc.level.removeEntity(one.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                    }
                }
                onServer(mc, player -> {
                    hands(player, none, lantern);
                    BlockPos center = BlockPos.containing(caveSpot);
                    for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -3, -5), center.offset(5, 2, 5))) {
                        if (player.level().isEmptyBlock(pos)) {
                            player.level().setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
                        }
                    }
                });
            }
            case 7 -> {
                Vec3 eye = mc.player.getEyePosition();
                check("alumbra bajo el agua", mc.player.isUnderWater() && blockLight(mc, eye) >= 13, mc.player.isUnderWater() + " " + blockLight(mc, eye));
                shoot(mc, "cueva_5_bajo_el_agua");
                io.github.yol17.finalera.client.ClientConfig.MOVING_LIGHT.set(io.github.yol17.finalera.client.ClientConfig.MovingLight.OFF);
            }
            case 8 -> {
                check("la opción la apaga", leftovers(mc.level) == 0 && blockLight(mc, mc.player.getEyePosition()) == 0, leftovers(mc.level));
                io.github.yol17.finalera.client.ClientConfig.MOVING_LIGHT.set(io.github.yol17.finalera.client.ClientConfig.MovingLight.AUTO);
                onServer(mc, player -> player.teleportTo(player.server.overworld(), 0.5, -60.0, 0.5, 0.0F, 0.0F));
            }
            case 9 -> {
                check("en otra época sigue prendido", mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && blockLight(mc, mc.player.getEyePosition()) >= 13, blockLight(mc, mc.player.getEyePosition()));
                onServer(mc, player -> {
                    hands(player, none, none);
                    standIn(player, caveSpot);
                });
            }
            case 10 -> {
                check("al volver no quedó ninguna", leftovers(mc.level) == 0, leftovers(mc.level));
                onServer(mc, player -> check("el mundo guardado nunca tuvo una", leftovers(player.serverLevel()) == 0, leftovers(player.serverLevel())));
                onServer(mc, player -> hands(player, lantern, none));
            }
            case 11 -> {
                check("vuelve a prender", leftovers(mc.level) == 1, leftovers(mc.level));
                onServer(mc, ServerPlayer::kill);
            }
            case 12 -> {
                check("al morir se apaga", leftovers(mc.level) == 0, leftovers(mc.level));
                System.out.println("FOTO luz: " + (caveBad == 0 ? "TODO BIEN" : caveBad + " cosas MAL"));
                mc.player.respawn();
            }
            case 13 -> {
                NotebookScreen book = new NotebookScreen();
                onServer(mc, player -> player.setData(ModAttachments.FIELD_NOTES, FieldNotes.EMPTY.with(Page.of(Era.PANTANO).getFirst())));
                book.openChapter(8);
                mc.setScreen(book);
            }
            case 14 -> {
                shoot(mc, "luz_6_cuaderno");
                var options = new net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen(null, net.neoforged.fml.config.ModConfig.Type.CLIENT,
                        net.neoforged.fml.config.ModConfigs.getFileMap().get("finalera-client.toml"), net.minecraft.network.chat.Component.translatable("finalera.configuration.title"));
                mc.setScreen(options);
            }
            case 15 -> {
                shoot(mc, "luz_7_opciones");
                System.out.println("FOTO listo");
                Runtime.getRuntime().halt(0);
            }
            default -> {
            }
        }
    }

    /** El hueco más amplio que haya cerca, sin luz ni agua, y hacia dónde se abre. */
    private static void findCave(ServerLevel past) {
        int most = 0;
        Vec3 spot = null;
        Direction way = Direction.SOUTH;
        BlockPos start = io.github.yol17.finalera.rift.RiftTravel.home(past, new BlockPos(0, 80, 0), Era.PANTANO);
        for (int i = 0; i < 196 && most < 420; i++) {
            int cx = (start.getX() >> 4) + i % 14 - 7;
            int cz = (start.getZ() >> 4) + i / 14 - 7;
            past.getChunk(cx, cz);
            for (int x = 3; x < 16; x += 5) {
                for (int z = 3; z < 16; z += 5) {
                    for (int y = 14; y < 48; y += 3) {
                        BlockPos pos = new BlockPos((cx << 4) + x, y, (cz << 4) + z);
                        if (!past.isEmptyBlock(pos)) {
                            continue;
                        }
                        for (Direction side : Direction.Plane.HORIZONTAL) {
                            boolean open = true;
                            for (int step = 1; step <= 8 && open; step++) {
                                open = past.isEmptyBlock(pos.relative(side, step)) && past.isEmptyBlock(pos.relative(side, step).below());
                            }
                            if (!open) {
                                continue;
                            }
                            int air = 0;
                            for (BlockPos near : BlockPos.betweenClosed(pos.relative(side, 5).offset(-6, -4, -6), pos.relative(side, 5).offset(6, 4, 6))) {
                                BlockState state = past.getBlockState(near);
                                air += state.isAir() ? 1 : state.getLightEmission(past, near) > 0 || !state.getFluidState().isEmpty() ? -40 : 0;
                            }
                            // Ni un pasillo ni un salón tan grande que no se vean las paredes.
                            if (air > most && air < 900) {
                                most = air;
                                spot = Vec3.atCenterOf(pos);
                                way = side;
                            }
                        }
                    }
                }
            }
        }
        if (spot == null) {
            BlockPos dug = new BlockPos(start.getX(), 30, start.getZ());
            for (BlockPos pos : BlockPos.betweenClosed(dug.offset(-6, -3, -3), dug.offset(6, 3, 12))) {
                double far = Math.pow((pos.getX() - dug.getX()) / 5.0, 2) + Math.pow((pos.getY() - dug.getY()) / 3.0, 2) + Math.pow((pos.getZ() - dug.getZ() - 4) / 7.0, 2);
                if (far < 1.0) {
                    past.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
            spot = Vec3.atCenterOf(dug);
        }
        System.out.println("FOTO cueva de " + most + " en " + spot);
        caveWay = Vec3.atLowerCornerOf(way.getNormal());
        caveSpot = spot;
    }

    /** Todas las salas, ya crecidas. */
    private static void rooms(Minecraft mc) throws Exception {
        record View(String name, double x, double y, double z, float yaw, float pitch) {
        }
        List<View> views = List.of(new View("s1_pasillo", -9.5, 0.0, 9.5, 135.0F, 2.0F), new View("s2_taller", -2.0, 0.0, 21.5, 0.0F, 2.0F),
                new View("s3_laboratorio", -16.0, 0.0, 16.0, 45.0F, 2.0F), new View("s4_incubadora", -16.0, 0.0, -16.0, 135.0F, 8.0F),
                new View("s6_forja", -1.7, 0.0, 21.0, 0.0F, 25.0F), new View("s7_genes", -17.5, 0.0, 17.5, 45.0F, 20.0F), new View("r8_corazon", 7.0, 0.0, 3.5, 118.0F, 2.0F));
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.SABANA.dimension);
                java.util.UUID id = java.util.UUID.randomUUID();
                BlockPos origin = new BlockPos(0, 80, 0);
                TimeMachineBlockEntity.settle(past, io.github.yol17.finalera.rift.RiftTravel.home(past, origin, Era.SABANA), id, origin);
                Fleet.get(player.server).board(player.getUUID(), id);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                Interior.enter(player, id);
                BlockPos center = Interior.center(Fleet.get(player.server).slot(id));
                ServerLevel inside = Interior.level(player.server);
                for (Room room : Room.values()) {
                    if (!room.isOpen()) {
                        continue;
                    }
                    RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
                    for (int stage = 0; stage < room.open(); stage++) {
                        console.grow();
                        while (console.isGrowing()) {
                            RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
                        }
                    }
                }
                Carnotaurus guest = ModEntities.CARNOTAURUS.get().create(inside);
                guest.moveTo(center.getX() - 48.0, center.getY(), center.getZ() + 6.0, -60.0F, 0.0F);
                guest.setPersistenceRequired();
                inside.addFreshEntity(guest);
                });
        }
        if (ticks > 60 && mc.screen != null && ticks % 60 != 59 && !(mc.screen instanceof io.github.yol17.finalera.client.screen.StationScreen)) {
            mc.setScreen(null);
        }
        // Armar todo de golpe lleva su tiempo, y dibujarlo sin placa de video, más.
        if (mc.level.dimension() != Interior.LEVEL || ++inside < 1200) {
            return;
        }
        int turn = (inside - 1200) / 260;
        int step = Math.max(0, (inside - 1200) % 260 - 160);
        if (turn == views.size()) {
            System.out.println("FOTO listo");
            Runtime.getRuntime().halt(0);
        }
        View view = views.get(turn);
        if ((inside - 1200) % 260 == 0) {
            onServer(mc, player -> stand(player, view.x, view.y, view.z, view.yaw, view.pitch));
        }
        if (step == 80 && mc.screen == null && (view.name.equals("s6_forja") || view.name.equals("s7_genes"))) {
            mc.options.hideGui = false;
            Room room = view.name.equals("s6_forja") ? Room.WORKSHOP : Room.LABORATORY;
            BlockPos center = Interior.centerOf(mc.player.blockPosition());
            double far = room == Room.WORKSHOP ? 24.0 : 27.0;
            ClientScreens.openStation(center.offset((int) Math.round(room.dx * far), 0, (int) Math.round(room.dz * far)), room);
        }
        if (step == 98) {
            shoot(mc, view.name);
            mc.setScreen(null);
        }
    }

    private static int tunnel;

    static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
        mc.getSingleplayerServer().execute(() -> action.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
    }

    private static void landscape(Minecraft mc) throws Exception {
        if (ticks == 40) {
            mc.getSingleplayerServer().execute(() -> visit(mc.getSingleplayerServer()));
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (SCENE.startsWith("final") && ticks >= WAIT) {
            endings(mc);
            return;
        }
        if (SCENE.startsWith("cordillera") && ticks >= WAIT) {
            FotosCordillera.tick(mc, SCENE, ticks - WAIT);
            return;
        }
        if (SCENE.equals("incendio") && ticks >= WAIT) {
            blaze(mc);
            return;
        }
        if (ticks == WAIT) {
            shoot(mc, SCENE + "_a");
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                if (SCENE.equals("crinoid_sea") || SCENE.equals("panthalassa")) {
                    dive(player);
                } else if (SCENE.equals("calamites_marsh") || SCENE.equals("last_refuge")) {
                    wade(player);
                } else {
                    look(player, 135.0F);
                }
            });
        }
        if (ticks == WAIT + 300) {
            shoot(mc, SCENE + "_b");
        }
        if (ticks == WAIT + 310) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    /** Un incendio de verdad en el Bosque muerto: antes, avanzando y lo que deja. */
    private static void blaze(Minecraft mc) throws Exception {
        int step = ticks - WAIT;
        if (step == 0) {
            shoot(mc, "incendio_1_antes");
            onServer(mc, player -> {
                ServerLevel level = player.serverLevel();
                player.getInventory().clearContent();
                for (int i = 0; i < 12; i++) {
                    BlockPos ground = io.github.yol17.finalera.ship.Landing.ground(level, player.getBlockX() + i % 4 * 3 - 5, player.getBlockZ() + 9 + i / 4 * 3);
                    for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-1, -1, -1), ground.offset(1, 3, 1))) {
                        if (level.isEmptyBlock(pos) && io.github.yol17.finalera.fire.Fuel.of(level, pos.below(), Direction.UP) != null) {
                            level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState());
                            break;
                        }
                    }
                }
            });
        }
        if (step > 0 && step % 100 == 0) {
            onServer(mc, player -> {
                int flames = 0;
                for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-40, -12, -40), player.blockPosition().offset(40, 30, 40))) {
                    flames += player.level().getBlockState(pos).is(ModBlocks.WILDFIRE.get()) ? 1 : 0;
                }
                String used = io.github.yol17.finalera.fire.Wildfires.get(player.serverLevel()).all().stream().map(fire -> fire.used() + "/" + fire.limit).toList().toString();
                System.out.println("FOTO incendio a los " + step + ": " + flames + " llamas, usó " + used + ", " + player.server.getAverageTickTimeNanos() / 100000 / 10.0 + " ms por tick");
            });
        }
        if (step == 200 || step == 450) {
            shoot(mc, step == 200 ? "incendio_2_empieza" : "incendio_3_avanza");
        }
        if (step == 1500) {
            shoot(mc, "incendio_4_queda");
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    /** Cada final, congelado en un momento. */
    private static void endings(Minecraft mc) throws Exception {
        record Shot(Era era, float moment) {
        }
        List<Shot> shots = switch (SCENE) {
            case "final1" -> List.of(new Shot(Era.CENIZA, 0.75F), new Shot(Era.COSTA, 0.68F), new Shot(Era.COSTA, 0.78F), new Shot(Era.COSTA, 0.92F), new Shot(Era.DESIERTO, 0.8F));
            case "final2" -> List.of(new Shot(Era.PANTANO, 0.9F), new Shot(Era.QUEMADO, 0.9F), new Shot(Era.CENIZA, 0.7F), new Shot(Era.SALINA, 0.9F), new Shot(Era.POLAR, 0.8F));
            default -> List.of(new Shot(Era.SABANA, 0.9F), new Shot(Era.LLANURA, 0.9F), new Shot(Era.BOSQUE, 0.75F), new Shot(Era.DESIERTO, 0.8F));
        };
        int turn = (ticks - WAIT) / 80;
        if (turn == shots.size()) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        mc.options.hideGui = false;
        Shot shot = shots.get(turn);
        int step = (ticks - WAIT) % 80;
        // Llega rápido al momento y se queda ahí.
        EndingScene.feed(shot.era, Math.min(shot.moment, step / 30.0F * shot.moment), null);
        if (step == 78) {
            shoot(mc, "final_" + shot.era.millions + "_" + Math.round(shot.moment * 100.0F));
        }
    }

    /** Bajo el agua, frente a los lirios y con el Edestus de fondo. */
    private static void dive(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos best = null;
        int most = 0;
        for (int i = 0; i < 400; i++) {
            int x = player.getBlockX() + level.random.nextInt(121) - 60;
            int z = player.getBlockZ() + level.random.nextInt(121) - 60;
            BlockPos floor = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z), z);
            int count = 0;
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-5, -4, -5), floor.offset(5, 6, 5))) {
                count += level.getBlockState(pos).is(ModBlocks.CRINOID.get()) || level.getBlockState(pos).getBlock() instanceof io.github.yol17.finalera.block.SeabedBlock ? 1 : 0;
            }
            if (count > most) {
                most = count;
                best = floor;
            }
        }
        System.out.println("FOTO lirios " + most + " en " + best);
        if (best == null) {
            return;
        }
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 9999));
        player.teleportTo(level, best.getX() + 0.5, best.getY() + 5.0, best.getZ() - 8.5, 0.0F, 22.0F);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, io.github.yol17.finalera.registry.ModItems.DIVER_HELMET.toStack());
        record Extra(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type, double x, double y, double z, float yaw) {
        }
        for (Extra extra : List.of(new Extra(ModEntities.STETHACANTHUS.get(), 2.0, 5.5, 3.0, 75.0F), new Extra(ModEntities.GONIATITE.get(), -1.5, 4.2, -4.0, 100.0F),
                new Extra(ModEntities.GONIATITE.get(), 1.0, 3.4, -3.0, 60.0F), new Extra(ModEntities.GONIATITE.get(), 0.0, 5.2, -2.0, 80.0F),
                new Extra(ModEntities.ORTHOCONE.get(), -3.0, 3.5, 0.0, 110.0F), new Extra(ModEntities.TRILOBITE.get(), 1.0, 3.0, -4.5, 200.0F), new Extra(ModEntities.TRILOBITE.get(), -1.0, 3.0, -5.0, 150.0F))) {
            net.minecraft.world.entity.Mob one = extra.type.create(level);
            one.moveTo(best.getX() + extra.x, best.getY() + extra.y, best.getZ() + extra.z, extra.yaw, 0.0F);
            one.yBodyRot = one.yHeadRot = extra.yaw;
            one.setNoAi(one instanceof io.github.yol17.finalera.entity.WaterFauna);
            level.addFreshEntity(one);
        }
    }

    /** A la altura de los ojos, parado en el agua del bioma. */
    private static void wade(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, SCENE));
        for (int i = 0; i < 3000; i++) {
            int x = player.getBlockX() + level.random.nextInt(81) - 40;
            int z = player.getBlockZ() + level.random.nextInt(81) - 40;
            BlockPos water = new BlockPos(x, level.getSeaLevel() - 1, z);
            if (level.getBiome(water).is(key) && !level.getFluidState(water).isEmpty() && level.isEmptyBlock(water.above()) && level.isEmptyBlock(water.above(2))
                    && level.isEmptyBlock(water.offset(0, 2, 3)) && level.isEmptyBlock(water.offset(0, 2, 5))) {
                player.teleportTo(level, x + 0.5, water.getY() + 0.6, z + 0.5, 0.0F, -6.0F);
                return;
            }
        }
    }

    /** Vuela al bioma pedido, un poco adentro del borde. */
    private static void visit(MinecraftServer server) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, SCENE.startsWith("final") ? "kawas_coast" : SCENE.equals("incendio") ? "burnt_upland" : SCENE.startsWith("cordillera") ? SCENE.endsWith("305") ? "pangea_range_305" : "pangea_range" : SCENE));
        ServerLevel past = server.getLevel((SCENE.equals("capas") ? Era.QUEMADO : Era.with(key)).dimension);
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        past.setDayTime(3500);
        if (!SCENE.equals("coal_swamp")) {
            // Un rato sin lluvia, que si no tapa el paisaje.
            server.getWorldData().overworldData().setGameTime(13000L);
        }
        if (SCENE.equals("capas")) {
            cliff(server.getLevel(Era.QUEMADO.dimension), player);
            return;
        }
        for (int ring = 0; ring < 80; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring && inside(past, key, dx * 48, dz * 48)) {
                        player.getAbilities().flying = true;
                        player.onUpdateAbilities();
                        player.teleportTo(past, dx * 48 + 0.5, 120.0, dz * 48 + 0.5, 0.0F, 20.0F);
                        look(player, 0.0F);
                        System.out.println("FOTO en " + player.blockPosition());
                        return;
                    }
                }
            }
        }
        System.out.println("FOTO no encontró " + SCENE);
    }

    /** Un barranco de la cuenca, donde se ven las capas. */
    private static void cliff(ServerLevel past, ServerPlayer player) {
        var generator = past.getChunkSource().getGenerator();
        var noise = past.getChunkSource().randomState();
        int best = 0;
        BlockPos spot = BlockPos.ZERO;
        for (int x = -900; x < 900; x += 20) {
            for (int z = -700; z < 300; z += 20) {
                if (!past.getNoiseBiome(x >> 2, 20, z >> 2).is(io.github.yol17.finalera.world.ModBiomes.BURNT_UPLAND)) {
                    continue;
                }
                int up = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, noise);
                int down = generator.getBaseHeight(x + 12, z, Heightmap.Types.OCEAN_FLOOR_WG, past, noise);
                if (down > 60 && up - down > best) {
                    best = up - down;
                    spot = new BlockPos(x, down, z);
                }
            }
        }
        System.out.println("FOTO barranco de " + best + " en " + spot);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(past, spot.getX() + 34.5, spot.getY() + best * 0.6 + 4.0, spot.getZ() + 0.5, 90.0F, 8.0F);
    }

    private static boolean inside(ServerLevel past, ResourceKey<Biome> key, int x, int z) {
        for (int[] step : new int[][] {{0, 0}, {48, 0}, {-48, 0}, {0, 48}, {0, -48}}) {
            // El refugio es una franja angosta a lo largo del río.
            int scale = key == io.github.yol17.finalera.world.ModBiomes.LAST_REFUGE ? 4 : 1;
            if (!past.getNoiseBiome(x + step[0] / scale >> 2, 20, z + step[1] / scale >> 2).is(key)) {
                return false;
            }
        }
        if (key == io.github.yol17.finalera.world.ModBiomes.PANTHALASSA || key == io.github.yol17.finalera.world.ModBiomes.CRINOID_SEA) {
            return true;
        }
        return past.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState()) > (key == io.github.yol17.finalera.world.ModBiomes.PANGEA_RANGE || key == io.github.yol17.finalera.world.ModBiomes.PANGEA_RANGE_305 ? 150 : 63);
    }

    /** Se para arriba de lo más alto que haya cerca, para que no tape nada. */
    private static void look(ServerPlayer player, float yaw) {
        int top = 0;
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dz = -8; dz <= 8; dz += 2) {
                player.serverLevel().getChunk(player.blockPosition().offset(dx, 0, dz));
                top = Math.max(top, player.serverLevel().getHeight(Heightmap.Types.WORLD_SURFACE, player.getBlockX() + dx, player.getBlockZ() + dz));
            }
        }
        if (SCENE.equals("capas")) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, 8.0F);
            return;
        }
        // El pantano se entiende desde adentro, no desde las copas.
        if (SCENE.equals("pangea_range")) {
            top += 22;
        }
        boolean low = SCENE.equals("coal_swamp") || SCENE.equals("incendio") || SCENE.equals("burnt_upland") || SCENE.equals("polar_forest");
        double y = low ? io.github.yol17.finalera.ship.Landing.ground(player.serverLevel(), player.getBlockX(), player.getBlockZ()).getY() + 3.0 : top + 5.0;
        player.connection.teleport(player.getX(), y, player.getZ(), yaw, low ? 2.0F : SCENE.startsWith("final") ? -8.0F : 17.0F);
    }

    private static void setUp(Minecraft mc) {
        ServerLevel level = mc.getSingleplayerServer().overworld();
        level.setDayTime(5000);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        for (int i = 0; i <= POSES.length; i++) {
            Carnotaurus dino = ModEntities.CARNOTAURUS.get().create(level);
            boolean walker = i == POSES.length;
            // Dos filas, todos de costado.
            dino.moveTo(walker ? -14.0 : (i % 3) * 9.0 - 9.0, y, walker ? 12.0 : i < 3 ? 0.0 : 6.0, -90.0F, 0.0F);
            dino.yBodyRot = dino.yHeadRot = -90.0F;
            dino.goalSelector.removeAllGoals(goal -> true);
            dino.targetSelector.removeAllGoals(goal -> true);
            level.addFreshEntity(dino);
            if (!walker) {
                dino.setAction(POSES[i]);
            }
            CAST.add(dino);
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.connection.teleport(0.0, y + 3.5, 18.0, 180.0F, 14.0F);
    }

    /** Una pared con cada mineral, y formaciones en su roca. Afuera y de día, para que se vea el dibujo. */
    private static void gallery(Minecraft mc) throws Exception {
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel level = mc.getSingleplayerServer().overworld();
                level.setDayTime(3500);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                for (BlockPos pos : BlockPos.betweenClosed(-8, y, 0, 8, y + 7, 1)) {
                    level.setBlockAndUpdate(pos, (pos.getY() < y + 4 ? ModBlocks.BLACK_SHALE.get() : ModBlocks.FUSULINID_LIMESTONE.get()).defaultBlockState());
                }
                for (BlockPos pos : BlockPos.betweenClosed(-8, y + 7, 2, 8, y + 7, 3)) {
                    level.setBlockAndUpdate(pos, ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState());
                }
                List<net.minecraft.world.level.block.Block> solid = List.of(ModBlocks.SIDERITE_NODULE.get(), ModBlocks.PYRITE_ORE.get(), ModBlocks.ANTHRACITE_ORE.get(), ModBlocks.IRIDESCENT_ANTHRACITE.get(), ModBlocks.CLINKER.get());
                for (int i = 0; i < solid.size() * 4; i++) {
                    level.setBlockAndUpdate(new BlockPos(-7 + i / 4 * 3 + i % 2, y + 1 + i % 4 / 2, 1), solid.get(i / 4).defaultBlockState());
                }
                var facing = io.github.yol17.finalera.block.FormationBlock.FACING;
                List<net.minecraft.world.level.block.Block> stuck = List.of(ModBlocks.PYRITE_SUN.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get(), ModBlocks.VEIN_QUARTZ.get(), ModBlocks.GYPSUM_FLOWER.get());
                for (int i = 0; i < stuck.size(); i++) {
                    level.setBlockAndUpdate(new BlockPos(-7 + i * 3, y + 4, 2), stuck.get(i).defaultBlockState().setValue(facing, net.minecraft.core.Direction.SOUTH));
                    level.setBlockAndUpdate(new BlockPos(-6 + i * 3, y, 3), stuck.get(i).defaultBlockState());
                }
                for (int tone = 0; tone < 4; tone++) {
                    level.setBlockAndUpdate(new BlockPos(-7 + tone * 2, y, 5), ModBlocks.VIVIANITE.get().defaultBlockState().setValue(io.github.yol17.finalera.block.VivianiteBlock.TONE, tone));
                }
                level.setBlockAndUpdate(new BlockPos(2, y, 5), ModBlocks.CAVE_PEARLS.get().defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(3, y, 5), ModBlocks.CAVE_PEARLS.get().defaultBlockState());
                for (int i = 0; i < 3; i++) {
                    for (int x : new int[] {-7, -5, -4}) {
                        if (i < 1 - x % 3) {
                            level.setBlockAndUpdate(new BlockPos(x, y + 6 - i, 3), ModBlocks.STALACTITE.get().defaultBlockState().setValue(io.github.yol17.finalera.block.SpikeBlock.HANGING, true)
                                    .setValue(io.github.yol17.finalera.block.SpikeBlock.SIZE, Math.max(0, -(x % 3) - i)));
                        }
                    }
                    for (int x = 4; x < 8 && i < 2; x++) {
                        level.setBlockAndUpdate(new BlockPos(x, y + 6 - i, 3), ModBlocks.STONE_CURTAIN.get().defaultBlockState().setValue(io.github.yol17.finalera.block.CurtainBlock.HEM, i == 1));
                    }
                }
                for (int h = 0; h < 7; h++) {
                    level.setBlockAndUpdate(new BlockPos(8, y + h, 3), ModBlocks.CAVE_COLUMN.get().defaultBlockState().setValue(io.github.yol17.finalera.block.ColumnBlock.TOP, h == 6)
                            .setValue(io.github.yol17.finalera.block.ColumnBlock.BOTTOM, h == 0));
                }
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.connection.teleport(0.5, y + 2.4, 14.5, 180.0F, 4.0F);
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (ticks == 260) {
            shoot(mc, "minerales_a");
            onServer(mc, player -> player.connection.teleport(-1.0, player.getY() - 1.2, 9.0, 180.0F, 14.0F));
        }
        if (ticks == 320) {
            shoot(mc, "minerales_b");
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    private record Frame(Vec3 eye, Vec3 target, String name) {
    }

    /** Cuevas sorteadas: el lugar y la altura salen de un número fijo, sin mirar si quedaron lindas. Solo el farol de la mano. */
    private static void anywhere(Minecraft mc) throws Exception {
        var biomes = java.util.Map.of("azar_pantano", io.github.yol17.finalera.world.ModBiomes.COAL_SWAMP, "azar_cordillera", io.github.yol17.finalera.world.ModBiomes.PANGEA_RANGE, "azar_305", io.github.yol17.finalera.world.ModBiomes.BURNT_UPLAND);
        ResourceKey<Biome> key = biomes.get(SCENE);
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.with(key).dimension);
                past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                BlockPos home = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(1700, 80, 300), 6400, 64, 64).getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.setItemInHand(InteractionHand.OFF_HAND, ModItems.AMBER_LANTERN.toStack());
                int[][] bands = {{45, 68}, {22, 45}, {0, 22}, {-50, 0}};
                for (int[] band : bands) {
                    List<BlockPos> one = CuevasComunesTests.spots(past, home, key, band[0], band[1], 1, 20261227L + band[0]);
                    if (one.isEmpty()) {
                        System.out.println("FOTO sin cueva entre " + band[0] + " y " + band[1]);
                        continue;
                    }
                    Vec3 eye = Vec3.atBottomCenterOf(one.getFirst()).add(0.0, 1.6, 0.0);
                    // Mira para donde hay más lugar, que es lo que uno haría.
                    Vec3 best = CuevasComunesTests.ahead(past, eye).add(0.0, -0.06, 0.0);
                    System.out.println("FOTO azar " + one.getFirst().toShortString());
                    FRAMES.add(new Frame(eye, eye.add(best.scale(5.0)), "y" + one.getFirst().getY()));
                }
                Vec3 first = FRAMES.getFirst().eye;
                player.teleportTo(past, first.x, first.y - 1.6, first.z, 0.0F, 0.0F);
                looked = true;
                arrived = 0;
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (looked && mc.level.dimension() == Era.with(key).dimension) {
            shootFrames(mc);
        }
    }

    private static BlockPos grave;

    /** Los huesos enterrados: el lugar sin tocar, recién destapado y unos segundos después. */
    private static void unearth(Minecraft mc) throws Exception {
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.PANTANO.dimension);
                past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                past.setDayTime(5000);
                player.server.getWorldData().overworldData().setGameTime(13000L);
                var key = io.github.yol17.finalera.world.ModBiomes.COAL_SWAMP;
                BlockPos home = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64).getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                search:
                for (int cx = -10; cx <= 10; cx++) {
                    for (int cz = -10; cz <= 10; cz++) {
                        var chunk = past.getChunk((home.getX() >> 4) + cx, (home.getZ() >> 4) + cz);
                        for (BlockPos pos : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), 58, chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), 100, chunk.getPos().getMaxBlockZ())) {
                            if (past.getBlockState(pos).is(ModBlocks.VIVIANITE.get()) && past.getBlockState(pos.above()).is(ModBlocks.PEAT.get())) {
                                grave = pos.immutable();
                                break search;
                            }
                        }
                    }
                }
                System.out.println("FOTO huesos en " + grave);
                // Desde arriba y de costado, lejos para que la luz no la cambie todavía.
                player.teleportTo(past, grave.getX() + 0.5, grave.getY() + 6.0, grave.getZ() + 5.5, 180.0F, 50.0F);
                player.setItemInHand(InteractionHand.OFF_HAND, ModItems.AMBER_LANTERN.toStack());
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (grave == null || mc.level.dimension() != Era.PANTANO.dimension) {
            return;
        }
        arrived++;
        if (arrived == 700) {
            shoot(mc, "hueso_1_tapado");
            // Se cava un pozo del lado de la cámara, hasta el hueso.
            onServer(mc, player -> {
                for (BlockPos pos : BlockPos.betweenClosed(grave.offset(-1, 0, 0), grave.offset(1, 5, 2))) {
                    if (!player.serverLevel().getBlockState(pos).is(ModBlocks.VIVIANITE.get())) {
                        player.serverLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    }
                }
                player.connection.teleport(grave.getX() + 0.5, grave.getY() + 1.2, grave.getZ() + 2.8, 180.0F, 38.0F);
            });
        }
        if (arrived == 712) {
            shoot(mc, "hueso_2_recien_destapado");
        }
        if (arrived == 840) {
            shoot(mc, "hueso_3_con_luz");
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    private static final List<Frame> FRAMES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Las tres cuevas: la señal desde afuera y lo de adentro, con el farol en la mano y algunos más puestos en las salas. */
    private static void sites(Minecraft mc) throws Exception {
        if (ticks == 40) {
            onServer(mc, player -> {
                tour(player);
                looked = true;
                arrived = 0;
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (looked && mc.level.dimension() == (SCENE.equals("sitio_brasas") || SCENE.startsWith("sitio_arbol") || SCENE.startsWith("sitio_altura_305") ? Era.QUEMADO : Era.PANTANO).dimension) {
            shootFrames(mc);
        }
    }

    /** Desde lo alto, la niebla de la época no deja ver el relieve: en esas fotos se la corre. La del horizonte es como se ve jugando. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST, receiveCanceled = true)
    public static void onFog(net.neoforged.neoforge.client.event.ViewportEvent.RenderFog event) {
        int shot = arrived < 1100 ? 0 : 1 + (arrived - 1100) / 800;
        if (ON && SCENE.startsWith("sitio_altura") && shot < FRAMES.size() && !FRAMES.get(shot).name.equals("horizonte")) {
            event.setNearPlaneDistance(170.0F);
            event.setFarPlaneDistance(265.0F);
            event.setCanceled(true);
        }
    }

    private static void shootFrames(Minecraft mc) throws Exception {
        arrived++;
        // La primera espera más: hay que cargar el lugar.
        boolean wide = SCENE.startsWith("sitio_altura");
        int first = wide ? 1100 : 700;
        int each = wide ? 800 : 240;
        if (wide && arrived % 20 == 0) {
            // Con sol: si va a llover, se adelanta el reloj hasta que pare.
            Era now = SCENE.startsWith("sitio_altura_305") ? Era.QUEMADO : Era.PANTANO;
            onServer(mc, player -> {
                long time = player.serverLevel().getGameTime();
                if (io.github.yol17.finalera.world.EraWeather.rains(now, time) || io.github.yol17.finalera.world.EraWeather.rains(now, time + 200)) {
                    while (io.github.yol17.finalera.world.EraWeather.rains(now, time) || io.github.yol17.finalera.world.EraWeather.rains(now, time + 200)) {
                        time += 100;
                    }
                    player.server.getWorldData().overworldData().setGameTime(time);
                }
            });
        }
        int shot = arrived < first ? 0 : 1 + (arrived - first) / each;
        int since = arrived < first ? arrived : (arrived - first) % each;
        if (shot >= FRAMES.size()) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        Frame frame = FRAMES.get(shot);
        if (since == (shot == 0 ? 1 : 0)) {
            onServer(mc, player -> {
                Vec3 to = frame.target.subtract(frame.eye);
                player.connection.teleport(frame.eye.x, frame.eye.y - player.getEyeHeight(), frame.eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
            });
        }
        int end = shot == 0 ? first - 10 : each - 15;
        if (frame.name.equals("arbol_cae") && since == end - 96) {
            onServer(mc, player -> player.serverLevel().addFreshEntity(falling));
        }
        if (frame.name.startsWith("charca_") && since == end - 40) {
            onServer(mc, player -> BlockPos.betweenClosedStream(BlockPos.containing(frame.target).offset(-20, -4, -20), BlockPos.containing(frame.target).offset(20, 4, 20)).filter(pos -> player.serverLevel().getBlockState(pos).is(ModBlocks.TIDE_POOL.get()))
                    .forEach(pos -> player.serverLevel().setBlock(pos, ModBlocks.TIDE_POOL.get().defaultBlockState().setValue(io.github.yol17.finalera.block.TidePoolBlock.WATER, frame.name.endsWith("llena") ? 8 : 0), 2)));
        }
        if (frame.name.equals("insectos") && since == 20) {
            onServer(mc, player -> player.server.overworld().setDayTime(11300));
        }
        if (frame.name.equals("aviso") && since == 190) {
            onServer(mc, player -> io.github.yol17.finalera.gas.GasPocket.warn(player.serverLevel(), BlockPos.containing(frame.target)));
        }
        if (frame.name.equals("derrumbe") && since == 180) {
            onServer(mc, player -> io.github.yol17.finalera.block.CrackedRockBlock.shake(player.serverLevel(), BlockPos.containing(frame.target)));
        }
        if (since == (shot == 0 ? first - 10 : each - 15)) {
            shoot(mc, SCENE + "_" + (char) ('a' + shot) + "_" + frame.name);
        }
    }

    private static boolean sees(ServerLevel level, Vec3 eye, Vec3 target) {
        var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().distanceTo(target) < 1.8;
    }

    /** El lugar libre desde donde ese punto se ve de más lejos, entre esas distancias. */
    private static void frame(ServerLevel past, BlockPos target, double near, double far, int low, int high, String name) {
        Vec3 to = Vec3.atCenterOf(target);
        Vec3 best = null;
        double most = -1.0;
        for (int i = 0; i < 500; i++) {
            double turn = i * 2.39996;
            double reach = near + (far - near) * ((i * 37 % 100) / 100.0);
            BlockPos spot = BlockPos.containing(to.x + Math.cos(turn) * reach, target.getY() + low + i % (high - low + 1), to.z + Math.sin(turn) * reach);
            past.getChunk(spot);
            if (!past.isEmptyBlock(spot) || !past.isEmptyBlock(spot.below())) {
                continue;
            }
            Vec3 eye = Vec3.atCenterOf(spot);
            if (sees(past, eye, to)) {
                // Mejor si alrededor también hay aire: no queda una pared contra la cara.
                double room = reach;
                for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                    room += past.isEmptyBlock(spot.relative(side)) ? 1.5 : 0.0;
                }
                if (room > most) {
                    most = room;
                    best = eye;
                }
            }
        }
        System.out.println("FOTO " + name + ": " + target.toShortString() + " desde " + best);
        if (best != null) {
            FRAMES.add(new Frame(best, to, name));
        }
    }

    private static BlockPos closest(ServerLevel past, BlockPos center, int reach, net.minecraft.world.level.block.Block block) {
        return BlockPos.betweenClosedStream(center.offset(-reach, -12, -reach), center.offset(reach, 8, reach)).filter(pos -> past.getBlockState(pos).is(block)
                && (past.isEmptyBlock(pos.above()) || past.isEmptyBlock(pos.north()) || past.isEmptyBlock(pos.south()) || past.isEmptyBlock(pos.east()) || past.isEmptyBlock(pos.west()) || past.getBlockState(pos.above()).is(net.minecraft.world.level.block.Blocks.WATER)))
                .map(BlockPos::immutable).min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center))).orElse(center);
    }

    private static void lanterns(ServerLevel past, io.github.yol17.finalera.world.CaveSite site, BlockPos center, int reach, int most) {
        int placed = 0;
        for (int i = 0; i < 26 && placed < most; i++) {
            BlockPos pos = center.offset((int) (Math.cos(i * 2.39996) * reach * (0.5 + i % 5 / 10.0)), 0, (int) (Math.sin(i * 2.39996) * reach * (0.5 + i % 5 / 10.0)));
            while (site.open(pos.getX(), pos.getY() - 1, pos.getZ()) && past.isEmptyBlock(pos.below())) {
                pos = pos.below();
            }
            if (past.isEmptyBlock(pos) && site.open(pos.getX(), pos.getY(), pos.getZ()) && BlockPos.betweenClosedStream(pos.offset(-4, -3, -4), pos.offset(4, 3, 4)).noneMatch(near -> past.getBlockState(near).is(ModBlocks.AMBER_LANTERN.get()))) {
                past.setBlock(pos, ModBlocks.AMBER_LANTERN.get().defaultBlockState(), 2);
                placed++;
            }
        }
    }

    /** Cuatro salones y cuatro lagos distintos, para ver que no salen de un molde. */
    private static void variety(ServerLevel past, ServerPlayer player) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        for (var kind : List.of(io.github.yol17.finalera.world.CaveSite.Kind.COLUMNS, io.github.yol17.finalera.world.CaveSite.Kind.LAKE)) {
            java.util.Set<BlockPos> shown = new java.util.HashSet<>();
            for (int i = 0; i < 12 && shown.size() < 4; i++) {
                var site = io.github.yol17.finalera.world.CaveSites.nearest(past, kind, new BlockPos(i % 4 * 1040 - 1560, 0, i / 4 * 1040 - 900), 1100);
                if (site == null || !shown.add(site.heart)) {
                    continue;
                }
                System.out.println("FOTO " + site);
                for (int x = -80; x <= 80; x += 16) {
                    for (int z = -80; z <= 80; z += 16) {
                        past.getChunk(site.mouth.offset(x, 0, z));
                    }
                }
                lanterns(past, site, site.heart.below(2), 26, 22);
                lanterns(past, site, site.heart.below(6), 42, 14);
                frame(past, site.heart.below(4), 16.0, 34.0, -3, 6, kind.name().toLowerCase(java.util.Locale.ROOT) + shown.size());
                if (FRAMES.size() == 1) {
                    player.teleportTo(past, site.heart.getX(), site.heart.getY() + 60.0, site.heart.getZ(), 0.0F, 30.0F);
                }
            }
        }
    }

    private static io.github.yol17.finalera.entity.FallingTree falling;

    /** Parado en el suelo a esa distancia, donde ese punto se vea con lugar alrededor. */
    private static boolean stand(ServerLevel past, io.github.yol17.finalera.world.relief.Relief relief, Vec3 to, double near, double far, String name) {
        Vec3 best = null;
        double most = -1.0E9;
        for (int i = 0; i < 700; i++) {
            double turn = i * 2.39996;
            double reach = near + (far - near) * ((i * 37 % 100) / 100.0);
            int x = (int) Math.floor(to.x + Math.cos(turn) * reach);
            int z = (int) Math.floor(to.z + Math.sin(turn) * reach);
            past.getChunk(x >> 4, z >> 4);
            var spot = relief.at(x, z);
            Vec3 eye = new Vec3(x + 0.5, Math.max(spot.feet(), spot.water) + 1.75, z + 0.5);
            if (!past.isEmptyBlock(BlockPos.containing(eye)) || !past.isEmptyBlock(BlockPos.containing(eye).above()) || !sees(past, eye, to)) {
                continue;
            }
            Vec3 way = to.subtract(eye).normalize();
            double room = reach * 0.2 - (spot.water > 0 ? 3.0 : 0.0);
            for (int j = -2; j <= 2; j++) {
                Vec3 side = eye.add(way.add(-way.z * j * 0.25, 0.05, way.x * j * 0.25).scale(Math.min(reach * 0.7, 9.0)));
                room += sees(past, eye, side) ? 2.0 : 0.0;
            }
            if (room > most) {
                most = room;
                best = eye;
            }
        }
        System.out.println("FOTO " + name + ": " + BlockPos.containing(to).toShortString() + " desde " + best);
        if (best != null) {
            FRAMES.add(new Frame(best, to, name));
        }
        return best != null;
    }

    private static void ready(ServerLevel past, BlockPos pos, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                past.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            }
        }
    }

    /** Las cosas para ver del Carbonífero, a la altura de los ojos. */
    private static void things(ServerLevel past, io.github.yol17.finalera.world.relief.Relief relief, ServerPlayer player) {
        boolean dry = relief.isDry();
        player.server.overworld().setDayTime(4000);
        // nombre, qué es, cuál, desde qué distancia, y a qué altura mira.
        Object[][] wanted = switch (SCENE.charAt(SCENE.length() - 1)) {
            case 'd' -> dry ? new Object[][] {{"charco", "PUDDLE", -1, 7, 9, 0.0}, {"llano_seco", "", 0, 0, 0, 0.0}, {"cueva_pez", "", 0, 0, 0, 0.0}, {"ceniza", "ASHEN", -1, 20, 27, 3.0}, {"algas_305", "MOUND", -1, 0, 0, 0.0}}
                    : new Object[][] {{"tocones", "STUMPS", -1, 11, 16, 1.0}, {"dracopristis", "STRANDED", 0, 4, 6, 0.3}, {"edestus", "STRANDED", 2, 8, 11, 0.6}, {"edestus_lejos", "STRANDED", 2, 26, 34, 3.0}, {"vidrio", "", 0, 0, 0, 0.0}};
            case 'e' -> dry ? new Object[][] {{"concha", "STRANDED", 1, 3, 5, 0.3}, {"charca_llena", "", 0, 0, 0, 0.0}, {"charca_vacia", "", 0, 0, 0, 0.0}, {"torcidos_305", "", 0, 0, 0, 0.0}}
                    : new Object[][] {{"lagunita", "TARN", -1, 9, 15, 0.0}, {"torcidos", "", 0, 0, 0, 0.0}, {"derrumbe_veta", "SLIDE", 0, 17, 25, 4.0}, {"derrumbe_cueva", "SLIDE", 4, 9, 16, 3.0}, {"arbol_partido", "SPLIT_TREE", -1, 24, 40, 22.0}};
            case 'f' -> new Object[][] {{"troncos", "LOG_PILE", -1, 15, 20, 3.0}, {"pasillo", "LOG_PILE", -1, 0, 0, 0.0}, {"puente", "BRIDGE", -1, 9, 15, 1.0}, {"quemado", "BURN", -1, 13, 17, 1.0}, {"insectos", "", 0, 0, 0, 0.0}};
            default -> new Object[][] {{"arbol_cae", "", 0, 0, 0, 0.0}, {"partido_lejos", "SPLIT_TREE", -1, 75, 110, 20.0}, {"celda_lejos", "", 0, 0, 0, 0.0}, {"celda_cerca", "", 0, 0, 0, 0.0}};
        };
        for (Object[] want : wanted) {
            String name = (String) want[0];
            io.github.yol17.finalera.world.Sights.Sight sight = ((String) want[1]).isEmpty() ? null
                    : io.github.yol17.finalera.world.Sights.nearest(past, io.github.yol17.finalera.world.Sights.Kind.valueOf((String) want[1]), (Integer) want[2], 200, 0, 4500);
            if (sight != null) {
                ready(past, sight.pos(), 3);
                System.out.println("FOTO " + name + " " + sight);
                Vec3 middle = Vec3.atBottomCenterOf(sight.pos());
                if (name.startsWith("algas")) {
                    Vec3 eye = middle.add(15.0, sight.size() + 1.0, 9.0);
                    FRAMES.add(new Frame(eye, middle.add(0.0, sight.size() * 0.5, 0.0), name));
                } else if (name.equals("pasillo")) {
                    boolean turned = sight.turn() > 1.0;
                    int lane = 0;
                    Vec3 eye = middle.add(turned ? lane - 0.5 : -5.5, 1.3, turned ? -5.5 : lane - 0.5);
                    FRAMES.add(new Frame(eye, middle.add(turned ? lane - 0.5 : 6.0, 1.0, turned ? 6.0 : lane - 0.5), name));
                } else if (name.startsWith("derrumbe")) {
                    // Desde abajo, mirando la marca.
                    boolean cave = name.endsWith("cueva");
                    double up = cave ? 11.0 : 8.0;
                    Vec3 mark = middle.add(Math.cos(sight.turn()) * up, 0.0, Math.sin(sight.turn()) * up);
                    Vec3 best = null;
                    int clear = -1;
                    for (int i = 0; i < 400; i++) {
                        double back = (cave ? 2.0 : 0.0) + i % 20 * 0.9;
                        double side = (i / 20 - 10) * 0.9;
                        int x = (int) Math.floor(middle.x - Math.cos(sight.turn()) * back - Math.sin(sight.turn()) * side);
                        int z = (int) Math.floor(middle.z - Math.sin(sight.turn()) * back + Math.cos(sight.turn()) * side);
                        int foot = past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        Vec3 eye = new Vec3(x + 0.5, foot + 1.75, z + 0.5);
                        if (foot > relief.at(x, z).feet() + 4 || !past.isEmptyBlock(BlockPos.containing(eye))) {
                            continue;
                        }
                        int open = (int) Math.min(6.0, back * 0.6);
                        for (int p = 0; p < 25; p++) {
                            double across = (p % 5 - 2) * (cave ? 0.8 : 2.0);
                            int px = (int) Math.floor(mark.x - Math.sin(sight.turn()) * across);
                            int pz = (int) Math.floor(mark.z + Math.cos(sight.turn()) * across);
                            Vec3 point = new Vec3(px + 0.5, cave ? sight.pos().getY() + 1.5 + p / 5 * 0.7 : past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, px, pz) + 0.3 + p / 5 * 0.3, pz + 0.5);
                            open += sees(past, eye, point) ? 1 : 0;
                        }
                        if (open > clear) {
                            clear = open;
                            best = eye;
                        }
                    }
                    System.out.println("FOTO " + name + " se ve " + clear + " desde " + best);
                    FRAMES.add(new Frame(best, new Vec3(mark.x, cave ? sight.pos().getY() + 2.5 : relief.at((int) Math.floor(mark.x), (int) Math.floor(mark.z)).feet() - 3.0, mark.z), name));
                } else if (name.equals("partido_lejos")) {
                    Vec3 best = null;
                    for (int i = 0; i < 48; i++) {
                        double back = 70.0 + i % 3 * 12.0;
                        int x = (int) (middle.x + Math.cos(i * Math.PI / 24.0) * back);
                        int z = (int) (middle.z + Math.sin(i * Math.PI / 24.0) * back);
                        past.getChunk(x >> 4, z >> 4);
                        Vec3 eye = new Vec3(x + 0.5, Math.max(relief.at(x, z).feet(), relief.at(x, z).water) + 1.75, z + 0.5);
                        if (past.isEmptyBlock(BlockPos.containing(eye)) && sees(past, eye, middle.add(0.0, 30.0, 0.0)) && (best == null || sees(past, eye, middle.add(0.0, 13.0, 0.0)))) {
                            best = eye;
                        }
                    }
                    if (best != null) {
                        FRAMES.add(new Frame(best, middle.add(0.0, 20.0, 0.0), name));
                    }
                } else {
                    stand(past, relief, middle.add(0.0, (Double) want[5], 0.0), (Integer) want[3], (Integer) want[4], name);
                }
                continue;
            }
            switch (name) {
                case "vidrio", "cueva_pez", "charca_llena", "charca_vacia", "torcidos", "torcidos_305", "llano_seco" -> {
                    if (name.equals("charca_vacia") && !FRAMES.isEmpty()) {
                        Frame full = FRAMES.getLast();
                        FRAMES.add(new Frame(full.eye, full.target, name));
                        break;
                    }
                    BlockPos found = null;
                    for (int i = 0; i < 40000 && found == null; i++) {
                        int x = (int) (Math.cos(i * 2.39996) * Math.sqrt(i) * 15.0);
                        int z = (int) (Math.sin(i * 2.39996) * Math.sqrt(i) * 15.0);
                        var spot = relief.at(x, z);
                        boolean likely = switch (name) {
                            case "vidrio" -> spot.beach > 0.9 && spot.coast > 14.0 && spot.stony < 0.2 && spot.mud < 0.2;
                            case "charca_llena" -> spot.pool;
                            case "torcidos", "torcidos_305" -> spot.height > 142.0 && spot.height < 166.0 && spot.slope < 0.6 && relief.noise(x, z, 46.0, 282) > 0.2;
                            default -> spot.base < 67.0 && spot.coast > 200.0 && spot.river > 20.0 && spot.water == 0 && relief.noise(x, z, 120.0, 232) > 0.3;
                        };
                        if (!likely) {
                            continue;
                        }
                        int reach = name.equals("vidrio") ? 2 : 1;
                        ready(past, new BlockPos(x, 70, z), reach);
                        if (name.equals("llano_seco")) {
                            found = new BlockPos(x, spot.feet(), z);
                            break;
                        }
                        BlockPos middle = new BlockPos(x, spot.feet(), z);
                        found = BlockPos.betweenClosedStream(middle.offset(-reach * 16, -8, -reach * 16), middle.offset(reach * 16, 8, reach * 16)).filter(pos -> switch (name) {
                            case "vidrio" -> past.getBlockState(pos).is(ModBlocks.FULGURITE.get());
                            case "cueva_pez" -> past.getBlockState(pos).is(ModBlocks.LUNGFISH_BURROW.get());
                            case "charca_llena" -> past.getBlockState(pos).is(ModBlocks.TIDE_POOL.get());
                            default -> past.getBlockState(pos).is(net.minecraft.tags.BlockTags.LEAVES) && past.getBlockState(pos).getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) && past.isEmptyBlock(pos.above()) && pos.getY() - relief.at(pos.getX(), pos.getZ()).feet() < 5 && past.canSeeSky(pos.above(2));
                        }).map(BlockPos::immutable).findFirst().orElse(null);
                    }
                    if (found != null) {
                        ready(past, found, 2);
                        boolean wide = name.startsWith("torcidos") || name.equals("llano_seco");
                        stand(past, relief, Vec3.atCenterOf(found).add(0.0, 0.4, 0.0), name.equals("llano_seco") ? 20.0 : wide ? 4.0 : name.equals("charca_llena") ? 5.0 : 2.2, name.equals("llano_seco") ? 30.0 : wide ? 8.0 : name.equals("charca_llena") ? 8.0 : 3.6, name);
                    }
                }
                case "insectos" -> {
                    for (int i = 0; i < 4000; i++) {
                        BlockPos cloud = io.github.yol17.finalera.world.Gnats.cloud(past, relief, i % 64 - 32, i / 64 - 32);
                        if (cloud != null && relief.at(cloud.getX(), cloud.getZ()).coast > 120.0) {
                            ready(past, cloud, 2);
                            if (past.canSeeSky(cloud.above(2)) && stand(past, relief, Vec3.atCenterOf(cloud.above()), 4.0, 7.0, name)) {
                                // Con agua abierta atrás: contra las plantas no se ven.
                                Frame now = FRAMES.getLast();
                                Vec3 behind = now.target.add(now.target.subtract(now.eye).multiply(1.0, 0.0, 1.0).normalize().scale(45.0));
                                if (!sees(past, now.target, behind)) {
                                    FRAMES.removeLast();
                                    continue;
                                }
                                break;
                            }
                        }
                    }
                }
                case "arbol_cae" -> {
                    Frame best = null;
                    int clear = -1;
                    int tried = 0;
                    search:
                    for (int i = 0; i < 400; i++) {
                        int x = (int) (Math.cos(i * 2.39996) * Math.sqrt(i) * 90.0);
                        int z = (int) (Math.sin(i * 2.39996) * Math.sqrt(i) * 90.0);
                        if (relief.at(x, z).base > 90.0 || relief.at(x, z).coast < 200.0 || relief.at(x, z).water > 0) {
                            continue;
                        }
                        ready(past, new BlockPos(x, 70, z), 3);
                        for (int j = 0; j < 400; j++) {
                            BlockPos top = past.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x + j % 20, 0, z + j / 20)).below();
                            if (!past.getBlockState(top).is(net.minecraft.tags.BlockTags.LOGS)) {
                                continue;
                            }
                            top = io.github.yol17.finalera.world.TreeFall.foot(past, top);
                            var pieces = io.github.yol17.finalera.world.TreeFall.tree(past, top);
                            for (int k = 0; k < 8 && pieces != null; k++) {
                                if (io.github.yol17.finalera.world.TreeFall.isFree(past, top, pieces, k * Math.PI / 4.0) && stand(past, relief, Vec3.atCenterOf(top).add(0.0, 9.0, 0.0), 17.0, 26.0, name)) {
                                    // Que se vea caer de costado, y que el que mira no esté en el camino.
                                    Vec3 look = FRAMES.getLast().eye.subtract(Vec3.atCenterOf(top));
                                    if (Math.abs(look.x * Math.cos(k * Math.PI / 4.0) + look.z * Math.sin(k * Math.PI / 4.0)) > look.horizontalDistance() * 0.45) {
                                        FRAMES.removeLast();
                                        continue;
                                    }
                                    Frame now = FRAMES.removeLast();
                                    int open = 0;
                                    for (int p = 3; p < 22; p++) {
                                        open += sees(past, now.eye, Vec3.atCenterOf(top).add(0.0, p, 0.0)) ? 1 : 0;
                                        open += sees(past, now.eye, Vec3.atCenterOf(top).add(Math.cos(k * Math.PI / 4.0) * p * 0.6, p * 0.8, Math.sin(k * Math.PI / 4.0) * p * 0.6)) ? 1 : 0;
                                    }
                                    if (open > clear) {
                                        clear = open;
                                        best = now;
                                        falling = ModEntities.FALLING_TREE.get().create(past);
                                        falling.setUp(pieces, k * Math.PI / 4.0);
                                        falling.moveTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0.0F, 0.0F);
                                    }
                                    if (++tried >= 60) {
                                        break search;
                                    }
                                }
                            }
                        }
                    }
                    if (best != null) {
                        System.out.println("FOTO arbol_cae se ve " + clear + " de 38");
                        FRAMES.add(best);
                    }
                }
                case "celda_lejos", "celda_cerca" -> {
                    BlockPos ship = io.github.yol17.finalera.rift.RiftTravel.home(past, new BlockPos(0, 80, 0), Era.PANTANO);
                    Sources all = Sources.get(player.server);
                    while (!all.ensure(past, Era.PANTANO, ship)) {
                        ready(past, all.planned(Era.PANTANO), 4);
                    }
                    BlockPos focus = all.near(Era.PANTANO, ship, 600);
                    ready(past, focus, 4);
                    if (name.equals("celda_cerca")) {
                        stand(past, relief, Vec3.atCenterOf(focus), 24.0, 34.0, name);
                    } else {
                        Vec3 hill = Vec3.atCenterOf(focus);
                        FRAMES.add(new Frame(hill.add(150.0, 32.0, 60.0), hill.add(0.0, 18.0, 0.0), name));
                    }
                }
                default -> System.out.println("FOTO " + name + ": no hay");
            }
        }
        if (!FRAMES.isEmpty()) {
            player.teleportTo(past, FRAMES.getFirst().eye.x, FRAMES.getFirst().eye.y, FRAMES.getFirst().eye.z, 0.0F, 0.0F);
        }
    }

    private static double top(ServerLevel past, Vec3 at) {
        return past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
    }

    /** Desde lo alto de cada bioma: busca el lugar que mejor lo muestra y mira hacia donde hay más para ver. */
    private static void heights(ServerLevel past, ServerPlayer player) {
        var relief = io.github.yol17.finalera.world.ReliefTerrain.of(past);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        past.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, player.server);
        if (SCENE.charAt(SCENE.length() - 1) > 'c') {
            things(past, relief, player);
            return;
        }
        String[] wanted = switch (SCENE.charAt(SCENE.length() - 1)) {
            case 'a' -> new String[] {"llanura", "canaveral", "canales", "boca", "horizonte"};
            case 'b' -> new String[] {"cumbres", "falda", "pedregal", "valle"};
            default -> new String[] {"arena", "barro", "penon", "laguna", "mar"};
        };
        for (String name : wanted) {
            BlockPos best = null;
            double most = -1.0E9;
            for (int x = -2600; x <= 2600; x += 26) {
                for (int z = -2700; z <= 3400; z += 26) {
                    var spot = relief.at(x, z);
                    var shore = io.github.yol17.finalera.world.relief.Spot.Shore.valueOf(name.equals("barro") ? "MUD" : name.equals("piedra") ? "ROCK" : "SAND");
                    boolean plain = spot.base < 66.5 && spot.coast > 260.0;
                    double score = switch (name) {
                        case "llanura" -> plain && !spot.reedy && (relief.isDry() || relief.at(x, z - 60).reedy) ? -Math.abs(spot.river - 6.0) + Math.min(24.0, spot.wide) * 2.0 : -1.0E9;
                        case "canaveral" -> plain && (spot.reedy || relief.isDry() && spot.river < 14.0) ? spot.wet * 40.0 - Math.max(0.0, 12.0 - spot.river) + (relief.isDry() ? spot.wide : 0.0) : -1.0E9;
                        case "laguna" -> !relief.isDry() && Math.abs(spot.coast + 60.0) < 12.0 && spot.shore == io.github.yol17.finalera.world.relief.Spot.Shore.MUD ? 0.0 : -1.0E9;
                        case "mar" -> -Math.abs(spot.coast + 90.0) - (spot.shore == shore ? 0.0 : 500.0);
                        case "arena", "barro", "piedra" -> spot.water == 0 && spot.river > 40.0 && spot.shore == shore && Math.abs(spot.coast - 30.0) < 14.0 && relief.at(x + 60, z).shore == shore && relief.at(x - 60, z).shore == shore && relief.at(x + 60, z).coast > -20.0 ? 50.0 - Math.abs(relief.at(x + 60, z).coast - 30.0) : -1.0E9;
                        case "canales" -> spot.clear && spot.water == 63 && spot.coast > 230.0 && spot.river > 12.0 && relief.at(x + 14, z).reedy && relief.at(x - 14, z).reedy && !relief.at(x + 9, z).clear && !relief.at(x - 9, z).clear ? spot.wet : -1.0E9;
                        case "boca" -> spot.river < -4.0 && !spot.still && Math.abs(spot.coast - 60.0) < 16.0 ? spot.wide : -1.0E9;
                        case "pedregal" -> spot.scree > 0.6 && spot.height > 105.0 && spot.height < 165.0 ? relief.at(x + (int) (spot.upX * 3.0), z + (int) (spot.upZ * 3.0)).height - spot.height : -1.0E9;
                        case "penon" -> -1.0E9;
                        case "lomas" -> spot.base > 72.0 && spot.base < 84.0 && spot.spine > 0.0 ? spot.height - spot.base : -1.0E9;
                        case "cumbres" -> spot.height;
                        case "valle" -> spot.water > 84 && spot.water < 112 && spot.river < 0.0 ? spot.wide * 9.0 + relief.at(x + 70, z).height + relief.at(x - 70, z).height - spot.height * 2.0 : -1.0E9;
                        case "falda" -> spot.height > 112.0 && spot.height < 125.0 && spot.spine > 0.0 ? relief.at(x + (int) (spot.upX * 8.0), z + (int) (spot.upZ * 8.0)).height : -1.0E9;
                        default -> spot.base > 68.0 && spot.base < 71.0 && spot.spine > 1100.0 ? spot.height : -1.0E9;
                    };
                    if (score > most) {
                        most = score;
                        best = new BlockPos(x, spot.feet(), z);
                    }
                }
            }
            if (name.equals("penon")) {
                for (int cell = 0; cell < 400 && best == null; cell++) {
                    int x = (cell % 20 - 10) * 160;
                    int z = (cell / 20 - 6) * 160;
                    for (var site : io.github.yol17.finalera.world.CaveSites.touching(past, x, z)) {
                        best = site.kind == io.github.yol17.finalera.world.CaveSite.Kind.LIMESTONE ? site.mouth : best;
                    }
                }
                if (best != null) {
                    // De costado y desde el mar: se ven la boca, el alero y el lomo.
                    Vec3 rock = Vec3.atCenterOf(best).add(1.0, 8.0, 22.0);
                    FRAMES.add(new Frame(rock.add(-46.0, 14.0, -44.0), rock, name));
                    System.out.println("FOTO " + name + " en " + best.toShortString());
                }
                continue;
            }
            if (best == null) {
                continue;
            }
            BlockPos peak = best;
            if (name.equals("cumbres")) {
                // Desde el valle de al lado, a media altura.
                for (int i = 0; i < 24; i++) {
                    BlockPos away = peak.offset((int) (Math.cos(i * Math.PI / 12.0) * 150.0), 0, (int) (Math.sin(i * Math.PI / 12.0) * 150.0));
                    if (relief.at(away.getX(), away.getZ()).height < relief.at(best.getX(), best.getZ()).height) {
                        best = away;
                    }
                }
            }
            double turn = 0.0;
            double seen = -1.0E9;
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0;
                double sum = 0.0;
                for (int far = 30; far < 150; far += 12) {
                    var spot = relief.at(best.getX() + (int) (Math.cos(angle) * far), best.getZ() + (int) (Math.sin(angle) * far));
                    sum += switch (name) {
                        case "llanura", "canaveral" -> spot.water > 0 ? 1.0 : 0.0;
                        case "arena", "barro", "piedra" -> spot.beach > 0.6 && spot.coast > 0.0 ? 1.0 : 0.0;
                        case "canales" -> spot.clear ? 1.0 / far : 0.0;
                        case "boca" -> spot.coast < 0.0 ? 1.0 : 0.0;
                        case "horizonte" -> Math.sin(angle);
                        case "laguna", "mar" -> spot.coast > 0.0 ? 1.0 : 0.0;
                        case "valle" -> spot.river < 5.0 && spot.water > 0 ? 1.0 : 0.0;
                        default -> spot.height / 100.0;
                    };
                }
                if (sum > seen) {
                    seen = sum;
                    turn = angle;
                }
            }
            double up = switch (name) {
                case "cumbres" -> 24.0;
                case "valle" -> 44.0;
                case "falda" -> 34.0;
                case "horizonte" -> 40.0;
                case "canales" -> 5.0;
                case "boca" -> 48.0;
                case "pedregal" -> 26.0;
                case "arena", "barro", "piedra" -> 20.0;
                case "llanura", "canaveral" -> 62.0;
                default -> 40.0;
            };
            Vec3 eye = Vec3.atBottomCenterOf(best).add(0.0, up, 0.0);
            double down = name.equals("horizonte") ? 4.0 : name.equals("valle") ? 28.0 : name.equals("falda") ? 12.0 : name.equals("canales") ? 6.0 : name.equals("pedregal") ? 14.0 : up * 1.1;
            if (name.equals("cumbres")) {
                eye = new Vec3(eye.x, Math.max(eye.y, peak.getY() - 15.0), eye.z);
                Vec3 to = Vec3.atCenterOf(peak).add(0.0, -45.0, 0.0);
                FRAMES.add(new Frame(eye, to, name));
                // Con todo generado de antes: un chunk que falta se ve como un corte a cuchillo.
                ready(past, BlockPos.containing(eye), 11);
                System.out.println("FOTO " + name + " en " + peak.toShortString());
                continue;
            }
            if (name.equals("boca")) {
                // Desde el mar, mirando río arriba.
                Vec3 sea = eye.add(Math.cos(turn) * 130.0, 22.0, Math.sin(turn) * 130.0);
                FRAMES.add(new Frame(sea, Vec3.atCenterOf(best).add(Math.cos(turn) * 20.0, 0.0, Math.sin(turn) * 20.0), name));
                System.out.println("FOTO " + name + " en " + best.toShortString());
                continue;
            }
            FRAMES.add(new Frame(eye, eye.add(Math.cos(turn) * 100.0, -down, Math.sin(turn) * 100.0), name));
            System.out.println("FOTO " + name + " en " + best.toShortString());
        }
        Vec3 first = FRAMES.getFirst().eye;
        player.teleportTo(past, first.x, first.y, first.z, 0.0F, 20.0F);
    }

    /** El árbol de los rayos: de lejos, o desde adentro. */
    private static void tree(ServerLevel past, ServerPlayer player, boolean far) {
        var tree = (io.github.yol17.finalera.world.StormTree) io.github.yol17.finalera.world.TitanSites.get(past).find(past, io.github.yol17.finalera.rift.RiftTravel.home(past, BlockPos.ZERO, Era.QUEMADO), io.github.yol17.finalera.titan.TitanKind.MEGANEURA);
        io.github.yol17.finalera.world.TitanSites.strikes = 5;
        System.out.println("FOTO árbol desde " + io.github.yol17.finalera.rift.RiftTravel.home(past, BlockPos.ZERO, Era.QUEMADO).toShortString() + ", " + io.github.yol17.finalera.world.TitanSites.get(past).report(io.github.yol17.finalera.titan.TitanKind.MEGANEURA));
        System.out.println("FOTO árbol " + tree.center.toShortString());
        for (int x = -176; x <= 176; x += 16) {
            for (int z = -176; z <= 176; z += 16) {
                past.getChunk(tree.center.offset(x, 0, z));
            }
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 middle = Vec3.atBottomCenterOf(tree.center);
        player.teleportTo(past, middle.x, middle.y + 40.0, middle.z, 0.0F, 30.0F);
        if (far) {
            Vec3 away = Vec3.atBottomCenterOf(tree.onTrack(150.0));
            FRAMES.add(new Frame(new Vec3(away.x, top(past, away) + 2.2, away.z), middle.add(0.0, 40.0, 0.0), "rastro150"));
            for (double along : new double[] {96.0, 62.0}) {
                Vec3 eye = Vec3.atBottomCenterOf(tree.onTrail(0, along));
                FRAMES.add(new Frame(new Vec3(eye.x, top(past, eye) + 2.2, eye.z), middle.add(0.0, 32.0, 0.0), "camino" + (int) along));
            }
            double way = tree.ways[0] + 0.8;
            FRAMES.add(new Frame(middle.add(Math.cos(way) * 105.0, 55.0, Math.sin(way) * 105.0), middle.add(0.0, 32.0, 0.0), "copas"));
            FRAMES.add(new Frame(middle.add(Math.cos(way + 1.6) * 62.0, 40.0, Math.sin(way + 1.6) * 62.0), middle.add(0.0, 34.0, 0.0), "costado"));
            return;
        }
        Vec3 out = new Vec3(Math.cos(tree.ways[0]), 0.0, Math.sin(tree.ways[0]));
        FRAMES.add(new Frame(middle.add(out.scale(27.0)).add(0.0, 1.8, 0.0), middle.add(0.0, 14.0, 0.0), "tajo"));
        FRAMES.add(new Frame(middle.add(out.scale(4.0)).add(0.0, 1.8, 0.0), middle.add(out.scale(-3.0)).add(0.0, 26.0, 0.0), "centro"));
        Vec3 deck = Vec3.atBottomCenterOf(tree.decks().get(4).feet());
        FRAMES.add(new Frame(deck.add(0.0, 1.7, 0.0), Vec3.atCenterOf(tree.decks().get(5).feet()), "rama"));
        FRAMES.add(new Frame(Vec3.atBottomCenterOf(tree.decks().get(7).feet()).add(out.scale(7.0)).add(0.0, 3.0, 0.0), middle.add(out.scale(4.0)), "abajo"));
        FRAMES.add(new Frame(middle.add(out.scale(-34.0)).add(0.0, 13.0, 0.0), middle.add(0.0, 9.0, 0.0), "colchones"));
    }

    /** La laguna de barro: de lejos, o desde adentro. */
    private static void lagoon(ServerLevel past, ServerPlayer player, boolean far) {
        var lagoon = (io.github.yol17.finalera.world.MudLagoon) io.github.yol17.finalera.world.TitanSites.get(past).find(past, BlockPos.ZERO, io.github.yol17.finalera.titan.TitanKind.PHOLIDERPETON);
        System.out.println("FOTO laguna " + lagoon.center.toShortString());
        for (int x = -128; x <= 128; x += 16) {
            for (int z = -128; z <= 128; z += 16) {
                past.getChunk(lagoon.center.offset(x, 0, z));
            }
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 middle = Vec3.atBottomCenterOf(lagoon.center);
        player.teleportTo(past, middle.x, middle.y + 50.0, middle.z, 0.0F, 30.0F);
        if (far) {
            for (double along : new double[] {94.0, 66.0, 46.0}) {
                Vec3 eye = Vec3.atBottomCenterOf(lagoon.onTrail(0, along));
                FRAMES.add(new Frame(new Vec3(eye.x, top(past, eye) + 2.2, eye.z), middle.add(0.0, along > 50.0 ? 10.0 : 2.0, 0.0), "camino" + (int) along));
            }
            Vec3 step = Vec3.atBottomCenterOf(lagoon.onTrack(lagoon.trail + 45.0));
            past.getChunk(BlockPos.containing(step));
            Vec3 next = Vec3.atBottomCenterOf(lagoon.onTrack(lagoon.trail + 34.0));
            FRAMES.add(new Frame(new Vec3(step.x, top(past, step) + 5.0, step.z), new Vec3(next.x, top(past, next), next.z), "huellas"));
            double way = lagoon.ways[0] + 0.5;
            FRAMES.add(new Frame(middle.add(Math.cos(way) * 52.0, 44.0, Math.sin(way) * 52.0), middle, "arriba"));
            return;
        }
        Vec3 out = new Vec3(Math.cos(lagoon.ways[1]), 0.0, Math.sin(lagoon.ways[1]));
        FRAMES.add(new Frame(middle.add(out.scale(37.0)).add(0.0, 3.0, 0.0), middle.add(0.0, 1.0, 0.0), "orilla"));
        FRAMES.add(new Frame(middle.add(out.scale(20.0)).add(0.0, 1.4, 0.0), middle.add(out.scale(-20.0)).add(0.0, 2.0, 0.0), "anillo"));
        Vec3 bones = Vec3.atBottomCenterOf(lagoon.carcasses.get(0));
        FRAMES.add(new Frame(middle.add(bones.subtract(middle).scale(0.62)).add(0.0, 2.4, 0.0), bones.add(0.0, 3.0, 0.0), "huesos"));
        Vec3 hill = Vec3.atBottomCenterOf(lagoon.hills.get(2).middle());
        FRAMES.add(new Frame(hill.add(0.0, 3.8, 0.0), middle.add(middle.subtract(hill).scale(0.6)), "loma"));
        FRAMES.add(new Frame(middle.add(out.scale(-30.0)).add(0.0, 24.0, 0.0), middle.add(out.scale(4.0)), "entera"));
    }

    /** El cráter de turba: de lejos, o desde adentro. */
    private static void crater(ServerLevel past, ServerPlayer player, boolean far) {
        var crater = (io.github.yol17.finalera.world.Crater) io.github.yol17.finalera.world.TitanSites.get(past).find(past, BlockPos.ZERO, io.github.yol17.finalera.titan.TitanKind.ARTHROPLEURA);
        System.out.println("FOTO crater " + crater.center.toShortString());
        for (int x = -144; x <= 144; x += 16) {
            for (int z = -144; z <= 144; z += 16) {
                past.getChunk(crater.center.offset(x, 0, z));
            }
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 middle = Vec3.atBottomCenterOf(crater.center);
        player.teleportTo(past, middle.x, middle.y + 60.0, middle.z, 0.0F, 30.0F);
        if (far) {
            // Por el surco, a la altura de los ojos; después, desde arriba de los árboles.
            for (double along : new double[] {118.0, 84.0, 58.0}) {
                Vec3 eye = Vec3.atBottomCenterOf(crater.onTrail(0, along));
                int top = past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(eye.x), (int) Math.floor(eye.z));
                FRAMES.add(new Frame(new Vec3(eye.x, top + 2.2, eye.z), middle.add(0.0, along > 60.0 ? 16.0 : 4.0, 0.0), "surco" + (int) along));
            }
            double way = crater.ways[0] + 0.7;
            FRAMES.add(new Frame(middle.add(Math.cos(way) * 100.0, 52.0, Math.sin(way) * 100.0), middle.add(0.0, 12.0, 0.0), "copas"));
            FRAMES.add(new Frame(middle.add(Math.cos(way) * 62.0, 58.0, Math.sin(way) * 62.0), middle, "arriba"));
            return;
        }
        Vec3 out = new Vec3(Math.cos(crater.ways[1]), 0.0, Math.sin(crater.ways[1]));
        FRAMES.add(new Frame(middle.add(out.scale(44.0)).add(0.0, 8.0, 0.0), middle, "borde"));
        FRAMES.add(new Frame(middle.add(out.scale(30.0)).add(0.0, 1.8, 0.0), middle.add(0.0, 4.0, 0.0), "adentro"));
        Vec3 trunk = Vec3.atBottomCenterOf(crater.trunks.get(5).base());
        FRAMES.add(new Frame(middle.add(trunk.subtract(middle).scale(0.55)).add(0.0, 1.8, 0.0), trunk.add(0.0, 11.0, 0.0), "tronco"));
        FRAMES.add(new Frame(middle.add(crater.onTrail(2, 30.0).getCenter().subtract(middle).multiply(0.45, 0.0, 0.45)).add(0.0, 1.8, 0.0), Vec3.atCenterOf(crater.onTrail(2, 46.0)).add(0.0, 6.0, 0.0), "medio"));
        FRAMES.add(new Frame(middle.add(out.scale(-20.0)).add(0.0, 26.0, 0.0), middle.add(out.scale(6.0)), "pisadas"));
    }

    private static void tour(ServerPlayer player) {
        ServerLevel past = player.server.getLevel((SCENE.equals("sitio_brasas") || SCENE.startsWith("sitio_arbol") || SCENE.startsWith("sitio_altura_305") ? Era.QUEMADO : Era.PANTANO).dimension);
        past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
        past.setDayTime(5000);
        player.server.getWorldData().overworldData().setGameTime(13000L);
        if (SCENE.equals("sitio_variedad")) {
            variety(past, player);
            return;
        }
        if (SCENE.startsWith("sitio_altura")) {
            heights(past, player);
            return;
        }
        if (SCENE.startsWith("sitio_arbol")) {
            tree(past, player, SCENE.endsWith("lejos"));
            return;
        }
        if (SCENE.startsWith("sitio_laguna")) {
            lagoon(past, player, SCENE.endsWith("lejos"));
            return;
        }
        if (SCENE.startsWith("sitio_turba")) {
            crater(past, player, SCENE.endsWith("lejos"));
            return;
        }
        var kind = SCENE.equals("sitio_raices") ? io.github.yol17.finalera.world.CaveSite.Kind.ROOTS : SCENE.equals("sitio_mina") ? io.github.yol17.finalera.world.CaveSite.Kind.MINE : SCENE.equals("sitio_lago") ? io.github.yol17.finalera.world.CaveSite.Kind.LAKE : SCENE.equals("sitio_columnas") ? io.github.yol17.finalera.world.CaveSite.Kind.COLUMNS
                : SCENE.equals("sitio_techo") ? io.github.yol17.finalera.world.CaveSite.Kind.SKYLIGHT : SCENE.equals("sitio_mar") ? io.github.yol17.finalera.world.CaveSite.Kind.PETRIFIED : SCENE.equals("sitio_brasas") ? io.github.yol17.finalera.world.CaveSite.Kind.EMBERS : SCENE.equals("sitio_gas") ? io.github.yol17.finalera.world.CaveSite.Kind.GAS : io.github.yol17.finalera.world.CaveSite.Kind.LIMESTONE;
        var site = io.github.yol17.finalera.world.CaveSites.nearest(past, kind, BlockPos.ZERO, 4500);
        System.out.println("FOTO " + site);
        for (int x = -80; x <= 80; x += 16) {
            for (int z = -80; z <= 80; z += 16) {
                past.getChunk(site.mouth.offset(x, 0, z));
            }
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.setItemInHand(InteractionHand.OFF_HAND, ModItems.AMBER_LANTERN.toStack());
        player.teleportTo(past, site.mouth.getX() + 0.5, site.mouth.getY() + 14.0, site.mouth.getZ() + 0.5, 0.0F, 30.0F);
        switch (kind) {
            case ROOTS -> {
                frame(past, site.mouth.above(5), 9.0, 13.0, -2, 4, "tocon");
                FRAMES.add(new Frame(Vec3.atCenterOf(site.mouth.above(16)), Vec3.atCenterOf(site.mouth.below(12)).add(0.6, 0.0, 0.0), "bajada"));
                BlockPos foot = site.mouth.atY(site.heart.getY());
                lanterns(past, site, site.heart, 11, 6);
                frame(past, foot.above(2), 9.0, 18.0, -5, 0, "sala");
                frame(past, closest(past, site.heart, 18, ModBlocks.VIVIANITE.get()), 3.0, 6.0, 0, 2, "vivianita");
                frame(past, closest(past, site.heart, 18, ModBlocks.FOSSIL_NODULE.get()), 2.5, 5.0, -1, 2, "fosil");
            }
            case GAS -> {
                frame(past, closest(past, site.mouth, 16, ModBlocks.BUBBLING_MUD.get()).above(2), 4.0, 8.0, 1, 4, "burbujas");
                frame(past, site.mouth.below(), 7.0, 11.0, 4, 8, "boca");
                lanterns(past, site, site.heart, 8, 4);
                frame(past, closest(past, site.heart, 24, ModBlocks.PYRITE_SUN.get()), 3.0, 6.0, -3, 0, "sol");
                BlockPos gas = closest(past, site.heart, 26, ModBlocks.SWAMP_GAS.get());
                lanterns(past, site, gas.below(2), 4, 2);
                frame(past, gas, 5.0, 9.0, -3, 0, "gas");
                frame(past, gas, 5.0, 9.0, -3, 0, "aviso");
            }
            case MINE -> {
                // De frente, desde ladera abajo, como la ve el que llega.
                double dx = (site.heart.getX() - site.mouth.getX()) / 32.0;
                double dz = (site.heart.getZ() - site.mouth.getZ()) / 32.0;
                Vec3 door = Vec3.atCenterOf(site.mouth.above(2));
                for (int i = 0; i < 60; i++) {
                    double far = 27.0 - i / 5 * 1.5;
                    double side = (i % 5 - 2) * 5.0;
                    Vec3 eye = door.add(-dx * far - dz * side, 5.0, -dz * far + dx * side);
                    if (past.isEmptyBlock(BlockPos.containing(eye)) && sees(past, eye, door)) {
                        FRAMES.add(new Frame(eye, door, "boca"));
                        break;
                    }
                }
                BlockPos toward = site.pit.above(4);
                lanterns(past, site, toward, 8, 4);
                frame(past, site.pit.above(1), 5.0, 11.0, 2, 6, "pozo");
                lanterns(past, site, site.heart, 9, 5);
                // El pedazo de techo flojo más grande de la sala honda.
                BlockPos loose = BlockPos.betweenClosedStream(site.heart.offset(-11, 0, -11), site.heart.offset(11, 9, 11)).filter(pos -> past.getBlockState(pos).is(ModBlocks.CRACKED_ROCK.get()) && past.isEmptyBlock(pos.below()) && past.isEmptyBlock(pos.below(3)))
                        .map(BlockPos::immutable).max(java.util.Comparator.comparingLong(pos -> BlockPos.betweenClosedStream(pos.offset(-2, 0, -2), pos.offset(2, 0, 2)).filter(near -> past.getBlockState(near).is(ModBlocks.CRACKED_ROCK.get())).count())).orElse(site.heart);
                lanterns(past, site, loose.below(2), 5, 4);
                frame(past, loose, 4.0, 8.0, -6, -2, "techo_flojo");
                frame(past, loose, 6.0, 10.0, -7, -3, "derrumbe");
                frame(past, site.heart, 8.0, 14.0, -2, 2, "sala_honda");
                frame(past, closest(past, site.heart, 14, ModBlocks.IRIDESCENT_ANTHRACITE.get()), 2.5, 5.0, -1, 2, "tornasolada");
            }
            case LAKE -> {
                for (BlockPos island : site.nodes) {
                    lanterns(past, site, island.above(2), 4, 2);
                }
                lanterns(past, site, site.heart.below(2), 26, 14);
                frame(past, site.heart.atY(10), 16.0, 27.0, 2, 6, "lago");
                frame(past, site.nodes.get(1).above(1), 8.0, 15.0, 1, 4, "isla");
                frame(past, closest(past, site.heart.atY(7), 20, ModBlocks.NACRE_BED.get()), 4.0, 8.0, 3, 6, "nacar");
            }
            case COLUMNS -> {
                lanterns(past, site, site.heart.below(9), 24, 22);
                lanterns(past, site, closest(past, site.heart, 20, ModBlocks.STONE_CURTAIN.get()).below(4), 6, 6);
                frame(past, site.heart.below(4), 14.0, 26.0, -4, 4, "salon");
                frame(past, site.heart.below(8), 12.0, 24.0, 6, 14, "desde_arriba");
                frame(past, closest(past, site.heart, 20, ModBlocks.STONE_CURTAIN.get()), 5.0, 10.0, -5, 0, "cortina");
                frame(past, closest(past, site.heart.below(9), 20, ModBlocks.CAVE_PEARLS.get()), 3.0, 6.0, 2, 4, "perlas");
            }
            case SKYLIGHT -> {
                frame(past, site.heart.atY(site.mouth.getY()), 14.0, 24.0, 8, 16, "agujero");
                frame(past, site.heart.below(6), 12.0, 21.0, -5, 6, "jardin");
                frame(past, site.heart.atY(site.mouth.getY() - 1), 6.0, 17.0, -26, -18, "desde_abajo");
            }
            case PETRIFIED -> {
                lanterns(past, site, site.heart.below(7), 24, 18);
                frame(past, site.heart.below(5), 14.0, 26.0, 0, 7, "mar");
                java.util.Set<net.minecraft.world.level.block.Block> shown = new java.util.HashSet<>();
                io.github.yol17.finalera.world.CavernDecor.fossilsIn(site).forEach((first, fossil) -> {
                    if (shown.add(fossil)) {
                        net.minecraft.core.Direction facing = past.getBlockState(first).getValue(io.github.yol17.finalera.block.AncientFossilBlock.FACING);
                        Vec3 middle = Vec3.atCenterOf(first).add(Vec3.atLowerCornerOf(facing.getCounterClockWise().getNormal()).scale((fossil.width - 1) / 2.0)).add(0.0, (fossil.height - 1) / 2.0, 0.0);
                        lanterns(past, site, first.relative(facing, 2).relative(facing.getClockWise(), 2), 1, 1);
                        lanterns(past, site, first.relative(facing, 2).relative(facing.getCounterClockWise(), fossil.width + 1), 1, 1);
                        FRAMES.add(new Frame(middle.add(Vec3.atLowerCornerOf(facing.getNormal()).scale(fossil.width + 0.4)).add(0.0, 0.3, 0.0), middle, fossil.builtInRegistryHolder().key().location().getPath()));
                    }
                });
            }
            case EMBERS -> {
                frame(past, site.mouth.above(2), 13.0, 20.0, 3, 8, "boca");
                frame(past, closest(past, site.heart, 14, ModBlocks.COAL_EMBERS.get()), 3.0, 6.0, 1, 3, "brasas");
                lanterns(past, site, site.heart, 7, 3);
                frame(past, closest(past, site.heart, 16, ModBlocks.ROASTED_SIDERITE_NODULE.get()), 2.5, 5.0, -2, 2, "tostada");
                frame(past, closest(past, site.nodes.get(1), 9, ModBlocks.SULFUR_CRUST.get()), 3.0, 6.0, -3, 0, "azufre");
                frame(past, closest(past, site.nodes.get(0), 6, ModBlocks.COAL_SMOKE.get()), 6.0, 11.0, -2, 1, "humo");
            }
            case LIMESTONE -> {
                FRAMES.add(new Frame(Vec3.atCenterOf(site.mouth.offset(4, 4, -20)), Vec3.atCenterOf(site.mouth.above(3)), "boca"));
                BlockPos hall = site.mouth.offset(0, 1, 16);
                lanterns(past, site, hall, 6, 3);
                FRAMES.add(new Frame(Vec3.atCenterOf(site.mouth.offset(0, 2, 5)), Vec3.atCenterOf(hall.south(4)), "sala_1"));
                FRAMES.add(new Frame(Vec3.atCenterOf(site.mouth.offset(0, -3, 11)), Vec3.atCenterOf(site.mouth.offset(3, -8, 20)), "bajo_el_agua"));
                BlockPos beach = site.heart.offset(0, 1, 3);
                lanterns(past, site, beach, 7, 5);
                frame(past, beach.offset(0, 1, 2), 6.0, 14.0, 0, 3, "sala_2");
                frame(past, closest(past, beach, 12, ModBlocks.CAVE_PEARLS.get()), 3.0, 5.0, 2, 4, "perlas");
            }
        }
    }

    private static BlockPos room;

    /** Un cuarto cerrado bajo el pantano, a oscuras: la única luz es el farol en la mano. Sirve para comparar un dibujo antes y después. */
    private static void closeUps(Minecraft mc) throws Exception {
        if (ticks == 40) {
            onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.PANTANO.dimension);
                past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                var key = io.github.yol17.finalera.world.ModBiomes.COAL_SWAMP;
                BlockPos home = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64).getFirst().atY(40);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(past, home.getX() + 8.5, home.getY() + 2.0, home.getZ() + 6.5, 180.0F, 10.0F);
                player.setItemInHand(InteractionHand.OFF_HAND, ModItems.AMBER_LANTERN.toStack());
                var facing = io.github.yol17.finalera.block.FormationBlock.FACING;
                for (BlockPos pos : BlockPos.betweenClosed(home.offset(-3, -4, -3), home.offset(20, 9, 13))) {
                    past.setBlock(pos, ModBlocks.BLACK_SHALE.get().defaultBlockState(), 2);
                }
                for (BlockPos pos : BlockPos.betweenClosed(home, home.offset(17, 5, 10))) {
                    past.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
                // La pared del fondo: lutita con siderita tal como sale en el mundo, y antracita con la tornasolada.
                // Se copia un pedazo de veta que tenga unas cuantas.
                for (int shift = 0, found = 0; shift < 4000 && found < 6; shift += 9) {
                    found = 0;
                    for (int i = 0; i < 54; i++) {
                        var rock = io.github.yol17.finalera.world.BasinRocks.shale(past.getSeed(), home.getX() + i % 9 + shift, home.getY() + i / 9, home.getZ() - 1);
                        found += rock.is(ModBlocks.SIDERITE_NODULE.get()) ? 1 : 0;
                        past.setBlock(home.offset(i % 9, i / 9, -1), rock, 2);
                    }
                }
                for (int x = 10; x < 17; x++) {
                    for (int y = 0; y < 5; y++) {
                        past.setBlock(home.offset(x, y, -1), ((x * 7 + y * 5) % 9 == 0 ? ModBlocks.IRIDESCENT_ANTHRACITE : ModBlocks.ANTHRACITE_ORE).get().defaultBlockState(), 2);
                    }
                }
                List<net.minecraft.world.level.block.Block> crystals = List.of(ModBlocks.VIVIANITE.get(), ModBlocks.VEIN_QUARTZ.get(), ModBlocks.GYPSUM_FLOWER.get(), ModBlocks.SAL_AMMONIAC.get());
                for (int i = 0; i < 8; i++) {
                    past.setBlock(home.offset(1 + i / 2 * 2 + i % 2 * (i / 2 % 2), 0, 3 + i % 2), crystals.get(i / 2).defaultBlockState(), 2);
                }
                for (int i = 0; i < 4; i++) {
                    past.setBlock(home.offset(0, 1 + i % 2, 5 + i), crystals.get(i).defaultBlockState().setValue(facing, net.minecraft.core.Direction.EAST), 2);
                }
                // Un charco con perlas y una cortina del techo al piso, en caliza.
                for (BlockPos pos : BlockPos.betweenClosed(home.offset(10, -1, 1), home.offset(17, -1, 8))) {
                    past.setBlock(pos, ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState(), 2);
                }
                for (int x = 11; x < 16; x++) {
                    for (int z = 5; z < 8; z++) {
                        past.setBlock(home.offset(x, -1, z), (x + z) % 3 == 0 ? net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()
                                : ModBlocks.CAVE_PEARLS.get().defaultBlockState().setValue(io.github.yol17.finalera.block.FormationBlock.WATERLOGGED, true), 2);
                    }
                }
                for (int x = 10; x < 17; x++) {
                    int hang = 2 + (x == 12 || x == 13 || x == 14 ? 1 : 0);
                    for (int i = 0; i < hang; i++) {
                        past.setBlock(home.offset(x, 5 - i, 2), ModBlocks.STONE_CURTAIN.get().defaultBlockState().setValue(io.github.yol17.finalera.block.CurtainBlock.HEM, i == hang - 1), 2);
                    }
                }
                room = home;
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (room == null || mc.level.dimension() != Era.PANTANO.dimension) {
            return;
        }
        arrived++;
        float[][] shots = {{4.5F, 0.3F, 7.4F, 180.0F, 14.0F}, {4.3F, 2.2F, 4.4F, 180.0F, 84.0F}, {4.5F, 1.0F, 4.0F, 180.0F, -6.0F}, {13.5F, 0.6F, 3.6F, 180.0F, -4.0F}, {13.5F, 1.2F, 9.2F, 180.0F, 30.0F}, {13.5F, 0.9F, 6.6F, 180.0F, -18.0F}};
        String[] names = {"cristales", "cristales_de_arriba", "siderita", "antracita", "charco", "cortina"};
        int shot = arrived / 120 - 2;
        if (shot < 0) {
            return;
        }
        if (shot >= shots.length) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        if (arrived % 120 == 0) {
            float[] at = shots[shot];
            onServer(mc, player -> player.connection.teleport(room.getX() + at[0], room.getY() + at[1], room.getZ() + at[2], at[3], at[4]));
        }
        if (arrived % 120 == 100) {
            shoot(mc, "retoques_" + (char) ('a' + shot) + "_" + names[shot]);
        }
    }

    private record View(BlockPos eye, BlockPos target, int score, String name) {
    }

    private static final List<View> VIEWS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static volatile boolean looked;

    /** Cuevas de verdad: recorre los chunks, busca dónde se ve mejor cada formación y pone faroles para la foto. */
    private static void caves(Minecraft mc) throws Exception {
        if (ticks == 40) {
            mc.getSingleplayerServer().execute(() -> {
                seek(mc.getSingleplayerServer());
                looked = true;
                arrived = 0;
            });
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (!looked) {
            return;
        }
        arrived++;
        int shot = arrived / 260;
        if (shot >= VIEWS.size()) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        View view = VIEWS.get(shot);
        if (arrived % 260 == 1) {
            onServer(mc, player -> {
                ServerLevel past = player.serverLevel();
                Vec3 eye = Vec3.atCenterOf(view.eye);
                Vec3 to = Vec3.atCenterOf(view.target).subtract(eye);
                float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
                player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
                // Los faroles van atrás y a los costados, fuera de cuadro.
                int lit = 0;
                for (BlockPos pos : BlockPos.withinManhattan(view.eye, 3, 2, 3)) {
                    Vec3 way = Vec3.atCenterOf(pos).subtract(eye);
                    if (lit < 7 && past.isEmptyBlock(pos) && !pos.closerThan(view.eye, 1.2) && way.normalize().dot(to.normalize()) < 0.2) {
                        past.setBlock(pos, ModBlocks.AMBER_LANTERN.get().defaultBlockState(), 2);
                        lit++;
                    }
                }
                // Y uno del lado de lo que se mira, sin tapar.
                for (BlockPos pos : BlockPos.withinManhattan(view.target, 4, 3, 4)) {
                    Vec3 way = Vec3.atCenterOf(pos).subtract(eye).normalize();
                    if (past.isEmptyBlock(pos) && !pos.closerThan(view.target, 2.5) && way.dot(to.normalize()) < 0.8) {
                        past.setBlock(pos, ModBlocks.AMBER_LANTERN.get().defaultBlockState(), 2);
                        break;
                    }
                }
            });
        }
        if (arrived % 260 == 230) {
            shoot(mc, SCENE + "_" + (char) ('a' + shot) + "_" + view.name);
        }
    }

    private static void seek(MinecraftServer server) {
        boolean range = SCENE.equals("cueva_cordillera");
        ResourceKey<Biome> key = range ? io.github.yol17.finalera.world.ModBiomes.PANGEA_RANGE : SCENE.equals("cueva_305") ? io.github.yol17.finalera.world.ModBiomes.BURNT_UPLAND : io.github.yol17.finalera.world.ModBiomes.COAL_SWAMP;
        List<net.minecraft.world.level.block.Block> wanted = range ? List.of(ModBlocks.ANTHRACITE_ORE.get(), ModBlocks.IRIDESCENT_ANTHRACITE.get(), ModBlocks.VEIN_QUARTZ.get())
                : SCENE.equals("cueva_305") ? List.of(ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get(), ModBlocks.SIDERITE_NODULE.get())
                : List.of(ModBlocks.CAVE_COLUMN.get(), ModBlocks.CAVE_PEARLS.get(), ModBlocks.PYRITE_SUN.get(), ModBlocks.VIVIANITE.get());
        ServerLevel past = server.getLevel(Era.with(key).dimension);
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        BlockPos home = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64).getFirst();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(past, home.getX(), 200.0, home.getZ(), 0.0F, 20.0F);
        java.util.Map<net.minecraft.world.level.block.Block, View> best = new java.util.HashMap<>();
        for (int cx = -7; cx <= 7; cx++) {
            for (int cz = -7; cz <= 7; cz++) {
                var chunk = past.getChunk((home.getX() >> 4) + cx, (home.getZ() >> 4) + cz);
                for (int index = 0; index < chunk.getSectionsCount(); index++) {
                    var section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(state -> wanted.contains(state.getBlock()))) {
                        continue;
                    }
                    int low = net.minecraft.core.SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
                    for (int i = 0; i < 4096; i++) {
                        var block = section.getBlockState(i & 15, i >> 8, i >> 4 & 15).getBlock();
                        if (wanted.contains(block)) {
                            consider(past, chunk.getPos().getBlockAt(i & 15, low + (i >> 8), i >> 4 & 15), block, best);
                        }
                    }
                }
            }
        }
        for (var block : wanted) {
            View view = best.get(block);
            System.out.println("FOTO " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath() + ": " + view);
            if (view != null) {
                if (VIEWS.isEmpty()) {
                    // La primera se repite: la luz de los faroles tarda en llegar recién cargado el lugar.
                    VIEWS.add(view);
                }
                VIEWS.add(view);
            }
        }
    }

    private static void consider(ServerLevel past, BlockPos target, net.minecraft.world.level.block.Block block, java.util.Map<net.minecraft.world.level.block.Block, View> best) {
        List<BlockPos> eyes = new ArrayList<>();
        for (int[] step : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}, {3, 3}, {-3, 3}, {3, -3}, {-3, -3}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            for (int dy = -1; dy <= 3; dy++) {
                BlockPos eye = target.offset(step[0], dy, step[1]);
                if (past.isEmptyBlock(eye) && past.isEmptyBlock(eye.below()) && !past.canSeeSky(eye)) {
                    var hit = past.clip(new net.minecraft.world.level.ClipContext(Vec3.atCenterOf(eye), Vec3.atCenterOf(target), net.minecraft.world.level.ClipContext.Block.OUTLINE,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(target)) {
                        eyes.add(eye);
                    }
                }
            }
        }
        if (eyes.isEmpty()) {
            return;
        }
        int score = 0;
        for (BlockPos pos : BlockPos.betweenClosed(target.offset(-3, -3, -3), target.offset(3, 3, 3))) {
            var state = past.getBlockState(pos);
            boolean open = past.isEmptyBlock(pos.above()) || past.isEmptyBlock(pos.below()) || past.isEmptyBlock(pos.north()) || past.isEmptyBlock(pos.south()) || past.isEmptyBlock(pos.east()) || past.isEmptyBlock(pos.west());
            score += state.is(block) && open ? 3 : state.is(io.github.yol17.finalera.registry.ModTags.FORMATIONS) && open ? 1 : 0;
        }
        View old = best.get(block);
        if (old == null || score > old.score) {
            best.put(block, new View(eyes.getFirst(), target.immutable(), score, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath()));
        }
    }

    static void shoot(Minecraft mc, String name) throws Exception {
        Path folder = Path.of("fotos");
        Files.createDirectories(folder);
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(folder.resolve(name + ".png"));
        }
        System.out.println("FOTO " + name);
    }

    private Fotografo() {
    }
}
