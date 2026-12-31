package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.item.FieldNotebookItem;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
    public static void elCuadernoGuardaLoVisto(GameTestHelper helper) {
        FieldNotes notes = FieldNotes.EMPTY;
        for (Era era : Era.values()) {
            helper.assertFalse(notes.visited(era), "Aparece visitada sin haber ido: " + era);
            List<Page> pages = Page.of(era);
            helper.assertTrue(pages.getFirst().kind == Page.Kind.PLACE, "La primera página de " + era + " tiene que ser el lugar");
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

    @GameTest(template = "prueba_vacia", timeoutTicks = 4000)
    public static void laMaquinaSeEnciendeConElAmbar(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.TIME_MACHINE.get());
        TimeMachineBlockEntity machine = helper.getBlockEntity(pos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(machine.start(player, Era.LLANURA), "Arrancó sin el ámbar de grieta");
        use(helper, player, pos, ModItems.AMBER.toStack());
        helper.assertFalse(machine.isLit(), "Se encendió con un ámbar común");
        use(helper, player, pos, ModItems.RIFT_AMBER.toStack());
        helper.assertTrue(machine.isLit() && player.getMainHandItem().isEmpty(), "No se encendió con el ámbar de grieta");
        helper.assertFalse(machine.start(player, Era.COSTA) || machine.start(player, Era.PANTANO), "El reloj solo tiene puesta una fecha");
        helper.assertTrue(machine.start(player, Era.LLANURA) && machine.isCharging(), "No arranca hacia la primera época");
        helper.assertFalse(machine.start(player, Era.LLANURA), "Arrancó dos veces");
        helper.runAfterDelay(TimeMachineBlockEntity.ACCIDENT_TICKS + 5, () -> helper.succeedWhen(() -> helper.assertFalse(machine.isCharging(), "No terminó de cargar")));
    }

    private static void use(GameTestHelper helper, Player player, BlockPos relative, ItemStack stack) {
        BlockPos pos = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.getLevel().getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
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

    /** La máquina ya no se fabrica: se llega por la ruina. */
    @GameTest(template = "prueba_vacia")
    public static void laMaquinaNoSeFabrica(GameTestHelper helper) {
        boolean made = helper.getLevel().getRecipeManager().getRecipes().stream().anyMatch(recipe -> recipe.value().getResultItem(helper.getLevel().registryAccess()).is(ModItems.TIME_MACHINE.get()));
        helper.assertFalse(made, "Todavía hay una receta de la máquina");
        helper.succeed();
    }

    /** La primera vez que entra a la máquina recibe uno, y nunca un segundo. */
    @GameTest(template = "prueba_vacia")
    public static void laMaquinaDaUnSoloCuaderno(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        FieldNotebookItem.give(player);
        helper.assertTrue(books(player) == 1, "No apareció el cuaderno: " + books(player));
        player.getInventory().clearContent();
        FieldNotebookItem.give(player);
        helper.assertTrue(books(player) == 0, "Al volver a entrar dio otro");
        Player crafty = helper.makeMockPlayer(GameType.SURVIVAL);
        crafty.getInventory().add(ModItems.FIELD_NOTEBOOK.toStack());
        FieldNotebookItem.give(crafty);
        helper.assertTrue(books(crafty) == 1, "Le dio otro al que ya tenía: " + books(crafty));
        Player full = helper.makeMockPlayer(GameType.SURVIVAL);
        full.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        for (int i = 0; i < full.getInventory().items.size(); i++) {
            full.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        }
        FieldNotebookItem.give(full);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.FIELD_NOTEBOOK.get(), new BlockPos(2, 2, 2), 3.0));
    }

    /** Entrando de verdad a la máquina, no solo llamando a la entrega. */
    @GameTest(template = "prueba_vacia", batch = "ruina_cuaderno", timeoutTicks = 6000)
    public static void alEntrarApareceElCuaderno(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        UUID ship = UUID.randomUUID();
        TimeMachineBlockEntity.settle(past, RiftTravel.home(past, new BlockPos(-3500, 80, 2500), Era.PANTANO), ship, BlockPos.ZERO);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Interior.enter(player, ship);
        helper.assertTrue(player.level().dimension() == Interior.LEVEL && books(player) == 1, "Entró a " + player.level().dimension().location() + " con " + books(player) + " cuadernos");
        Interior.enter(player, ship);
        helper.assertTrue(books(player) == 1, "La segunda entrada dio otro");
        server.getPlayerList().remove(player);
        helper.succeed();
    }

    private static int books(Player player) {
        return player.getInventory().countItem(ModItems.FIELD_NOTEBOOK.get());
    }
}
