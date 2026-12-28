package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Actiobates;
import io.github.yol17.finalera.entity.Diplocaulus;
import io.github.yol17.finalera.entity.Dracopristis;
import io.github.yol17.finalera.entity.Edestus;
import io.github.yol17.finalera.entity.Limnoscelis;
import io.github.yol17.finalera.entity.Meganeura;
import io.github.yol17.finalera.entity.Ophiacodon;
import io.github.yol17.finalera.entity.Stenodictya;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La fauna del bosque muerto y de su mar. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class BosqueMuertoTests {
    private static List<EntityType<? extends Mob>> all() {
        return List.of(ModEntities.OPHIACODON.get(), ModEntities.LIMNOSCELIS.get(), ModEntities.DESMATODON.get(), ModEntities.IANTHASAURUS.get(), ModEntities.IANTHODON.get(), ModEntities.PETROLACOSAURUS.get(), ModEntities.MEGANEURA.get(), ModEntities.STENODICTYA.get(), ModEntities.MEGARACHNE.get(), ModEntities.DRACOPRISTIS.get(), ModEntities.INIOPTERYX.get(), ModEntities.EDESTUS.get(), ModEntities.LISTRACANTHUS.get(), ModEntities.AMPHICENTRUM.get(), ModEntities.DIPLOCAULUS.get(), ModEntities.ACTIOBATES.get());
    }

    private static void tank(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                for (int y = 0; y < 7; y++) {
                    boolean wall = y == 0 || x == 0 || x == 16 || z == 0 || z == 24;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.GLASS : Blocks.WATER);
                }
            }
        }
    }

    @GameTest(template = "prueba_grande", batch = "fauna305", timeoutTicks = 300)
    public static void todosViven(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        for (EntityType<? extends Mob> type : all()) {
            Mob animal = helper.spawn(type, new BlockPos(8, 1, 12));
            for (int i = 0; i < 40; i++) {
                animal.tick();
            }
            helper.assertTrue(animal.isAlive(), "Se murió solo: " + type);
            animal.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "acechado", timeoutTicks = 900)
    public static void elOphiacodonAtacaPorLaEspalda(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Ophiacodon hunter = helper.spawn(ModEntities.OPHIACODON.get(), new BlockPos(8, 1, 20));
        ServerPlayer player = CarboniferoTests.visitor(helper, 8.5, 1.0, 8.5);
        boolean[] patient = {true};
        helper.onEachTick(() -> {
            if (player.isRemoved()) {
                return;
            }
            // Los primeros diez segundos lo mira; después le da la espalda.
            double x = hunter.getX() - player.getX();
            double z = hunter.getZ() - player.getZ();
            float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F;
            if (helper.getTick() > 200) {
                yaw += 180.0F;
            } else {
                patient[0] &= hunter.getTarget() == null;
            }
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 200, "Todavía lo está mirando");
            // El jugador de prueba cuenta como creativo para la mordida del juego: alcanza con que se le tire encima.
            helper.assertTrue(hunter.getTarget() == player, "No atacó: a " + hunter.distanceTo(player) + ", objetivo " + hunter.getTarget() + ", lo mira " + hunter.watchedBy(player));
            CarboniferoTests.leave(helper, player);
            helper.assertTrue(patient[0], "Atacó de frente");
        });
    }

    /** Al nacer en el mundo cada uno sale de su tamaño, y de vez en cuando aparece un Ophiacodon enorme. */
    @GameTest(template = "prueba_grande", batch = "tamanos", timeoutTicks = 100)
    public static void cadaAnimalTieneSuTamano(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(8, 1, 12));
        java.util.Set<Double> sizes = new java.util.HashSet<>();
        int huge = 0;
        for (int i = 0; i < 400; i++) {
            Ophiacodon one = ModEntities.OPHIACODON.get().create(level);
            one.moveTo(pos, 0.0F, 0.0F);
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            double size = one.getScale();
            sizes.add(size);
            if (size > 1.15) {
                huge++;
                helper.assertTrue(one.getMaxHealth() > 44.0F && one.getHealth() == one.getMaxHealth() && one.getBbWidth() > 1.15F, "El enorme no es más fuerte: " + one.getHealth() + ", ancho " + one.getBbWidth());
            } else {
                helper.assertTrue(size >= 0.88 && size <= 1.1 + 1.0E-6 && one.getMaxHealth() == 36.0F, "Tamaño raro: " + size);
            }
            // Al guardar y volver a cargar sigue igual.
            Ophiacodon back = ModEntities.OPHIACODON.get().create(level);
            back.load(one.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(Math.abs(back.getScale() - size) < 1.0E-5, "Cambió de tamaño al cargar: " + size + " y " + back.getScale());
        }
        helper.assertTrue(sizes.size() > 50 && huge > 20 && huge < 90, "Tamaños distintos " + sizes.size() + ", enormes " + huge);
        helper.succeed();
    }

    /** Se tapa en el fondo, y cuando le falta aire sale, sube, respira y sigue vivo. */
    @GameTest(template = "prueba_grande", batch = "enterrado", timeoutTicks = 1200)
    public static void elDiplocaulusSeEntierraYSubeARespirar(GameTestHelper helper) {
        tank(helper);
        for (int x = 1; x < 16; x++) {
            for (int z = 1; z < 24; z++) {
                helper.setBlock(new BlockPos(x, 6, z), Blocks.AIR);
            }
        }
        Diplocaulus diver = helper.spawn(ModEntities.DIPLOCAULUS.get(), new BlockPos(8, 3, 12));
        diver.sleepy();
        boolean[] buried = new boolean[1];
        helper.onEachTick(() -> {
            if (!buried[0] && diver.isBuried()) {
                buried[0] = true;
                diver.setAirSupply(200);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(buried[0], "No se enterró; está en " + helper.relativePos(diver.blockPosition()));
            helper.assertTrue(diver.isAlive() && diver.getHealth() == diver.getMaxHealth(), "Se ahogó");
            helper.assertTrue(!diver.isBuried() && diver.getAirSupply() > diver.getMaxAirSupply() / 2, "No subió a respirar; aire " + diver.getAirSupply() + ", en " + helper.relativePos(diver.blockPosition()));
        });
    }

    @GameTest(template = "prueba_grande", batch = "orilla", timeoutTicks = 600)
    public static void elActiobatesCazaBichos(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Actiobates hunter = helper.spawn(ModEntities.ACTIOBATES.get(), new BlockPos(8, 1, 14));
        Mob prey = helper.spawnWithNoFreeWill(ModEntities.EOPHRYNUS.get(), new BlockPos(8, 1, 10));
        hunter.setTarget(prey);
        helper.succeedWhen(() -> helper.assertTrue(prey.isDeadOrDying() || prey.getHealth() < prey.getMaxHealth(), "No lo mordió; está a " + hunter.distanceTo(prey)));
    }

    @GameTest(template = "prueba_grande", batch = "carrona", timeoutTicks = 600)
    public static void elLimnoscelisPrefiereLaCarneTirada(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Limnoscelis scavenger = helper.spawn(ModEntities.LIMNOSCELIS.get(), new BlockPos(8, 1, 16));
        helper.spawnItem(ModItems.RAW_MEAT.get(), 8.5F, 1.2F, 8.5F);
        helper.succeedWhen(() -> helper.assertTrue(scavenger.isFull(), "No comió; está en " + scavenger.position()));
    }

    @GameTest(template = "prueba_grande", batch = "caceria", timeoutTicks = 900)
    public static void laMeganeuraCazaEnElAire(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Meganeura hunter = helper.spawn(ModEntities.MEGANEURA.get(), new BlockPos(8, 3, 6));
        Stenodictya prey = helper.spawn(ModEntities.STENODICTYA.get(), new BlockPos(8, 3, 14));
        helper.succeedWhen(() -> {
            if (hunter.getTarget() == null && prey.isAlive()) {
                hunter.setTarget(prey);
            }
            helper.assertTrue(!prey.isAlive() || prey.getHealth() < prey.getMaxHealth(), "No la alcanzó, a " + hunter.distanceTo(prey));
        });
    }

    @GameTest(template = "prueba_grande", batch = "bote", timeoutTicks = 900)
    public static void elEdestusParteElBote(GameTestHelper helper) {
        tank(helper);
        Edestus giant = helper.spawn(ModEntities.EDESTUS.get(), new BlockPos(8, 2, 6));
        BlockPos at = helper.absolutePos(new BlockPos(8, 7, 18));
        Boat boat = new Boat(helper.getLevel(), at.getX() + 0.5, at.getY() - 0.2, at.getZ() + 0.5);
        helper.getLevel().addFreshEntity(boat);
        ServerPlayer player = CarboniferoTests.visitor(helper, 8.5, 7.0, 18.5);
        player.startRiding(boat, true);
        helper.succeedWhen(() -> {
            helper.assertFalse(boat.isAlive(), "El bote sigue entero, a " + giant.distanceTo(boat) + ", con " + boat.getPassengers());
            CarboniferoTests.leave(helper, player);
        });
    }

    @GameTest(template = "prueba_grande", batch = "espinas", timeoutTicks = 100)
    public static void lasEspinasPinchan(GameTestHelper helper) {
        tank(helper);
        Dracopristis shark = helper.spawn(ModEntities.DRACOPRISTIS.get(), new BlockPos(8, 3, 12));
        Mob brave = helper.spawnWithNoFreeWill(ModEntities.ORTHACANTHUS.get(), new BlockPos(8, 3, 14));
        shark.hurt(helper.getLevel().damageSources().mobAttack(brave), 1.0F);
        helper.assertTrue(brave.getHealth() < brave.getMaxHealth(), "No se pinchó");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "poblar305", timeoutTicks = 6000)
    public static void elBosqueMuertoYSuMarTienenLugar(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        Map<String, Integer> fits = new TreeMap<>();
        int lilies = 0;
        for (ResourceKey<Biome> key : List.of(ModBiomes.BURNT_UPLAND, ModBiomes.LAST_REFUGE, ModBiomes.CRINOID_SEA)) {
            MobSpawnSettings spawns = past.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key).getMobSettings();
            BlockPos center = PasadoTests.find(helper, past, key);
            var random = past.getRandom();
            for (int i = 0; i < 4000; i++) {
                int x = center.getX() + random.nextInt(128) - 64;
                int z = center.getZ() + random.nextInt(128) - 64;
                past.getChunk(x >> 4, z >> 4);
                BlockPos top = new BlockPos(x, past.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                for (MobCategory category : MobCategory.values()) {
                    for (MobSpawnSettings.SpawnerData data : spawns.getMobs(category).unwrap()) {
                        helper.assertTrue(data.type.getCategory() == category, data.type + " está anotado como " + category);
                        boolean swims = category == MobCategory.WATER_CREATURE || category == MobCategory.WATER_AMBIENT;
                        BlockPos spot = swims ? top.below() : top;
                        if (SpawnPlacements.isSpawnPositionOk(data.type, past, spot) && SpawnPlacements.checkSpawnRules(data.type, past, MobSpawnType.NATURAL, spot, random)) {
                            fits.merge(BuiltInRegistries.ENTITY_TYPE.getKey(data.type).getPath(), 1, Integer::sum);
                        }
                    }
                }
                if (key == ModBiomes.CRINOID_SEA) {
                    for (BlockPos pos = top.below(); pos.getY() > top.getY() - 40 && !past.getFluidState(pos).isEmpty(); pos = pos.below()) {
                        lilies += past.getBlockState(pos).is(ModBlocks.CRINOID.get()) ? 1 : 0;
                    }
                }
            }
        }
        System.out.println("BIOMA a lugares para la fauna de 305: " + fits + "; lirios " + lilies);
        helper.assertTrue(lilies > 100, "Mar pelado: " + lilies);
        for (EntityType<? extends Mob> type : all()) {
            // Ese es de la parada anterior.
            if (type != ModEntities.AMPHICENTRUM.get()) {
                helper.assertTrue(fits.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), 0) > 0, "No tiene dónde aparecer: " + type + " " + fits);
            }
        }
        helper.succeed();
    }
}
