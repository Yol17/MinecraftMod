package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.ThrownDart;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
}
