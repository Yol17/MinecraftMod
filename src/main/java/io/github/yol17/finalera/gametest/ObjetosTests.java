package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TarPuddleBlock;
import io.github.yol17.finalera.entity.BaitGoal;
import io.github.yol17.finalera.entity.ThrownDart;
import io.github.yol17.finalera.entity.ThrownTarBomb;
import io.github.yol17.finalera.item.BoneWhistleItem;
import io.github.yol17.finalera.item.FernCapeItem;
import io.github.yol17.finalera.item.DnaDartItem;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.titan.TitanArthropleura;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los objetos nuevos: quitina negra, pico, escudo y dardos. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class ObjetosTests {
    private static void dress(LivingEntity who, ItemStack boots) {
        who.setItemSlot(EquipmentSlot.HEAD, ModItems.BLACK_CHITIN_HELMET.toStack());
        who.setItemSlot(EquipmentSlot.CHEST, ModItems.BLACK_CHITIN_CHESTPLATE.toStack());
        who.setItemSlot(EquipmentSlot.LEGS, ModItems.BLACK_CHITIN_LEGGINGS.toStack());
        who.setItemSlot(EquipmentSlot.FEET, boots);
    }

    @GameTest(template = "prueba_vacia")
    public static void laQuitinaNegraValePorQuitinaYQuema(GameTestHelper helper) {
        Zombie wearer = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        dress(wearer, ModItems.BLACK_CHITIN_BOOTS.toStack());
        helper.assertTrue(SetArmorItem.wears(wearer, ModArmor.CHITIN) && SetArmorItem.wears(wearer, ModArmor.BLACK_CHITIN), "No cuenta como quitina o como negra");
        float before = wearer.getHealth();
        wearer.hurt(helper.getLevel().damageSources().lightningBolt(), 10.0F);
        helper.assertTrue(wearer.getHealth() == before, "El rayo le hizo daño");
        wearer.hurt(helper.getLevel().damageSources().mobAttack(attacker), 2.0F);
        helper.assertTrue(attacker.isOnFire(), "No quemó al que le pegó");
        dress(wearer, ModItems.MUD_BOOTS.toStack());
        helper.assertTrue(SetArmorItem.wears(wearer, ModArmor.BLACK_CHITIN) && SetArmorItem.wears(wearer, ModArmor.CHITIN), "Las botas de barro rompen el juego");
        dress(wearer, ModItems.CHITIN_BOOTS.toStack());
        helper.assertTrue(!SetArmorItem.wears(wearer, ModArmor.BLACK_CHITIN) && SetArmorItem.wears(wearer, ModArmor.CHITIN), "Con botas comunes tiene que valer solo por quitina");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void mejorarLaQuitinaConservaLosEncantamientos(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Craft craft = Craft.all().stream().filter(one -> one.item().asItem() == ModItems.BLACK_CHITIN_CHESTPLATE.get()).findFirst().orElseThrow();
        for (Supply need : craft.needs()) {
            player.getInventory().add(need.stack().copyWithCount(need.count()));
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack old = player.getInventory().getItem(slot);
            if (old.is(ModItems.CHITIN_CHESTPLATE.get())) {
                old.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION), 3);
                old.set(DataComponents.CUSTOM_NAME, Component.literal("Mi peto"));
            }
        }
        helper.assertTrue(craft.perform(player), "No se pudo hacer");
        ItemStack made = ItemStack.EMPTY;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            helper.assertTrue(stack.isEmpty() || stack.is(ModItems.BLACK_CHITIN_CHESTPLATE.get()), "Sobró " + stack);
            made = stack.isEmpty() ? made : stack;
        }
        helper.assertTrue(made.getEnchantments().size() == 1 && made.getHoverName().getString().equals("Mi peto"), "Perdió el encantamiento o el nombre");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void elPicoSacaAntracita(GameTestHelper helper) {
        ItemStack pick = ModItems.CHITIN_PICKAXE.toStack();
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, ModBlocks.ANTHRACITE_ORE.get());
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), null, null, pick);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ModItems.ANTHRACITE.get())), "No soltó antracita: " + drops);
        helper.assertTrue(pick.isCorrectToolForDrops(helper.getBlockState(pos)), "No es la herramienta correcta");
        helper.succeed();
    }

    private static ItemStack blood(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(ModItems.BLOOD_DART.get())) {
                return player.getInventory().getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    @GameTest(template = "prueba_vacia")
    public static void elDardoAManoSacaSangreUnaVezPorDia(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.DNA_DART.toStack(3));
        var prey = helper.spawnWithNoFreeWill(ModEntities.OPHIACODON.get(), new BlockPos(1, 2, 1));
        Item dart = ModItems.DNA_DART.get();
        dart.interactLivingEntity(player.getMainHandItem(), player, prey, InteractionHand.MAIN_HAND);
        ItemStack blood = blood(player);
        helper.assertTrue(blood.getOrDefault(ModDataComponents.GENOME.get(), 0) == DnaDartItem.BY_HAND, "No dio la sangre de a mano: " + blood);
        helper.assertTrue(ModEntities.OPHIACODON.getId().equals(blood.get(ModDataComponents.ANIMAL.get())), "No anotó de quién es");
        dart.interactLivingEntity(player.getMainHandItem(), player, prey, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2 && blood(player).getCount() == 1, "Le sacó dos veces el mismo día");
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        dart.interactLivingEntity(player.getMainHandItem(), player, zombie, InteractionHand.MAIN_HAND);
        var clone = ModEntities.CARNOTAURUS.get().create(helper.getLevel());
        clone.becomeClone(100);
        dart.interactLivingEntity(player.getMainHandItem(), player, clone, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Le sacó a un animal de hoy o a un clon");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 100)
    public static void elDardoTiradoSacaMenosYCaeAlLado(GameTestHelper helper) {
        var prey = helper.spawnWithNoFreeWill(ModEntities.DESMATODON.get(), new BlockPos(2, 2, 2));
        ThrownDart dart = new ThrownDart(ModEntities.DNA_DART.get(), helper.getLevel());
        dart.setPos(prey.getX(), prey.getY() + 3.0, prey.getZ());
        dart.setDeltaMovement(0.0, -0.8, 0.0);
        helper.getLevel().addFreshEntity(dart);
        helper.succeedWhen(() -> {
            List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, prey.getBoundingBox().inflate(4.0), one -> one.getItem().is(ModItems.BLOOD_DART.get()));
            helper.assertTrue(fallen.size() == 1 && fallen.getFirst().getItem().getOrDefault(ModDataComponents.GENOME.get(), 0) == DnaDartItem.THROWN, "Todavía no cayó con su sangre");
        });
    }

    @GameTest(template = "prueba_vacia")
    public static void elDardoSeFabrica(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(1, 3, List.of(ModItems.MILLIPEDE_SPINE.toStack(), new ItemStack(Items.GLASS_BOTTLE), ModItems.CALAMITES.toStack()));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input, helper.getLevel().registryAccess()).is(ModItems.DNA_DART.get()), "La receta no da dardos");
        helper.succeed();
    }

    /** Alguien con el escudo arriba, mirando al sur, y un golpe que viene de ese lado. */
    private static float struck(GameTestHelper helper, LivingEntity attacker, float damage) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 1));
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        player.setYHeadRot(0.0F);
        attacker.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180.0F, 0.0F);
        player.setItemInHand(InteractionHand.OFF_HAND, ModItems.SCALE_SHIELD.toStack());
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 6; i++) {
            player.tick();
        }
        helper.assertTrue(player.isBlocking(), "No levantó el escudo");
        float before = player.getHealth();
        player.hurt(helper.getLevel().damageSources().mobAttack(attacker), damage);
        if (attacker instanceof TitanArthropleura) {
            helper.assertTrue(!player.isUsingItem() && player.getCooldowns().isOnCooldown(ModItems.SCALE_SHIELD.get()), "El titán no le bajó el escudo");
        }
        return before - player.getHealth();
    }

    @GameTest(template = "prueba_vacia")
    public static void elEscudoRebotaAUnAnimalYATitanLeFrenaLaMitad(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 3));
        helper.assertTrue(struck(helper, zombie, 6.0F) == 0.0F, "El escudo no frenó el golpe");
        helper.assertTrue(zombie.getDeltaMovement().z > 0.4, "No salió rebotado: " + zombie.getDeltaMovement());
        TitanArthropleura titan = ModEntities.TITAN_ARTHROPLEURA.get().create(helper.getLevel());
        float lost = struck(helper, titan, 10.0F);
        helper.assertTrue(Math.abs(lost - 5.0F) < 0.6F, "Contra un titán tenía que frenar la mitad, y perdió " + lost);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void todosLosObjetosNuevosEstanEnElTaller(GameTestHelper helper) {
        for (var item : List.of(ModItems.BLACK_CHITIN_HELMET, ModItems.BLACK_CHITIN_LEGGINGS, ModItems.BLACK_CHITIN_BOOTS, ModItems.CHITIN_PICKAXE, ModItems.SCALE_SHIELD)) {
            helper.assertTrue(Craft.all().stream().anyMatch(craft -> craft.item().asItem() == item.get().asItem()), "Falta " + item.getId());
        }
        helper.succeed();
    }

    // ---------- capa, carnada, silbato, bomba y máscara ----------

    @GameTest(template = "prueba_vacia")
    public static void conLaCapaSeVeDeMasCerca(GameTestHelper helper) {
        Zombie walker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        double before = walker.getVisibilityPercent(null);
        walker.setItemSlot(EquipmentSlot.CHEST, ModItems.FERN_CAPE.toStack());
        helper.assertTrue(FernCapeItem.hides(walker) && walker.getVisibilityPercent(null) < before * 0.7, "La capa no lo esconde");
        walker.setSprinting(true);
        helper.assertTrue(!FernCapeItem.hides(walker) && Math.abs(walker.getVisibilityPercent(null) - before) < 0.01, "Corriendo no tiene que servir");
        helper.succeed();
    }

    private static BaitGoal baitGoal(Mob hunter) {
        return hunter.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(BaitGoal.class::isInstance).map(BaitGoal.class::cast).findFirst().orElse(null);
    }

    /** En una plataforma propia, lejos: cada cazador deja de mirar a su presa, va hasta la carnada y se la come. */
    private static void eats(GameTestHelper helper, int number, EntityType<? extends PathfinderMob> type) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(41000 + number * 96, 120, 41000);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-12, -1, -12), center.offset(12, -1, 12))) {
            level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        PathfinderMob hunter = type.create(level);
        hunter.setPersistenceRequired();
        hunter.moveTo(center.getX() - 7.5, center.getY(), center.getZ() + 0.5, 0.0F, 0.0F);
        hunter.goalSelector.removeAllGoals(goal -> goal.getClass().getSimpleName().equals("SleepGoal"));
        level.addFreshEntity(hunter);
        ItemEntity bait = new ItemEntity(level, center.getX() + 5.5, center.getY() + 0.3, center.getZ() + 0.5, ModItems.BAIT.toStack(), 0.0, 0.0, 0.0);
        level.addFreshEntity(bait);
        boolean[] ate = new boolean[1];
        helper.onEachTick(() -> ate[0] |= baitGoal(hunter) != null && baitGoal(hunter).isEating());
        helper.succeedWhen(() -> {
            helper.assertTrue(baitGoal(hunter) != null, "No conoce la carnada");
            helper.assertTrue(ate[0], "No llegó a la carnada: está a " + Math.sqrt(hunter.distanceToSqr(bait)));
            helper.assertTrue(!bait.isAlive(), "Todavía no la terminó");
            hunter.discard();
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, false);
                }
            }
        });
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 900)
    public static void elOphiacodonVaALaCarnada(GameTestHelper helper) {
        eats(helper, 0, ModEntities.OPHIACODON.get());
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 900)
    public static void elLimnoscelisVaALaCarnada(GameTestHelper helper) {
        eats(helper, 1, ModEntities.LIMNOSCELIS.get());
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 900)
    public static void elPholiderpetonVaALaCarnada(GameTestHelper helper) {
        eats(helper, 2, ModEntities.PHOLIDERPETON.get());
    }

    /** De noche, que es cuando duerme: por eso eats le saca el sueño. Dormido, la carnada no lo despierta. */
    @GameTest(template = "prueba_vacia", batch = "carnada_de_noche", timeoutTicks = 900)
    public static void elCarnotaurusVaALaCarnada(GameTestHelper helper) {
        helper.getLevel().setDayTime(18000);
        eats(helper, 3, ModEntities.CARNOTAURUS.get());
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 900)
    public static void elIanthodonVaALaCarnada(GameTestHelper helper) {
        eats(helper, 4, ModEntities.IANTHODON.get());
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 900)
    public static void elOrthacanthusVaALaCarnadaEnElAgua(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = new BlockPos(41600, 120, 41000);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setChunkForced((corner.getX() >> 4) + x, (corner.getZ() >> 4) + z, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(0, 0, 4), corner.offset(15, 5, 12))) {
            boolean wall = pos.getX() == corner.getX() || pos.getX() == corner.getX() + 15 || pos.getZ() == corner.getZ() + 4 || pos.getZ() == corner.getZ() + 12 || pos.getY() == corner.getY();
            level.setBlock(pos, wall ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
        }
        var shark = ModEntities.ORTHACANTHUS.get().create(level);
        shark.setPersistenceRequired();
        shark.moveTo(corner.getX() + 3.5, corner.getY() + 2.0, corner.getZ() + 8.5, 0.0F, 0.0F);
        level.addFreshEntity(shark);
        ItemEntity bait = new ItemEntity(level, corner.getX() + 12.5, corner.getY() + 2.0, corner.getZ() + 8.5, ModItems.BAIT.toStack(), 0.0, 0.0, 0.0);
        level.addFreshEntity(bait);
        helper.succeedWhen(() -> {
            helper.assertTrue(!bait.isAlive(), "No se la comió: está a " + Math.sqrt(shark.distanceToSqr(bait)));
            shark.discard();
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    level.setChunkForced((corner.getX() >> 4) + x, (corner.getZ() >> 4) + z, false);
                }
            }
        });
    }

    @GameTest(template = "prueba_vacia")
    public static void elSilbatoLlamaSoloALosQueObedecen(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        var good = helper.spawnWithNoFreeWill(ModEntities.GASPARINISAURA.get(), new BlockPos(2, 2, 2));
        var young = helper.spawnWithNoFreeWill(ModEntities.GASPARINISAURA.get(), new BlockPos(1, 2, 2));
        var wild = helper.spawnWithNoFreeWill(ModEntities.GASPARINISAURA.get(), new BlockPos(2, 2, 1));
        for (var clone : List.of(good, young)) {
            clone.becomeClone(100);
            clone.imprint(player);
        }
        good.addTrust(100);
        helper.assertTrue(BoneWhistleItem.call(player, true) == 1 && good.isOrderedToSit() && !young.isOrderedToSit() && !wild.isOrderedToSit(), "No se quedó el que tenía que quedarse");
        helper.assertTrue(BoneWhistleItem.call(player, false) == 1 && !good.isOrderedToSit(), "No se levantó para venir");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 400)
    public static void laBreaFrenaYSePrende(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(41800, 120, 41000);
        level.setChunkForced(center.getX() >> 4, center.getZ() >> 4, true);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, -1, 4))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        int covered = TarPuddleBlock.splash(level, center, false);
        helper.assertTrue(covered == 21, "Cubrió " + covered + " bloques, tenían que ser 21");
        TarPuddleBlock.light(level, center);
        int[] lit = new int[1];
        helper.onEachTick(() -> lit[0] = Math.max(lit[0], (int) BlockPos.betweenClosedStream(center.offset(-3, 0, -3), center.offset(3, 0, 3))
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.TAR_PUDDLE.get()) && level.getBlockState(pos).getValue(TarPuddleBlock.LIT)).count()));
        helper.succeedWhen(() -> {
            helper.assertTrue(lit[0] >= 19, "El fuego no pasó de un charco al otro: " + lit[0]);
            helper.assertTrue(BlockPos.betweenClosedStream(center.offset(-3, 0, -3), center.offset(3, 0, 3)).noneMatch(pos -> level.getBlockState(pos).is(ModBlocks.TAR_PUDDLE.get())), "Todavía queda brea");
            level.setChunkForced(center.getX() >> 4, center.getZ() >> 4, false);
        });
    }

    @GameTest(template = "prueba_vacia", timeoutTicks = 200)
    public static void laBombaDejaElCharco(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, Blocks.STONE);
        ThrownTarBomb bomb = new ThrownTarBomb(ModEntities.TAR_BOMB.get(), helper.getLevel());
        bomb.setPos(Vec3.atCenterOf(helper.absolutePos(floor.above(3))));
        bomb.setDeltaMovement(0.0, -0.6, 0.0);
        helper.getLevel().addFreshEntity(bomb);
        helper.succeedWhen(() -> helper.assertBlockPresent(ModBlocks.TAR_PUDDLE.get(), floor.above()));
    }

    /** Cuánto aire pierde en un segundo adentro del humo. */
    private static int breathes(GameTestHelper helper, ItemStack head) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        player.setItemSlot(EquipmentSlot.HEAD, head);
        int before = player.getAirSupply();
        for (int i = 0; i < 40; i++) {
            player.tickCount++;
            player.baseTick();
        }
        return before - player.getAirSupply();
    }

    @GameTest(template = "prueba_vacia")
    public static void laMascaraHaceDurarElAire(GameTestHelper helper) {
        for (int y = 2; y <= 3; y++) {
            helper.setBlock(new BlockPos(1, y, 1), ModBlocks.COAL_SMOKE.get());
        }
        ItemStack mask = ModItems.MOSS_MASK.toStack();
        int bare = breathes(helper, ItemStack.EMPTY);
        int masked = breathes(helper, mask);
        helper.assertTrue(bare >= 70 && masked >= 5 && masked <= 12, "Sin máscara perdió " + bare + " y con ella " + masked);
        helper.assertTrue(mask.getDamageValue() == 1, "No se gastó: " + mask.getDamageValue());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void losObjetosDeCampoSeFabrican(GameTestHelper helper) {
        for (var item : List.of(ModItems.FERN_CAPE, ModItems.MOSS_MASK, ModItems.BAIT, ModItems.BONE_WHISTLE, ModItems.TAR_BOMB)) {
            var recipe = helper.getLevel().getRecipeManager().byKey(item.getId());
            helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(item.get().asItem()), "No hay receta de " + item.getId());
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "medir", timeoutTicks = 1200)
    public static void medirCarnotaurusDeNoche(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(18000);
        List<PathfinderMob> hunters = new java.util.ArrayList<>();
        List<ItemEntity> baits = new java.util.ArrayList<>();
        for (int n = 0; n < 40; n++) {
            BlockPos center = new BlockPos(45000 + n * 96, 120, 45000);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
                }
            }
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-12, -1, -12), center.offset(12, -1, 12))) {
                level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
            }
            PathfinderMob hunter = ModEntities.CARNOTAURUS.get().create(level);
            hunter.setPersistenceRequired();
            hunter.moveTo(center.getX() - 7.5, center.getY(), center.getZ() + 0.5, 0.0F, 0.0F);
            if (n % 2 == 0) {
                hunter.goalSelector.removeAllGoals(goal -> goal.getClass().getSimpleName().equals("SleepGoal"));
            }
            level.addFreshEntity(hunter);
            ItemEntity bait = new ItemEntity(level, center.getX() + 5.5, center.getY() + 0.3, center.getZ() + 0.5, ModItems.BAIT.toStack(), 0.0, 0.0, 0.0);
            level.addFreshEntity(bait);
            hunters.add(hunter);
            baits.add(bait);
        }
        helper.runAfterDelay(900, () -> {
            int[] ate = new int[2];
            int[] asleep = new int[2];
            for (int n = 0; n < 40; n++) {
                ate[n % 2] += baits.get(n).isAlive() ? 0 : 1;
                asleep[n % 2] += baits.get(n).isAlive() && hunters.get(n).isSleeping() ? 1 : 0;
                hunters.get(n).discard();
            }
            FinalEra.LOGGER.info("MEDIDA sin sueño: comieron {} de 20, dormidos {}. Con sueño: comieron {} de 20, dormidos {}", ate[0], asleep[0], ate[1], asleep[1]);
            helper.succeed();
        });
    }
}
