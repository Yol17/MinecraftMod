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
    public static final TagKey<Item> ARCHAEOTHYRIS_FOOD = TagKey.create(Registries.ITEM, id("archaeothyris_food"));
    public static final TagKey<Item> PATAGOPELTA_FOOD = TagKey.create(Registries.ITEM, id("patagopelta_food"));
    /** Lo que saca enteras las formaciones de las cuevas. */
    /** Fósiles anteriores al Carbonífero: el laboratorio todavía no los puede leer. */
    public static final TagKey<Item> ANCIENT_FOSSILS = TagKey.create(Registries.ITEM, id("ancient_fossils"));
    public static final TagKey<Item> CHISELS = TagKey.create(Registries.ITEM, id("chisels"));
    /** Los picos que pueden con la antracita. */
    public static final TagKey<Item> MINES_ANTHRACITE = TagKey.create(Registries.ITEM, id("mines_anthracite"));
    /** Lo que se oxida en la caída. */
    public static final TagKey<Item> RUSTS = TagKey.create(Registries.ITEM, id("rusts"));
    /** Las formaciones de las cuevas: el cincel trabaja rápido con ellas. */
    public static final TagKey<Block> FORMATIONS = TagKey.create(Registries.BLOCK, id("formations"));
    /** Roca suelta: lo que pueden romper las explosiones de gas y los derrumbes, si no lo puso un jugador. */
    public static final TagKey<Block> CRUMBLES = TagKey.create(Registries.BLOCK, id("crumbles"));
    /** Roca y tierra del lugar: lo que hace que un hueco sea una cueva. Los troncos y las hojas no están. */
    public static final TagKey<Block> NATURAL_GROUND = TagKey.create(Registries.BLOCK, id("natural_ground"));
    /** Madera que sirve de puntal: sostiene la roca floja de alrededor. */
    public static final TagKey<Block> PIT_PROPS = TagKey.create(Registries.BLOCK, id("pit_props"));
    public static final TagKey<Block> GRAZEABLE = TagKey.create(Registries.BLOCK, id("grazeable"));
    /** Suelos donde aparecen y prefieren andar los dinosaurios. */
    public static final TagKey<Block> PAST_GROUND = TagKey.create(Registries.BLOCK, id("past_ground"));
    public static final TagKey<Block> INCUBATOR_HEAT = TagKey.create(Registries.BLOCK, id("incubator_heat"));

    /** Lo que hace explotar el gas: ver {@link io.github.yol17.finalera.light.Flames}. */
    public static final TagKey<Block> OPEN_FLAMES = TagKey.create(Registries.BLOCK, id("open_flames"));
    public static final TagKey<Item> HELD_FLAMES = TagKey.create(Registries.ITEM, id("open_flames"));
    /** Con qué se vuelve a prender un palo quemado. */
    public static final TagKey<Item> TORCH_FUEL = TagKey.create(Registries.ITEM, id("torch_fuel"));

    /** Los cazadores que van a la carnada. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> TAKES_BAIT = TagKey.create(Registries.ENTITY_TYPE, id("takes_bait"));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path);
    }

    private ModTags() {
    }
}
