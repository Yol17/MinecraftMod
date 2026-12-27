package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final TagKey<Item> GASPARINISAURA_FOOD = TagKey.create(Registries.ITEM, id("gasparinisaura_food"));
    public static final TagKey<Item> AMARGASAURUS_FOOD = TagKey.create(Registries.ITEM, id("amargasaurus_food"));
    public static final TagKey<Item> CARNOTAURUS_FOOD = TagKey.create(Registries.ITEM, id("carnotaurus_food"));
    public static final TagKey<Item> PATAGOTITAN_FOOD = TagKey.create(Registries.ITEM, id("patagotitan_food"));
    public static final TagKey<Item> BUITRERAPTOR_FOOD = TagKey.create(Registries.ITEM, id("buitreraptor_food"));
    public static final TagKey<Item> PATAGOPELTA_FOOD = TagKey.create(Registries.ITEM, id("patagopelta_food"));
    public static final TagKey<Block> GRAZEABLE = TagKey.create(Registries.BLOCK, id("grazeable"));
    /** Suelos donde aparecen y prefieren andar los dinosaurios. */
    public static final TagKey<Block> PAST_GROUND = TagKey.create(Registries.BLOCK, id("past_ground"));
    public static final TagKey<Block> INCUBATOR_HEAT = TagKey.create(Registries.BLOCK, id("incubator_heat"));

    /** Lo que hace explotar el gas: ver {@link io.github.yol17.finalera.light.Flames}. */
    public static final TagKey<Block> OPEN_FLAMES = TagKey.create(Registries.BLOCK, id("open_flames"));
    public static final TagKey<Item> HELD_FLAMES = TagKey.create(Registries.ITEM, id("open_flames"));
    /** Lo que puede prender una antorcha en el Carbonífero. */
    public static final TagKey<Block> TORCH_IGNITES = TagKey.create(Registries.BLOCK, id("torch_ignites"));
    /** Con qué se vuelve a prender un palo quemado. */
    public static final TagKey<Item> TORCH_FUEL = TagKey.create(Registries.ITEM, id("torch_fuel"));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path);
    }

    private ModTags() {
    }
}
