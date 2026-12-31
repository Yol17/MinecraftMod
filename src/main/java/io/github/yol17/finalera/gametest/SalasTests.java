package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FoundryMouthBlock;
import io.github.yol17.finalera.block.entity.FoundryBlockEntity;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.block.entity.ShowcaseBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.item.Rust;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.menu.FoundryMenu;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Foundry;
import io.github.yol17.finalera.ship.Gallery;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Lab;
import io.github.yol17.finalera.ship.Lobby;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Smelt;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El taller con su horno, el laboratorio con la incubación y la galería. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class SalasTests {
    private static final String BATCH = "salas";
    private static final int[] FORMER = {5, 7, 9};

    private static BlockPos base(GameTestHelper helper, int slot) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(slot);
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(UUID.randomUUID(), Era.PANTANO, 0, false, BlockPos.ZERO, BlockPos.ZERO);
        return center;
    }

    private static void grow(ServerLevel inside, BlockPos center, Room room, int stage) {
        RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
        while (console.stage() < stage) {
            console.grow();
            for (int i = 0; i < 400 && console.isGrowing(); i++) {
                RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
            }
        }
    }

    private static ServerPlayer player(ServerLevel inside, BlockPos pos) {
        ServerPlayer player = FakePlayerFactory.get(inside, new GameProfile(UUID.randomUUID(), "herrero"));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        return player;
    }

    private static void work(ServerLevel inside, FoundryBlockEntity foundry, int chamber, int batches) {
        for (int i = 0; i < batches * Smelt.TICKS; i++) {
            foundry.smelt(inside, chamber);
        }
    }

    private static ItemStack in(FoundryBlockEntity foundry, int chamber, int which) {
        return foundry.getItem(FoundryBlockEntity.slot(chamber, which));
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void cadaCamaraFundeLoSuyo(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = base(helper, 530);
        grow(inside, center, Room.WORKSHOP, 1);
        FoundryBlockEntity foundry = Foundry.find(inside, center);
        helper.assertTrue(foundry != null, "No hay horno");
        ServerPlayer smith = player(inside, Foundry.core(center).offset(0, -1, -2));
        FoundryMenu menu = (FoundryMenu) foundry.createMenu(1, smith.getInventory(), smith);
        // Turba: solo cobre. Lo demás ni entra.
        smith.getInventory().add(new ItemStack(Items.RAW_COPPER, 10));
        smith.getInventory().add(new ItemStack(ModBlocks.PEAT.get(), 5));
        smith.getInventory().add(new ItemStack(ModItems.SIDERITE.get(), 5));
        helper.assertTrue(menu.clickMenuButton(smith, 0) && !menu.clickMenuButton(smith, 1), "Los botones no respetan el nivel");
        helper.assertTrue(in(foundry, 1, FoundryBlockEntity.MAIN).getCount() == 10 && in(foundry, 1, FoundryBlockEntity.FUEL).getCount() == 4, "No cargó el cobre");
        helper.assertFalse(foundry.canPlaceItem(0, new ItemStack(ModItems.SIDERITE.get())) || foundry.canPlaceItem(2, new ItemStack(Items.COAL)), "La turba acepta siderita o carbón");
        work(inside, foundry, 1, 12);
        helper.assertTrue(in(foundry, 1, FoundryBlockEntity.OUT).is(Items.COPPER_INGOT) && in(foundry, 1, FoundryBlockEntity.OUT).getCount() == 10 && in(foundry, 1, FoundryBlockEntity.FUEL).getCount() == 1, "Cobre mal fundido");
        // Al crecer aparece la segunda cámara y lo que había sigue ahí.
        grow(inside, center, Room.WORKSHOP, 2);
        helper.assertTrue(Foundry.find(inside, center) == foundry && in(foundry, 1, FoundryBlockEntity.OUT).getCount() == 10, "Al crecer se perdió lo del horno");
        long mouths = BlockPos.betweenClosedStream(center.offset(-12, 0, 18), center.offset(9, 6, 40)).filter(pos -> inside.getBlockState(pos).is(ModBlocks.FOUNDRY_MOUTH.get())
                && inside.getBlockState(pos).getValue(FoundryMouthBlock.CHAMBER) == 2).count();
        helper.assertTrue(mouths == 6, "Bocas de la segunda cámara: " + mouths);
        smith.getInventory().clearContent();
        Object[][] all = {{1, ModItems.SIDERITE.get(), 3, null, Items.IRON_INGOT, 3}, {2, ModItems.ROASTED_SIDERITE.get(), 3, null, Items.IRON_INGOT, 6}, {3, Items.IRON_INGOT, 2, Items.COAL, ModItems.STEEL_INGOT.get(), 2},
                {4, ModItems.CHITIN.get(), 7, ModItems.ANTHRACITE.get(), ModItems.BLACK_CHITIN.get(), 3}};
        for (Object[] one : all) {
            smith.getInventory().add(new ItemStack((Item) one[1], (int) one[2]));
            smith.getInventory().add(new ItemStack(ModItems.ANTHRACITE.get(), 12));
            if (one[3] == Items.COAL) {
                smith.getInventory().add(new ItemStack(Items.COAL, 5));
            }
            helper.assertTrue(menu.clickMenuButton(smith, (int) one[0]), "No anda el botón " + one[0]);
            work(inside, foundry, 2, 10);
            ItemStack out = in(foundry, 2, FoundryBlockEntity.OUT);
            helper.assertTrue(out.is((Item) one[4]) && out.getCount() == (int) one[5], one[1] + " dio " + out);
            for (int slot = 4; slot < 8; slot++) {
                foundry.setItem(slot, ItemStack.EMPTY);
            }
            smith.getInventory().clearContent();
        }
        // Desde el nivel dos del depósito, los botones también toman de ahí.
        Depot depot = Depot.at(inside, center);
        depot.grow();
        depot.grow();
        depot.insert(new ItemStack(ModItems.SIDERITE.get(), 20));
        depot.insert(new ItemStack(ModItems.ANTHRACITE.get(), 20));
        menu.clickMenuButton(smith, 1);
        helper.assertTrue(in(foundry, 2, FoundryBlockEntity.MAIN).getCount() == 16 && depot.count(ModItems.SIDERITE.get()) == 4 && depot.count(ModItems.ANTHRACITE.get()) == 18, "No tomó del depósito");
        // Se guarda.
        CompoundTag tag = foundry.saveWithFullMetadata(inside.registryAccess());
        FoundryBlockEntity copy = (FoundryBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(foundry.getBlockPos(), foundry.getBlockState(), tag, inside.registryAccess());
        helper.assertTrue(in(copy, 2, FoundryBlockEntity.MAIN).getCount() == 16, "El horno no guarda");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void mejorarConservaTodo(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        ServerPlayer smith = player(inside, base(helper, 531));
        var sharp = inside.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
        for (Craft craft : Craft.of(Room.WORKSHOP).stream().filter(any -> any.from() != null && !any.tempers() && any.item().asItem() != ModItems.MUD_BOOTS.get()).toList()) {
            smith.getInventory().clearContent();
            ItemStack old = new ItemStack(craft.from());
            old.enchant(sharp, 3);
            old.set(DataComponents.CUSTOM_NAME, Component.literal("La vieja"));
            old.setDamageValue(old.getMaxDamage() / 2);
            craft.needs().forEach(need -> smith.getInventory().add(new ItemStack(need.item(), need.count())));
            helper.assertFalse(craft.perform(smith), "Mejoró sin nada que mejorar");
            smith.getInventory().setItem(20, old);
            helper.assertTrue(craft.perform(smith), "No mejoró " + old);
            ItemStack better = smith.getInventory().getItem(20);
            helper.assertTrue(better.is(craft.item().asItem()) && better.getEnchantmentLevel(sharp) == 3 && better.getHoverName().getString().equals("La vieja")
                    && Math.abs(better.getDamageValue() * 2 - better.getMaxDamage()) <= 2 && better.getMaxDamage() > old.getMaxDamage(), "Se perdió algo al mejorar: " + better);
            helper.assertTrue(smith.getInventory().countItem(ModItems.BLACK_CHITIN.get()) == 0 && smith.getInventory().countItem(craft.from().asItem()) == 0, "No cobró");
        }
        // Mezclada con la común, sigue protegiendo de los rayos.
        smith.setItemSlot(EquipmentSlot.HEAD, ModItems.BLACK_CHITIN_HELMET.toStack());
        smith.setItemSlot(EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
        smith.setItemSlot(EquipmentSlot.LEGS, ModItems.BLACK_CHITIN_LEGGINGS.toStack());
        smith.setItemSlot(EquipmentSlot.FEET, ModItems.CHITIN_BOOTS.toStack());
        helper.assertTrue(SetArmorItem.wears(smith, ModArmor.CHITIN) && !SetArmorItem.wears(smith, ModArmor.BLACK_CHITIN), "La quitina negra perdió los poderes");
        // Templar: una sola vez, y si después se mejora sigue templada.
        smith.getInventory().clearContent();
        Craft temper = Craft.all().stream().filter(Craft::tempers).findFirst().orElseThrow();
        smith.getInventory().setItem(0, ModItems.CHITIN_PICKAXE.toStack());
        smith.getInventory().selected = 0;
        smith.getInventory().add(new ItemStack(ModItems.STEEL_INGOT.get(), 9));
        int before = smith.getMainHandItem().getMaxDamage();
        helper.assertTrue(temper.perform(smith) && smith.getMainHandItem().getMaxDamage() == before * 3 / 2 && !temper.perform(smith) && smith.getInventory().countItem(ModItems.STEEL_INGOT.get()) == 6, "Mal templado");
        smith.getInventory().add(new ItemStack(ModItems.BLACK_CHITIN.get(), 3));
        Craft pick = Craft.all().stream().filter(any -> any.item() == ModItems.BLACK_CHITIN_PICKAXE).findFirst().orElseThrow();
        helper.assertTrue(pick.perform(smith) && smith.getMainHandItem().getMaxDamage() == ModItems.BLACK_CHITIN_PICKAXE.toStack().getMaxDamage() * 3 / 2, "Perdió el temple al mejorar");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 2000)
    public static void laCaidaOxidaYElHornoRestaura(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = base(helper, 532);
        ServerPlayer traveler = player(inside, center.offset(4, 0, 0));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(40);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("Filo"));
        ItemStack mine = new ItemStack(Items.IRON_INGOT, 3);
        mine.set(DataComponents.CUSTOM_NAME, Component.literal("Recuerdo"));
        List<ItemStack> bag = List.of(sword, new ItemStack(Items.IRON_INGOT, 12), new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.BREAD, 5), mine, new ItemStack(Items.IRON_BLOCK, 2));
        for (int i = 0; i < bag.size(); i++) {
            traveler.getInventory().setItem(i, bag.get(i).copy());
        }
        Rust.fall(traveler);
        for (int i = 0; i < bag.size(); i++) {
            ItemStack now = traveler.getInventory().getItem(i);
            boolean iron = i == 0 || i == 1 || i == 5;
            helper.assertTrue(Rust.isRusted(now) == iron && now.getCount() == bag.get(i).getCount() && (iron || ItemStack.isSameItemSameComponents(now, bag.get(i))), "Mal oxidado: " + now);
        }
        helper.assertTrue(traveler.getInventory().getItem(0).getDamageValue() >= 200, "La espada quedó como nueva");
        grow(inside, center, Room.WORKSHOP, 2);
        FoundryBlockEntity foundry = Foundry.find(inside, center);
        for (int i : new int[] {0, 1, 5}) {
            foundry.setItem(FoundryBlockEntity.slot(2, FoundryBlockEntity.MAIN), traveler.getInventory().getItem(i));
            foundry.setItem(FoundryBlockEntity.slot(2, FoundryBlockEntity.FUEL), new ItemStack(ModItems.ANTHRACITE.get(), 4));
            work(inside, foundry, 2, bag.get(i).getCount() + 1);
            ItemStack out = foundry.removeItemNoUpdate(FoundryBlockEntity.slot(2, FoundryBlockEntity.OUT));
            helper.assertTrue(ItemStack.isSameItemSameComponents(out, bag.get(i)) && out.getCount() == bag.get(i).getCount(), "No volvió como era: " + out);
        }
        helper.succeed();
    }

    /** Se camina hasta el entrepiso, y la cámara de titanes está entera aunque todavía no se pueda abrir. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void elLaboratorioSeRecorre(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = base(helper, 533);
        grow(inside, center, Room.LABORATORY, 1);
        for (int stage = 2; stage <= 3; stage++) {
            grow(inside, center, Room.LABORATORY, stage);
            Set<BlockPos> walked = LobbyTests.walk(inside, center);
            BlockPos high = Interior.at(center, Room.LABORATORY, stage - 1.0, -(Room.LABORATORY.radius(stage) - 1.8)).above(6);
            helper.assertTrue(LobbyTests.stands(walked, high), "No se sube al entrepiso en el nivel " + stage);
            for (var block : List.of(ModBlocks.PREPARATION_TABLE.get(), ModBlocks.DNA_EXTRACTOR.get(), ModBlocks.LAB_COMPUTER.get(), ModBlocks.EMBRYO_TUBE.get(), ModBlocks.CENTRIFUGE.get(), ModBlocks.INCUBATOR.get())) {
                List<BlockPos> all = BlockPos.betweenClosedStream(center.offset(-40, 0, 8), center.offset(-8, 0, 40)).filter(pos -> inside.getBlockState(pos).is(block)).map(BlockPos::immutable).toList();
                helper.assertTrue(!all.isEmpty() && all.stream().allMatch(pos -> walked.stream().anyMatch(any -> any.distManhattan(pos) <= 2)), "No se llega a " + block + " en el nivel " + stage);
            }
        }
        RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, Room.LABORATORY));
        helper.assertTrue(!console.canGrow() && console.stage() == 3 && inside.getBlockState(Lab.hatch(center)).is(ModBlocks.TITAN_HATCH.get()), "La cámara de titanes no está sellada");
        // Abierta a la fuerza, para saber que está bien hecha.
        grow(inside, center, Room.LABORATORY, 4);
        Set<BlockPos> walked = LobbyTests.walk(inside, center);
        BlockPos bottom = Interior.at(center, Room.LABORATORY, 2.0, 0.0).below(26);
        helper.assertTrue(walked.stream().anyMatch(pos -> pos.getY() == bottom.getY() && pos.distSqr(bottom) < 40.0), "No se baja a la cámara: lo más hondo es " + walked.stream().mapToInt(BlockPos::getY).min().orElse(0));
        Set<BlockPos> seen = new HashSet<>();
        java.util.ArrayDeque<BlockPos> edge = new java.util.ArrayDeque<>(List.of(bottom.above(3)));
        while (!edge.isEmpty()) {
            BlockPos pos = edge.poll();
            helper.assertTrue(pos.getY() >= bottom.getY() && seen.size() < 60000 && pos.distSqr(center) < 5000.0, "La cámara tiene un agujero en " + pos.subtract(center).toShortString());
            for (var side : net.minecraft.core.Direction.values()) {
                BlockPos next = pos.relative(side);
                if (next.getY() < center.getY() && !inside.getBlockState(next).isCollisionShapeFullBlock(inside, next) && seen.add(next)) {
                    edge.add(next);
                }
            }
        }
        helper.assertTrue(seen.size() > 5000, "La cámara quedó chica: " + seen.size());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void laGaleriaGuardaLasColecciones(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = base(helper, 534);
        int[] cases = new int[3];
        List<BlockPos> places = new ArrayList<>();
        for (int stage = 1; stage <= 2; stage++) {
            grow(inside, center, Room.GALLERY, stage);
            places = BlockPos.betweenClosedStream(center.offset(-40, 0, -70), center.offset(9, 3, -20)).filter(pos -> inside.getBlockState(pos).is(ModBlocks.SHOWCASE.get())).map(BlockPos::immutable).toList();
            cases[stage] = places.size();
            Set<BlockPos> walked = LobbyTests.walk(inside, center);
            helper.assertTrue(places.stream().allMatch(pos -> walked.stream().anyMatch(any -> any.distManhattan(pos) <= 2)), "No se llega a todas las vitrinas en el nivel " + stage);
        }
        helper.assertTrue(cases[1] == 11 && cases[2] > 22, "Vitrinas: " + cases[1] + " y " + cases[2]);
        helper.assertTrue(inside.getBlockState(Gallery.board(center)).is(ModBlocks.COLLECTION_BOARD.get()), "Falta el atril");
        List<Item> minerals = Gallery.Collection.MINERALS.items();
        helper.assertTrue(minerals.size() == Gallery.Collection.MINERALS.size() && Gallery.Collection.FOSSILS.items().size() == Gallery.Collection.FOSSILS.size(), "Hay piezas que no existen");
        for (int i = 0; i < minerals.size(); i++) {
            helper.assertFalse(Gallery.Collection.MINERALS.isComplete(Gallery.shown(inside, center)), "Completa antes de tiempo");
            ((ShowcaseBlockEntity) inside.getBlockEntity(places.get(i))).show(new ItemStack(minerals.get(i)));
        }
        helper.assertTrue(Gallery.Collection.MINERALS.isComplete(Gallery.shown(inside, center)) && !Gallery.Collection.FOSSILS.isComplete(Gallery.shown(inside, center)), "No se completó");
        ShowcaseBlockEntity one = (ShowcaseBlockEntity) inside.getBlockEntity(places.getFirst());
        helper.assertTrue(one.show(ItemStack.EMPTY).is(minerals.getFirst()), "No devuelve lo que mostraba");
        helper.succeed();
    }

    /** Una base de la 0.48 con las tres salas viejas hechas, llenas de cosas y con un huevo empollando. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 8000)
    public static void lasSalasViejasNoPierdenNada(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = base(helper, 535);
        inside.setBlock(Interior.console(center, Room.INCUBATOR), ModBlocks.ROOM_CONSOLE.get().defaultBlockState(), 2);
        int[] stages = {2, 3, 0, 1, 0};
        for (Room room : Room.values()) {
            RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
            CompoundTag tag = console.saveWithoutMetadata(inside.registryAccess());
            // La de titanes se llamaba así.
            tag.putString("Room", room == Room.GALLERY ? "titans" : room.id);
            tag.putInt("Stage", stages[room.ordinal()]);
            tag.putBoolean("Dressed", true);
            if (room == Room.INCUBATOR) {
                tag.putIntArray("Loaded", new int[] {5, 0, 0, 0});
            }
            console.loadWithComponents(tag, inside.registryAccess());
            helper.assertTrue(console.room() == room, "No reconoce la consola de " + room);
        }
        int chests = 0;
        int blocks = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-45, -1, -45, 9, 14, 45)) {
            if (Math.hypot(pos.getX(), pos.getZ()) < 15.5) {
                continue;
            }
            for (Room room : List.of(Room.WORKSHOP, Room.LABORATORY, Room.INCUBATOR)) {
                BlockState then = former(room, stages[room.ordinal()], pos.getX(), pos.getY(), pos.getZ());
                BlockPos at = center.offset(pos);
                if (then == null || !then.isAir() && inside.getBlockState(at).isAir() && pos.getY() >= 0 && Math.hypot(pos.getX(), pos.getZ()) < 17.0) {
                    continue;
                }
                inside.setBlock(at, then, 2 | 16);
                double t = pos.getX() * room.dx + pos.getZ() * room.dz;
                if (pos.getY() == 0 && then.isAir() && t > room.start + 2.5 && Math.floorMod(pos.getX() * 3 + pos.getZ() * 5, 7) == 0) {
                    if (Math.floorMod(pos.getX() + pos.getZ(), 2) == 0) {
                        inside.setBlock(at, (chests % 3 == 0 ? Blocks.CHEST : Blocks.BARREL).defaultBlockState(), 2);
                        ((Container) inside.getBlockEntity(at)).setItem(4, new ItemStack(Items.DIAMOND, 1 + chests % 50));
                        chests++;
                    } else {
                        inside.setBlock(at, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
                        blocks++;
                    }
                }
            }
        }
        // La forja en el medio, justo donde ahora va el horno, y un nido empollando.
        BlockPos forge = center.offset((int) Math.round(Room.WORKSHOP.dx * 26), 0, (int) Math.round(Room.WORKSHOP.dz * 26));
        while (!inside.isEmptyBlock(forge)) {
            forge = forge.east();
        }
        inside.setBlock(forge, ModBlocks.RIFT_FORGE.get().defaultBlockState(), 3);
        BlockPos nest = center.offset((int) Math.round(Room.INCUBATOR.dx * 25), 0, (int) Math.round(Room.INCUBATOR.dz * 25));
        while (!inside.isEmptyBlock(nest)) {
            nest = nest.west();
        }
        inside.setBlock(nest, ModBlocks.INCUBATOR.get().defaultBlockState(), 3);
        ((io.github.yol17.finalera.block.entity.IncubatorBlockEntity) inside.getBlockEntity(nest)).insert(ModItems.egg(io.github.yol17.finalera.entity.Species.CARNOTAURUS, 100));
        int diamonds = diamonds(inside, center);
        helper.assertTrue(chests > 20 && blocks > 20 && diamonds > 100, "La prueba no puso muebles: " + chests + ", " + blocks + ", " + diamonds);
        Lobby.renew(inside, center, 3);
        helper.assertTrue(diamonds(inside, center) == diamonds, "Se perdieron diamantes: " + diamonds(inside, center) + " de " + diamonds);
        long gold = found(inside, center, Blocks.GOLD_BLOCK) + items(inside, center, Items.GOLD_BLOCK);
        helper.assertTrue(gold == blocks, "Se perdieron bloques: " + gold + " de " + blocks);
        helper.assertTrue(found(inside, center, ModBlocks.RIFT_FORGE.get()) == 1, "Se perdió la forja");
        helper.assertTrue(inside.getBlockState(nest).is(ModBlocks.INCUBATOR.get()) && inside.getBlockState(nest).getValue(io.github.yol17.finalera.block.IncubatorBlock.EGG)
                && Interior.nursery(inside, nest) == 1, "Se perdió el huevo o la sala de incubación");
        helper.assertTrue(items(inside, center, Items.BASALT) == 5, "No devolvió lo que ya se había puesto: " + items(inside, center, Items.BASALT));
        helper.assertTrue(Foundry.find(inside, center) != null && Interior.upgrades(inside, center) == 6, "Las salas no quedaron en su nivel");
        ViajeTests.flood(helper, inside, center, "salas viejas al día");
        Set<BlockPos> walked = LobbyTests.walk(inside, center);
        BlockPos mouth = Foundry.core(center);
        helper.assertTrue(walked.stream().anyMatch(pos -> pos.distSqr(mouth) < 12.0) && walked.stream().anyMatch(pos -> pos.distSqr(Lab.hatch(center)) < 12.0), "No se entra a las salas");
        // Otra vez, nada cambia.
        Lobby.renew(inside, center, 3);
        helper.assertTrue(diamonds(inside, center) == diamonds, "La segunda vez perdió cosas");
        helper.succeed();
    }

    private static int diamonds(ServerLevel level, BlockPos center) {
        return items(level, center, Items.DIAMOND);
    }

    private static long found(ServerLevel level, BlockPos center, net.minecraft.world.level.block.Block block) {
        return BlockPos.betweenClosedStream(center.offset(-46, -2, -46), center.offset(9, 14, 46)).filter(pos -> level.getBlockState(pos).is(block)).count();
    }

    private static int items(ServerLevel level, BlockPos center, Item item) {
        int sum = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-46, -2, -46), center.offset(9, 14, 46))) {
            sum += level.getBlockEntity(pos) instanceof Container box ? box.countItem(item) : 0;
        }
        for (var drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, Interior.area(center))) {
            sum += drop.getItem().is(item) ? drop.getItem().getCount() : 0;
        }
        return sum;
    }

    // ---------- las salas como eran, para la prueba ----------

    private static BlockState nacre() {
        return ModBlocks.NACRE.get().defaultBlockState();
    }

    private static BlockState rib() {
        return ModBlocks.NACRE_RIB.get().defaultBlockState();
    }

    private static BlockState tile() {
        return ModBlocks.NACRE_FLOOR.get().defaultBlockState();
    }

    private static BlockState lamp() {
        return ModBlocks.NACRE_LAMP.get().defaultBlockState();
    }

    private static BlockState glass() {
        return ModBlocks.NACRE_GLASS.get().defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static int degrees(double x, double z) {
        return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, x))), 360);
    }

    private static BlockState former(Room room, int level, int x, int y, int z) {
        if (level == 0) {
            return null;
        }
        double t = x * room.dx + z * room.dz;
        double s = z * room.dx - x * room.dz;
        int radius = FORMER[level - 1];
        int height = level + 5;
        if (t >= 15.0 && t <= room.start + 2 && Math.abs(s) < 1.6 && y >= -1 && y <= 2) {
            return y == -1 ? tile() : air();
        }
        double far = Math.hypot(t - room.start - radius, s);
        int angle = degrees(t - room.start - radius, s);
        boolean corral = room == Room.CORRAL;
        if (y >= 0) {
            if (far * far / (radius * radius) + (double) (y * y) / (height * height) < 1.0) {
                return air();
            }
            double out = radius + 1.6;
            double up = height + 1.6;
            if (far * far / (out * out) + y * y / (up * up) < 1.0) {
                boolean ribbed = angle % 24 < (corral ? 3 : 5);
                if (corral) {
                    return y == 4 && ribbed ? lamp() : ribbed || y < 3 ? ribbed ? rib() : nacre() : glass();
                }
                if (y >= 1 && y <= 2 && !ribbed && angle % 24 > 10 && angle % 24 < 18) {
                    return (room == Room.WORKSHOP ? ModBlocks.TOOL_WALL : ModBlocks.FOSSIL_WALL).get().defaultBlockState();
                }
                return y == 3 && angle % 30 < 6 ? lamp() : ribbed ? rib() : nacre();
            }
        } else if (far < radius + 1.6 && y >= (corral ? -4 : -1)) {
            if (!corral) {
                return Math.abs(far - radius * 0.6) < 0.6 ? nacre() : tile();
            }
            if (far >= radius) {
                return nacre();
            }
            return tile();
        }
        if (t >= 16.5 && t <= room.start + 1.5 && Math.abs(s) < 3.1 && y >= -1 && y <= 4) {
            return y == -1 ? tile() : y == 3 && Math.abs(s) < 0.6 && Math.floorMod((int) t, 4) == 0 ? lamp() : nacre();
        }
        return null;
    }
}
