package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.DnaExtractorBlockEntity;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.item.GrowthSerumItem;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedAnimations;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class GigantesTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    /** Lugar de salida en el recinto grande. */
    private static final BlockPos OPEN = new BlockPos(8, 1, 4);

    @GameTest(template = "prueba_vacia")
    public static void soloSeMontaUnClonCompletoYConfiado(GameTestHelper helper) {
        for (Species species : Species.values()) {
            Dinosaur dino = helper.spawnWithNoFreeWill(species.type(), POS);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertFalse(dino.isRideable(), "Un salvaje no se monta: " + species);
            dino.becomeClone(0);
            dino.imprint(player);
            dino.addTrust(100);
            helper.assertFalse(dino.isRideable(), "Un clon de fósil no se monta: " + species);
            dino.becomeClone(100);
            helper.assertTrue(dino.isRideable() == List.of(Species.AMARGASAURUS, Species.CARNOTAURUS, Species.PATAGOTITAN).contains(species), "Montura mal definida: " + species);
            dino.setBaby(true);
            helper.assertFalse(dino.isRideable(), "Una cría no se monta: " + species);
            dino.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void crecenDeAPoco(GameTestHelper helper) {
        for (Species species : Species.values()) {
            Dinosaur dino = helper.spawnWithNoFreeWill(species.type(), POS);
            float adult = dino.getBbHeight();
            dino.setBaby(true);
            float hatchling = dino.getBbHeight();
            dino.setAge(-species.growthTicks / 2);
            float young = dino.getBbHeight();
            helper.assertTrue(Math.abs(hatchling - adult * species.hatchScale) < 0.05F, species + " nace de " + hatchling);
            helper.assertTrue(young > hatchling * 1.2F && young < adult * 0.8F, species + " joven mide " + young + " de " + adult);
            dino.setBaby(true);
            dino.becomeClone(100);
            for (int i = 1; i <= 4; i++) {
                helper.assertTrue(dino.isBaby(), species + " llegó a adulto con " + (i - 1) + " sueros");
                GrowthSerumItem.apply(dino, false);
            }
            GrowthSerumItem.apply(dino, false);
            helper.assertTrue(dino.getTrust() == Dinosaur.MAX_TRUST, species + " no completó la confianza");
            helper.assertTrue(dino.getBbHeight() == adult && !dino.isBaby(), species + " no llegó a adulto");
            dino.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void elExtractorSeparaLasEspecies(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DNA_EXTRACTOR.get());
        DnaExtractorBlockEntity machine = helper.getBlockEntity(POS);
        for (Species species : Species.values()) {
            for (int i = 0; i < 3; i++) {
                machine.insert(new ItemStack(ModItems.AMBER.get()));
                helper.assertTrue(machine.insert(ModItems.bone(species, FossilBone.RIBS, BoneCondition.INTACT)), "No aceptó " + species);
                for (int t = 0; t < DnaExtractorBlockEntity.PROCESS_TICKS; t++) {
                    DnaExtractorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(POS), machine.getBlockState(), machine);
                }
            }
        }
        CompoundTag saved = machine.saveWithoutMetadata(helper.getLevel().registryAccess());
        machine.loadWithComponents(saved, helper.getLevel().registryAccess());
        for (Species species : Species.values()) {
            helper.assertTrue(machine.storedDna(species) == 75, species + " tiene " + machine.storedDna(species));
            helper.assertItemEntityNotPresent(ModItems.dna(species), POS, 3.0);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void lasPuasLastimanYLaCargaSeGuarda(GameTestHelper helper) {
        Amargasaurus dino = helper.spawnWithNoFreeWill(ModEntities.AMARGASAURUS.get(), POS);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, POS);
        float before = husk.getHealth();
        dino.hurt(helper.getLevel().damageSources().mobAttack(husk), 2.0F);
        helper.assertTrue(husk.getHealth() < before, "Las púas no lastimaron");
        husk.discard();
        dino.becomeClone(100);
        dino.equipChest();
        dino.getCargo().setItem(5, new ItemStack(Items.DIAMOND, 7));
        CompoundTag tag = new CompoundTag();
        dino.addAdditionalSaveData(tag);
        Amargasaurus copy = ModEntities.AMARGASAURUS.get().create(helper.getLevel());
        copy.readAdditionalSaveData(tag);
        helper.assertTrue(copy.hasChest() && copy.getCargo().getItem(5).getCount() == 7, "Se perdió la carga");
        dino.kill();
        helper.assertItemEntityPresent(Items.DIAMOND, POS, 4.0);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "embestida", timeoutTicks = 260)
    public static void alChocarQuedaAturdido(GameTestHelper helper) {
        for (int x = 0; x <= 16; x++) {
            for (int y = 1; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 16), Blocks.STONE);
            }
        }
        Carnotaurus dino = helper.spawnWithNoFreeWill(ModEntities.CARNOTAURUS.get(), OPEN);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(8, 1, 9));
        float before = sheep.getHealth();
        // Ángulo 0 es hacia el sur, donde está la pared.
        helper.runAfterDelay(5, () -> dino.startCharge(0.0F));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(sheep.getHealth() < before, "No golpeó a la oveja");
            helper.assertTrue(dino.isStunned(), "No quedó aturdido: " + dino.getAction() + " en " + helper.relativePos(dino.blockPosition()));
        });
        helper.runAfterDelay(50 + Carnotaurus.STUN_TICKS, () -> {
            helper.assertFalse(dino.isStunned(), "No se recuperó");
            helper.succeed();
        });
    }

    /** Entre dos troncos y a través del follaje tiene que seguir de largo. */
    @GameTest(template = "prueba_grande", batch = "embestida_bosque", timeoutTicks = 120)
    public static void embisteEntreLosArboles(GameTestHelper helper) {
        for (int y = 1; y <= 5; y++) {
            helper.setBlock(new BlockPos(9, y, 8), Blocks.OAK_LOG);
            helper.setBlock(new BlockPos(7, y, 12), Blocks.OAK_LOG);
            for (int x = 4; x <= 12; x++) {
                helper.setBlock(new BlockPos(x, y, 15), Blocks.OAK_LEAVES);
            }
        }
        Carnotaurus dino = helper.spawnWithNoFreeWill(ModEntities.CARNOTAURUS.get(), OPEN);
        helper.runAfterDelay(5, () -> dino.startCharge(0.0F));
        helper.onEachTick(() -> helper.assertFalse(dino.isStunned() && dino.getZ() < helper.absolutePos(new BlockPos(8, 1, 17)).getZ(), "Se chocó en " + dino.blockPosition().subtract(helper.absolutePos(BlockPos.ZERO))));
        helper.succeedWhen(() -> helper.assertTrue(dino.getZ() > helper.absolutePos(new BlockPos(8, 1, 17)).getZ(), "Todavía no pasó"));
    }

    /** Los archivos de GeckoLib se leen bien y tienen todo lo que pide el código. */
    @GameTest(template = "prueba_vacia")
    public static void lasAnimacionesSeLeen(GameTestHelper helper) throws Exception {
        JsonObject file;
        try (Reader reader = new InputStreamReader(FinalEra.class.getResourceAsStream("/assets/finalera/animations/entity/carnotaurus.animation.json"), StandardCharsets.UTF_8)) {
            file = JsonParser.parseReader(reader).getAsJsonObject();
        }
        BakedAnimations baked = KeyFramesAdapter.GEO_GSON.fromJson(file.getAsJsonObject("animations"), BakedAnimations.class);
        for (String name : List.of("idle", "walk", "run", "charge", "roar", "threat", "windup", "stun_hit", "stun", "lie", "sleep", "sit", "death", "bite")) {
            Animation animation = baked.getAnimation(name);
            helper.assertTrue(animation != null && animation.length() > 5.0 && animation.boneAnimations().length >= 3, "Animación rota: " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "caza", timeoutTicks = 700)
    public static void conHambreCaza(GameTestHelper helper) {
        Carnotaurus dino = helper.spawn(ModEntities.CARNOTAURUS.get(), OPEN);
        dino.setFood(20);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(8, 1, 14));
        helper.succeedWhen(() -> {
            helper.assertFalse(sheep.isAlive(), "La oveja sigue viva");
            helper.assertTrue(dino.getFood() > 50, "Cazó pero no comió: " + dino.getFood());
        });
    }

    @GameTest(template = "prueba_grande", batch = "noche", timeoutTicks = 2000)
    public static void montadoNoSeDuerme(GameTestHelper helper) {
        helper.getLevel().setDayTime(18000);
        Amargasaurus alone = helper.spawn(ModEntities.AMARGASAURUS.get(), new BlockPos(12, 1, 18));
        Carnotaurus mount = helper.spawn(ModEntities.CARNOTAURUS.get(), OPEN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        mount.becomeClone(100);
        mount.imprint(player);
        mount.addTrust(100);
        // Aunque ya estuviera dormido, se tiene que despertar al montarlo.
        mount.setAction(Dinosaur.Action.SLEEP);
        helper.assertTrue(player.startRiding(mount, true) && mount.getControllingPassenger() == player, "No se pudo montar");
        helper.onEachTick(() -> helper.assertFalse(mount.isSleeping(), "Se durmió con el jinete arriba"));
        helper.runAfterDelay(600, () -> helper.succeedWhen(() -> {
            helper.assertTrue(alone.isSleeping(), "El que está solo tendría que dormir de noche");
            helper.assertTrue(mount.canJump(), "No deja embestir");
            mount.handleStartJump(10);
            helper.assertTrue(mount.getAction() == Dinosaur.Action.CHARGE, "Un toque corto no embiste");
            player.stopRiding();
            helper.getLevel().setDayTime(1000);
        }));
    }

    @GameTest(template = "prueba_grande", batch = "manada", timeoutTicks = 400)
    public static void laManadaSeDefiende(GameTestHelper helper) {
        Amargasaurus first = helper.spawn(ModEntities.AMARGASAURUS.get(), OPEN);
        Amargasaurus second = helper.spawn(ModEntities.AMARGASAURUS.get(), new BlockPos(13, 1, 4));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 9));
        helper.runAfterDelay(10, () -> first.hurt(helper.getLevel().damageSources().mobAttack(husk), 2.0F));
        helper.runAfterDelay(20, () -> helper.assertTrue(first.getTarget() == husk && second.getTarget() == husk,
                "La manada no respondió: " + first.getTarget() + ", " + second.getTarget()));
        helper.succeedWhen(() -> helper.assertFalse(husk.isAlive(), "El atacante sigue vivo"));
    }
}
