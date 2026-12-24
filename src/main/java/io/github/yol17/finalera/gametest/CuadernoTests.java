package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CuadernoTests {
    @GameTest(template = "prueba_vacia")
    public static void lasEpocasSeAbrenEnOrden(GameTestHelper helper) {
        FieldNotes notes = FieldNotes.EMPTY;
        for (Era era : Era.values()) {
            helper.assertTrue(notes.unlocked(era), "Tendría que estar abierta: " + era);
            for (Era later : Era.values()) {
                helper.assertFalse(later.ordinal() > era.ordinal() && notes.unlocked(later), "Se abrió antes de tiempo: " + later);
            }
            // Alcanza con lo que se ve en el viaje: los fósiles ayudan, pero no son obligatorios.
            List<Page> pages = Page.of(era);
            helper.assertTrue(pages.getFirst().kind == Page.Kind.PLACE, "La primera página de " + era + " tiene que ser el lugar");
            helper.assertTrue(pages.stream().filter(page -> page.kind != Page.Kind.FOSSIL).count() >= FieldNotes.needed(era), "Sin fósiles no alcanza en " + era);
            for (Page page : pages) {
                helper.assertFalse(page.icon().isEmpty(), "Sin dibujo: " + page);
                notes = notes.with(page);
            }
        }
        FieldNotes copy = FieldNotes.CODEC.parse(NbtOps.INSTANCE, FieldNotes.CODEC.encodeStart(NbtOps.INSTANCE, notes).getOrThrow()).getOrThrow();
        helper.assertTrue(copy.equals(notes) && copy.pages().size() == Page.values().length, "Se perdieron páginas al guardar");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void soloSeAnotaLoQueCorresponde(GameTestHelper helper) {
        var ginkgo = ModBlocks.GINKGO_LEAVES.get().defaultBlockState();
        helper.assertTrue(Page.seen(ginkgo, Era.LLANURA) == Page.GINKGO, "No reconoce el ginkgo");
        helper.assertTrue(Page.seen(ginkgo, null) == null, "Un ginkgo plantado en casa no cuenta");
        var fossil = ModBlocks.FOSSILS.get(Species.CARNOTAURUS).get().defaultBlockState();
        helper.assertTrue(Page.seen(fossil, null) == null, "Un fósil tapado no se puede estudiar");
        helper.assertTrue(Page.seen(fossil.setValue(FossilBlock.COVER, 0), null) == Page.CARNOTAURUS_FOSSIL, "No reconoce el fósil limpio");
        var animal = ModEntities.CARNOTAURUS.get().create(helper.getLevel());
        helper.assertTrue(Page.seen(animal, Era.COSTA) == Page.CARNOTAURUS && Page.seen(animal, null) == null, "Al animal hay que verlo en su época");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 700)
    public static void laMaquinaRespetaElCuaderno(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.TIME_MACHINE.get());
        TimeMachineBlockEntity machine = helper.getBlockEntity(pos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(machine.start(player, Era.LLANURA), "Arrancó sin el ámbar de grieta");
        use(helper, player, pos, ModItems.AMBER.toStack());
        helper.assertFalse(machine.isLit(), "Se encendió con un ámbar común");
        use(helper, player, pos, ModItems.RIFT_AMBER.toStack());
        helper.assertTrue(machine.isLit() && player.getMainHandItem().isEmpty(), "No se encendió con el ámbar de grieta");
        helper.assertFalse(machine.start(player, Era.COSTA), "Dejó ir a una época cerrada");
        helper.assertTrue(machine.start(player, Era.LLANURA) && machine.isCharging(), "No arranca hacia la primera época");
        helper.assertFalse(machine.start(player, Era.LLANURA), "Arrancó dos veces");
        helper.runAfterDelay(TimeMachineBlockEntity.CHARGE_TICKS + 5, () -> helper.succeedWhen(() -> helper.assertFalse(machine.isCharging(), "No terminó de cargar")));
    }

    private static void use(GameTestHelper helper, Player player, BlockPos relative, ItemStack stack) {
        BlockPos pos = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.getLevel().getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    /** Un ámbar atrapa la grieta del presente. La del pasado no se toca, o no habría vuelta. */
    @GameTest(template = "prueba_vacia")
    public static void elAmbarAtrapaLaGrieta(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.RIFT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        use(helper, player, pos, new ItemStack(Items.STICK));
        helper.assertBlockPresent(ModBlocks.RIFT.get(), pos);
        use(helper, player, pos, ModItems.AMBER.toStack());
        helper.assertBlockPresent(Blocks.AIR, pos);
        helper.assertTrue(player.getInventory().contains(stack -> stack.is(ModItems.RIFT_AMBER.get()))
                && !player.getInventory().contains(stack -> stack.is(ModItems.AMBER.get())), "No cambió el ámbar por el de grieta");

        ServerLevel past = helper.getLevel().getServer().getLevel(Era.LLANURA.dimension);
        if (past != null) {
            BlockPos rift = new BlockPos(0, 250, 0);
            past.setBlockAndUpdate(rift, ModBlocks.RIFT.get().defaultBlockState());
            ItemStack amber = ModItems.AMBER.toStack();
            past.getBlockState(rift).useItemOn(amber, past, player, InteractionHand.MAIN_HAND, new BlockHitResult(rift.getCenter(), Direction.UP, rift, false));
            helper.assertTrue(past.getBlockState(rift).is(ModBlocks.RIFT.get()) && amber.getCount() == 1, "Se llevó la grieta de vuelta");
            past.removeBlock(rift, false);
        }
        helper.succeed();
    }

    /** Toda parada construida está en el plan, y en el mismo orden. */
    @GameTest(template = "prueba_vacia")
    public static void elPlanEstaCompleto(GameTestHelper helper) {
        List<Integer> plan = Arrays.stream(Period.values()).flatMap(period -> period.stops.stream()).toList();
        helper.assertTrue(plan.size() == 10 && plan.equals(plan.stream().sorted(Comparator.reverseOrder()).toList()), "Paradas desordenadas: " + plan);
        List<Integer> built = Arrays.stream(Era.values()).map(era -> era.millions).toList();
        helper.assertTrue(built.equals(plan.stream().filter(built::contains).toList()), "Las construidas no siguen el plan: " + built);
        helper.succeed();
    }

    /** La receta dibujada en el capítulo 1 es la de verdad. */
    @GameTest(template = "prueba_vacia")
    public static void laRecetaDelCuadernoSirve(GameTestHelper helper) {
        ItemStack copper = new ItemStack(Items.COPPER_BLOCK);
        ItemStack redstone = new ItemStack(Items.REDSTONE_BLOCK);
        CraftingInput input = CraftingInput.of(3, 3, List.of(copper, new ItemStack(Items.CLOCK), copper, redstone, ItemStack.EMPTY, redstone,
                copper, new ItemStack(Items.IRON_BLOCK), copper));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input, helper.getLevel().registryAccess()).is(ModItems.TIME_MACHINE.get()),
                "La receta no da la máquina");
        helper.succeed();
    }
}
