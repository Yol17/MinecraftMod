package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class YacimientoTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    @GameTest(template = "prueba_vacia")
    public static void elPincelSacaCadaHueso(GameTestHelper helper) {
        List<DeferredItem<Item>> bones = List.of(ModItems.GASPARINISAURA_SKULL, ModItems.GASPARINISAURA_SPINE,
                ModItems.GASPARINISAURA_RIBS, ModItems.GASPARINISAURA_LEG, ModItems.GASPARINISAURA_TAIL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (DeferredItem<Item> bone : bones) {
            helper.setBlock(POS, ModBlocks.FOSSIL_SEDIMENT.get());
            BrushableBlockEntity brushable = helper.getBlockEntity(POS);
            brushable.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "archaeology/" + bone.getId().getPath())), 0L);
            long time = helper.getLevel().getGameTime();
            boolean done = false;
            for (int i = 0; i < 20 && !done; i++) {
                done = brushable.brush(time + i * 10L, player, Direction.UP);
            }
            helper.assertTrue(done, "El pincel no terminó de limpiar " + bone.getId());
            helper.assertBlockPresent(ModBlocks.SEDIMENT.get(), POS);
            helper.assertItemEntityPresent(bone.get(), POS, 3.0);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void romperloDejaUnFosilRoto(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.FOSSIL_SEDIMENT.get());
        helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
        helper.assertItemEntityPresent(ModItems.BONE_FRAGMENT.get(), POS, 3.0);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void elYacimientoSeGenera(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(POS).offset(64, 0, 64);
        int chunkX = center.getX() >> 4;
        int chunkZ = center.getZ() >> 4;
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setChunkForced(chunkX + x, chunkZ + z, true);
            }
        }
        helper.runAfterDelay(60, () -> {
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level),
                    "place structure finalera:gasparinisaura_site " + center.getX() + " " + center.getY() + " " + center.getZ());
            int fossils = 0;
            int exposed = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-24, -12, -24), center.offset(24, 12, 24))) {
                if (level.getBlockState(pos).is(ModBlocks.FOSSIL_SEDIMENT.get())) {
                    fossils++;
                    if (level.getBlockState(pos.above()).isAir()) {
                        exposed++;
                    }
                    if (!(level.getBlockEntity(pos) instanceof BrushableBlockEntity be)
                            || !be.saveWithoutMetadata(level.registryAccess()).getString("LootTable").startsWith("finalera:")) {
                        helper.fail("Un fósil del yacimiento no guarda ningún hueso");
                    }
                }
            }
            helper.assertTrue(fossils >= 2 && fossils <= 5, "Fósiles encontrados: " + fossils);
            helper.assertTrue(exposed >= 1, "No asoma ningún fósil en la superficie");
            helper.succeed();
        });
    }
}
