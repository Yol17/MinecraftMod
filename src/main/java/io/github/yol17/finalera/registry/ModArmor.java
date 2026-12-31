package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** De qué están hechas las cosas de la forja. */
public final class ModArmor {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, FinalEra.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CHITIN = register("chitin", 2, 5, 6, 2, 12, SoundEvents.ARMOR_EQUIP_TURTLE, 0.5F, 0.0F);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VOLCANIC = register("volcanic", 3, 6, 8, 3, 10, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.5F, 0.05F);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> NACRE = register("nacre", 2, 4, 5, 2, 16, SoundEvents.ARMOR_EQUIP_TURTLE, 0.0F, 0.0F);

    /** La quitina endurecida con antracita, más las placas del Arthropleura titán: el equipo fuerte del Carbonífero. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BLACK_CHITIN = register("black_chitin", 3, 6, 8, 2, 14, SoundEvents.ARMOR_EQUIP_TURTLE, 1.0F, 0.05F);

    public static final Tier CHITIN_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 420, 6.0F, 2.0F, 12, () -> Ingredient.of(ModItems.CHITIN.get()));
    public static final Tier BLACK_CHITIN_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 900, 7.5F, 3.0F, 14, () -> Ingredient.of(ModItems.BLACK_CHITIN.get()));
    public static final Tier OBSIDIAN_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 900, 8.0F, 3.5F, 10, () -> Ingredient.of(Items.OBSIDIAN));

    /** La capa de helecho y la máscara de musgo casi no protegen: sirven para otra cosa. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FERN = register("fern", 1, 1, 2, 1, 8, SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MOSS = register("moss", 1, 1, 1, 1, 8, SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F);

    private static Ingredient repair(String name) {
        return Ingredient.of(switch (name) {
            case "chitin" -> ModItems.CHITIN.get();
            case "black_chitin" -> ModItems.BLACK_CHITIN.get();
            case "nacre" -> ModItems.NACRE_SHELL.get();
            case "fern" -> ModItems.TREE_FERN.get();
            case "moss" -> ModItems.CLUBMOSS.get();
            default -> Items.BONE;
        });
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> register(String name, int head, int legs, int chest, int feet, int magic, Holder<SoundEvent> sound, float tough, float firm) {
        return MATERIALS.register(name, () -> new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, head, ArmorItem.Type.LEGGINGS, legs, ArmorItem.Type.CHESTPLATE, chest, ArmorItem.Type.BOOTS, feet,
                ArmorItem.Type.BODY, chest), magic, sound, () -> repair(name),
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name))), tough, firm));
    }

    private ModArmor() {
    }
}
