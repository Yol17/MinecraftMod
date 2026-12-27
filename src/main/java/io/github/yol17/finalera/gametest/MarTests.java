package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.SeabedBlock;
import io.github.yol17.finalera.entity.Goniatite;
import io.github.yol17.finalera.entity.Orthocone;
import io.github.yol17.finalera.entity.Trilobite;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El mar del Carbonífero. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class MarTests {
    private static void tank(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                for (int y = 0; y < 7; y++) {
                    boolean wall = y == 0 || x == 0 || x == 16 || z == 0 || z == 24;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
    }

    @GameTest(template = "prueba_grande", batch = "mar1", timeoutTicks = 500)
    public static void losDelMarNoSeAhogan(GameTestHelper helper) {
        tank(helper);
        List<Mob> all = List.of(helper.spawn(ModEntities.GONIATITE.get(), new BlockPos(4, 3, 6)), helper.spawn(ModEntities.TRILOBITE.get(), new BlockPos(12, 4, 20)),
                helper.spawn(ModEntities.STETHACANTHUS.get(), new BlockPos(8, 4, 12)));
        // Que no se coman entre ellos: acá solo se mira que respiren.
        ((Goniatite) all.get(0)).setInvulnerable(true);
        helper.runAfterDelay(400, () -> {
            for (Mob one : all) {
                helper.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth(), "Le hizo mal el agua a " + one);
            }
            helper.assertTrue(all.get(1).onGround(), "El trilobite no bajó al fondo: " + helper.relativePos(all.get(1).blockPosition()));
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "mar2", timeoutTicks = 400)
    public static void elGoniatiteSeCierra(GameTestHelper helper) {
        tank(helper);
        Goniatite one = helper.spawn(ModEntities.GONIATITE.get(), new BlockPos(8, 5, 12));
        helper.runAfterDelay(5, () -> {
            one.hurt(helper.getLevel().damageSources().generic(), 1.0F);
            helper.assertTrue(one.isShut() && "hide".equals(one.pose()), "No se cerró");
            one.invulnerableTime = 0;
            float before = one.getHealth();
            one.hurt(helper.getLevel().damageSources().mobAttack(one), 4.0F);
            helper.assertTrue(Math.abs(before - one.getHealth() - 1.0F) < 0.01F, "La concha no lo cubre: perdió " + (before - one.getHealth()));
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(one.isAlive() && !one.isShut(), "No volvió a abrirse");
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "mar3", timeoutTicks = 900)
    public static void elNautiloideoBuscaTrilobites(GameTestHelper helper) {
        tank(helper);
        Orthocone hunter = helper.spawn(ModEntities.ORTHOCONE.get(), new BlockPos(8, 3, 18));
        Trilobite prey = helper.spawn(ModEntities.TRILOBITE.get(), new BlockPos(8, 1, 6));
        boolean[] curled = new boolean[1];
        helper.onEachTick(() -> curled[0] |= prey.isLow());
        helper.succeedWhen(() -> {
            if (hunter.getTarget() == null && prey.isAlive() && !prey.isLow()) {
                hunter.setTarget(prey);
            }
            helper.assertTrue(curled[0], "No lo alcanzó o no se enroscó, a " + hunter.distanceTo(prey) + ", vida " + prey.getHealth());
        });
    }

    @GameTest(template = "prueba_grande", batch = "mar4", timeoutTicks = 100)
    public static void laEscafandraYElErizo(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Mob dummy = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 12));
        dummy.setItemSlot(EquipmentSlot.HEAD, ModItems.DIVER_HELMET.toStack());
        Mob walker = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 1, 6));
        helper.setBlock(new BlockPos(4, 1, 6), ModBlocks.SEA_URCHIN.get());
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(dummy.getAttributeValue(Attributes.OXYGEN_BONUS) == 6.0 && dummy.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) > 0.3
                    && dummy.getArmorValue() > EntityType.ZOMBIE.create(helper.getLevel()).getArmorValue(), "La escafandra no da lo que promete: " + dummy.getAttributeValue(Attributes.OXYGEN_BONUS));
            helper.assertTrue(walker.getHealth() < walker.getMaxHealth(), "El erizo no pincha");
            helper.succeed();
        });
    }

    /** El mar playo tiene arrecifes; el océano es hondo; y cada especie tiene dónde aparecer. */
    @GameTest(template = "prueba_vacia", batch = "mar5", timeoutTicks = 12000)
    public static void elFondoEstaPoblado(GameTestHelper helper) {
        Map<String, Integer> fits = new TreeMap<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            for (ResourceKey<Biome> key : era == Era.PANTANO ? List.of(ModBiomes.PANTHALASSA) : List.of(ModBiomes.CRINOID_SEA, ModBiomes.PANTHALASSA)) {
                BlockPos center = PasadoTests.find(helper, past, key);
                MobSpawnSettings spawns = past.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key).getMobSettings();
                Map<String, Integer> blocks = new TreeMap<>();
                int columns = 0;
                int deep = 0;
                for (int x = center.getX() - 64; x < center.getX() + 64; x++) {
                    for (int z = center.getZ() - 64; z < center.getZ() + 64; z++) {
                        past.getChunk(x >> 4, z >> 4);
                        BlockPos surface = new BlockPos(x, past.getSeaLevel() - 1, z);
                        if (!past.getBiome(surface).is(key) || past.getFluidState(surface).isEmpty()) {
                            continue;
                        }
                        int floor = past.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                        columns++;
                        deep += past.getSeaLevel() - floor;
                        for (int y = floor - 3; y < Math.min(floor + 8, past.getSeaLevel()); y++) {
                            Block block = past.getBlockState(new BlockPos(x, y, z)).getBlock();
                            if (block instanceof SeabedBlock || block == ModBlocks.CRINOID.get() || block == ModBlocks.CHAETETID.get() || block == ModBlocks.FUSULINID_LIMESTONE.get()) {
                                blocks.merge(BuiltInRegistries.BLOCK.getKey(block).getPath(), 1, Integer::sum);
                            }
                        }
                        for (MobCategory category : List.of(MobCategory.WATER_AMBIENT, MobCategory.WATER_CREATURE)) {
                            for (MobSpawnSettings.SpawnerData data : spawns.getMobs(category).unwrap()) {
                                helper.assertTrue(data.type.getCategory() == category, data.type + " está anotado como " + category);
                                if (SpawnPlacements.isSpawnPositionOk(data.type, past, surface) && SpawnPlacements.checkSpawnRules(data.type, past, MobSpawnType.NATURAL, surface, past.getRandom())) {
                                    fits.merge(BuiltInRegistries.ENTITY_TYPE.getKey(data.type).getPath(), 1, Integer::sum);
                                }
                            }
                        }
                    }
                }
                System.out.println("BIOMA a mar " + era.millions + " " + key.location().getPath() + " en " + center.toShortString() + ": columnas " + columns + ", hondo medio " + (columns == 0 ? 0 : deep / columns) + ", " + blocks);
                helper.assertTrue(columns > 3000, "Poco mar en " + key.location() + ": " + columns);
                if (key == ModBiomes.CRINOID_SEA) {
                    for (String name : List.of("phylloid_algae", "horn_coral", "bryozoan", "brachiopods", "sea_urchin", "crinoid", "chaetetid", "fusulinid_limestone")) {
                        helper.assertTrue(blocks.getOrDefault(name, 0) > 10, "Falta " + name + " en el mar playo: " + blocks);
                    }
                } else {
                    helper.assertTrue(deep / columns > 20, "El océano quedó playo: " + deep / columns);
                }
            }
        }
        for (String name : List.of("goniatite", "trilobite", "orthocone", "stethacanthus", "edestus")) {
            helper.assertTrue(fits.getOrDefault(name, 0) > 0, "No tiene dónde aparecer: " + name + " " + fits);
        }
        helper.succeed();
    }
}
