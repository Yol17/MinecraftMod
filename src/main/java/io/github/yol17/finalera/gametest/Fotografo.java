package io.github.yol17.finalera.gametest;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.client.screen.NotebookScreen;
import io.github.yol17.finalera.client.EndingScene;
import io.github.yol17.finalera.client.screen.TimeTunnelScreen;
import io.github.yol17.finalera.ship.Fleet;
import net.minecraft.world.level.block.Blocks;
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
                mc.options.renderDistance().set(SCENE.equals("carnotaurus") ? 6 : 10);
                LevelSettings settings = new LevelSettings("foto", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("foto", settings, new WorldOptions(1L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        mc.options.hideGui = !EndingScene.isPlaying();
        if (SCENE.equals("maquina") || SCENE.equals("cuaderno")) {
            screens(mc);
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
                    if (page.era == Era.LLANURA || page.era == Era.BOSQUE && page.ordinal() % 3 != 0) {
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
            if (ticks == 100) {
                mc.setScreen(book);
            }
            if (ticks == 110) {
                shoot(mc, "cuaderno_a");
                book.openChapter(2);
                mc.setScreen(book);
            }
            if (ticks == 120) {
                shoot(mc, "cuaderno_b");
                book.openEpisode(Era.LLANURA, Page.AMARGASAURUS);
                mc.setScreen(book);
            }
            if (ticks == 130) {
                shoot(mc, "cuaderno_c");
                book.openEpisode(Era.BOSQUE, Page.PATAGOTITAN);
                mc.setScreen(book);
            }
            if (ticks == 140) {
                shoot(mc, "cuaderno_d");
            }
        }
        if (SCENE.equals("cuaderno") && ticks == 150 || arrived == 1130 || ticks == 5000) {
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
        Era here = Era.of(mc.level.dimension());
        if (here == null) {
            return;
        }
        arrived++;
        if (arrived == 1) {
            System.out.println("FOTO cae en el tick " + ticks);
        }
        if (arrived == 200) {
            shoot(mc, "viaje_2");
            onServer(mc, player -> look(player, 11.0, 5.0, 9.0));
        }
        if (arrived == 500) {
            shoot(mc, "viaje_3");
            mc.options.hideGui = false;
            onServer(mc, player -> {
                BlockPos core = ship(player);
                for (int z = -4; z <= 4; z++) {
                    player.serverLevel().setBlockAndUpdate(core.offset(-4, 0, z), Blocks.COBBLESTONE_WALL.defaultBlockState());
                    player.serverLevel().setBlockAndUpdate(core.offset(-4, 1, z), Blocks.TORCH.defaultBlockState());
                }
                look(player, 2.5, 0.0, 3.9);
                player.setGameMode(GameType.CREATIVE);
            });
        }
        if (arrived == 540) {
            core = null;
            onServer(mc, player -> core = ship(player));
        }
        if (arrived == 560) {
            ClientScreens.openTimeMachine(core);
        }
        if (arrived == 580) {
            shoot(mc, "viaje_4");
            mc.setScreen(null);
            onServer(mc, player -> ((TimeMachineBlockEntity) player.serverLevel().getBlockEntity(core)).start(player, Era.QUEMADO));
        }
        if (arrived == 760 && here == Era.PANTANO) {
            shoot(mc, "c_final");
        }
        if (arrived >= 800 && here == Era.PANTANO) {
            arrived = 800;
        }
        if (arrived == 860) {
            onServer(mc, player -> look(player, 8.0, 4.0, 5.0));
        }
        if (arrived == 1100) {
            shoot(mc, "b_llegada");
        }
    }

    private static int tunnel;
    private static volatile BlockPos core;

    private static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
        mc.getSingleplayerServer().execute(() -> action.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
    }

    private static BlockPos ship(ServerPlayer player) {
        return Fleet.get(player.server).of(player.getUUID()).pos();
    }

    /** Se para a esa distancia del núcleo, mirándolo. */
    private static void look(ServerPlayer player, double x, double y, double z) {
        BlockPos center = ship(player);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        float yaw = (float) Math.toDegrees(Math.atan2(x, -z));
        float pitch = (float) Math.toDegrees(Math.atan2(y - 0.5, Math.hypot(x, z)));
        player.connection.teleport(center.getX() + 0.5 + x, center.getY() + y, center.getZ() + 0.5 + z, yaw, pitch);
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
        if (ticks == WAIT) {
            shoot(mc, SCENE + "_a");
            mc.getSingleplayerServer().execute(() -> look(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst(), 135.0F));
        }
        if (ticks == WAIT + 300) {
            shoot(mc, SCENE + "_b");
        }
        if (ticks == WAIT + 310) {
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

    /** Vuela al bioma pedido, un poco adentro del borde. */
    private static void visit(MinecraftServer server) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, SCENE.startsWith("final") ? "kawas_coast" : SCENE));
        ServerLevel past = server.getLevel(Era.with(key).dimension);
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        past.setDayTime(3500);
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

    private static boolean inside(ServerLevel past, ResourceKey<Biome> key, int x, int z) {
        for (int[] step : new int[][] {{0, 0}, {48, 0}, {-48, 0}, {0, 48}, {0, -48}}) {
            if (!past.getNoiseBiome(x + step[0] >> 2, 20, z + step[1] >> 2).is(key)) {
                return false;
            }
        }
        return past.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState()) > 63;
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
        // El pantano se entiende desde adentro, no desde las copas.
        boolean low = SCENE.equals("coal_swamp") || SCENE.equals("burnt_upland") || SCENE.equals("polar_forest");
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

    private static void shoot(Minecraft mc, String name) throws Exception {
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
