package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.DnaExtractorBlockEntity;
import io.github.yol17.finalera.block.entity.IncubatorBlockEntity;
import io.github.yol17.finalera.entity.Gasparinisaura;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClonacionTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    private static Gasparinisaura spawn(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.GASPARINISAURA.get(), POS);
    }

    @GameTest(template = "prueba_vacia")
    public static void cuatroHuesosIntactosDanUnaMuestra(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DNA_EXTRACTOR.get());
        DnaExtractorBlockEntity machine = helper.getBlockEntity(POS);
        ItemStack bone = ModItems.bone(Species.GASPARINISAURA, FossilBone.SKULL, BoneCondition.INTACT);
        helper.assertFalse(machine.insert(bone), "Funcionó sin ámbar");
        for (int i = 0; i < 4; i++) {
            helper.assertItemEntityNotPresent(ModItems.dna(Species.GASPARINISAURA), POS, 3.0);
            helper.assertTrue(machine.insert(new ItemStack(ModItems.AMBER.get())), "No aceptó ámbar");
            helper.assertTrue(machine.insert(bone), "No aceptó el hueso " + i);
            helper.assertFalse(machine.insert(bone), "Aceptó un hueso estando ocupado");
            for (int t = 0; t < DnaExtractorBlockEntity.PROCESS_TICKS; t++) {
                DnaExtractorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(POS), machine.getBlockState(), machine);
            }
        }
        helper.assertItemEntityPresent(ModItems.dna(Species.GASPARINISAURA), POS, 3.0);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void elHuevoSoloNaceConCalor(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.INCUBATOR.get());
        IncubatorBlockEntity machine = helper.getBlockEntity(POS);
        helper.assertTrue(machine.insert(ModItems.egg(Species.GASPARINISAURA, 0)), "No aceptó el huevo");
        for (int t = 0; t <= IncubatorBlockEntity.HATCH_TICKS; t++) {
            IncubatorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(POS), machine.getBlockState(), machine);
        }
        helper.assertEntityNotPresent(ModEntities.GASPARINISAURA.get());
        helper.setBlock(POS.below(), Blocks.MAGMA_BLOCK);
        for (int t = 0; t <= IncubatorBlockEntity.HATCH_TICKS; t++) {
            IncubatorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(POS), machine.getBlockState(), machine);
        }
        Gasparinisaura baby = helper.findOneEntity(ModEntities.GASPARINISAURA.get());
        helper.assertTrue(baby.isBaby() && baby.isClone(), "Tenía que nacer una cría clonada");
        helper.assertTrue(baby.getScale() < 1.0F && !baby.canHaveYoung(), "Un clon de fósil es chico y no tiene crías");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void elSalvajeNuncaSeDomestica(GameTestHelper helper) {
        Gasparinisaura wild = spawn(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        wild.imprint(player);
        for (int i = 0; i < 50; i++) {
            wild.setFood(10);
            wild.feed(player, new ItemStack(Items.APPLE));
        }
        helper.assertFalse(wild.isTame(), "Se domesticó un salvaje");
        helper.assertTrue(wild.getTrust() == Gasparinisaura.WILD_TRUST_CAP, "Confianza: " + wild.getTrust());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void elClonSeVinculaYSeGuarda(GameTestHelper helper) {
        Gasparinisaura clone = spawn(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        clone.becomeClone(100);
        clone.imprint(player);
        helper.assertTrue(player.getUUID().equals(clone.getOwnerUUID()), "No reconoció al jugador");
        helper.assertTrue(clone.getTrust() >= Gasparinisaura.TRUST_FOLLOW, "Recién nacido no sigue a su dueño");
        int before = clone.getTrust();
        helper.assertTrue(clone.pet() && clone.getTrust() > before, "La caricia no sumó confianza");
        helper.assertFalse(clone.pet(), "Las caricias seguidas no deben sumar");
        for (int i = 0; i < 10; i++) {
            clone.setFood(10);
            clone.feed(player, new ItemStack(Items.APPLE));
        }
        helper.assertTrue(clone.getTrust() >= Gasparinisaura.TRUST_OBEY, "Confianza: " + clone.getTrust());
        CompoundTag tag = new CompoundTag();
        clone.addAdditionalSaveData(tag);
        Gasparinisaura copy = ModEntities.GASPARINISAURA.get().create(helper.getLevel());
        copy.readAdditionalSaveData(tag);
        helper.assertTrue(copy.isClone() && copy.getTrust() == clone.getTrust() && copy.getGenome() == 100
                && player.getUUID().equals(copy.getOwnerUUID()), "Se perdieron datos al guardar");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void lasCriasHeredanSerClones(GameTestHelper helper) {
        Gasparinisaura a = spawn(helper);
        Gasparinisaura b = spawn(helper);
        helper.assertFalse(((Gasparinisaura) a.getBreedOffspring(helper.getLevel(), b)).isClone(), "Dos salvajes dieron un clon");
        a.becomeClone(100);
        helper.assertFalse(((Gasparinisaura) a.getBreedOffspring(helper.getLevel(), b)).isClone(), "Un salvaje y un clon dieron un clon");
        b.becomeClone(100);
        helper.assertTrue(((Gasparinisaura) a.getBreedOffspring(helper.getLevel(), b)).isClone(), "Dos clones dieron un salvaje");
        helper.succeed();
    }

    // En su propia tanda: suelto, se puede cruzar con los cazadores de otra prueba.
    @GameTest(template = "prueba_vacia", batch = "vida", timeoutTicks = 260)
    public static void viveSinFallar(GameTestHelper helper) {
        Gasparinisaura free = helper.spawn(ModEntities.GASPARINISAURA.get(), POS);
        free.setFood(10);
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(free.isAlive(), "Se murió solo");
            helper.succeed();
        });
    }
}
