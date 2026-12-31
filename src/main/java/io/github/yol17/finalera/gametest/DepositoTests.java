package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.NacreDrawerBlock;
import io.github.yol17.finalera.block.entity.CabinChestBlockEntity;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.menu.DepotMenu;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Cabin;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.DepotKind;
import io.github.yol17.finalera.ship.DepotWall;
import io.github.yol17.finalera.ship.Depots;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.world.Era;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El depósito: que nunca se pierda ni se duplique nada, y que cada nivel deje hacer lo suyo. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class DepositoTests {
    private static final String BATCH = "deposito";

    private record Base(ServerLevel inside, BlockPos center, TimeMachineBlockEntity machine, Depot depot) {
    }

    private static Base base(GameTestHelper helper, int slot, int level) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(slot);
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(UUID.randomUUID(), Era.PANTANO, 0, false, BlockPos.ZERO, BlockPos.ZERO);
        Depot depot = Depot.at(inside, center);
        for (int i = 0; i < level; i++) {
            depot.grow();
        }
        return new Base(inside, center, machine, depot);
    }

    private static ServerPlayer player(Base base, String name) {
        ServerPlayer player = FakePlayerFactory.get(base.inside, new GameProfile(UUID.randomUUID(), name));
        BlockPos mouth = DepotWall.mouth(base.center);
        player.setPos(mouth.getX() + 0.5, mouth.getY() - 1.0, mouth.getZ() - 2.0);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        return player;
    }

    private static DepotMenu open(Base base, ServerPlayer player) {
        DepotMenu menu = new DepotMenu(1, player.getInventory(), base.depot, DepotWall.mouth(base.center));
        player.containerMenu = menu;
        return menu;
    }

    private static int id(Depot depot, Item item) {
        return depot.entries().stream().filter(entry -> entry.kind().is(item)).mapToInt(entry -> entry.id).findFirst().orElse(-1);
    }

    private static int has(ServerPlayer player, DepotMenu menu, Item item) {
        return player.getInventory().countItem(item) + (menu.getCarried().is(item) ? menu.getCarried().getCount() : 0);
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void dosJugadoresALaVezNoDuplican(GameTestHelper helper) {
        Base base = base(helper, 520, 1);
        ServerPlayer one = player(base, "uno");
        ServerPlayer two = player(base, "dos");
        DepotMenu first = open(base, one);
        DepotMenu second = open(base, two);
        one.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 64));
        one.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 6));
        first.quickMoveStack(one, 0);
        first.quickMoveStack(one, 1);
        helper.assertTrue(base.depot.count(Items.DIAMOND) == 70 && has(one, first, Items.DIAMOND) == 0, "No se guardó con mayúscula");
        int id = id(base.depot, Items.DIAMOND);
        // Los dos tocan lo mismo: al segundo le queda lo que queda, y al tercer toque ya no hay.
        first.act(DepotMenu.TAKE, id, 64);
        second.act(DepotMenu.TAKE, id, 64);
        second.act(DepotMenu.TAKE_BAG, id, 64);
        first.act(DepotMenu.TAKE, id, 64);
        helper.assertTrue(has(one, first, Items.DIAMOND) == 64 && has(two, second, Items.DIAMOND) == 6 && base.depot.count(Items.DIAMOND) == 0, "Se duplicó o se perdió: "
                + has(one, first, Items.DIAMOND) + ", " + has(two, second, Items.DIAMOND) + ", " + base.depot.count(Items.DIAMOND));
        // Con otra cosa en la mano no agarra nada, y de a uno guarda uno.
        second.act(DepotMenu.PUT, 0, 1);
        second.act(DepotMenu.PUT, 0, 0);
        first.act(DepotMenu.PUT, 0, 0);
        base.depot.insert(new ItemStack(Items.EMERALD, 3));
        first.setCarried(new ItemStack(Items.STICK));
        first.act(DepotMenu.TAKE, id(base.depot, Items.EMERALD), 3);
        helper.assertTrue(first.getCarried().is(Items.STICK) && base.depot.count(Items.EMERALD) == 3 && base.depot.count(Items.DIAMOND) == 70, "Pisó lo que tenía en la mano");
        // Con la mochila llena, lo que no entra vuelve; de lejos no se puede.
        for (int slot = 0; slot < 36; slot++) {
            two.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        second.act(DepotMenu.TAKE_BAG, id(base.depot, Items.DIAMOND), 64);
        helper.assertTrue(base.depot.count(Items.DIAMOND) == 70, "Se perdió con la mochila llena");
        two.setPos(base.center.getX() - 12.0, two.getY(), base.center.getZ() - 10.0);
        second.act(DepotMenu.TAKE, id(base.depot, Items.DIAMOND), 64);
        helper.assertTrue(second.getCarried().isEmpty() && !second.stillValid(two), "Se puede sacar de lejos");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void llenoNoSePierdeNada(GameTestHelper helper) {
        Base base = base(helper, 521, 1);
        Depot depot = base.depot;
        for (int i = 0; i < depot.spaces() - 1; i++) {
            depot.insert(new ItemStack(Items.IRON_SWORD));
        }
        ServerPlayer one = player(base, "uno");
        DepotMenu menu = open(base, one);
        one.getInventory().setItem(9, new ItemStack(Items.DIRT, 40));
        one.getInventory().setItem(10, new ItemStack(Items.DIRT, 40));
        one.getInventory().setItem(11, new ItemStack(Items.IRON_SWORD));
        menu.quickMoveStack(one, 0);
        menu.quickMoveStack(one, 1);
        menu.quickMoveStack(one, 2);
        helper.assertTrue(depot.count(Items.DIRT) == 64 && has(one, menu, Items.DIRT) == 16 && has(one, menu, Items.IRON_SWORD) == 1 && depot.used() == depot.spaces(),
                "Lleno guardó de más o de menos: " + depot.count(Items.DIRT) + " y " + has(one, menu, Items.DIRT));
        menu.setCarried(new ItemStack(Items.STONE, 5));
        menu.act(DepotMenu.PUT, 0, 0);
        helper.assertTrue(menu.getCarried().getCount() == 5, "Se perdió lo de la mano");
        // Traer cofres con el depósito lleno: lo que no entra se queda en su cofre.
        BlockPos chest = base.center.offset(-7, 0, -3);
        base.inside.setBlock(chest, Blocks.BARREL.defaultBlockState(), 2);
        ((Container) base.inside.getBlockEntity(chest)).setItem(2, new ItemStack(Items.COAL, 30));
        depot.extract(id(depot, Items.IRON_SWORD), 1);
        ((Container) base.inside.getBlockEntity(chest)).setItem(3, new ItemStack(Items.FLINT, 7));
        menu.act(DepotMenu.SWEEP, 0, 0);
        Container box = (Container) base.inside.getBlockEntity(chest);
        helper.assertTrue(depot.count(Items.COAL) + box.countItem(Items.COAL) == 30 && depot.count(Items.FLINT) + box.countItem(Items.FLINT) == 7 && box.countItem(Items.FLINT) == 7,
                "Al traer los cofres se perdió algo");
        helper.succeed();
    }

    /** Cerrar el juego y volver a abrirlo. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void cerrarElJuegoNoCambiaNada(GameTestHelper helper) {
        Base base = base(helper, 522, 2);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(33);
        base.depot.insert(sword.copy());
        ItemStack cell = ModItems.RIFT_CELL.toStack();
        io.github.yol17.finalera.item.RiftCellItem.setCharge(cell, 44);
        base.depot.insert(cell.copy());
        for (int i = 0; i < 40; i++) {
            base.depot.insert(new ItemStack(Items.COBBLESTONE, 64));
        }
        var registries = base.inside.registryAccess();
        Depots depots = Depots.get(base.inside.getServer());
        helper.assertTrue(depots.isDirty(), "No avisó que hay que guardar");
        CompoundTag tag = depots.save(new CompoundTag(), registries);
        // Algo de un mod que ya no está: tampoco se pierde.
        ListTag list = tag.getList("Depots", 10);
        for (int i = 0; i < list.size(); i++) {
            if (list.getCompound(i).getUUID("Ship").equals(base.machine.ship())) {
                CompoundTag ghost = new CompoundTag();
                CompoundTag item = new CompoundTag();
                item.putString("id", "otromod:cosa");
                item.putInt("count", 1);
                ghost.put("Item", item);
                ghost.putInt("Count", 9);
                list.getCompound(i).getList("Items", 10).add(ghost);
            }
        }
        Depots again = Depots.load(tag, registries);
        Depot copy = again.of(base.machine.ship());
        helper.assertTrue(copy.level() == 2 && copy.count(Items.COBBLESTONE) == 2560 && copy.has(sword) && copy.has(cell) && copy.used() == base.depot.used(), "Volvió distinto");
        helper.assertTrue(again.save(new CompoundTag(), registries).toString().contains("otromod:cosa"), "Se perdió lo de otro mod");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void traeLosCofresPeroNoElPersonal(GameTestHelper helper) {
        Base base = base(helper, 523, 1);
        Interior.stock(base.inside, base.center);
        ServerPlayer one = player(base, "uno");
        DepotMenu menu = open(base, one);
        CabinChestBlockEntity mine = (CabinChestBlockEntity) base.inside.getBlockEntity(Cabin.chest(base.center));
        mine.of(one.getUUID()).setItem(0, new ItemStack(Items.DIAMOND, 5));
        BlockPos outside = base.center.offset(Interior.FRONT + 6, 0, 0);
        base.inside.setBlock(outside, Blocks.CHEST.defaultBlockState(), 2);
        ((Container) base.inside.getBlockEntity(outside)).setItem(0, new ItemStack(Items.GOLD_INGOT, 5));
        menu.act(DepotMenu.SWEEP, 0, 0);
        helper.assertTrue(base.depot.count(Items.BREAD) == 12 && Interior.chest(base.inside, base.center).isEmpty(), "No trajo lo del cofre");
        helper.assertTrue(base.depot.count(Items.DIAMOND) == 0 && base.depot.count(Items.GOLD_INGOT) == 0, "Trajo lo que no debía");
        base.inside.setBlock(outside, Blocks.AIR.defaultBlockState(), 2 | 16);
        // Los repetidos: solo de la mochila, y solo lo que ya está.
        one.getInventory().setItem(0, new ItemStack(Items.BREAD, 3));
        one.getInventory().setItem(9, new ItemStack(Items.BREAD, 4));
        one.getInventory().setItem(10, new ItemStack(Items.APPLE, 4));
        menu.act(DepotMenu.STASH, 0, 0);
        helper.assertTrue(base.depot.count(Items.BREAD) == 16 && has(one, menu, Items.BREAD) == 3 && has(one, menu, Items.APPLE) == 4, "Los repetidos no andan");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void cadaNivelAbreLoSuyo(GameTestHelper helper) {
        Base base = base(helper, 524, 0);
        Depot depot = base.depot;
        ServerPlayer one = player(base, "uno");
        helper.assertTrue(depot.insert(new ItemStack(Items.DIRT)) == 0 && !depot.load(one), "Anda sin construir");
        RoomConsoleBlockEntity shop = (RoomConsoleBlockEntity) base.inside.getBlockEntity(Interior.console(base.center, Room.WORKSHOP));
        shop.grow();
        for (int i = 0; i < 400 && shop.isGrowing(); i++) {
            RoomConsoleBlockEntity.serverTick(base.inside, shop.getBlockPos(), shop.getBlockState(), shop);
        }
        int before = 0;
        for (int level = 1; level <= Depot.LEVELS; level++) {
            for (Supply need : Depot.needs(level - 1)) {
                one.getInventory().add(new ItemStack(need.item(), need.count()));
            }
            helper.assertTrue(depot.load(one) && depot.level() == level && one.getInventory().isEmpty(), "No subió al nivel " + level);
            for (int i = 0; i < 30; i++) {
                DepotWall.tick(base.inside, base.center, depot);
            }
            int drawers = 0;
            for (BlockPos pos : BlockPos.betweenClosed(base.center.offset(0, 0, 12), base.center.offset(9, 6, 17))) {
                BlockState state = base.inside.getBlockState(pos);
                drawers += state.is(ModBlocks.NACRE_DRAWER.get()) && state.getValue(NacreDrawerBlock.FILL) > 0 ? 1 : 0;
            }
            helper.assertTrue(drawers > before, "No aparecieron cajones en el nivel " + level);
            before = drawers;
        }
        for (Room room : new Room[] {Room.WORKSHOP, Room.LABORATORY, Room.INCUBATOR, Room.CORRAL}) {
            helper.assertTrue(DepotWall.mouth(base.center, room) != null, "Sin lugar para la boca de " + room);
        }
        // Las bocas se ponen una vez por segundo.
        helper.runAfterDelay(1, () -> mouths(helper, base, 40));
    }

    private static void mouths(GameTestHelper helper, Base base, int tries) {
        DepotWall.tick(base.inside, base.center, base.depot);
        boolean there = base.inside.getBlockState(DepotWall.mouth(base.center, Room.WORKSHOP)).is(ModBlocks.DEPOT_MOUTH.get());
        helper.assertFalse(base.inside.getBlockState(DepotWall.mouth(base.center, Room.CORRAL)).is(ModBlocks.DEPOT_MOUTH.get()), "Hay boca en una sala sin construir");
        if (there) {
            helper.succeed();
        } else {
            helper.assertTrue(tries > 0, "No apareció la boca del taller");
            helper.runAfterDelay(1, () -> mouths(helper, base, tries - 1));
        }
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void seFabricaConLoGuardado(GameTestHelper helper) {
        Base base = base(helper, 525, 1);
        Depot depot = base.depot;
        ServerPlayer one = player(base, "uno");
        Craft spear = Craft.of(Room.WORKSHOP).getFirst();
        spear.needs().forEach(need -> depot.insert(new ItemStack(need.item(), need.count() + 1)));
        helper.assertFalse(spear.perform(one), "En el nivel uno la forja ya toma del depósito");
        depot.grow();
        // Una parte encima y el resto guardado.
        one.getInventory().add(new ItemStack(spear.needs().getFirst().item(), 1));
        helper.assertTrue(spear.perform(one) && one.getInventory().countItem(spear.item().asItem()) == 1, "La forja no toma del depósito");
        helper.assertTrue(depot.count(spear.needs().getFirst().item().asItem()) == 2 && depot.count(spear.needs().get(1).item().asItem()) == 1, "La forja cobró mal");
        helper.assertFalse(spear.perform(one), "Forjó sin materiales");
        DepotMenu menu = open(base, one);
        int cake = recipe(menu, "cake");
        int planks = recipe(menu, "oak_planks");
        int sticks = recipe(menu, "stick");
        depot.insert(new ItemStack(Items.OAK_LOG, 3));
        menu.act(DepotMenu.CRAFT, planks, 1);
        helper.assertTrue(depot.count(Items.OAK_LOG) == 3, "Se fabrica antes del nivel tres");
        depot.grow();
        menu.act(DepotMenu.CRAFT, planks, 1);
        helper.assertTrue(depot.count(Items.OAK_LOG) == 2 && has(one, menu, Items.OAK_PLANKS) == 4, "No fabricó una");
        menu.act(DepotMenu.CRAFT, planks, 64);
        menu.act(DepotMenu.CRAFT, planks, 64);
        helper.assertTrue(depot.count(Items.OAK_LOG) == 0 && has(one, menu, Items.OAK_PLANKS) == 12, "No fabricó todas, o de más");
        // Las tablas las lleva encima: también sirven.
        menu.act(DepotMenu.CRAFT, sticks, 1);
        helper.assertTrue(has(one, menu, Items.OAK_PLANKS) == 10 && has(one, menu, Items.STICK) == 4, "No usó lo de la mochila");
        for (int i = 0; i < 3; i++) {
            depot.insert(new ItemStack(Items.MILK_BUCKET));
        }
        depot.insert(new ItemStack(Items.SUGAR, 2));
        depot.insert(new ItemStack(Items.WHEAT, 3));
        helper.assertTrue(menu.options().stream().noneMatch(option -> option.index() == cake), "Muestra lo que no alcanza");
        depot.insert(new ItemStack(Items.EGG));
        helper.assertTrue(menu.options().stream().anyMatch(option -> option.index() == cake), "No muestra lo que alcanza");
        menu.act(DepotMenu.CRAFT, cake, 1);
        helper.assertTrue(has(one, menu, Items.CAKE) == 1 && depot.count(Items.BUCKET) == 3 && depot.count(Items.MILK_BUCKET) == 0 && depot.count(Items.EGG) == 0, "La torta salió mal");
        // Algo con nombre no se gasta de material.
        ItemStack named = new ItemStack(Items.OAK_LOG);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mi tronco"));
        depot.insert(named);
        menu.act(DepotMenu.CRAFT, planks, 1);
        helper.assertTrue(depot.entries().stream().anyMatch(entry -> entry.kind().is(Items.OAK_LOG)), "Gastó algo con nombre");
        helper.succeed();
    }

    private static int recipe(DepotMenu menu, String name) {
        for (int i = 0; i < menu.recipes().size(); i++) {
            if (menu.recipes().get(i).id().equals(ResourceLocation.withDefaultNamespace(name))) {
                return i;
            }
        }
        return -1;
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void elCofrePersonalSeMejora(GameTestHelper helper) {
        Base base = base(helper, 526, 0);
        ServerPlayer one = player(base, "uno");
        CabinChestBlockEntity chest = (CabinChestBlockEntity) base.inside.getBlockEntity(Cabin.chest(base.center));
        chest.of(one.getUUID()).setItem(5, new ItemStack(Items.DIAMOND, 8));
        int[] sizes = {27, 54, 108};
        for (int level = 1; level <= 3; level++) {
            int slots = chest.menu().createMenu(1, one.getInventory(), one).slots.size() - 36;
            helper.assertTrue(chest.stage() == level && slots == sizes[level - 1], "En el nivel " + level + " tiene " + slots);
            for (Supply need : chest.needs()) {
                one.getInventory().add(new ItemStack(need.item(), need.count()));
            }
            chest.load(one);
            helper.assertTrue(one.getInventory().isEmpty(), "No tomó los materiales");
        }
        chest.of(one.getUUID()).setItem(107, new ItemStack(Items.EMERALD, 2));
        helper.assertTrue(base.inside.getBlockEntity(chest.getBlockPos()) == chest, "Al mejorarlo cambió de cofre");
        io.github.yol17.finalera.ship.Lobby.renew(base.inside, base.center);
        CabinChestBlockEntity copy = (CabinChestBlockEntity) BlockEntity.loadStatic(chest.getBlockPos(), chest.getBlockState(),
                base.inside.getBlockEntity(Cabin.chest(base.center)).saveWithFullMetadata(base.inside.registryAccess()), base.inside.registryAccess());
        helper.assertTrue(copy.stage() == 3 && copy.of(one.getUUID()).countItem(Items.DIAMOND) == 8 && copy.of(one.getUUID()).getItem(107).getCount() == 2, "Se perdió lo guardado");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void cadaCosaEnSuPestania(GameTestHelper helper) {
        Object[][] all = {{Items.COBBLESTONE, DepotKind.BLOCKS}, {Items.COAL, DepotKind.MINERALS}, {Items.RAW_IRON, DepotKind.MINERALS}, {ModItems.ANTHRACITE.get(), DepotKind.MINERALS},
                {Items.BREAD, DepotKind.FOOD}, {ModItems.RAW_MEAT.get(), DepotKind.FOOD}, {Items.IRON_PICKAXE, DepotKind.GEAR}, {ModItems.CHITIN_HELMET.get(), DepotKind.GEAR},
                {ModItems.CHITIN.get(), DepotKind.GEAR}, {ModItems.PERFECT_FOSSIL.get(), DepotKind.FOSSILS}, {ModItems.ANCIENT_DNA.get(), DepotKind.FOSSILS}, {ModBlocks.FOSSIL_SHELL.get().asItem(), DepotKind.BLOCKS}};
        for (Object[] one : all) {
            DepotKind kind = DepotKind.of(new ItemStack((Item) one[0]));
            helper.assertTrue(kind == one[1], one[0] + " quedó en " + kind);
        }
        helper.succeed();
    }
}
