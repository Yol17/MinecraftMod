package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.BurningTorchBlock;
import io.github.yol17.finalera.light.AmberGlow;
import io.github.yol17.finalera.light.Flames;
import io.github.yol17.finalera.light.HeldLight;
import io.github.yol17.finalera.light.TorchFire;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El farol de ámbar, las antorchas del Carbonífero y las llamas. Lo que se ve en pantalla lo revisa la escena «cueva» del fotógrafo. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class LuzTests {
    @GameTest(template = "prueba_grande", batch = "luz_farol", timeoutTicks = 200)
    public static void seSabeSiLlegaLaLuzDelFarol(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CarboniferoTests.floor(helper);
        BlockPos ore = new BlockPos(9, 2, 12);
        BlockPos lantern = new BlockPos(4, 2, 12);
        BlockPos at = helper.absolutePos(ore);
        helper.setBlock(ore, Blocks.STONE);
        helper.assertFalse(AmberGlow.isLit(level, at), "Iluminado sin farol");
        helper.setBlock(new BlockPos(9, 3, 12), Blocks.TORCH);
        helper.assertFalse(AmberGlow.isLit(level, at), "Una antorcha no es un farol");
        helper.setBlock(lantern, ModBlocks.AMBER_LANTERN.get());
        helper.assertTrue(AmberGlow.brightness(level, at) == 10, "A cinco bloques da " + AmberGlow.brightness(level, at));
        for (int y = 1; y < 8; y++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
            }
        }
        helper.assertFalse(AmberGlow.isLit(level, at), "La luz atravesó la pared");
        ServerPlayer player = CarboniferoTests.visitor(helper, 9.5, 1.0, 8.5);
        helper.assertFalse(AmberGlow.isLit(level, at), "Iluminado por un jugador sin farol");
        player.setItemInHand(InteractionHand.OFF_HAND, ModItems.AMBER_LANTERN.toStack());
        helper.assertTrue(AmberGlow.isLit(level, at), "No cuenta el farol de la otra mano");
        helper.assertTrue(HeldLight.of(player) == 15, "El farol alumbra " + HeldLight.of(player));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.assertFalse(AmberGlow.isLit(level, at), "Quedó iluminado al guardar el farol");
        CarboniferoTests.leave(helper, player);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "luz_llamas", timeoutTicks = 200)
    public static void lasLlamasAbiertasSeEncuentran(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CarboniferoTests.floor(helper);
        BlockPos gas = new BlockPos(8, 2, 12);
        BlockPos beside = new BlockPos(9, 2, 12);
        BlockPos at = helper.absolutePos(gas);
        helper.assertFalse(Flames.isNear(level, at, 1), "Hay una llama de más");
        helper.setBlock(beside.below(), Blocks.STONE);
        for (BlockState flame : List.of(Blocks.TORCH.defaultBlockState(), ModBlocks.BURNING_TORCH.get().defaultBlockState(), Blocks.CAMPFIRE.defaultBlockState(),
                Blocks.FIRE.defaultBlockState(), Blocks.LAVA.defaultBlockState())) {
            helper.setBlock(beside, flame);
            helper.assertTrue(Flames.isNear(level, at, 1), "No cuenta como llama: " + flame);
        }
        for (BlockState calm : List.of(ModBlocks.AMBER_LANTERN.get().defaultBlockState(), ModBlocks.BURNT_TORCH.get().defaultBlockState(),
                Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false), Blocks.AIR.defaultBlockState())) {
            helper.setBlock(beside, calm);
            helper.assertFalse(Flames.isNear(level, at, 1), "No es una llama: " + calm);
        }
        ServerPlayer player = CarboniferoTests.visitor(helper, 9.5, 1.0, 12.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.AMBER_LANTERN.toStack());
        helper.assertFalse(Flames.isNear(level, at, 1), "El farol en la mano no es una llama");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        helper.assertTrue(Flames.isNear(level, at, 1), "No vio la antorcha en la mano");
        player.moveTo(player.getX() + 5.0, player.getY(), player.getZ());
        helper.assertFalse(Flames.isNear(level, at, 1), "La vio desde lejos");
        CarboniferoTests.leave(helper, player);
        helper.succeed();
    }

    /** Pone una antorcha sobre piedra, como la pondría un jugador. Devuelve dónde quedó. */
    private static BlockPos place(ServerLevel level, BlockPos base) {
        level.getChunk(base);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, -1, -2), base.offset(2, 3, 2))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL);
        ItemStack torches = new ItemStack(Items.TORCH, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, torches);
        torches.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(base).add(0.0, 0.5, 0.0), Direction.UP, base, false)));
        return base.above();
    }

    private static void click(ServerLevel level, BlockPos pos, ItemStack stack) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest(template = "prueba_grande", batch = "luz_antorcha", timeoutTicks = 1200)
    public static void laAntorchaSeConsumeEnElCarbonifero(GameTestHelper helper) {
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            BlockPos torch = place(past, new BlockPos(8, 200, 8));
            helper.assertTrue(past.getBlockState(torch).is(ModBlocks.BURNING_TORCH.get()), "En " + era + " quedó " + past.getBlockState(torch));
            helper.assertTrue(past.getBlockTicks().hasScheduledTick(torch, ModBlocks.BURNING_TORCH.get()), "Nadie la va a apagar");
            int first = past.getBlockState(torch).getLightEmission(past, torch);
            int last = first;
            for (int i = 0; i <= BurningTorchBlock.LAST; i++) {
                last = past.getBlockState(torch).getLightEmission(past, torch);
                past.getBlockState(torch).tick(past, torch, past.random);
            }
            helper.assertTrue(first == 15 && last == 7, "La luz fue de " + first + " a " + last);
            helper.assertTrue(past.getBlockState(torch).is(ModBlocks.BURNT_TORCH.get()), "No se apagó: " + past.getBlockState(torch));
            for (ItemStack fuel : List.of(new ItemStack(Items.COAL, 2), new ItemStack(Items.CHARCOAL, 2), ModItems.TAR.toStack(2))) {
                past.setBlockAndUpdate(torch, ModBlocks.BURNT_TORCH.get().defaultBlockState());
                click(past, torch, fuel);
                helper.assertTrue(past.getBlockState(torch).is(ModBlocks.BURNING_TORCH.get()) && fuel.getCount() == 1, "No volvió a prender con " + fuel);
            }
            past.setBlockAndUpdate(torch, ModBlocks.BURNT_TORCH.get().defaultBlockState());
            click(past, torch, new ItemStack(Items.STICK));
            helper.assertTrue(past.getBlockState(torch).is(ModBlocks.BURNT_TORCH.get()), "Prendió con un palo");
            past.setBlockAndUpdate(torch, Blocks.AIR.defaultBlockState());
        }
        helper.assertTrue(BurningTorchBlock.STEP * (BurningTorchBlock.LAST + 1) == 6000, "No dura cinco minutos");
        // En el presente, en la máquina y en las demás épocas sigue siendo la de siempre.
        for (ServerLevel level : List.of(helper.getLevel(), PasadoTests.past(helper, Era.CENIZA), PasadoTests.world(helper, io.github.yol17.finalera.ship.Interior.LEVEL))) {
            BlockPos torch = place(level, level == helper.getLevel() ? helper.absolutePos(new BlockPos(8, 3, 12)) : new BlockPos(8, 200, 8));
            helper.assertTrue(level.getBlockState(torch).is(Blocks.TORCH), "En " + level.dimension().location() + " quedó " + level.getBlockState(torch));
            level.setBlockAndUpdate(torch, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "luz_mano", timeoutTicks = 1200)
    public static void laAntorchaEnLaManoSeGasta(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        FakePlayer player = FakePlayerFactory.getMinecraft(past);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setData(ModAttachments.TORCH_SPENT, 0);
        player.setData(ModAttachments.TORCH_PHASE, 0);
        ItemStack torches = new ItemStack(Items.TORCH, 3);
        player.setItemInHand(InteractionHand.OFF_HAND, torches);
        int strong = HeldLight.of(player);
        TorchFire.burn(player, 5000);
        int low = HeldLight.of(player);
        helper.assertTrue(strong < HeldLight.LANTERN && low < strong && low > 0, "Alumbra " + strong + " y después " + low);
        helper.assertTrue(torches.getCount() == 3, "Se gastó antes de tiempo");
        TorchFire.burn(player, 1000);
        helper.assertTrue(torches.getCount() == 2 && player.getInventory().contains(ModItems.BURNT_TORCH.toStack()), "Quedaron " + torches.getCount());
        helper.assertTrue(HeldLight.of(player) == strong, "La siguiente no arrancó fuerte");
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.AMBER_LANTERN.toStack());
        helper.assertTrue(HeldLight.of(player) == HeldLight.LANTERN, "Con las dos cosas no manda el farol");
        player.getInventory().clearContent();
        FakePlayer present = FakePlayerFactory.getMinecraft(helper.getLevel());
        present.setGameMode(GameType.SURVIVAL);
        ItemStack usual = new ItemStack(Items.TORCH, 3);
        present.setItemInHand(InteractionHand.MAIN_HAND, usual);
        TorchFire.burn(present, 6000);
        helper.assertTrue(usual.getCount() == 3 && HeldLight.of(present) == 0, "En el presente la antorcha cambió");
        present.getInventory().clearContent();
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "luz_prende", timeoutTicks = 200)
    public static void laAntorchaPrendeLoQueTienePegado(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CarboniferoTests.floor(helper);
        RandomSource random = RandomSource.create(5L);
        BlockPos torch = new BlockPos(8, 2, 12);
        BlockPos below = torch.below();
        var rule = level.getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        boolean before = rule.get();
        helper.setBlock(below, ModBlocks.PEAT.get());
        rule.set(false, level.getServer());
        helper.assertFalse(TorchFire.spread(level, helper.absolutePos(torch), random), "Prendió con la regla del fuego apagada");
        // El servidor de pruebas la trae apagada.
        rule.set(true, level.getServer());
        for (var safe : List.of(Blocks.STONE, ModBlocks.CHARRED_LOG.get(), Blocks.CRIMSON_PLANKS)) {
            helper.setBlock(below, safe);
            helper.assertFalse(TorchFire.spread(level, helper.absolutePos(torch), random), "Prendió " + safe);
        }
        helper.setBlock(below, ModBlocks.PEAT.get());
        helper.assertTrue(TorchFire.spread(level, helper.absolutePos(torch), random), "La turba no prendió");
        helper.assertBlockPresent(ModBlocks.SMOLDERING_PEAT.get(), below);
        helper.setBlock(below, ModBlocks.CORDAITES_LOG.get());
        helper.assertTrue(TorchFire.spread(level, helper.absolutePos(torch), random), "El tronco no prendió");
        helper.assertTrue(helper.getLevel().getBlockStates(new net.minecraft.world.phys.AABB(helper.absolutePos(below)).inflate(1.0)).anyMatch(state -> state.is(ModBlocks.WILDFIRE.get())),
                "El fuego de la antorcha no es el que avanza por la selva");
        helper.setBlock(below, Blocks.OAK_PLANKS);
        helper.assertTrue(TorchFire.spread(level, helper.absolutePos(torch), random), "Las tablas no prendieron");
        for (BlockPos pos : BlockPos.betweenClosed(torch.offset(-3, -1, -3), torch.offset(3, 2, 3))) {
            helper.setBlock(pos, Blocks.AIR);
        }
        io.github.yol17.finalera.fire.Wildfires.get(level).clear();
        rule.set(before, level.getServer());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "luz_recetas")
    public static void lasRecetasDeLuzSirven(GameTestHelper helper) {
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack none = ItemStack.EMPTY;
        for (ItemStack glue : List.of(ModItems.RESIN.toStack(), ModItems.TAR.toStack())) {
            check(helper, CraftingInput.of(3, 3, List.of(none, copper, none, copper, ModItems.AMBER.toStack(), copper, none, glue, none)), ModItems.AMBER_LANTERN.toStack());
        }
        check(helper, CraftingInput.of(1, 2, List.of(new ItemStack(Items.COAL), new ItemStack(Items.STICK))), new ItemStack(Items.TORCH, 4));
        check(helper, CraftingInput.of(1, 2, List.of(ModItems.TAR.toStack(), new ItemStack(Items.STICK))), new ItemStack(Items.TORCH, 8));
        ItemStack burnt = ModItems.BURNT_TORCH.toStack();
        check(helper, CraftingInput.of(5, 1, List.of(burnt, burnt, new ItemStack(Items.CHARCOAL), burnt, burnt)), new ItemStack(Items.TORCH, 4));
        helper.succeed();
    }

    private static void check(GameTestHelper helper, CraftingInput input, ItemStack wanted) {
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        ItemStack made = recipe.map(found -> found.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(ItemStack.matches(made, wanted), "Tenía que salir " + wanted + " y salió " + made);
    }
}
